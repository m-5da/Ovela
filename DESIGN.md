# Ovela Design Directive

This document is the canonical design and interaction specification for **Ovela** across all platforms (Android / Jetpack Compose, Web, Go / Gio, and future targets). Every component, screen, and motion detail must adhere to these rules.

---

## 1. Visual Language — Monochrome Glass

Ovela is a **monochrome white-on-glass** design system built over a deep dark base (`#0C0C10`) and an ambient, pre-blurred backdrop.

### Color & Surface Hierarchy
- **Strictly Monochrome Chrome**: Never use chromatic brand colors, pastel fills, or neon glows for surfaces, buttons, tabs, or focus rings. Hierarchy is expressed exclusively through white opacity layers and subtle edge light.
- **White-on-Glass Alpha Ladder** (from `tokens/color.json`):
  - Glass base fill: `rgba(255, 255, 255, 0.05)` – `0.08`
  - Hover / elevated surface: `rgba(255, 255, 255, 0.09)` – `0.12`
  - Active / selected surface: `rgba(255, 255, 255, 0.14)` – `0.22`
  - Primary solid action (inverted): `#FFFFFF` surface with `#0C0C10` foreground
  - Text hierarchy: primary `#FFFFFF` (`100%`), secondary `rgba(255, 255, 255, 0.68)`, tertiary/caption `rgba(255, 255, 255, 0.48)`, inactive `rgba(255, 255, 255, 0.40)`
- **Semantic Colors (Status Only)**:
  - Active / Success: `#4ADE80`
  - Standby: `#FB923C`
  - Warning: `#FBBF24`
  - Danger / Error: `#FF6B6B`
  - Restrict semantic colors strictly to status dots, compact badges, validation errors, and destructive actions.
- **Crisp Hairlines & Top Specular Rim**:
  - Use `1px` (`1.dp`) translucent borders (`rgba(255, 255, 255, 0.10)` subtle, `0.22` strong, `0.40` focus). Never use `0.5px` CSS borders (causes inconsistent rendering in Firefox and non-HiDPI displays).
  - Elevated glass surfaces (cards, stat tiles, bottom bars, sheets, dialogs, dropdown menus) carry a subtle `1px` top inner specular rim (`inset 0 1px 0 rgba(255, 255, 255, 0.08–0.14)`) to simulate light catching the upper glass edge.

### Spacing & Concentric Geometry
- **5-Step Spacing Scale (Strict)**:
  | Token | Value | Usage |
  | :--- | :--- | :--- |
  | `xs` | `4` | Tight icon-to-label gaps, compact badge padding |
  | `sm` | `8` | Related item gaps, stacked rows, control groups |
  | `md` | `16` | Default card padding, section inner gaps, gutter |
  | `lg` | `24` | Major section separation, sheet/dialog breathing room |
  | `xl` | `32` | Page-level vertical rhythm, hero spacing |
- **Concentric Radii**:
  - Scale: `xs = 9`, `sm = 12`, `md = 16`, `lg = 20`, `sheet = 28`, `pill = 999`.
  - Nested elements must respect concentric curvature and uniform optical inset (e.g., a list item with `12px` radius and `12px` padding pairs with a `9px` thumbnail radius; `:focus-visible` outlines inside rounded containers use matching `border-radius` and negative `outline-offset`).

---

## 2. Layout, Navigation & Overlays

- **Backdrop & Overdraw Discipline**:
  - Render dynamic backdrops (SolidColor + ambient glow, Gradient, or GPU pre-blurred Image/Bitmap) in a single pass. Avoid stacking redundant opaque fills or multi-pass darkening layers.
- **Scroll & Safe-Area Edge Continuity**:
  - Scrollable content must never hard-clip abruptly at the top edge. Apply progressive top-edge blur-fade immediately before the safe area, and smoothly coordinate collapsible blur headers with scroll progress.
- **Docked Bottom Bar vs. Desktop Left Rail**:
  - The docked glass bottom bar is **always present**, viewport-centered, and sized independently (`max-width: 520px` on wide screens — never stretched to match content width). It owns **top-level navigation**.
  - On wide/landscape screens (`>= 840px`), the left rail owns **sub-section navigation** within the active top-level view. Never duplicate bottom bar tabs in the left rail.
- **Overlays & Feedback**:
  - Sheets use uniform `28px` top radii with sufficient bottom breathing room so final action buttons never crowd the viewport edge.
  - Scrollable containers inside flex overlays (e.g., `.ovela-scroll-box` in sheets) must never collapse (`flex-shrink: 0`) and must not create nested double scrollbars.
  - Toasts use frosted glass styling and anchor cleanly above the bottom bar (never obscuring top headers).

---

## 3. Motion & Tactile Interaction

Motion exists to confirm physical responsiveness, never to delay the user.

- **GPU-Compositor-Only Properties**:
  - Animate only `transform`, `opacity`, and GPU-accelerated `filter` / `graphicsLayer`.
  - Never animate layout-triggering properties (`width`, `height`, `top`, `left`, `margin`, `padding`) for interactive controls (e.g., switch thumbs and slider thumbs use fixed dimensions with `translateX` + `scale`).
- **Decisive Timing & Easing**:
  - **Strong `ease-out`** (`cubic-bezier(0.23, 1, 0.32, 1)`) for entrances, popovers, and state transitions; natural critically-damped springs on native platforms.
  - **Ban `ease-in`** for interactive UI (feels sluggish and unresponsive).
  - Duration budgets:
    - Press / tactile feedback: `100ms`
    - Hover / fast fade / micro-state: `120–150ms`
    - Popovers / select menus: `160ms`
    - Dialogs / toasts / dismissals: `180ms`
    - Bottom sheets / collapsible cards: `220–280ms`
- **Tactile Press Feedback**:
  - Interactive buttons, chips, and nav controls respond on press with subtle GPU scale (`0.97` for standard buttons/cards, `0.96` for compact icon/nav buttons), `user-select: none`, and disabled mobile tap-highlight.
- **Origin-Aware & Non-Zero Scale**:
  - Menus, popovers, and tooltips scale from their trigger origin (`transform-origin`).
  - **Never animate from `scale(0)`**. Start subtle entrances from `scale(0.96–0.97)` (or `0.5` for tiny indicators like slider thumbs) paired with `opacity`.
- **Interruptibility & Reduced Motion**:
  - All transitions must remain interruptible mid-flight.
  - Always honor `@media (prefers-reduced-motion: reduce)` (and platform accessibility motion settings) by collapsing non-essential motion to near-instant opacity transitions.
- **Zero Layout Shift on Selection**:
  - Toggling selection, focus, or sort state on chips, tabs, checkboxes, table headers, or toolbars must **never** change element dimensions, font-weight metrics, or shift pointer targets under the user. Use constant font weights, reserved fixed indicator slots (e.g. sort carets), and `disabled` rather than show/hide in fixed toolbars.

---

## 4. Typography & Visual Restraint (Anti-Slop)

- **Typographic Craft**:
  - Titles and headings: `text-wrap: balance` to prevent awkward orphan words.
  - Body and captions: `text-wrap: pretty` for clean rag and readability.
  - Metrics, badges, counters, and aligned labels: `font-variant-numeric: tabular-nums`.
  - Code, URLs, tokens, and diagnostic logs: dedicated monospace font with clean wrapping options when inside scroll containers.
- **Zero Visual Clutter**:
  - No gratuitous rainbow/purple gradients, decorative glowing halos, or synthetic "glassmorphism" blur without sufficient text contrast.
  - No decorative or filler icons in headers or text buttons when clear typography alone carries the meaning (reserve icons for unambiguous actions like navigation, search, clear, close, or compact icon-only controls).
  - Every border, badge, and shadow must serve hierarchy or legibility.
  - Maintain clear visual distinction for `readonly`, `disabled`, secret/password, and validation error states without breaking the monochrome grammar.
- **Strict Web Security & Compatibility**:
  - Maintain strict CSP compatibility (`style-src 'self'`): runtime scripts must never inject inline `style="..."` attributes; express visual state via semantic classes or `data-*` attributes.
  - Verify cross-browser parity across Chromium and Firefox (including range sliders, focus rings, and `1px` borders).

---

## 5. Pre-Ship Checklist

Before finalizing any component or screen:
1. Are all colors monochrome white-on-glass, with chromatic color limited strictly to semantic status/errors?
2. Do all gaps and paddings come strictly from the 5-step scale (`4 / 8 / 16 / 24 / 32`)?
3. Are elevated glass surfaces finished with a `1px` border and subtle top inner specular rim?
4. Do interactive controls use GPU-only `transform`/`opacity` animations, strong `ease-out` timing (`<= 280ms`), tactile press scale, and `prefers-reduced-motion` support?
5. Are focus rings inset/concentric with their container radius, and are nested scroll regions free of collapse or double scrollbars?
6. Is Web output free of inline `style=` attributes (strict CSP) and verified at both mobile and wide desktop viewports?
