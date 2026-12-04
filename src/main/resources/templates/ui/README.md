# Kortix UI kit (vendored)

Standalone copy of the Kortix component library, taken from:

- **Repo:** https://github.com/kortix-ai/CompanyOS
- **Branch:** `dev`
- **Commit:** `76167bce3f6af3ee53230f168e5e454254012381` (2026-11-27)
- **Original path:** `packages/ui/src`
- **License:** Elastic License 2.0 — see the upstream `LICENSE`. Review before shipping.

## Layout

| Folder | Files | Purpose |
|---|---:|---|
| `primitives/` | 242 | The components (button, card, dialog, data-grid, sidebar, chart, …) |
| `lib/` | 22 | Shared helpers: `cn()`, portal, springs, telemetry, icon config |
| `hooks/` | 7 | `use-is-dark`, `use-mobile`, `use-debounce`, `use-proximity-hover` |
| `icons/` | 6 | Small inline icons |
| `providers/` | 7 | `ui-provider` and related context |
| `theme/` | 8 | Wallpaper gradients and theme helpers |
| `styles/` | 8 | `tokens.css`, `theme.css`, `components.css`, `fonts.css`, `print.css` |
| `i18n/` | 12 | Translation messages |
| `types/` | 2 | Shared TypeScript types |
| `test-utils/` | 4 | Test helpers |

318 files, ~2.5 MB.

## What is self-contained

All **runtime** files (244, excluding `*.test.*` / `*.spec.*`) resolve their
relative imports inside this folder. No file from the rest of CompanyOS is
required at runtime, except the two Kortix workspace packages listed below.

The `*.test.*` files are included for reference but reference app-internal
modules, so they will not run in isolation.

## Still required

### Kortix workspace packages (not included)

| Package | Used by | What it provides |
|---|---|---|
| `@kortix/shared` | `primitives/entity-avatar.tsx`, `glyph-face.tsx`, `glyph-picker.tsx`, `glyph-tint.ts`, `kortix-glyphs.tsx`, `mermaid-render.ts`, `pixel-kortix-mark.tsx`, `user-avatar.tsx` | glyph palettes, avatar colors, pixel-mark data, mermaid starters |
| `@kortix/sdk` | `providers/ui-provider.tsx` | `ProjectSession` type only |

These must either be installed, vendored, or the 9 files above adapted.

### npm packages

```
react  react-dom
@base-ui/react
@phosphor-icons/react
class-variance-authority
clsx  tailwind-merge
motion
sonner
react-day-picker
react-phone-number-input
react-resizable-panels
frimousse
recharts
maplibre-gl
ag-grid-community  ag-grid-react
mermaid  turndown
use-intl
```

### Tooling

- React 18+ (19 recommended)
- TypeScript
- Tailwind CSS, using `styles/tokens.css` + `styles/theme.css` for the design tokens
- Path alias `@/*` → `src/*` (the components use relative imports, but app code will want it)

## Using it

These are React + TypeScript components. They cannot run inside Thymeleaf
templates directly. To use them, the app needs a React front end (Vite is the
simplest option) that talks to Spring Boot over JSON endpoints.

Recommended: mount React at `/app` and migrate one page at a time, keeping the
existing Thymeleaf pages working during the transition.
