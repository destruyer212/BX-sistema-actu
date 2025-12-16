// Protección básica en el front: si no hay token y no es el login, redirige al login.
(function guard() {
  const isLoginPage = window.location.pathname.includes("/frontend/auth/login.html");
  const token = localStorage.getItem("token") || sessionStorage.getItem("token");
  if (!isLoginPage && !token) {
    sessionStorage.setItem("flashMessage", "Debes iniciar sesión para continuar.");
    window.location.href = "/frontend/auth/login.html";
  }
})();

document.addEventListener("DOMContentLoaded", () => {
  showFlashIfAny();
  loadLayoutFragments()
    .catch((err) => console.error("Error cargando layout", err))
    .finally(() => {
      if (document.querySelector(".bx-sidebar")) {
        ensureOverlay();
        ensureActiveMenuOpen();
      }
    });
});


/* ================= LOGOUT ================= */
function logout() {
  showLogoutModal();
}


/* ================= TOGGLE SIDEBAR ================= */
function toggleSidebar() {
  const sidebar = document.querySelector(".bx-sidebar");
  const overlay = document.querySelector(".bx-overlay");

  if (!sidebar) return;

  sidebar.classList.toggle("show");

  if (overlay) {
    overlay.classList.toggle("show");
  }
}

function toggleMenu(btn) {
  const item = btn.parentElement;
  item.classList.toggle("open");
}

function getLayoutCache() {
  try {
    const raw = sessionStorage.getItem("bxLayoutCache");
    return raw ? JSON.parse(raw) : null;
  } catch (e) {
    console.warn("No se pudo leer el cache del layout", e);
    return null;
  }
}

function setLayoutCache(headerHtml, sidebarHtml) {
  try {
    sessionStorage.setItem("bxLayoutCache", JSON.stringify({ headerHtml, sidebarHtml }));
  } catch (e) {
    console.warn("No se pudo guardar el cache del layout", e);
  }
}

// Carga los fragmentos Thymeleaf cuando la página es un recurso estático.
async function loadLayoutFragments() {
  const isLoginPage = window.location.pathname.includes("/frontend/auth/login.html");
  if (isLoginPage) return;

  const mainContent = document.querySelector("main.bx-content");
  if (!mainContent) return;

  const headerExists = !!document.querySelector(".bx-navbar");
  const sidebarExists = !!document.querySelector(".bx-sidebar");
  if (headerExists && sidebarExists) return;

  const cached = getLayoutCache();
  if (cached) {
    if (cached.headerHtml && !headerExists) {
      document.body.insertAdjacentHTML("afterbegin", cached.headerHtml);
    }
    if (cached.sidebarHtml && !sidebarExists) {
      const layoutContainer = mainContent.parentElement || document.body;
      layoutContainer.insertAdjacentHTML("afterbegin", cached.sidebarHtml);
    }
    return;
  }

  const token = localStorage.getItem("token") || sessionStorage.getItem("token");
  if (!token) return;

  const headers = {
    "X-Requested-With": "XMLHttpRequest",
    Authorization: `Bearer ${token}`,
  };

  try {
    const [headerRes, sidebarRes] = await Promise.all([
      fetch("/layout/header", { headers }),
      fetch("/layout/sidebar", { headers }),
    ]);

    if (headerRes.status === 401 || sidebarRes.status === 401) {
      sessionStorage.setItem("flashMessage", "Tu sesión expiró. Ingresa nuevamente.");
      window.location.href = "/frontend/auth/login.html";
      return;
    }

    if (!headerRes.ok || !sidebarRes.ok) {
      console.error("No se pudieron cargar los fragmentos de layout.");
      return;
    }

    const [headerHtml, sidebarHtml] = await Promise.all([
      headerRes.text(),
      sidebarRes.text(),
    ]);

    if (headerHtml && !headerExists) {
      document.body.insertAdjacentHTML("afterbegin", headerHtml);
    }

    if (sidebarHtml && !sidebarExists) {
      const layoutContainer = mainContent.parentElement || document.body;
      layoutContainer.insertAdjacentHTML("afterbegin", sidebarHtml);
    }

    setLayoutCache(headerHtml, sidebarHtml);
  } catch (error) {
    console.error("Error cargando fragmentos del layout:", error);
  }
}

function ensureOverlay() {
  if (document.querySelector(".bx-overlay")) return;

  const overlay = document.createElement("div");
  overlay.className = "bx-overlay";
  overlay.onclick = toggleSidebar;
  document.body.appendChild(overlay);
}

function showFlashIfAny() {
  const msg = sessionStorage.getItem("flashMessage");
  if (!msg) return;
  const token = localStorage.getItem("token") || sessionStorage.getItem("token");
  if (token) {
    sessionStorage.removeItem("flashMessage");
    return;
  }
  sessionStorage.removeItem("flashMessage");
  showToast(msg, 5000);
}

function showToast(message, duration) {
  ensureToastStyles();
  const existing = document.querySelector(".bx-toast");
  if (existing) existing.remove();

  const toast = document.createElement("div");
  toast.className = "bx-toast";
  toast.textContent = message;
  document.body.appendChild(toast);

  setTimeout(() => toast.classList.add("show"), 10);

  setTimeout(() => {
    toast.classList.remove("show");
    setTimeout(() => toast.remove(), 300);
  }, duration || 5000);
}

function ensureToastStyles() {
  if (document.getElementById("bx-toast-style")) return;
  const style = document.createElement("style");
  style.id = "bx-toast-style";
  style.textContent = `
    .bx-toast {
      position: fixed;
      top: 16px;
      left: 50%;
      transform: translateX(-50%) translateY(-20px);
      background: rgba(220, 53, 69, 0.95);
      color: #fff;
      padding: 12px 20px;
      border-radius: 8px;
      box-shadow: 0 4px 12px rgba(0,0,0,0.2);
      opacity: 0;
      transition: all 0.3s ease;
      z-index: 1050;
      font-weight: 600;
    }
    .bx-toast.show {
      opacity: 1;
      transform: translateX(-50%) translateY(0);
    }
  `;
  document.head.appendChild(style);
}

function ensureActiveMenuOpen() {
  const path = window.location.pathname;
  const links = document.querySelectorAll(".bx-sidebar a[href]");
  let target = null;

  links.forEach((link) => {
    const href = link.getAttribute("href");
    if (!href) return;
    const cleanHref = href.split("#")[0].split("?")[0];
    const linkPath = href.startsWith("http")
      ? new URL(href).pathname
      : (cleanHref || "/");
    if (linkPath === path || (linkPath !== "/" && path.startsWith(linkPath))) {
      target = link;
    }
  });

  if (target) {
    const dropdown = target.closest(".bx-dropdown");
    if (dropdown) dropdown.classList.add("open");
  }
}

/* ================= LOGOUT MODAL ================= */
function showLogoutModal() {
  ensureLogoutStyles();
  const existing = document.querySelector(".bx-logout-modal");
  if (existing) existing.remove();

  const overlay = document.createElement("div");
  overlay.className = "bx-logout-overlay";
  overlay.addEventListener("click", closeLogoutModal);

  const modal = document.createElement("div");
  modal.className = "bx-logout-modal";
  modal.innerHTML = `
    <div class="bx-logout-header">
      <div class="bx-logout-icon">⎋</div>
      <div>
        <div class="bx-logout-title">Cerrar sesión</div>
        <div class="bx-logout-subtitle">¿Seguro que quieres salir?</div>
      </div>
    </div>
    <div class="bx-logout-actions">
      <button class="bx-btn bx-btn-secondary" id="btnCancelarLogout">Cancelar</button>
      <button class="bx-btn bx-btn-danger" id="btnConfirmarLogout">Salir</button>
    </div>
  `;

  document.body.appendChild(overlay);
  document.body.appendChild(modal);

  document.getElementById("btnCancelarLogout").addEventListener("click", closeLogoutModal);
  document.getElementById("btnConfirmarLogout").addEventListener("click", () => {
    closeLogoutModal();
    localStorage.removeItem("token");
    sessionStorage.removeItem("token");
    sessionStorage.removeItem("bxLayoutCache");
    window.location.href = "/frontend/auth/login.html";
  });

  setTimeout(() => {
    overlay.classList.add("show");
    modal.classList.add("show");
  }, 10);
}

function closeLogoutModal() {
  const overlay = document.querySelector(".bx-logout-overlay");
  const modal = document.querySelector(".bx-logout-modal");
  if (overlay) overlay.classList.remove("show");
  if (modal) modal.classList.remove("show");
  setTimeout(() => {
    overlay && overlay.remove();
    modal && modal.remove();
  }, 200);
}

function ensureLogoutStyles() {
  if (document.getElementById("bx-logout-style")) return;
  const style = document.createElement("style");
  style.id = "bx-logout-style";
  style.textContent = `
    .bx-logout-overlay {
      position: fixed;
      inset: 0;
      background: rgba(0,0,0,0.4);
      opacity: 0;
      transition: opacity 0.2s ease;
      z-index: 1051;
    }
    .bx-logout-overlay.show { opacity: 1; }
    .bx-logout-modal {
      position: fixed;
      top: 50%;
      left: 50%;
      transform: translate(-50%, -50%) scale(0.95);
      background: #fff;
      border-radius: 12px;
      box-shadow: 0 12px 30px rgba(0,0,0,0.2);
      padding: 20px;
      width: min(360px, 90vw);
      opacity: 0;
      transition: all 0.2s ease;
      z-index: 1052;
    }
    .bx-logout-modal.show { opacity: 1; transform: translate(-50%, -50%) scale(1); }
    .bx-logout-header { display: flex; gap: 12px; align-items: center; margin-bottom: 12px; }
    .bx-logout-icon {
      width: 40px;
      height: 40px;
      border-radius: 10px;
      background: #f8d7da;
      color: #c00;
      display: grid;
      place-items: center;
      font-size: 20px;
      font-weight: bold;
    }
    .bx-logout-title { font-weight: 700; font-size: 16px; }
    .bx-logout-subtitle { color: #6c757d; font-size: 13px; }
    .bx-logout-actions { display: flex; gap: 10px; justify-content: flex-end; margin-top: 8px; }
    .bx-btn {
      border: none;
      padding: 8px 14px;
      border-radius: 8px;
      font-weight: 600;
      cursor: pointer;
      transition: transform 0.1s ease, box-shadow 0.2s ease;
    }
    .bx-btn:active { transform: translateY(1px); }
    .bx-btn-secondary { background: #f1f3f5; color: #333; }
    .bx-btn-danger { background: #dc3545; color: #fff; box-shadow: 0 4px 10px rgba(220,53,69,0.35); }
  `;
  document.head.appendChild(style);
}
