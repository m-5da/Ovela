/**
 * Ovela Web UI — Zero-dependency interactive helpers (ESM)
 */

let toastTimer = null;

export function showOvelaToast(text, tone = "info", durationMs = 2400) {
  let host = document.querySelector(".ovela-toast-host");
  if (!host) {
    host = document.createElement("div");
    host.className = "ovela-toast-host";
    document.body.appendChild(host);
  }
  let toast = host.querySelector(".ovela-toast");
  if (!toast) {
    toast = document.createElement("div");
    toast.className = "ovela-toast";
    host.appendChild(toast);
  }

  const dotColor = {
    info: "var(--ovela-text-primary)",
    success: "var(--ovela-success)",
    warning: "var(--ovela-warning)",
    danger: "var(--ovela-danger)"
  }[tone] || "var(--ovela-text-primary)";

  toast.innerHTML = `<span class="ovela-status-dot" style="background:${dotColor}"></span><span></span>`;
  toast.lastElementChild.textContent = text;
  requestAnimationFrame(() => {
    toast.dataset.visible = "true";
  });

  if (toastTimer) clearTimeout(toastTimer);
  toastTimer = setTimeout(() => {
    toast.dataset.visible = "false";
  }, durationMs);
}

/**
 * Smoothly crossfades an `.ovela-backdrop` container between SolidColor, Gradient, Image, or None.
 */
export function setOvelaBackdrop(backdropEl, source) {
  if (!backdropEl) return;
  const oldLayers = backdropEl.querySelectorAll(".ovela-backdrop-layer");
  const next = document.createElement("div");
  next.className = "ovela-backdrop-layer";
  next.style.opacity = "0";

  if (source.type === "solid") {
    const glow = source.ambientGlow !== false
      ? `radial-gradient(circle at 25% 20%, rgba(255,255,255,0.22), transparent 65%), `
      : "";
    next.style.background = `${glow}${source.color}`;
  } else if (source.type === "gradient") {
    const angle = source.angle ?? 135;
    next.style.background = `linear-gradient(${angle}deg, ${source.colors.join(", ")})`;
  } else if (source.type === "image") {
    next.classList.add("is-blurred");
    next.style.backgroundImage = `url("${source.url}")`;
  } else {
    next.style.background = "#000000";
  }

  const scrim = backdropEl.querySelector(".ovela-backdrop-scrim");
  if (scrim) {
    backdropEl.insertBefore(next, scrim);
  } else {
    backdropEl.appendChild(next);
  }

  requestAnimationFrame(() => {
    next.style.opacity = "1";
  });

  setTimeout(() => {
    oldLayers.forEach((el) => el.remove());
  }, 850);
}

export function openOvelaSheet(overlayEl) {
  if (!overlayEl) return;
  const sheet = overlayEl.querySelector(".ovela-sheet");
  if (sheet) sheet.style.transform = "";
  overlayEl.dataset.open = "true";
}

export function closeOvelaSheet(overlayEl) {
  if (!overlayEl) return;
  const sheet = overlayEl.querySelector(".ovela-sheet");
  if (sheet) sheet.style.transform = "";
  overlayEl.dataset.open = "false";
}

export function openOvelaDialog(overlayEl) {
  if (!overlayEl) return;
  overlayEl.dataset.open = "true";
  const focusTarget = overlayEl.querySelector("button, [tabindex]");
  if (focusTarget) requestAnimationFrame(() => focusTarget.focus());
}

export function closeOvelaDialog(overlayEl) {
  if (!overlayEl) return;
  overlayEl.dataset.open = "false";
}

function bindSlider(slider) {
  const sync = () => {
    const min = parseFloat(slider.min || "0");
    const max = parseFloat(slider.max || "100");
    const val = parseFloat(slider.value || "0");
    const pct = max > min ? ((val - min) / (max - min)) * 100 : 0;
    slider.style.setProperty("--ovela-slider-pct", `${pct}%`);
  };
  sync();
  slider.addEventListener("input", sync);
}

function bindSheetDrag(overlay) {
  const sheet = overlay.querySelector(".ovela-sheet");
  const handle = overlay.querySelector(".ovela-sheet-handle-zone");
  if (!sheet || !handle) return;

  let startY = 0;
  let currentY = 0;
  let dragging = false;

  handle.addEventListener("pointerdown", (e) => {
    dragging = true;
    startY = e.clientY;
    currentY = 0;
    sheet.style.transition = "none";
    handle.setPointerCapture(e.pointerId);
  });

  handle.addEventListener("pointermove", (e) => {
    if (!dragging) return;
    currentY = Math.max(0, e.clientY - startY);
    sheet.style.transform = `translateY(${currentY}px)`;
  });

  const finish = () => {
    if (!dragging) return;
    dragging = false;
    sheet.style.transition = "";
    if (currentY > 90) {
      closeOvelaSheet(overlay);
    } else {
      sheet.style.transform = "";
    }
  };

  handle.addEventListener("pointerup", finish);
  handle.addEventListener("pointercancel", finish);
}

export function initOvela(root = document) {
  // Collapsible cards
  root.querySelectorAll(".ovela-collapsible-card").forEach((card) => {
    const btn = card.querySelector(".ovela-collapsible-header");
    if (!btn) return;
    btn.setAttribute("aria-expanded", card.dataset.expanded === "true" ? "true" : "false");
    btn.addEventListener("click", () => {
      const next = card.dataset.expanded !== "true";
      card.dataset.expanded = next ? "true" : "false";
      btn.setAttribute("aria-expanded", next ? "true" : "false");
    });
  });

  // Sliders
  root.querySelectorAll(".ovela-slider").forEach(bindSlider);

  // Scroll panes -> top-edge fade
  root.querySelectorAll(".ovela-scroll-pane").forEach((pane) => {
    const syncScroll = () => {
      pane.classList.toggle("has-top-fade", pane.scrollTop > 2);
    };
    syncScroll();
    pane.addEventListener("scroll", syncScroll, { passive: true });
  });

  // Sheets scrim + drag handle
  root.querySelectorAll(".ovela-sheet-overlay").forEach((overlay) => {
    overlay.addEventListener("click", (e) => {
      if (e.target === overlay) closeOvelaSheet(overlay);
    });
    bindSheetDrag(overlay);
  });

  // Dialogs scrim
  root.querySelectorAll(".ovela-dialog-overlay").forEach((overlay) => {
    overlay.addEventListener("click", (e) => {
      if (e.target === overlay) closeOvelaDialog(overlay);
    });
  });

  // Escape closes active dialog / sheet
  document.addEventListener("keydown", (e) => {
    if (e.key !== "Escape") return;
    document.querySelectorAll('.ovela-dialog-overlay[data-open="true"]').forEach(closeOvelaDialog);
    document.querySelectorAll('.ovela-sheet-overlay[data-open="true"]').forEach(closeOvelaSheet);
  });
}
