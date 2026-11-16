# IntelliHire Frontend — Claude Instructions

## Design System

**Read `src/design-system.md` before any UI work.** It is the SSOT for the look (theme "Midnight",
modelled on passinterview.app): tokens for both palettes, page anatomy, component recipes, do/don't and a pre-finish checklist.

SCSS tokens: `src/styles/_variables.scss` · page chrome (page header, cards, tables): `src/styles/_sections.scss`
Global classes + Material token mapping: `src/styles/_components.scss` · animations: `src/styles/_animations.scss`
Light/dark switch: `src/app/core/services/theme.service.ts` (`<html data-theme>`, default dark)

### Core Rules (summary; the spec has the detail)
- **Dark by default, light via the nav toggle.** Every change must look right in both palettes.
- **Tokens only:** never hardcode hex/rgb (and never `#fff`/`white` surfaces) in component files; new colors go into both palettes in `_variables.scss`.
- **Accent:** one blue (`--accent-solid` fills, `--cyan` links/active). Status colors only for status; colored tags use `--chip-*` pairs.
- **Fonts:** Space Grotesk headings, Be Vietnam Pro body, JetBrains Mono uppercase for small labels and table headers.
- **Vietnamese UI:** all visible text in Vietnamese using the glossary in `src/design-system.md` §9; never translate API enum values or backend data.
- **No fake logo:** brand is the IntelliHire wordmark only (text, "Hire" in accent); no letter-in-a-box mark.
- **Square corners everywhere:** no `border-radius` except `0` / `--radius-*` tokens (all 0); only loading spinners stay round. Only gradient: the page backdrop.

## Project Structure

- **Framework:** Angular 17+ (standalone components, lazy loading)
- **UI Library:** Angular Material (mapped to the Midnight tokens)
- **State:** services + observables (no NgRx)
- **API:** `src/app/core/services/api.service.ts` — base URL from `environment.ts`
- **Proxy:** `proxy.conf.json` routes `/api/*` → `localhost:8080/*` (fixes CORS in dev)

## Feature Modules

```
features/
  resume/         — Resume CRUD (list, create, detail, edit)
  contact/        — Contact info form
  education/      — Education list + form
  experience/     — Experience list + form
  file/           — File upload component
  resume-skills/  — Skills on resume (add dialog + list)
  parse-job/      — Job description parsing status
  skill-profile/  — Skill profile cards
  skills/         — Global skill search
  job-description/ — JD list/upload, CV-vs-JD analysis, practice questions ("Luyện ngay")
```

## SCSS Architecture

```
src/styles/_variables.scss   — design tokens (:root)
src/styles/_animations.scss  — @keyframes library
src/styles/_mixins.scss      — SCSS mixins
src/styles/_components.scss  — global classes + Material overrides
src/styles.scss              — manifest (imports only)
```

When adding new components: use tokens from `_variables.scss`, never hardcode.
When adding new animations: add `@keyframes` to `_animations.scss`, not inline.
