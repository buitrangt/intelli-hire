# IntelliHire Frontend — Claude Instructions

## Design System

Full spec: `src/design-system.md`
SCSS tokens: `src/styles/_variables.scss`
Animations: `src/styles/_animations.scss`
Mixins: `src/styles/_mixins.scss`

### Core Rules
- **Theme:** Clean Minimal (light, Linear-style). Replaced the old Neon Cyberpunk theme.
- **Accent:** `--cyan` is now the primary blue (#2563EB); `--magenta` is its darker shade. Names kept for compatibility.
- **Backgrounds:** light neutrals (`--bg-void` #F7F7F8 app, `--bg-card` #FFFFFF surfaces).
- **No neon:** no glows, text-shadow, gradient text, clip-path corner cuts, glitch/scan-line animations. Use `--shadow-card` / `--shadow-elevated`.
- **Buttons:** `.btn-primary` = solid near-black, `.btn-ghost` = white with border, `.btn-danger` = red outline.
- **Font:** Inter for everything (`--font-display`, `--font-body`); `--font-mono` only for real code.
- **Token-only rule:** never hardcode hex values in component files; use the CSS custom properties from `_variables.scss`.
- **Reduced motion:** handled globally in `_animations.scss`.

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
