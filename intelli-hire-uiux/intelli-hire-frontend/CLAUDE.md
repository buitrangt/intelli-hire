# IntelliHire Frontend — Claude Instructions

## Design System

Full spec: `src/design-system.md`
SCSS tokens: `src/styles/_variables.scss`
Animations: `src/styles/_animations.scss`
Mixins: `src/styles/_mixins.scss`

### Core Rules
- **Theme:** "Ledger", product-grade in the style of Stripe/Attio. Replaced the old Neon Cyberpunk theme.
- **Brand:** `--cyan` is the deep forest green (#166534), `--magenta` its pressed shade. Names kept for compatibility.
- **Surfaces:** warm stone neutrals (`--bg-void` #FAFAF9, cards #FFFFFF, borders #E7E5E4). Sidebar `--sidebar-bg` #1C1917.
- **Color = meaning:** brand green for primary actions and active state; success/warning/danger/info for status only. No decorative tints.
- **Avoid AI-generated tells:** no gradients, blurred color blobs, glows, glassmorphism, rainbow icon tiles, slogan heroes or feature-card grids.
- **Depth:** borders over shadows; shadows only on floating layers (menus, dialogs). Radius 3-10px.
- **Font:** Be Vietnam Pro (`--font-display`, `--font-body`); `--font-mono` only for real code.
- **Page chrome:** shared header/card/table rules live in `src/styles/_sections.scss`.
- **Token-only rule:** never hardcode hex values in component files; use the CSS custom properties from `_variables.scss`.

## Project Structure

- **Framework:** Angular 17+ (standalone components, lazy loading)
- **UI Library:** Angular Material (overridden for the light minimal theme)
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
