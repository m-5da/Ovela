/**
 * Ovela Web UI — Zero-dependency interactive helpers (ESM)
 */

let toastTimer = null;
let globalsBound = false;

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
    const dot = document.createElement("span");
    dot.className = "ovela-status-dot";
    const label = document.createElement("span");
    toast.append(dot, label);
    host.appendChild(toast);
  }

  toast.dataset.tone = tone;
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

export function openOvelaDrawer(overlayEl) {
  if (!overlayEl) return;
  overlayEl.dataset.open = "true";
  const focusTarget = overlayEl.querySelector('.ovela-drawer input, .ovela-drawer select, .ovela-drawer textarea, .ovela-drawer button, .ovela-drawer [tabindex]');
  if (focusTarget) requestAnimationFrame(() => focusTarget.focus());
}

export function closeOvelaDrawer(overlayEl) {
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

function enhanceSelect(wrap) {
  if (wrap.dataset.enhanced === "true") return;
  const select = wrap.querySelector("select");
  if (!select) return;
  wrap.dataset.enhanced = "true";
  wrap.dataset.open = "false";

  const trigger = document.createElement("button");
  trigger.type = "button";
  trigger.className = "ovela-select-trigger";
  trigger.setAttribute("aria-haspopup", "listbox");
  trigger.setAttribute("aria-expanded", "false");

  const triggerText = document.createElement("span");
  triggerText.className = "ovela-select-trigger-text";

  const chevron = document.createElementNS("http://www.w3.org/2000/svg", "svg");
  chevron.setAttribute("viewBox", "0 0 24 24");
  chevron.setAttribute("fill", "none");
  chevron.setAttribute("stroke", "currentColor");
  chevron.setAttribute("stroke-width", "2");
  chevron.setAttribute("stroke-linecap", "round");
  chevron.setAttribute("stroke-linejoin", "round");
  chevron.setAttribute("class", "ovela-select-trigger-chevron");
  const path = document.createElementNS("http://www.w3.org/2000/svg", "path");
  path.setAttribute("d", "M6 9l6 6 6-6");
  chevron.appendChild(path);

  trigger.append(triggerText, chevron);

  const menu = document.createElement("div");
  menu.className = "ovela-select-menu";
  menu.setAttribute("role", "listbox");

  const syncOptions = () => {
    menu.textContent = "";
    const selectedOpt = select.options[select.selectedIndex];
    triggerText.textContent = selectedOpt ? selectedOpt.textContent : "";

    Array.from(select.options).forEach((opt, idx) => {
      const item = document.createElement("button");
      item.type = "button";
      item.className = "ovela-select-option";
      item.setAttribute("role", "option");
      const isSelected = idx === select.selectedIndex;
      item.setAttribute("aria-selected", isSelected ? "true" : "false");

      const label = document.createElement("span");
      label.textContent = opt.textContent;

      const check = document.createElementNS("http://www.w3.org/2000/svg", "svg");
      check.setAttribute("viewBox", "0 0 24 24");
      check.setAttribute("fill", "none");
      check.setAttribute("stroke", "currentColor");
      check.setAttribute("stroke-width", "2.4");
      check.setAttribute("stroke-linecap", "round");
      check.setAttribute("stroke-linejoin", "round");
      check.setAttribute("class", "ovela-select-check");
      const checkPath = document.createElementNS("http://www.w3.org/2000/svg", "path");
      checkPath.setAttribute("d", "M20 6L9 17l-5-5");
      check.appendChild(checkPath);

      item.append(label, check);
      item.addEventListener("click", () => {
        select.selectedIndex = idx;
        select.dispatchEvent(new Event("change", { bubbles: true }));
        syncOptions();
        setOpen(false);
        trigger.focus();
      });
      menu.appendChild(item);
    });
  };

  const setOpen = (open) => {
    if (open) {
      document.querySelectorAll('.ovela-select-wrap[data-open="true"]').forEach((other) => {
        if (other !== wrap) {
          other.dataset.open = "false";
          other.querySelector(".ovela-select-trigger")?.setAttribute("aria-expanded", "false");
        }
      });
    }
    wrap.dataset.open = open ? "true" : "false";
    trigger.setAttribute("aria-expanded", open ? "true" : "false");
  };

  trigger.addEventListener("click", () => {
    setOpen(wrap.dataset.open !== "true");
  });

  trigger.addEventListener("keydown", (e) => {
    if (e.key === "ArrowDown" || e.key === "Enter" || e.key === " ") {
      e.preventDefault();
      setOpen(true);
      menu.querySelector('[aria-selected="true"]')?.focus();
    }
  });

  menu.addEventListener("keydown", (e) => {
    const items = Array.from(menu.querySelectorAll(".ovela-select-option"));
    const cur = items.indexOf(document.activeElement);
    if (e.key === "ArrowDown") {
      e.preventDefault();
      items[(cur + 1) % items.length]?.focus();
    } else if (e.key === "ArrowUp") {
      e.preventDefault();
      items[(cur - 1 + items.length) % items.length]?.focus();
    } else if (e.key === "Escape") {
      e.preventDefault();
      setOpen(false);
      trigger.focus();
    }
  });

  select.addEventListener("change", syncOptions);
  wrap.append(trigger, menu);
  syncOptions();
}

export function initOvela(root = document) {
  // Custom glass select menus
  root.querySelectorAll(".ovela-select-wrap").forEach(enhanceSelect);

  // Global document listeners registered once so repeated initOvela(drawerEl) calls stay safe
  if (!globalsBound) {
    globalsBound = true;
    document.addEventListener("click", (e) => {
      document.querySelectorAll('.ovela-select-wrap[data-open="true"]').forEach((wrap) => {
        if (!wrap.contains(e.target)) {
          wrap.dataset.open = "false";
          wrap.querySelector(".ovela-select-trigger")?.setAttribute("aria-expanded", "false");
        }
      });
    });

    // Escape closes active dialog / drawer / sheet / select
    document.addEventListener("keydown", (e) => {
      if (e.key !== "Escape") return;
      document.querySelectorAll('.ovela-select-wrap[data-open="true"]').forEach((wrap) => {
        wrap.dataset.open = "false";
        wrap.querySelector(".ovela-select-trigger")?.setAttribute("aria-expanded", "false");
      });
      document.querySelectorAll('.ovela-dialog-overlay[data-open="true"]').forEach(closeOvelaDialog);
      document.querySelectorAll('.ovela-drawer-overlay[data-open="true"]').forEach(closeOvelaDrawer);
      document.querySelectorAll('.ovela-sheet-overlay[data-open="true"]').forEach(closeOvelaSheet);
    });
  }

  // Collapsible cards
  root.querySelectorAll(".ovela-collapsible-card").forEach((card) => {
    if (card.dataset.ovelaBound === "true") return;
    card.dataset.ovelaBound = "true";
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
  root.querySelectorAll(".ovela-slider").forEach((slider) => {
    if (slider.dataset.ovelaBound === "true") return;
    slider.dataset.ovelaBound = "true";
    bindSlider(slider);
  });

  // Scroll panes -> top-edge fade
  root.querySelectorAll(".ovela-scroll-pane").forEach((pane) => {
    if (pane.dataset.ovelaBound === "true") return;
    pane.dataset.ovelaBound = "true";
    const syncScroll = () => {
      pane.classList.toggle("has-top-fade", pane.scrollTop > 2);
    };
    syncScroll();
    pane.addEventListener("scroll", syncScroll, { passive: true });
  });

  // Sheets scrim + drag handle
  root.querySelectorAll(".ovela-sheet-overlay").forEach((overlay) => {
    if (overlay.dataset.ovelaBound === "true") return;
    overlay.dataset.ovelaBound = "true";
    overlay.addEventListener("click", (e) => {
      if (e.target === overlay) closeOvelaSheet(overlay);
    });
    bindSheetDrag(overlay);
  });

  // Dialogs scrim
  root.querySelectorAll(".ovela-dialog-overlay").forEach((overlay) => {
    if (overlay.dataset.ovelaBound === "true") return;
    overlay.dataset.ovelaBound = "true";
    overlay.addEventListener("click", (e) => {
      if (e.target === overlay) closeOvelaDialog(overlay);
    });
  });

  // Right side drawers scrim & close triggers
  root.querySelectorAll(".ovela-drawer-overlay").forEach((overlay) => {
    if (overlay.dataset.ovelaBound === "true") return;
    overlay.dataset.ovelaBound = "true";
    overlay.addEventListener("click", (e) => {
      if (e.target === overlay) closeOvelaDrawer(overlay);
    });
    overlay.querySelectorAll("[data-close-drawer]").forEach((btn) => {
      btn.addEventListener("click", () => closeOvelaDrawer(overlay));
    });
  });

  // Dropzones (click + drag & drop -> dispatches CustomEvent("ovela:files", { detail: { files } }))
  root.querySelectorAll(".ovela-dropzone").forEach((zone) => {
    if (zone.dataset.ovelaBound === "true") return;
    zone.dataset.ovelaBound = "true";
    const fileInput = zone.querySelector('input[type="file"]');
    const emitFiles = (fileList) => {
      if (!fileList || fileList.length === 0) return;
      zone.dispatchEvent(new CustomEvent("ovela:files", {
        bubbles: true,
        detail: { files: Array.from(fileList) }
      }));
    };

    zone.addEventListener("click", (e) => {
      if (fileInput && e.target !== fileInput) fileInput.click();
    });
    if (fileInput) {
      fileInput.addEventListener("change", () => emitFiles(fileInput.files));
    }

    let dragDepth = 0;
    zone.addEventListener("dragenter", (e) => {
      e.preventDefault();
      dragDepth++;
      zone.dataset.dragover = "true";
    });
    zone.addEventListener("dragover", (e) => {
      e.preventDefault();
    });
    zone.addEventListener("dragleave", () => {
      dragDepth = Math.max(0, dragDepth - 1);
      if (dragDepth === 0) zone.dataset.dragover = "false";
    });
    zone.addEventListener("drop", (e) => {
      e.preventDefault();
      dragDepth = 0;
      zone.dataset.dragover = "false";
      emitFiles(e.dataTransfer?.files);
    });
  });

  // Secret / password visibility toggles ([data-toggle-secret="inputId"])
  root.querySelectorAll("[data-toggle-secret]").forEach((btn) => {
    if (btn.dataset.ovelaBound === "true") return;
    btn.dataset.ovelaBound = "true";
    btn.addEventListener("click", () => {
      const target = document.getElementById(btn.dataset.toggleSecret);
      if (!target) return;
      const showing = target.type === "text";
      target.type = showing ? "password" : "text";
      btn.setAttribute("aria-pressed", showing ? "false" : "true");
    });
  });

  // Copy buttons ([data-copy-target="elementId"])
  root.querySelectorAll("[data-copy-target]").forEach((btn) => {
    if (btn.dataset.ovelaBound === "true") return;
    btn.dataset.ovelaBound = "true";
    btn.addEventListener("click", async () => {
      const target = document.getElementById(btn.dataset.copyTarget);
      if (!target) return;
      const text = "value" in target ? target.value : target.textContent.trim();
      try {
        await navigator.clipboard.writeText(text);
        showOvelaToast("Copied to clipboard", "success");
      } catch {
        showOvelaToast("Copy failed", "warning");
      }
    });
  });
}
