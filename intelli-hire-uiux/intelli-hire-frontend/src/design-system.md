# IntelliHire Design System — "Midnight"

**Status:** current theme, SSOT for every screen. Read this file before writing or restyling any UI.
**Reference product:** [passinterview.app](https://passinterview.app/vi) (IT interview practice platform). Match its feel, not its pixels.
**Last updated:** 2026-10-22

Midnight replaced "Horizon" (light, x-interview style), "Ledger" and the original "Neon Cyberpunk".
Token names from those themes (`--cyan`, `--magenta`, `--glow-*`) are kept so old components compile; their **values** are Midnight values.

---

## 1. The look in one paragraph

A developer-tool feel: **dark by default**, a navy glow at the top of the page fading to near-black with faint stars,
translucent zinc cards with thin borders, **square corners everywhere**, one blue accent, big **Space Grotesk** headings, **Be Vietnam Pro** body text,
and small **JetBrains Mono uppercase** labels ("QUESTION TEXT", table headers). A sun/moon button in the top nav switches
to a light palette that keeps the same structure. If a screen would not look at home next to passinterview.app, it is off-style.

## 2. Hard rules (an AI must follow all of them)

1. **Tokens only.** Never write a hex/rgb value in a component file. Use the CSS variables in `src/styles/_variables.scss`.
   This is what makes light/dark work: tokens switch on `<html data-theme>`, hardcoded colors do not.
   Need a new color? Add it to **both** palettes in `_variables.scss`, then document it in §3.
2. **Both palettes, every time.** Check each change in dark *and* light (toggle in the top nav). Never use `#FFFFFF`/`white`
   as a surface color; use `--bg-card` / `--bg-surface`. White is allowed only as text on a solid accent (`--on-accent`).
3. **One accent.** Blue: `--accent-solid` for filled buttons, `--cyan` for links, active states and focus.
   Status colors (`--success`, `--warning`, `--danger`, `--info`) only for status. Colored tags use the `--chip-*` pairs.
4. **The page backdrop is the only gradient.** `--page-backdrop` (navy glow + stars) sits behind the app shell.
   No gradients on buttons, cards or text; no neon glows, no blurred color blobs.
5. **Three fonts, three jobs.** `--font-display` (Space Grotesk) for headings; `--font-body` (Be Vietnam Pro) for everything
   you read; `--font-mono` (JetBrains Mono) for small uppercase labels, table headers, counts and code.
6. **Square corners, everywhere.** Buttons, inputs, cards, dialogs, menus, chips, badges, avatars:
   `border-radius: 0`. All `--radius-*` tokens are `0` (names kept for old code). Never write a radius value.
   The only exception is a loading spinner ring (`50%`), because a square spinner does not read as "loading".
7. **Every page starts with `.page-header`** (title, optional subtitle, actions). It is styled globally; do not restyle it per page.
8. **No AI-template tells:** no emoji icons, no rainbow icon tiles, no "✨ AI" decoration. Icons are 1.5-1.75px-stroke
   line icons in `currentColor`.

## 3. Tokens (`src/styles/_variables.scss`)

Values are **dark / light**. Dark is the default (`:root` and `[data-theme="dark"]`); light is `[data-theme="light"]`.

### Surfaces
| Token | Dark | Light | Use |
|---|---|---|---|
| `--page-backdrop` | navy glow → `#09090B` + stars | faint blue glow → `#F9FAFB` | Behind the app shell / body |
| `--bg-void` / `--bg-primary` | `#09090B` | `#F9FAFB` | Page base color |
| `--bg-card` | `rgba(24,24,27,.92)` | `#FFFFFF` | Cards, panels |
| `--bg-surface` / `--bg-elevated` | `#18181B` | `#FFFFFF` | Inputs, menus, dialogs, auth form side |
| `--bg-card-hover` | `#1F1F23` | `#F2F4F5` | Row/card hover, table header |
| `--bg-muted` | `#27272A` | `#F2F4F5` | Secondary button fill, user chip |
| `--nav-bg` | `rgba(9,9,11,.72)` + blur | `rgba(255,255,255,.82)` + blur | Top nav |

### Accent
| Token | Dark | Light | Use |
|---|---|---|---|
| `--accent-solid` / `-hover` | `#2563EB` / `#1D4ED8` | same | Filled buttons, avatar |
| `--cyan` (alias `--accent`) | `#3B82F6` | `#2563EB` | Links, icons, active state, focus |
| `--cyan-dim` | `#60A5FA` | `#1D4ED8` | Link hover |
| `--cyan-glow` / `-strong` | `#1E3A5F` / `#23497A` | `#DBEAFE` / `#BFDBFE` | Accent-tinted surfaces |
| `--brand-bright` | `#93C5FD` | `#1E40AF` | Accent text on accent tints |
| `--on-accent` | `#FFFFFF` | same | Text on solid accent |

### Text and borders
| Token | Dark | Light |
|---|---|---|
| `--text-primary` | `#FAFAFA` | `#00060C` |
| `--text-secondary` | `#D4D4D8` | `#38414A` |
| `--text-tertiary` | `#A1A1AA` | `#606E7A` |
| `--text-muted` | `#71717A` | `#8A95A0` |
| `--border` / `--border-subtle` / `--border-bright` | `#27272A` / `#1F1F23` / `#3F3F46` | `#DADEE2` / `#ECEEF0` / `#B2BBC2` |

### Status and chips
| Token | Dark | Light |
|---|---|---|
| `--success` / `--warning` / `--danger` / `--info` | `#34D399` / `#E9C551` / `#F87171` / `#93C5FD` | `#047857` / `#B45309` / `#BE123C` / `#1D4ED8` |
| `--danger-bg` / `--warning-bg` | `#482026` / `#4B2008` | `#FEDBDD` / `#FEF6DC` |
| `--chip-{blue,green,amber,rose,purple}-bg` + `-ink` | dark tint + light ink | pastel tint + dark ink |

Use chips as pairs: `background: var(--chip-green-bg); color: var(--chip-green-ink);` (e.g. difficulty "Cơ bản" green,
"Trung cấp" amber, "Nâng cao" rose).

### Depth, radius, layout
| Token | Value |
|---|---|
| `--shadow-card` | none (dark) / hairline (light) |
| `--shadow-hover` | deep soft drop, `0 30px 60px -24px` |
| `--shadow-elevated` | menus and dialogs (includes a 1px border ring) |
| `--glow-cyan` | 3px blue focus ring (historical name; it is a focus ring) |
| `--radius-xs/sm/md/lg/xl/pill` | all `0` (square corners; see rule 6) |
| `--nav-height` / `--content-max` | 60px / 1200px |

## 4. Typography

| Role | Font / size / weight | Color |
|---|---|---|
| Page title (`.page-header h1`) | Space Grotesk 32px / 700, -0.025em (26px on mobile) | `--text-primary` |
| Page subtitle (`.page-subtitle`) | Be Vietnam Pro 15px / 400 | `--text-tertiary` |
| Card / section title (h2, h3) | Space Grotesk 18-20px / 600-700 | `--text-primary` |
| Body | Be Vietnam Pro 14px / 400, line-height 1.55 | `--text-primary` / `--text-secondary` |
| Eyebrow, field label, table header | JetBrains Mono 11px / 600, UPPERCASE, 0.06em (`@include mono-label`) | `--text-tertiary` |
| Count / number badge | JetBrains Mono 600 | chip ink |
| Nav link | Be Vietnam Pro 14px / 600 | `--nav-text`, active `--nav-text-active` + 2px underline |

## 5. Layout and page anatomy

```
┌──────────────────────────────────────────────────────────────────┐
│ IntelliHire   CV  Câu hỏi  Đã gửi  Phỏng vấn  Báo cáo      ☀  [S son ⌄] │ translucent nav, blur, 60px
│ ░ navy glow + stars ░░░░░░░░░░░░░░░░░░░░░░░░░░░░░░░░░░░░░░░░░░░░ │
│                                                                    │
│   Page Title  [12]                                (Ghost) (Primary)│ .page-header: big heading on the backdrop
│   One-line subtitle                                                │
│   ──────────────────────────────────────────────────────────────── │ 1px divider
│   ┌─────────── zinc card, square corners, thin border ─────────┐   │
│   │ QUESTION TEXT            (mono eyebrow)                    │   │
│   │ content: table / form / list                               │   │
│   └────────────────────────────────────────────────────────────┘   │
└──────────────────────────────────────────────────────────────────┘
               content column centred, max-width 1200px
```

- **Shell:** `src/app/layouts/main-layout`. Nav: two-tone wordmark only ("Intelli" ink, "Hire" accent; no logo mark) left,
  links middle, theme toggle and user chip right (dropdown: Profile, Security, Logout). No sidebar.
- **Page wrapper:** `<div class="page-container">` (max 1200px).
- **Page header markup** every page uses:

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

  A `.back-btn` goes **above** `.page-header`.
- **Auth pages:** `src/app/layouts/auth-layout`. Left half is always the night backdrop with stars (both palettes);
  right half is the form on `--bg-surface`.

## 6. Light / dark mechanics

- The palette is `<html data-theme="dark|light">`. Default `dark` (set in `src/index.html`).
- `src/app/core/services/theme.service.ts` (`ThemeService.toggle()/set()/current`) switches it and saves to
  `localStorage['ih-theme']`. An inline script in `src/index.html` re-applies the saved choice before first paint.
- Angular Material colors are mapped to our tokens at the top of `src/styles/_components.scss` (`:root` block), so
  Material widgets follow the palette. Adding a new Material widget? Map its `--mat-*` / `--mdc-*` color tokens there.

## 7. Components (global classes in `src/styles/_components.scss`)

| Class | Look |
|---|---|
| `.btn-primary` | Solid `--accent-solid`, white text, square, 40px tall, 600 weight; focus ring `--glow-cyan` |
| `.btn-ghost` | `--bg-muted` fill, `--border-bright` border, `--text-primary` text |
| `.btn-danger` | Transparent, `--danger` text and border; hover `--danger-bg` |
| `.back-btn` | Text button with chevron, muted; hover muted fill |
| `.card` | `--bg-card`, 1px `--border`, square; hover `--border-bright` + `--shadow-hover` |
| `.count-badge` | Square tag, `--chip-blue-*`, mono numbers |
| `.status-badge` / tags | Square tag, `--chip-*` pair matching the meaning; status dots are small squares |
| `.field-input` / `mat-form-field` | `--bg-surface`, 1px border, square; focus blue border |
| Tables | Header `--bg-card-hover`, mono uppercase 11px `--text-tertiary`; hairline rows; hover `--bg-card-hover` |
| Empty state | Line icon `--text-muted`, one sentence, one `.btn-primary` |
| `app-loading-spinner` | Page-colored 72% overlay, single blue ring, "Loading..." `--text-secondary` |
| Dialogs / menus | `--bg-elevated`, square, `--shadow-elevated` |

## 8. Do / Don't

| Do | Don't |
|---|---|
| `background: var(--bg-card)` | `background: #fff` / `white` / `rgba(255,255,255,.9)` |
| Mono uppercase for small labels and table headers | Mono for paragraphs or buttons |
| Space Grotesk for headings only | Space Grotesk for body text |
| One primary action per view | Two filled blue buttons side by side |
| `--chip-*` pairs for colored tags | Inventing per-component pastel colors |
| Test in dark and light | Ship after checking one palette |
| `border-radius: 0` (or a `--radius-*` token) | Any rounded corner, pill or circle (except spinners) |

## 9. UI language: Vietnamese

All visible text is **Vietnamese** (`<html lang="vi">`, Angular `LOCALE_ID` = `vi`, so date/number pipes format in Vietnamese).

**Translate:** text nodes, `placeholder`, `title`, `aria-label`, `alt`, `matTooltip`, button labels, empty states, validation
messages, confirm-dialog titles/messages, snackbar texts, and user-facing string literals in `.ts` files (error/success messages,
display-label maps such as `{ PENDING: 'Pending' }` → `{ PENDING: 'Chờ duyệt' }`).

**Never translate:** enum values, keys and anything sent to or compared with the API (`'PENDING'`, `'EASY'`, form control names,
route paths, query params, CSS classes); data coming from the backend; code identifiers; brand names (IntelliHire, OAuth, ATS, JD, CV);
`console.*` / thrown developer errors.

**Brand:** the IntelliHire wordmark only ("Intelli" in ink, "Hire" in accent). No letter-in-a-box logo: we have no logo, so do not fake one.

**Style:** natural Vietnamese, sentence case (only the first letter capitalised), short. Buttons are verbs ("Lưu", "Tạo CV").
Use "bạn" when addressing the user. Keep placeholders like `{{ count }}` intact. Mono uppercase labels are uppercased by CSS,
so write them normally ("Văn bản câu hỏi").

**Enum codes from the API** (status, difficulty, question type) are shown through the shared pipe
`src/app/shared/pipes/vi-label.pipe.ts`: `{{ s.status | viLabel }}` (or `viLabel:'report'` when a code means something else
in that screen). Never print a raw enum; add any new code to the pipe's map. Material paginator labels come from
`src/app/core/i18n/vi-paginator-intl.ts`. Dates use the `vi` locale (`'vi-VN'` for `toLocaleDateString`).

### Glossary (use these exact terms)
| English | Tiếng Việt |
|---|---|
| Resume / CV | CV |
| Resume Library | Thư viện CV |
| Question / Question Bank | Câu hỏi / Ngân hàng câu hỏi |
| Submitted questions | Câu hỏi đã gửi |
| Interview / Interview Session | Phỏng vấn / Phiên phỏng vấn |
| Mock interview | Phỏng vấn thử |
| Report / Dashboard / History | Báo cáo / Tổng quan / Lịch sử |
| Profile / Security / Account | Hồ sơ / Bảo mật / Tài khoản |
| Sign in / Sign up / Log out | Đăng nhập / Đăng ký / Đăng xuất |
| Password / Username | Mật khẩu / Tên đăng nhập |
| Save / Cancel / Delete / Edit / Update | Lưu / Huỷ / Xoá / Sửa / Cập nhật |
| Create / New X / Add | Tạo / Tạo X (or "X mới") / Thêm |
| Back / Back to X | Quay lại / Quay lại X |
| Search / Filter(s) / Apply / Reset | Tìm kiếm / Bộ lọc / Áp dụng / Đặt lại |
| Submit / Confirm / Approve / Reject | Gửi / Xác nhận / Duyệt / Từ chối |
| Loading... / Saving... | Đang tải... / Đang lưu... |
| No X yet / No results | Chưa có X / Không có kết quả |
| Topic / Difficulty / Tag / Type | Chủ đề / Độ khó / Thẻ / Loại |
| Easy / Medium / Hard | Dễ / Trung bình / Khó |
| Beginner / Intermediate / Advanced | Cơ bản / Trung cấp / Nâng cao |
| Status / Created / Updated / Actions | Trạng thái / Ngày tạo / Cập nhật lần cuối / Thao tác |
| Active / Inactive / Pending / Approved / Rejected | Đang hoạt động / Ngừng hoạt động / Chờ duyệt / Đã duyệt / Bị từ chối |
| Completed / In progress / Failed / Expired | Hoàn thành / Đang diễn ra / Thất bại / Hết hạn |
| Skills / Education / Experience / Contact | Kỹ năng / Học vấn / Kinh nghiệm / Liên hệ |
| Upload file | Tải tệp lên |
| Score / Average / Highest / Lowest | Điểm / Trung bình / Cao nhất / Thấp nhất |
| Answer / Feedback / Suggestion | Câu trả lời / Nhận xét / Gợi ý |
| Accounts / Roles / Moderation queue | Tài khoản / Vai trò / Hàng chờ duyệt |
| Study article | Bài học |
| Bulk import | Nhập hàng loạt |

## 10. Checklist before you finish a UI change

- [ ] No hex/rgb literals added to component files (`grep -nE "#[0-9a-fA-F]{3,6}|rgba?\(" <your files>`).
- [ ] Looks right in **dark and light** (toggle in the nav).
- [ ] Page starts with `.page-header`; actions use the shared button classes.
- [ ] Headings Space Grotesk, body Be Vietnam Pro, small labels mono uppercase.
- [ ] No rounded corners (`grep -n "border-radius" <your files>` shows only `0` / tokens / a spinner's `50%`).
- [ ] Only blue as accent; status colors only for status.
- [ ] Checked at 1440px and ~390px wide.
- [ ] All new visible text is Vietnamese and uses the glossary (§9).
- [ ] `npx ng build --configuration development` passes.

## 11. Files

| File | Holds |
|---|---|
| `src/styles/_variables.scss` | All tokens: shared, dark palette, light palette |
| `src/styles/_components.scss` | Material token mapping, global classes, Material overrides |
| `src/styles/_sections.scss` | Page chrome: page header, cards, tables inside the shell |
| `src/styles/_mixins.scss` | SCSS mixins (`mono-label` = the eyebrow label style) |
| `src/styles/_animations.scss` | `@keyframes` (add new ones here, never inline) |
| `src/app/core/services/theme.service.ts` | Light/dark switch + persistence |
| `src/app/shared/pipes/vi-label.pipe.ts` | Vietnamese labels for API enum codes |
| `src/app/core/i18n/vi-paginator-intl.ts` | Vietnamese paginator labels |
| `src/app/layouts/main-layout` | Top nav shell with theme toggle |
| `src/app/layouts/auth-layout` | Split night-panel/form auth shell |
