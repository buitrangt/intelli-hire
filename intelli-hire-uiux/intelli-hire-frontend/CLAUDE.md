# IntelliHire Frontend — Claude Instructions

## Design System

**Read `src/design-system.md` before any UI work.** It is the SSOT for the look (theme "Horizon",
modelled on x-interview.com): tokens, page anatomy, component recipes, do/don't and a pre-finish checklist.

SCSS tokens: `src/styles/_variables.scss` · page chrome (hero band, cards, tables): `src/styles/_sections.scss`
Global classes + Material overrides: `src/styles/_components.scss` · animations: `src/styles/_animations.scss`

### Core Rules (summary; the spec has the detail)
- **Brand:** one blue, `--cyan` #0A65CC (old token name kept). Status colors only for status.
- **Shell:** white top nav (no sidebar); every page starts with `.page-header`, which renders as the deep-blue hero band.
- **Shapes:** buttons/chips are pills (`--radius-pill`), cards 12px, inputs 6px.
- **Only gradient:** the hero band. No glows, blur, neon, rainbow icons.
- **Font:** Inter. Labels in sentence case.
- **Token-only rule:** never hardcode hex/rgb in component files; add a token to `_variables.scss` first.

## Project Structure

- **Framework:** Angular 17+ (standalone components, lazy loading)
- **UI Library:** Angular Material (overridden for the Horizon theme)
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
