# Ovela

Ovela is an independent, lightweight, multi-platform monochrome glass design system featuring GPU-accelerated pre-blurred backdrops, translucent hairline surfaces, a unified 5-step spacing scale (`4 / 8 / 16 / 24 / 32`), and spring-driven motion.

## Repository Structure

- [`DESIGN.md`](DESIGN.md) — Canonical monochrome glass, motion, typography, and interaction directive across all platforms.
- [`tokens/`](tokens/) — Platform-neutral design tokens (`color.json`, `design.json`) shared across all targets.
- [`android/`](android/) — Jetpack Compose UI library (`:ovela-ui`, `minSdk 31`) and interactive phone/tablet showcase app (`:showcase`).
  - `OvelaTheme` & `OvelaTokens` (monochrome white-on-glass palette, 5-step spacing, typography, spring motion)
  - `OvelaGlassBackground` (SolidColor with ambient glow, Gradient, Coil Image, Bitmap GPU pre-blur + 24 MiB LRU cache, single-pass overdraw-free tinting)
  - `OvelaScrollPage` (responsive landscape 2-column rail + portrait collapsible blur header + 2-pass separable AGSL progressive top-edge blur-fade)
  - Components: `OvelaCard`, `OvelaCollapsibleCard`, `OvelaStatusBadge`, `OvelaButton`, `OvelaIconButton`, `OvelaTextField`, `OvelaSwitch`, `OvelaSegmentedControl`, `OvelaChip`, `OvelaSlider`, `OvelaProgressBar`, `OvelaListItem`, `OvelaBottomBar`, `OvelaBottomSheet`, `OvelaDialog`, `OvelaToast`, `OvelaFastScrollOverlay`
- [`web/`](web/) — Zero-dependency Web library (`@ovela/ui`: `tokens.css`, `ovela.css`, `ovela.js`) and interactive showcase (`web/showcase/index.html`).
- [`go/`](go/) — Planned Go desktop UI package built on [Gio](https://gioui.org/).

## Quick Start

### Android (Gradle Composite Build)

In your app's `settings.gradle.kts`:

```kotlin
includeBuild("../Ovela/android") {
    dependencySubstitution {
        substitute(module("dev.ovela:ovela-ui")).using(project(":ovela-ui"))
    }
}
```

In your app's `app/build.gradle.kts`:

```kotlin
dependencies {
    implementation("dev.ovela:ovela-ui:0.1.0")
}
```

Build the library AAR and showcase Release APK:

```powershell
cd android
.\gradlew.bat :ovela-ui:assembleRelease :showcase:assembleRelease
```

### Web (`@ovela/ui`)

```js
import "@ovela/ui/tokens.css";
import "@ovela/ui/ovela.css";
import { initOvela, setOvelaBackdrop, openOvelaSheet, showOvelaToast } from "@ovela/ui";

initOvela();
```

Preview the interactive Web showcase locally:

```powershell
cd web
python -m http.server 8999
# Open http://localhost:8999/showcase/
```

## License

Ovela is licensed under the **Mozilla Public License 2.0 (MPL-2.0)**. See [LICENSE](LICENSE) for details.
