# IntelliHire Frontend — Claude Instructions

## Design System

**Read the [frontend design specification](../../docs/design-fe.md) before any UI work.** It defines the target palette, typography, layouts, component behavior and acceptance checks.

SCSS tokens: `src/styles/_variables.scss` · page chrome (page header, cards, tables): `src/styles/_sections.scss`
Global classes + Material token mapping: `src/styles/_components.scss` · animations: `src/styles/_animations.scss`

## Project Structure

- **Framework:** Angular 17+ (standalone components, lazy loading)
- **UI Library:** Angular Material with shared SCSS tokens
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
