(function () {
  const TOAST_MIN_DURATION = 6000;
  const TOAST_DEFAULT = 6000;
  const TOAST_ERROR = 6000;
  const MODAL_ID = "uiFeedbackConfirmModal";
  let modalInstance = null;
  let modalResolver = null;
  let activeToast = null;
  let hideTimer = null;
  let confirmCountdownTimer = null;

  function ensureToastStyles() {
    if (document.getElementById("ui-feedback-toast-style")) return;
    const style = document.createElement("style");
    style.id = "ui-feedback-toast-style";
    style.textContent = `
      .ui-toast {
        position: fixed;
        top: 50%;
        left: 50%;
        transform: translate(-50%, -45%);
        background: rgba(30, 30, 30, 0.92);
        color: #fff;
        padding: 14px 22px;
        border-radius: 10px;
        box-shadow: 0 14px 28px rgba(0,0,0,0.28);
        backdrop-filter: blur(3px);
        opacity: 0;
        transition: all 0.25s ease;
        z-index: 5000;
        font-weight: 600;
        max-width: 420px;
        text-align: center;
      }
      .ui-toast.ui-toast-success {
        background: rgba(21, 128, 61, 0.93);
      }
      .ui-toast.ui-toast-warning {
        background: rgba(255, 193, 7, 0.93);
        color: #222;
      }
      .ui-toast.ui-toast-info {
        background: rgba(13, 202, 240, 0.93);
        color: #111;
      }
      .ui-toast.show {
        opacity: 1;
        transform: translate(-50%, -50%);
      }
    `;
    document.head.appendChild(style);
  }

  function normalizeDuration(duration) {
    const parsed = Number(duration);
    if (!Number.isFinite(parsed) || parsed <= 0) {
      return TOAST_DEFAULT;
    }
    return Math.max(parsed, TOAST_MIN_DURATION);
  }

  function applyToastType(toast, type) {
    if (!toast) return;
    toast.classList.remove("ui-toast-success", "ui-toast-warning", "ui-toast-info", "ui-toast-danger");
    toast.classList.add(`ui-toast-${type}`);
  }

  function scheduleHide(toast, duration) {
    if (hideTimer) {
      clearTimeout(hideTimer);
    }
    hideTimer = setTimeout(() => {
      toast.classList.remove("show");
      setTimeout(() => {
        toast.remove();
        if (activeToast === toast) {
          activeToast = null;
        }
      }, 300);
    }, duration);
  }

  function showToastFallback(message, duration, type) {
    ensureToastStyles();
    const safeDuration = normalizeDuration(duration);
    const safeType = (type || "danger").toLowerCase();
    if (activeToast) {
      activeToast.textContent = message;
      applyToastType(activeToast, safeType);
      scheduleHide(activeToast, safeDuration);
      return;
    }
    const toast = document.createElement("div");
    toast.className = `ui-toast ui-toast-${safeType}`;
    toast.textContent = message;
    document.body.appendChild(toast);
    activeToast = toast;
    setTimeout(() => toast.classList.add("show"), 10);
    scheduleHide(toast, safeDuration);
  }

  function showToast(message, options) {
    const duration = normalizeDuration(options?.duration);
    const type = options?.type;
    if (typeof window.showToast === "function") {
      window.showToast(message, duration, type);
      return;
    }
    showToastFallback(message, duration, type);
  }

  function resolveModal(value) {
    if (modalResolver) {
      modalResolver(value);
      modalResolver = null;
    }
  }

  function stopConfirmCountdown(okBtn, label) {
    if (confirmCountdownTimer) {
      clearInterval(confirmCountdownTimer);
      confirmCountdownTimer = null;
    }
    if (okBtn) {
      okBtn.disabled = false;
      if (label) {
        okBtn.textContent = label;
      }
    }
  }

  function ensureConfirmModal() {
    let modalEl = document.getElementById(MODAL_ID);
    if (!modalEl) {
      const modalHtml = `
        <div class="modal fade" id="${MODAL_ID}" tabindex="-1" aria-hidden="true">
          <div class="modal-dialog modal-dialog-centered">
            <div class="modal-content">
              <div class="modal-header">
                <div class="d-flex align-items-center gap-2">
                  <span id="uiFeedbackConfirmIcon" class="fs-5"></span>
                  <h6 class="modal-title mb-0" id="uiFeedbackConfirmTitle">Confirmar accion</h6>
                </div>
                <button type="button" class="btn-close" data-bs-dismiss="modal" aria-label="Cerrar"></button>
              </div>
              <div class="modal-body">
                <p class="mb-0" id="uiFeedbackConfirmMessage">Confirmas esta accion?</p>
              </div>
              <div class="modal-footer">
                <button type="button" class="btn btn-secondary" data-bs-dismiss="modal" id="uiFeedbackConfirmCancel">Cancelar</button>
                <button type="button" class="btn btn-warning btn-primary-action" data-primary="true" id="uiFeedbackConfirmOk">Confirmar</button>
              </div>
            </div>
          </div>
        </div>
      `;
      document.body.insertAdjacentHTML("beforeend", modalHtml);
      modalEl = document.getElementById(MODAL_ID);
    }

    if (!modalInstance && window.bootstrap?.Modal) {
      modalInstance = bootstrap.Modal.getOrCreateInstance(modalEl);
    }

    const okBtn = modalEl.querySelector("#uiFeedbackConfirmOk");
    const cancelBtn = modalEl.querySelector("#uiFeedbackConfirmCancel");

    if (!modalEl.dataset.uiFeedbackBound) {
      okBtn?.addEventListener("click", () => {
        resolveModal(true);
        modalInstance?.hide();
      });
      cancelBtn?.addEventListener("click", () => {
        resolveModal(false);
        modalInstance?.hide();
      });
      modalEl.addEventListener("hidden.bs.modal", () => {
        resolveModal(false);
        stopConfirmCountdown();
      });
      modalEl.dataset.uiFeedbackBound = "true";
    }

    return modalEl;
  }

  function applyVariant(modalEl, variant) {
    const header = modalEl.querySelector(".modal-header");
    const okBtn = modalEl.querySelector("#uiFeedbackConfirmOk");
    const icon = modalEl.querySelector("#uiFeedbackConfirmIcon");
    const normalized = (variant || "warning").toLowerCase();

    header?.classList.remove("bg-warning-subtle", "bg-danger-subtle", "bg-info-subtle");
    okBtn?.classList.remove("btn-warning", "btn-danger", "btn-info");
    icon?.classList.remove("text-warning", "text-danger", "text-info");

    if (normalized === "danger") {
      header?.classList.add("bg-danger-subtle");
      okBtn?.classList.add("btn-danger");
      if (icon) icon.className = "bi bi-exclamation-triangle-fill text-danger fs-5";
      return;
    }
    if (normalized === "info") {
      header?.classList.add("bg-info-subtle");
      okBtn?.classList.add("btn-info");
      if (icon) icon.className = "bi bi-info-circle-fill text-info fs-5";
      return;
    }
    header?.classList.add("bg-warning-subtle");
    okBtn?.classList.add("btn-warning");
    if (icon) icon.className = "bi bi-exclamation-triangle-fill text-warning fs-5";
  }

  function confirm(options) {
    const modalEl = ensureConfirmModal();
    if (!modalInstance) {
      return Promise.resolve(window.confirm(options?.message || "Confirmar accion?"));
    }
    if (modalResolver) {
      resolveModal(false);
    }
    const titleEl = modalEl.querySelector("#uiFeedbackConfirmTitle");
    const msgEl = modalEl.querySelector("#uiFeedbackConfirmMessage");
    const okBtn = modalEl.querySelector("#uiFeedbackConfirmOk");
    const cancelBtn = modalEl.querySelector("#uiFeedbackConfirmCancel");

    const confirmText = options?.confirmText || "Confirmar";
    titleEl.textContent = options?.title || "Confirmar accion";
    msgEl.textContent = options?.message || "Confirmas esta accion?";
    okBtn.textContent = confirmText;
    cancelBtn.textContent = options?.cancelText || "Cancelar";
    applyVariant(modalEl, options?.variant);

    stopConfirmCountdown(okBtn, confirmText);
    const confirmDelay = Number(options?.confirmDelay || 0);
    if (confirmDelay > 0 && okBtn) {
      let remaining = Math.ceil(confirmDelay);
      okBtn.disabled = true;
      okBtn.textContent = `${confirmText} (${remaining})`;
      confirmCountdownTimer = setInterval(() => {
        remaining -= 1;
        if (remaining <= 0) {
          stopConfirmCountdown(okBtn, confirmText);
        } else {
          okBtn.textContent = `${confirmText} (${remaining})`;
        }
      }, 1000);
    }

    return new Promise((resolve) => {
      modalResolver = resolve;
      modalInstance.show();
    });
  }

  window.UIFeedback = {
    confirm,
    toast: (message, opts) => showToast(message, opts),
    toastSuccess: (message, opts) => showToast(message, { ...opts, type: "success", duration: opts?.duration || TOAST_DEFAULT }),
    toastError: (message, opts) => showToast(message, { ...opts, type: "danger", duration: opts?.duration || TOAST_ERROR }),
    toastInfo: (message, opts) => showToast(message, { ...opts, type: "info", duration: opts?.duration || TOAST_DEFAULT }),
    toastWarning: (message, opts) => showToast(message, { ...opts, type: "warning", duration: opts?.duration || TOAST_DEFAULT })
  };
})();
