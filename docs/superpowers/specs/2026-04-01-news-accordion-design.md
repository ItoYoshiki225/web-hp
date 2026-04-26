# News Accordion Redesign — Design Spec

**Date:** 2026-04-01  
**Status:** Approved

---

## Goal

Replace the current plain `display:none` / `display:block` accordion toggle with a polished, on-brand design that matches the VTuber (姫乃えこぴ) site's pink/sakura aesthetic.

---

## Current Problems

1. No open/close animation — content just snaps in/out with `display:block`
2. No visual indicator showing items are expandable (no chevron or arrow)
3. Flat detail area with no visual distinction from the summary row
4. No state change feedback on the summary row when open

---

## Approved Design

### Structure per news item (2-row layout)

```
┌──────────────────────────────────────────────┐
│ [pink gradient strip] 2026.04.06  [お知らせ]  │  ← .news-header-strip
├──────────────────────────────────────────────┤
│  タイトルテキスト                         [▶]  │  ← .news-body (clickable)
└──────────────────────────────────────────────┘
         ↕ (smooth slide on click)
┌──────────────────────────────────────────────┐
│  ┌────────────────────────────────────────┐  │
│  │  本文テキスト (薄ピンク背景 #fff0f5)      │  │  ← .news-detail-inner
│  └────────────────────────────────────────┘  │
└──────────────────────────────────────────────┘
```

### Header Strip (`.news-header-strip`)
- Background: `linear-gradient(90deg, #ff69b4 0%, #ffb7c5 60%, #ffd6e0 100%)`
- On open state: gradient shifts darker — `linear-gradient(90deg, #e0559a 0%, #ff69b4 50%, #ffb7c5 100%)`
- Date: white, `0.72rem`, `font-weight: 700`
- Category badge: semi-transparent white background, white text, `border-radius: 8px`

### Click Target
`.news-body` (title row) is the clickable toggle area. `.news-header-strip` is display-only and not clickable. The existing JS `querySelector('.news-item-summary')` listener will be updated to target `.news-body` instead.

### Body Row (`.news-body`)
- Title: `0.88rem`, `font-weight: 700`, `color: #4a4a4a`
- Arrow icon: circular button (`22×22px`), `background: #fff0f5`
  - On open: rotates 90° with bounce easing `cubic-bezier(0.34, 1.56, 0.64, 1)`, background fills to `#ff69b4`, icon turns white
- Hover: `translateX(4px)` + stronger box-shadow

### Detail Area (`.news-detail` / `.news-detail-inner`)
- Animation: `max-height` transition `0.45s cubic-bezier(0.4, 0, 0.2, 1)` (0 → 1000px — generous cap so long articles are never clipped)
- Inner box: `background: #fff0f5`, `border-radius: 10px`, `border: 1px solid rgba(255,183,197,0.3)`
- Padding: `14px 16px`, margin `0 14px 14px`
- Text: `0.82rem`, `line-height: 1.9`, `color: #666`

### Item Card
- Open state: `box-shadow: 0 6px 24px rgba(255,105,180,0.22)`
- Hover: `transform: translateX(4px)` — consistent with existing `.news-item:hover` pattern in site

---

## Affected Files

| File | Change |
|------|--------|
| `css/style.css` | Replace `.news-item`, `.news-detail`, `.news-item-summary` rules; add new `.news-header-strip`, `.news-body`, `.news-detail-inner`, `.arrow-icon` rules |
| `news/index.html` | Restructure the news `<li>` markup to use the 2-row layout |
| `js/script.js` | No change needed — existing `classList.toggle('open')` logic still works |

---

## Out of Scope

- Adding new news items (content only)
- Changes to the main `index.html` news preview section
- Any changes unrelated to the accordion

