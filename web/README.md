# Ovela for Web (`@ovela/ui`)

Zero-dependency monochrome glass design system for Web, sharing exact token parity with `../tokens/` and `../android/`.

## Usage

```html
<link rel="stylesheet" href="./src/tokens.css" />
<link rel="stylesheet" href="./src/ovela.css" />
<script type="module">
  import { initOvela, ovelaToast, openOvelaSheet, openOvelaDialog } from "./src/ovela.js";
  initOvela();
</script>
```

## Showcase

Open `showcase/index.html` via any local static server (e.g. `python -m http.server 8080` from `web/`) to test all components, backdrops, sheets, dialogs, and scroll behaviors interactively.
