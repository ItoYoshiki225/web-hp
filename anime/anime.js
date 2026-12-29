(() => {
    const PAGE_SIZE = 24;
    const $ = id => document.getElementById(id);
    const state = { q: '', type: '', access: '', sort: 'new', work: '', all: '' };
    let works = [];
    let shown = PAGE_SIZE;
    let defaultSort = 'new';

    // 全角/半角、大文字/小文字、カタカナ/ひらがな、記号の違いを無視して比較する
    const normalize = s => s.normalize('NFKC').toLowerCase()
        .replace(/[ァ-ヶ]/g, c => String.fromCharCode(c.charCodeAt(0) - 0x60))
        .replace(/[^\p{L}\p{N}ー]/gu, '');

    const el = (tag, className, text) => {
        const node = document.createElement(tag);
        if (className) node.className = className;
        if (text !== undefined) node.textContent = text;
        return node;
    };

    const thumb = id => {
        const img = el('img', 'thumb');
        img.src = `https://i.ytimg.com/vi/${id}/mqdefault.jpg`;
        img.alt = '';
        img.loading = 'lazy';
        img.addEventListener('error', () => img.replaceWith(el('span', 'thumb')));
        return img;
    };

    const collator = new Intl.Collator('ja', { numeric: true });
    const byKana = (a, b) => collator.compare(a.reading || a.title, b.reading || b.title);
    const sorters = {
        new: (a, b) => b.latest.localeCompare(a.latest) || byKana(a, b),
        kana: byKana,
        count: (a, b) => b.streams.length - a.streams.length || byKana(a, b)
    };

    // 検索・絞り込みをするまでは一覧を出さない（all は作品名を入れずに検索した状態）
    const searched = () => Boolean(state.q || state.type || state.access || state.all);

    function results() {
        const words = state.q.split(/\s+/).map(normalize).filter(Boolean);
        return works.filter(w =>
            words.every(word => w.key.includes(word)) &&
            (!state.type || w.type === state.type) &&
            (!state.access || w.streams.some(s => s.members === (state.access === 'members')))
        ).sort(sorters[state.sort]);
    }

    function card(work) {
        const li = el('li');
        const button = el('button', 'work-card');
        button.type = 'button';
        const body = el('span', 'work-body');
        const members = work.streams.every(s => s.members) ? '・メンバー限定' : '';
        body.append(el('span', 'work-title', work.title),
            el('span', 'work-meta', `${work.type}・配信${work.streams.length}本${members}`));
        button.append(thumb(work.streams[0].id), body);
        button.addEventListener('click', () => openWork(work));
        li.append(button);
        return li;
    }

    function chips(box, name, options) {
        box.replaceChildren(...options.map(([value, label]) => {
            const b = el('button', 'chip', label);
            b.type = 'button';
            b.setAttribute('aria-pressed', String(state[name] === value));
            b.addEventListener('click', () => {
                state[name] = state[name] === value ? '' : value;
                update();
                [...box.children].find(c => c.textContent === label).focus();
            });
            return b;
        }));
    }

    function saveUrl() {
        const p = new URLSearchParams();
        for (const [k, v] of Object.entries(state)) if (v && !(k === 'sort' && v === defaultSort)) p.set(k, v);
        history.replaceState(null, '', p.size ? `?${p}` : location.pathname);
    }

    function render() {
        const found = results();
        const open = searched();
        $('list').hidden = !open || found.length === 0;
        $('list').replaceChildren(...(open ? found.slice(0, shown).map(card) : []));
        $('count').textContent = open ? `${found.length}作品見つかりました` : `${works.length}作品から検索できます`;
        $('clear').hidden = !open;
        $('more').hidden = !open || found.length <= shown;
        $('gacha').disabled = found.length === 0;
        $('empty').hidden = found.length > 0;
        $('empty').textContent = '見つかりませんでした。作品名を短くするか、条件をクリアしてみてください。';
        const present = new Set(works.map(w => w.type));
        chips($('typeChips'), 'type', present.size > 1 ? ['アニメ', '映画', '実写'].filter(t => present.has(t)).map(t => [t, t]) : []);
        // メンバー限定の配信が1本もないうちは、押しても意味がないので出さない
        const hasMembers = works.some(w => w.streams.some(s => s.members));
        chips($('accessChips'), 'access', hasMembers ? [['public', '全体公開'], ['members', 'メンバー限定']] : []);
    }

    function update() {
        shown = PAGE_SIZE;
        $('picks').hidden = true;
        saveUrl();
        render();
    }

    function openWork(work) {
        $('detailTitle').textContent = work.title;
        $('streams').replaceChildren(...work.streams.map(s => {
            const li = el('li');
            const a = el('a');
            a.href = `https://www.youtube.com/watch?v=${s.id}`;
            a.target = '_blank';
            a.rel = 'noopener';
            const text = el('span');
            text.append(el('strong', '', s.label));
            const note = [s.date.replaceAll('-', '.'), s.members && 'メンバー限定'].filter(Boolean).join('・');
            if (note) text.append(el('small', '', note));
            a.append(thumb(s.id), text);
            li.append(a);
            return li;
        }));
        state.work = work.title;
        saveUrl();
        $('detail').showModal();
        $('detail').scrollTop = 0;
    }

    $('detailClose').addEventListener('click', () => $('detail').close());
    $('detail').addEventListener('click', e => { if (e.target === $('detail')) $('detail').close(); });
    $('detail').addEventListener('close', () => { state.work = ''; saveUrl(); });

    $('searchForm').addEventListener('submit', e => {
        e.preventDefault();
        state.q = $('q').value.trim();
        state.all = state.q ? '' : '1';
        $('q').blur();
        update();
    });
    $('sort').addEventListener('change', () => { state.sort = $('sort').value; update(); });
    $('more').addEventListener('click', () => { shown += PAGE_SIZE; render(); });
    $('clear').addEventListener('click', () => {
        Object.assign(state, { q: '', type: '', access: '', sort: defaultSort, all: '' });
        $('q').value = '';
        $('sort').value = defaultSort;
        update();
    });
    $('gacha').addEventListener('click', () => {
        const pool = results();
        for (let i = pool.length - 1; i > 0; i--) {
            const j = Math.floor(Math.random() * (i + 1));
            [pool[i], pool[j]] = [pool[j], pool[i]];
        }
        $('pickList').replaceChildren(...pool.slice(0, 3).map(card));
        $('picks').hidden = false;
        $('picks').querySelector('h2').focus();
    });

    fetch('works.json', { cache: 'no-cache' })
        .then(r => { if (!r.ok) throw new Error(r.status); return r.json(); })
        .then(data => {
            works = data.map(w => ({
                ...w,
                key: normalize(w.title) + '\n' + normalize(w.reading),
                latest: w.streams.reduce((max, s) => (s.date > max ? s.date : max), '')
            }));
            const p = new URLSearchParams(location.search);
            for (const k of Object.keys(state)) if (p.get(k)) state[k] = p.get(k);
            // 公開日のデータがまだないときは、並べられない「新しい順」を外す
            if (!works.some(w => w.latest)) {
                defaultSort = 'kana';
                $('sort').querySelector('[value="new"]').remove();
                if (!p.get('sort')) state.sort = defaultSort;
            }
            if (!$('sort').querySelector(`[value="${CSS.escape(state.sort)}"]`)) state.sort = defaultSort;
            $('q').value = state.q;
            $('sort').value = state.sort;
            render();
            const linked = works.find(w => w.title === state.work);
            if (linked) openWork(linked);
        })
        .catch(() => {
            $('count').textContent = '';
            $('empty').hidden = false;
            $('empty').textContent = '作品データを読み込めませんでした。時間をおいて再読み込みしてください。';
        });
})();
