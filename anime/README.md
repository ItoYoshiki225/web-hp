# anime（作品検索ページ）

同時視聴した作品を検索し、YouTubeの配信へ移動するページです。静的ファイルだけで動きます。

| ファイル | 役割 |
|---|---|
| `index.html` / `anime.css` / `anime.js` | 画面 |
| `works.json` | 作品データ。**自動生成なので直接編集しない** |

データの更新方法は [`tools/anime-import`](../tools/anime-import/README.md) を参照してください。

## ローカルでの確認

`index.html` を直接開くとデータを読み込めません。リポジトリ直下で簡易サーバーを起動します（JDK 18以上）。

```
jwebserver -p 8000
```

`http://localhost:8000/anime/` を開きます。
