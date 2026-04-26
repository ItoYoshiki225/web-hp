# News Accordion Redesign Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Replace the snap-toggle news accordion with a styled 2-row layout (pink gradient header strip + smooth slide animation + rotating arrow icon).

**Architecture:** Pure CSS/HTML/JS changes — no framework, no build step. The existing JS `classList.toggle('open')` mechanism is preserved; only the click-target selector changes from `.news-item-summary` to `.news-body`. CSS uses `max-height` transition for smooth animation.

**Tech Stack:** Vanilla HTML5, CSS3 (transitions, gradients), Vanilla JS — static file site, no bundler.

---

## Files

| File | Action | What changes |
|------|--------|-------------|
| `css/style.css` | Modify | Replace news-section rules (lines 567–629) with new `.news-header-strip`, `.news-body`, `.arrow-icon`, `.news-detail-inner` rules |
| `news/index.html` | Modify | Restructure the single `<li class="news-item">` from `<a>` wrapper to 2-row `div` layout |
| `js/script.js` | Modify | Change selector from `.news-item-summary` to `.news-body`; remove `e.preventDefault()` |

---

## Task 1: Update CSS — replace news accordion styles

**Files:**
- Modify: `css/style.css` (lines 567–629, the `/* News */` section)

The goal is to replace the existing block with the new rules. The existing rules to remove/replace are:
```css
/* News */
.news-page { ... }
.news-list { ... }
.news-item { ... }
.news-item a { ... }
.news-item:hover { ... }
.news-date { ... }
.news-title { ... }
.news-item-summary { ... }
.news-detail { ... }
.news-item.open .news-detail { ... }
```

- [ ] **Step 1: Replace the `/* News */` block in `css/style.css`**

Find the comment `/* News */` at ~line 567 and replace everything through `.news-item.open .news-detail` (line ~629) with the following:

```css
/* News */
.news-page {
    padding-top: 10px;
}

.news-list {
    list-style: none;
    max-width: 800px;
    margin: 0 auto;
}

.news-item {
    background: #fff;
    margin-bottom: 12px;
    border-radius: 14px;
    box-shadow: 0 2px 10px rgba(0, 0, 0, 0.06);
    overflow: hidden;
    transition: box-shadow 0.3s, transform 0.2s;
}

.news-item:hover {
    transform: translateX(4px);
    box-shadow: 0 4px 18px rgba(255, 105, 180, 0.18);
}

.news-item.open {
    box-shadow: 0 6px 24px rgba(255, 105, 180, 0.22);
}

/* Header strip: gradient band showing date + category */
.news-header-strip {
    background: linear-gradient(90deg, #ff69b4 0%, #ffb7c5 60%, #ffd6e0 100%);
    padding: 6px 14px;
    display: flex;
    align-items: center;
    gap: 8px;
    transition: background 0.3s;
}

.news-item.open .news-header-strip {
    background: linear-gradient(90deg, #e0559a 0%, #ff69b4 50%, #ffb7c5 100%);
}

.news-date {
    font-size: 0.72rem;
    color: rgba(255, 255, 255, 0.95);
    font-weight: 700;
    letter-spacing: 0.03em;
}

.news-cat {
    background: rgba(255, 255, 255, 0.28);
    color: white;
    font-size: 0.65rem;
    padding: 2px 8px;
    border-radius: 8px;
    border: 1px solid rgba(255, 255, 255, 0.5);
    font-weight: 700;
}

/* Body row: title + arrow icon, this is the click target */
.news-body {
    display: flex;
    align-items: center;
    gap: 10px;
    padding: 13px 14px;
    cursor: pointer;
    user-select: none;
}

.news-title {
    font-weight: 700;
    font-size: 0.88rem;
    flex: 1;
    color: var(--text-color);
    line-height: 1.4;
}

/* Circular arrow button */
.arrow-icon {
    width: 22px;
    height: 22px;
    border-radius: 50%;
    background: var(--secondary-color);
    display: flex;
    align-items: center;
    justify-content: center;
    flex-shrink: 0;
    transition: transform 0.4s cubic-bezier(0.34, 1.56, 0.64, 1), background 0.3s;
}

.arrow-icon svg {
    width: 11px;
    height: 11px;
    color: #ff69b4;
    transition: color 0.3s;
    display: block;
}

.news-item.open .arrow-icon {
    transform: rotate(90deg);
    background: #ff69b4;
}

.news-item.open .arrow-icon svg {
    color: white;
}

/* Smooth slide open/close */
.news-detail {
    max-height: 0;
    overflow: hidden;
    transition: max-height 0.45s cubic-bezier(0.4, 0, 0.2, 1);
}

.news-item.open .news-detail {
    max-height: 1000px;
}

/* Inner content box with light pink background */
.news-detail-inner {
    margin: 0 14px 14px;
    padding: 14px 16px;
    font-size: 0.82rem;
    line-height: 1.9;
    color: #666;
    background: var(--secondary-color);
    border-radius: 10px;
    border: 1px solid rgba(255, 183, 197, 0.3);
}
```

- [ ] **Step 2: Verify CSS saved correctly**

Open `css/style.css` and confirm:
- `.news-header-strip` rule exists
- `.news-detail` uses `max-height: 0` (not `display: none`)
- `.news-item.open .news-detail` uses `max-height: 1000px`
- Old `.news-item a` rule is gone
- Old `display: none` / `display: block` for `.news-detail` is gone

---

## Task 2: Update HTML — restructure news item markup

**Files:**
- Modify: `news/index.html`

Current structure (single `<li>`):
```html
<li class="news-item">
    <a class="news-item-summary" href="#" style="gap: 10px;">
        <div style="display: flex; align-items: center; gap: 8px; width: 155px; flex-shrink: 0;">
            <span class="news-date" style="min-width: auto; margin: 0;">2026.04.06</span>
            <span class="news-category" style="background: var(--primary-color, #ff6b81); color: white; padding: 3px 8px; border-radius: 12px; font-size: 0.75rem; min-width: 60px; text-align: center;">お知らせ</span>
        </div>
        <span class="news-title">ホームページを公開しました！</span>
    </a>
    <div class="news-detail">
        <p>このたび、姫乃えこぴの公式ホームページを公開いたしました！<br>
        ...
        </p>
    </div>
</li>
```

- [ ] **Step 1: Replace the `<li class="news-item">` block in `news/index.html`**

Replace the entire `<li class="news-item">...</li>` with:

```html
<li class="news-item">
    <div class="news-item-summary">
        <div class="news-header-strip">
            <span class="news-date">2026.04.06</span>
            <span class="news-cat">お知らせ</span>
        </div>
        <div class="news-body">
            <span class="news-title">ホームページを公開しました！</span>
            <div class="arrow-icon">
                <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.5" stroke-linecap="round" stroke-linejoin="round"><polyline points="9 18 15 12 9 6"/></svg>
            </div>
        </div>
    </div>
    <div class="news-detail">
        <div class="news-detail-inner">
            <p>このたび、姫乃えこぴの公式ホームページを公開いたしました！<br>
            活動情報や配信スケジュールなどをまとめてご覧いただけます。<br>
            随時更新していきますので、ぜひチェックしていただけると嬉しいです！<br><br>
            今後とも応援よろしくお願いいたします！</p>
        </div>
    </div>
</li>
```

Key differences from current:
- `<a class="news-item-summary" href="#">` → `<div class="news-item-summary">` (no anchor, no href)
- `<div style="...">` with inline styles → `<div class="news-header-strip">`
- `<span class="news-category" style="...">` → `<span class="news-cat">` (no inline styles)
- `<span class="news-date" style="...">` → `<span class="news-date">` (no inline styles)
- Added `<div class="news-body">` wrapping title + arrow
- Added SVG arrow icon
- `<div class="news-detail"><p>` → `<div class="news-detail"><div class="news-detail-inner"><p>` (extra inner wrapper)

- [ ] **Step 2: Verify HTML saved correctly**

Open `news/index.html` and confirm:
- No `<a class="news-item-summary"` exists (replaced with `<div>`)
- `news-header-strip` div exists inside `news-item-summary`
- `news-body` div exists with the SVG `<polyline points="9 18 15 12 9 6"/>` inside
- `news-detail-inner` div wraps the `<p>` content
- No inline `style="..."` attributes remain on date/category spans

---

## Task 3: Update JS — change click target selector

**Files:**
- Modify: `js/script.js` (lines 49–54, the news expand/collapse block)

Current code:
```js
// News detail expand/collapse
document.querySelectorAll('.news-item-summary').forEach(summary => {
    summary.addEventListener('click', (e) => {
        e.preventDefault();
        summary.closest('.news-item').classList.toggle('open');
    });
});
```

- [ ] **Step 1: Replace the news expand/collapse block in `js/script.js`**

Replace the block above (lines 49–54) with:

```js
// News detail expand/collapse
document.querySelectorAll('.news-body').forEach(body => {
    body.addEventListener('click', () => {
        body.closest('.news-item').classList.toggle('open');
    });
});
```

Changes:
- Selector: `.news-item-summary` → `.news-body`
- Variable: `summary` → `body`
- Removed `e.preventDefault()` — no longer needed (no anchor element)
- Removed `(e)` parameter — unused

- [ ] **Step 2: Verify JS saved correctly**

Open `js/script.js` and confirm:
- No reference to `.news-item-summary` remains in the expand/collapse block
- `querySelectorAll('.news-body')` is present
- No `e.preventDefault()` call in this block

---

## Task 4: Browser verification

No build step needed — open the file directly.

- [ ] **Step 1: Open `news/index.html` in browser**

Navigate to `news/index.html` (via local server or direct `file://` open).

Expected initial state:
- News item shows a pink gradient strip at top with `2026.04.06` and `お知らせ` badge in white
- Title row shows "ホームページを公開しました！" with a small circular arrow button on the right
- Detail content is hidden (no height)

- [ ] **Step 2: Click the title row to expand**

Click anywhere on the title row (`.news-body` area).

Expected:
- Detail area slides open smoothly (~0.45s)
- Arrow icon rotates 90° with a slight bounce
- Arrow button background turns pink, icon turns white
- Header strip gradient darkens slightly
- Card gets a pink-tinted box shadow

- [ ] **Step 3: Click again to collapse**

Click the title row again.

Expected:
- Detail area slides closed smoothly
- Arrow rotates back to original position
- Styles revert to default

- [ ] **Step 4: Check mobile view**

Resize browser to < 768px width.

Expected:
- Header strip still readable (no text overflow)
- Title row wraps gracefully if title is long
- Arrow icon stays on the right
- Animation still smooth

---

## Task 5: Commit

- [ ] **Step 1: Stage and commit the three changed files**

```bash
git add css/style.css news/index.html js/script.js
git commit -m "$(cat <<'EOF'
feat: redesign news accordion with pink header strip and slide animation

- Replace snap display:none toggle with smooth max-height slide (0.45s)
- Add pink gradient header strip for date and category badge
- Add rotating circular arrow icon as open/close indicator
- Wrap detail content in light-pink rounded box (#fff0f5)
- Update JS click target from .news-item-summary to .news-body

Co-Authored-By: Claude Sonnet 4.6 <noreply@anthropic.com>
EOF
)"
```

Expected output: commit hash + "3 files changed"
