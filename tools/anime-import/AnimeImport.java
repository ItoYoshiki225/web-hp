import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.regex.*;
import java.util.stream.Stream;

/**
 * YouTube の動画一覧CSV(Google データエクスポート)を、作品検索ページ用の works.json に変換する。
 * 外部ライブラリ不要。リポジトリ直下で: java tools/anime-import/AnimeImport.java
 */
public class AnimeImport {

    record Video(String id, String title, String date, boolean members) {}
    record Stream_(String id, String label, String date, boolean members, int season, int episode) {}
    record Override_(String mergeInto, String reading, String type) {}
    record Parsed(String work, String label, int season, int episode) {}

    static final Pattern TITLE = Pattern.compile("^(.*?)「(.+)」[^」]*$");
    /** 作品名の末尾に付く「期」の表記。ここを外した名前で同じ作品にまとめる。 */
    static final Pattern SEASON = Pattern.compile(
        "\\s*(?:(\\d+)(?:st|nd|rd|th)\\s*season|season\\s*(\\d+)|シーズン\\s*(\\d+)|第\\s*(\\d+)\\s*期|(\\d+)\\s*期|([ⅡⅢⅣⅤ])|(?<=[！!])(\\d))$",
        Pattern.CASE_INSENSITIVE);
    static final Pattern TRAILING_NOTE = Pattern.compile("\\s*【[^】]*】$");
    static final Pattern PREFIX_SEASON = Pattern.compile("第\\s*(\\d+)\\s*期");
    static final Pattern EPISODE = Pattern.compile("(\\d+)\\s*(?:話|[～~〜\\-])");
    static final Pattern VIDEO_ID = Pattern.compile("[A-Za-z0-9_-]{11}");

    public static void main(String[] args) throws IOException {
        Path tool = Path.of(args.length > 0 ? args[0] : "tools/anime-import");
        Path out = Path.of(args.length > 1 ? args[1] : "anime/works.json");
        if (!Files.isRegularFile(tool.resolve("videos.csv"))) {
            System.err.println("videos.csv が見つかりません。リポジトリ直下で実行してください: " + tool.toAbsolutePath());
            System.exit(1);
        }

        Map<String, Video> videos = new LinkedHashMap<>();
        int[] hidden = {0};
        Path input = tool.resolve("input");
        if (Files.isDirectory(input)) {
            List<Path> files;
            try (Stream<Path> s = Files.walk(input)) {
                files = s.filter(p -> p.toString().toLowerCase().endsWith(".csv")).sorted().toList();
            }
            for (Path f : files) readVideos(f, videos, hidden);
        }
        int exported = videos.size();
        readVideos(tool.resolve("videos.csv"), videos, hidden); // 手動分が優先

        Map<String, Override_> overrides = readOverrides(tool.resolve("overrides.csv"));
        Map<String, List<Stream_>> works = new TreeMap<>();
        Map<String, String> types = new HashMap<>();
        List<Video> unmatched = new ArrayList<>();
        int ignored = 0;

        for (Video v : videos.values()) {
            if (!v.title.contains("同時視聴")) { ignored++; continue; }
            Parsed p = parse(v.title);
            if (p == null) { unmatched.add(v); continue; }
            Override_ o = overrides.get(p.work);
            String work = o != null && !o.mergeInto.isBlank() ? o.mergeInto : p.work;
            works.computeIfAbsent(work, k -> new ArrayList<>())
                 .add(new Stream_(v.id, p.label, v.date, v.members, p.season, p.episode));
            if (v.title.contains("劇場版") || v.title.contains("映画")) types.putIfAbsent(work, "映画");
        }

        Files.writeString(out, toJson(works, types, overrides), StandardCharsets.UTF_8);

        System.out.printf("エクスポートCSV: %d本 / 合計: %d本%n", exported, videos.size());
        System.out.printf("作品数: %d / 掲載した配信: %d本%n", works.size(),
            works.values().stream().mapToInt(List::size).sum());
        System.out.printf("対象外(同時視聴ではない): %d本 / 非公開・限定公開のため除外: %d本%n", ignored, hidden[0]);
        if (!unmatched.isEmpty()) {
            System.out.printf("作品名を読み取れなかった動画: %d本(未掲載)%n", unmatched.size());
            unmatched.forEach(v -> System.out.println("  " + v.id + "  " + v.title));
        }
        System.out.println("出力: " + out);
    }

    static Parsed parse(String title) {
        Matcher m = TITLE.matcher(title.strip());
        if (!m.matches()) return null;
        String prefix = m.group(1).replaceAll("【[^】]*】", "").replaceAll("声優オタクと見る?[！!]?", "").strip();
        String work = m.group(2).strip();
        String note = "";
        Matcher n = TRAILING_NOTE.matcher(work);
        if (n.find() && n.start() > 0) { note = n.group().strip(); work = work.substring(0, n.start()).strip(); }

        int season = 1;
        String seasonLabel = "";
        Matcher s = SEASON.matcher(work);
        if (s.find() && s.start() > 0) {
            for (int i = 1; i <= s.groupCount(); i++) {
                if (s.group(i) == null) continue;
                int roman = "ⅡⅢⅣⅤ".indexOf(s.group(i));
                season = roman >= 0 ? roman + 2 : Integer.parseInt(s.group(i));
            }
            seasonLabel = "第" + season + "期";
            work = work.substring(0, s.start()).strip();
        }
        Matcher ps = PREFIX_SEASON.matcher(prefix);
        if (ps.find()) { season = Integer.parseInt(ps.group(1)); seasonLabel = ""; }

        String afterSeason = PREFIX_SEASON.matcher(prefix).replaceAll("");
        Matcher e = EPISODE.matcher(afterSeason);
        int episode = e.find() ? Integer.parseInt(e.group(1)) : 0;
        String label = String.join(" ", Stream.of(seasonLabel, prefix, note).filter(x -> !x.isBlank()).toList());
        return new Parsed(work, label.isBlank() ? "同時視聴" : label, season, episode);
    }

    static void readVideos(Path file, Map<String, Video> into, int[] hidden) throws IOException {
        List<List<String>> rows = csv(file);
        if (rows.isEmpty()) return;
        List<String> h = rows.get(0);
        int id = col(h, "video id", "動画 id", "動画id");
        int title = col(h, "video title (original)", "動画のタイトル（元の言語）", "動画のタイトル(元の言語)", "タイトル");
        if (id < 0 || title < 0) return; // 再生リストやコメントなど、別種のCSV
        int privacy = col(h, "privacy", "プライバシー", "公開設定");
        int date = col(h, "video publish timestamp", "動画の公開タイムスタンプ", "公開日");
        int members = col(h, "メンバー限定");
        for (List<String> r : rows.subList(1, rows.size())) {
            String vid = at(r, id);
            if (!VIDEO_ID.matcher(vid).matches()) continue;
            String p = at(r, privacy);
            if (privacy >= 0 && !p.equalsIgnoreCase("public") && !p.equals("公開")) { hidden[0]++; continue; }
            String t = at(r, title);
            String d = at(r, date);
            boolean m = at(r, members).equals("1") || t.contains("メン限") || t.contains("メンバー限定");
            Video old = into.get(vid);
            into.put(vid, new Video(vid, t, d.length() >= 10 ? d.substring(0, 10) : old == null ? "" : old.date, m));
        }
    }

    static Map<String, Override_> readOverrides(Path file) throws IOException {
        Map<String, Override_> map = new HashMap<>();
        if (!Files.exists(file)) return map;
        List<List<String>> rows = csv(file);
        for (List<String> r : rows.subList(Math.min(1, rows.size()), rows.size()))
            if (!at(r, 0).isBlank()) map.put(at(r, 0), new Override_(at(r, 1), at(r, 2), at(r, 3)));
        return map;
    }

    static int col(List<String> header, String... names) {
        for (String n : names)
            for (int i = 0; i < header.size(); i++)
                if (header.get(i).strip().equalsIgnoreCase(n)) return i;
        return -1;
    }

    static String at(List<String> r, int i) { return i >= 0 && i < r.size() ? r.get(i).strip() : ""; }

    /** 引用符・改行入りのセルに対応した最小限のCSV読み取り。 */
    static List<List<String>> csv(Path file) throws IOException {
        String s = Files.readString(file, StandardCharsets.UTF_8);
        if (s.startsWith("\uFEFF")) s = s.substring(1);
        List<List<String>> rows = new ArrayList<>();
        List<String> row = new ArrayList<>();
        StringBuilder cell = new StringBuilder();
        boolean quoted = false;
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (quoted) {
                if (c != '"') cell.append(c);
                else if (i + 1 < s.length() && s.charAt(i + 1) == '"') { cell.append('"'); i++; }
                else quoted = false;
            } else if (c == '"') quoted = true;
            else if (c == ',') { row.add(cell.toString()); cell.setLength(0); }
            else if (c == '\n') { row.add(cell.toString()); cell.setLength(0); rows.add(row); row = new ArrayList<>(); }
            else if (c != '\r') cell.append(c);
        }
        if (cell.length() > 0 || !row.isEmpty()) { row.add(cell.toString()); rows.add(row); }
        return rows;
    }

    static String toJson(Map<String, List<Stream_>> works, Map<String, String> types, Map<String, Override_> overrides) {
        List<String> items = new ArrayList<>();
        works.forEach((title, streams) -> {
            streams.sort(Comparator.comparingInt(Stream_::season).thenComparingInt(Stream_::episode).thenComparing(Stream_::date));
            Override_ o = overrides.get(title);
            String type = o != null && !o.type.isBlank() ? o.type : types.getOrDefault(title, "アニメ");
            List<String> ss = streams.stream().map(v -> "    {\"id\":" + q(v.id) + ",\"label\":" + q(v.label)
                + ",\"date\":" + q(v.date) + ",\"members\":" + v.members + "}").toList();
            items.add("  {\"title\":" + q(title) + ",\"reading\":" + q(o == null ? "" : o.reading)
                + ",\"type\":" + q(type) + ",\"streams\":[\n" + String.join(",\n", ss) + "\n  ]}");
        });
        return "[\n" + String.join(",\n", items) + "\n]\n";
    }

    static String q(String s) {
        StringBuilder b = new StringBuilder("\"");
        for (char c : s.toCharArray()) {
            if (c == '"' || c == '\\') b.append('\\').append(c);
            else if (c < 0x20) b.append(String.format("\\u%04x", (int) c));
            else b.append(c);
        }
        return b.append('"').toString();
    }
}
