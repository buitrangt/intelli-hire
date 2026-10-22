# IntelliHire Design System — "Horizon"

**Status:** current theme, SSOT for every screen. Read this file before writing or restyling any UI.
**Reference product:** [x-interview.com](https://x-interview.com/) (job + AI interview platform). Match its feel, not its pixels.
**Last updated:** 2026-10-22

Horizon replaced "Ledger" (green, Stripe-style) and the older "Neon Cyberpunk" theme. Token names from those themes
(`--cyan`, `--magenta`, `--glow-*`) are kept so old components still compile; their **values** are Horizon values.

---

## 1. The look in one paragraph

A clean job-platform UI: white top navigation, a **deep-blue hero band** at the top of every page, white cards
on a very light cool-gray page, one blue brand color, **pill-shaped buttons**, Inter type. Calm and trustworthy,
nothing decorative competing with content. If a screen would not look at home next to x-interview.com, it is off-style.

## 2. Hard rules (an AI must follow all of them)

1. **Tokens only.** Never write a hex/rgb value in a component file. Use the CSS variables in `src/styles/_variables.scss`.
   Need a new color? Add a token there first, then document it in §3.
2. **One brand color.** `--cyan` (#0A65CC) is the only accent: primary buttons, links, active nav, focus rings, selected state.
   Status colors (`--success`, `--warning`, `--danger`, `--info`) are for status only.
3. **One gradient.** Only the hero band (`--hero-gradient` + `--hero-motif`) may use a gradient. No gradients on buttons,
   cards, text, backgrounds. No glows, blurred blobs, glassmorphism, neon.
4. **Every page starts with a `.page-header`.** It renders as the hero band automatically (see §5). Do not restyle it per page.
5. **Actions are pills.** `.btn-primary`, `.btn-ghost`, `.btn-danger`, chips, search bars use `--radius-pill`.
   Cards use `--radius-lg` (12px); the hero band uses `--radius-xl` (16px); inputs use `--radius-sm` (6px).
6. **Labels in sentence case.** "Question type", not "QUESTION TYPE". No letter-spaced uppercase in new code.
   (Some existing components still use uppercase labels; do not copy them, convert them when you touch that file.)
7. **Inter everywhere.** `--font-display` / `--font-body`. `--font-mono` only for real code snippets.
8. **No AI-template tells:** no emoji icons, no rainbow icon tiles, no slogan-only heroes, no three-feature-card grids,
   no "✨ AI-powered" decoration. Icons are 1.5px-stroke line icons in `currentColor`.

## 3. Tokens (`src/styles/_variables.scss`)

### Surfaces
| Token | Value | Use |
|---|---|---|
| `--bg-void` / `--bg-primary` | `#F6F7F9` | Page background |
| `--bg-card` / `--bg-surface` / `--bg-elevated` | `#FFFFFF` | Cards, nav, menus, dialogs, inputs |
| `--bg-card-hover` | `#F9FAFB` | Subtle hover on neutral rows |
| `--bg-muted` | `#F1F2F4` | Table headers, neutral chips, disabled fills |

### Brand
| Token | Value | Use |
|---|---|---|
| `--cyan` (alias `--accent`) | `#0A65CC` | Primary color |
| `--cyan-dim` | `#0851A3` | Primary hover |
| `--magenta` | `#063D7A` | Primary pressed / dark brand text |
| `--cyan-glow` | `#E7F0FA` | Brand-tinted surface: selected row, soft chip, ghost hover, avatar bg |
| `--cyan-glow-strong` | `#CEE0F5` | Stronger tint: text selection, avatar fill, spinner track |
| `--brand-bright` | `#6CA3E0` | Brand on dark/blue surfaces only |
| `--border-accent` | 32% blue | Hover/selected border |

### Hero band
| Token | Value |
|---|---|
| `--hero-start` → `--hero-end` | `#053781` → `#0966D0` |
| `--hero-gradient` | `linear-gradient(115deg, start 24%, end)` |
| `--hero-motif` | Two translucent white diagonal stripes on the right |
| `--on-hero` / `--on-hero-muted` | `#FFFFFF` / 84% white |

Always layer them as `background: var(--hero-motif), var(--hero-gradient);`.

### Text
| Token | Value | Use |
|---|---|---|
| `--text-primary` | `#18191C` | Headings, body |
| `--text-secondary` | `#5E6670` | Supporting text, nav links, table headers |
| `--text-tertiary` | `#767F8C` | Meta, timestamps |
| `--text-muted` | `#9199A3` | Placeholders, empty-state icons |

### Borders, status, depth, radius
| Token | Value |
|---|---|
| `--border` / `--border-subtle` / `--border-bright` | `#E4E5E8` / `#F1F2F4` / `#C8CCD1` |
| `--success` / `--warning` / `--danger` / `--info` | `#15803D` / `#C2410C` / `#D92D20` / `#0A65CC` |
| `--shadow-card` | Hairline, resting cards |
| `--shadow-hover` | Soft lift for hovered cards |
| `--shadow-elevated` | Menus, dialogs, popovers |
| `--glow-cyan` | 3px blue focus ring (name is historical; it is a focus ring, not a glow) |
| `--radius-xs/sm/md/lg/xl/pill` | 4 / 6 / 8 / 12 / 16 / 9999px |
| `--nav-height` / `--content-max` | 68px / 1200px |

## 4. Typography

| Role | Size / weight | Color |
|---|---|---|
| Hero title (`.page-header h1`) | 26px / 700, -0.02em | `--on-hero` |
| Hero subtitle (`.page-subtitle`) | 15px / 400 | `--on-hero-muted` |
| Section / card title | 16-18px / 600 | `--text-primary` |
| Body | 14px / 400, line-height 1.55 | `--text-primary` |
| Field label | 13px / 500, sentence case | `--text-primary` |
| Meta / helper | 12-13px / 400 | `--text-tertiary` |
| Nav link | 15px / 500 | `--text-secondary`, active `--cyan` |

## 5. Layout and page anatomy

```
┌──────────────────────────────────────────────────────────────┐
│ [IH] IntelliHire   Resumes  Questions  Interviews …   (S son ⌄)│  white top nav, 68px, bottom hairline
├──────────────────────────────────────────────────────────────┤
│  ╭────────────────────────────────────────────────────────╮  │
│  │ Page Title  [12]                        (Ghost) (Primary)│  │  .page-header = hero band
│  │ One-line subtitle                         ╱╱  ╱╱        │  │
│  ╰────────────────────────────────────────────────────────╯  │
│  ╭────────────── white card, 12px radius ─────────────────╮  │
│  │ content: table / form / list                            │  │
│  ╰─────────────────────────────────────────────────────────╯  │
└──────────────────────────────────────────────────────────────┘
          content column centred, max-width 1200px
```

- **Shell:** `src/app/layouts/main-layout`. Top nav: brand left, links in the middle (active = blue text + 2px blue underline),
  user pill on the right opening a dropdown (Profile, Security, Logout). No sidebar.
- **Page wrapper:** `<div class="page-container">` (max 1200px, 32px padding).
- **Hero band:** the page's first block. Markup every page already uses:

```html
<div class="page-header">
  <div class="page-title-group">
    <div class="page-title">
      <h1>Questions</h1>
      <span class="count-badge">12</span>
    </div>
    <p class="page-subtitle">Manage interview questions.</p>
  </div>
  <div class="header-actions">
    <button class="btn-ghost">Bulk Import</button>
    <button class="btn-primary">New Question</button>
  </div>
</div>
```

  Inside the band (rules in `src/styles/_sections.scss`), `.btn-primary` turns **white with blue text**,
  `.btn-ghost` turns **transparent with a white outline**, `.count-badge` turns translucent white. A `.back-btn`
  goes **above** the band, not inside it.
- **Auth pages:** `src/app/layouts/auth-layout`, left half is the hero band with the product pitch, right half a white form column.

## 6. Components (global classes in `src/styles/_components.scss`)

| Class | Look |
|---|---|
| `.btn-primary` | Blue pill, 40px tall, white text, hover `--cyan-dim`, focus `--glow-cyan` |
| `.btn-ghost` | White pill, blue text, gray hairline; hover blue tint + blue border |
| `.btn-danger` | White pill, red text, red hairline |
| `.back-btn` | Text button with chevron, gray; hover muted fill |
| `.card` | White, 1px `--border`, 12px radius; hover: blue border + `--shadow-hover` |
| `.count-badge` | Pill, `--cyan-glow` bg, blue text |
| `.status-badge` | Pill, status color text on a tint of the same color |
| `.field-input` / `mat-form-field` | White, 1px border, 6px radius, focus: blue border (`.field-input` also gets the focus ring) |
| Tables | Header row `--bg-muted`, 12.5px/600 `--text-secondary`, hairline rows, row hover `--cyan-glow` |
| Empty state | Line icon in `--text-muted`, one sentence, one `.btn-primary` |
| `app-loading-spinner` | White 72% overlay, single blue ring, "Loading..." in `--text-secondary` |
| Dialogs / menus | White, 12-16px radius, `--shadow-elevated` |

## 7. Do / Don't

| Do | Don't |
|---|---|
| Put the page title in `.page-header` and let it become the hero | Add a second big title inside the content |
| One primary action per view, as `.btn-primary` | Two blue buttons side by side |
| Tint with `--cyan-glow` for selection/soft emphasis | Invent new pastel colors per component |
| Use status tokens for status badges only | Color a button green because it means "go" |
| Keep cards white with a hairline border | Shadows on resting cards, colored card backgrounds |
| Sentence-case labels | `UPPERCASE` + letter-spacing labels |

## 8. Checklist before you finish a UI change

- [ ] No hex/rgb literals added to component files (`grep -nE "#[0-9a-fA-F]{3,6}|rgba?\(" <your files>`).
- [ ] Page starts with `.page-header`; actions inside it use the shared button classes.
- [ ] Buttons are pills; cards 12px; inputs 6px.
- [ ] Only `--cyan` as accent; status colors only for status.
- [ ] No gradient outside the hero band; no glows or blur.
- [ ] Labels in sentence case.
- [ ] Checked at 1440px and ~390px wide (nav scrolls horizontally, hero wraps actions below the title).
- [ ] `npx ng build --configuration development` passes.

## 9. Files

| File | Holds |
|---|---|
| `src/styles/_variables.scss` | All tokens (`:root`) |
| `src/styles/_components.scss` | Global classes + Angular Material overrides |
| `src/styles/_sections.scss` | Page chrome: hero band, cards, tables inside the shell |
| `src/styles/_mixins.scss` | SCSS mixins (legacy names kept) |
| `src/styles/_animations.scss` | `@keyframes` (add new ones here, never inline) |
| `src/app/layouts/main-layout` | Top nav shell |
| `src/app/layouts/auth-layout` | Split hero/form auth shell |
