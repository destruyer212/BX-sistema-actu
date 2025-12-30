const BX_LAYOUT_CACHE_VERSION = "4";

(function initAuthGuard(global) {
  if (global.AuthGuard) {
    if (!global.authFetch && global.AuthGuard.authFetch) {
      global.authFetch = global.AuthGuard.authFetch;
    }
    return;
  }

  const STORAGE_KEY = "AUTH_TOKEN";
  const FLASH_MESSAGE_KEY = "flashMessage";
  const LAYOUT_CACHE_KEY = "bxLayoutCache";
  const HEADER_ALERT_CACHE_KEY = "bxHeaderAlertasCache";
  const USER_CACHE_KEY = "bxUsuarioActualCache";
  const AUTH_EXPIRED_MESSAGE = "Tu sesion expiro. Ingresa nuevamente.";
  let redirecting = false;

  function safeGet(storage, key) {
    try {
      return storage && storage.getItem ? storage.getItem(key) : null;
    } catch (_) {
      return null;
    }
  }

  function safeSet(storage, key, value) {
    try {
      if (storage && storage.setItem) {
        storage.setItem(key, value);
      }
    } catch (_) {
      // ignore
    }
  }

  function safeRemove(storage, key) {
    try {
      if (storage && storage.removeItem) {
        storage.removeItem(key);
      }
    } catch (_) {
      // ignore
    }
  }

  function normalizeToken(raw) {
    if (!raw) return null;
    const trimmed = String(raw).trim();
    if (!trimmed || trimmed === "null" || trimmed === "undefined") return null;
    if (trimmed.toLowerCase().startsWith("bearer ")) {
      return trimmed.slice(7).trim();
    }
    return trimmed;
  }

  function readToken(storage) {
    return normalizeToken(safeGet(storage, STORAGE_KEY));
  }

  function detectStorage() {
    const local = readToken(global.localStorage);
    if (local) return global.localStorage;
    const session = readToken(global.sessionStorage);
    if (session) return global.sessionStorage;
    return global.localStorage;
  }

  function getToken() {
    return readToken(global.localStorage) || readToken(global.sessionStorage);
  }

  function saveToken(token) {
    const clean = normalizeToken(token);
    if (!clean) return;
    const target = detectStorage();
    const other = target === global.localStorage ? global.sessionStorage : global.localStorage;
    safeSet(target, STORAGE_KEY, clean);
    safeRemove(other, STORAGE_KEY);
  }

  function parseJwtPayload(token) {
    try {
      const parts = token.split(".");
      if (parts.length !== 3) return null;
      const base = parts[1].replace(/-/g, "+").replace(/_/g, "/");
      const padded = base + "=".repeat((4 - (base.length % 4)) % 4);
      const json = global.atob(padded);
      return JSON.parse(json);
    } catch (_) {
      return null;
    }
  }

  function isTokenExpired(token) {
    const payload = parseJwtPayload(token);
    if (!payload || typeof payload.exp !== "number") return true;
    const now = Math.floor(Date.now() / 1000);
    return payload.exp <= now;
  }

  function isLoginPage() {
    const path = global.location ? global.location.pathname || "" : "";
    return path === "/login" || path.includes("/login") || path.includes("login.html");
  }

  function isLoggedIn() {
    const token = getToken();
    if (!token) return false;
    return !isTokenExpired(token);
  }

  function attachAuthHeader(fetchOpts) {
    const opts = fetchOpts ? { ...fetchOpts } : {};
    const headers = fetchOpts && fetchOpts.headers instanceof Headers
      ? new Headers(fetchOpts.headers)
      : new Headers(fetchOpts && fetchOpts.headers ? fetchOpts.headers : undefined);
    const token = getToken();
    if (token && !headers.has("Authorization")) {
      headers.set("Authorization", `Bearer ${token}`);
    }
    if (!opts.credentials) {
      opts.credentials = "include";
    }
    opts.headers = headers;
    return opts;
  }

  function clearFlashMessage() {
    safeRemove(global.sessionStorage, FLASH_MESSAGE_KEY);
  }

  function setFlashMessage(message) {
    try {
      if (global.sessionStorage) {
        global.sessionStorage.setItem(FLASH_MESSAGE_KEY, message);
      }
    } catch (_) {
      // ignore
    }
  }

  function forceLogout() {
    safeRemove(global.localStorage, STORAGE_KEY);
    safeRemove(global.sessionStorage, STORAGE_KEY);
    safeRemove(global.sessionStorage, LAYOUT_CACHE_KEY);
    safeRemove(global.localStorage, LAYOUT_CACHE_KEY);
    safeRemove(global.sessionStorage, HEADER_ALERT_CACHE_KEY);
    safeRemove(global.sessionStorage, USER_CACHE_KEY);
    if (global.bxUsuarioActualCache) {
      global.bxUsuarioActualCache = null;
    }
  }

  function sanitizeNext(nextUrl) {
    if (!nextUrl || typeof nextUrl !== "string") return null;
    const trimmed = nextUrl.trim();
    if (!trimmed.startsWith("/")) return null;
    return trimmed;
  }

  function buildReturnUrl() {
    const path = global.location ? global.location.pathname || "/" : "/";
    const search = global.location ? global.location.search || "" : "";
    const hash = global.location ? global.location.hash || "" : "";
    return sanitizeNext(`${path}${search}${hash}`);
  }

  function redirectLogin(nextUrl) {
    if (redirecting || !global.location) return;
    redirecting = true;
    const next = nextUrl === undefined ? buildReturnUrl() : sanitizeNext(nextUrl);
    const target = next ? `/login?next=${encodeURIComponent(next)}` : "/login";
    global.location.href = target;
  }

  function handleAuthError(response) {
    if (!response || typeof response.status !== "number") return false;
    if (response.status !== 401 && response.status !== 403) return false;
    forceLogout();
    if (!isLoginPage()) {
      setFlashMessage(AUTH_EXPIRED_MESSAGE);
      redirectLogin();
    }
    return true;
  }

  async function authFetch(url, options) {
    const optsInput = options || {};
    const { skipAuthError, skipAuthHeader, ...rest } = optsInput;
    const finalOpts = skipAuthHeader ? { ...rest } : attachAuthHeader(rest);
    const response = await fetch(url, finalOpts);
    if (!skipAuthError) {
      handleAuthError(response);
    }
    return response;
  }

  async function logout() {
    try {
      await authFetch("/api/auth/logout", {
        method: "POST",
        credentials: "include",
        skipAuthError: true,
      });
    } catch (_) {
      // ignore
    }
    forceLogout();
    clearFlashMessage();
    if (!isLoginPage()) {
      redirectLogin(false);
    }
  }

  function guardPage() {
    if (isLoginPage()) return;
    if (!isLoggedIn()) {
      forceLogout();
      setFlashMessage(AUTH_EXPIRED_MESSAGE);
      redirectLogin();
    }
  }

  global.AuthGuard = {
    getToken,
    saveToken,
    isLoggedIn,
    attachAuthHeader,
    handleAuthError,
    redirectLogin,
    forceLogout,
    logout,
    authFetch,
    guardPage,
  };
  global.authFetch = authFetch;
})(window);

(function initDateUtils(global) {
  function parseToDate(value) {
    if (!value) return null;

    if (value instanceof Date) return value;

    const s = String(value).trim();
    if (!s) return null;

    const hasZone = /[zZ]|[+-]\d{2}:\d{2}$|[+-]\d{2}\d{2}$/.test(s);
    if (hasZone) {
      const d = new Date(s);
      return Number.isNaN(d.getTime()) ? null : d;
    }

    const m1 = s.match(/^(\d{4})-(\d{2})-(\d{2})(?:[ T](\d{2}):(\d{2})(?::(\d{2})(?:\.\d{1,9})?)?)?$/);
    if (m1) {
      const Y = Number(m1[1]);
      const M = Number(m1[2]) - 1;
      const D = Number(m1[3]);
      const hh = Number(m1[4] || "0");
      const mm = Number(m1[5] || "0");
      const ss = Number(m1[6] || "0");

      // Treat as Lima local time and convert to UTC.
      const utcMs = Date.UTC(Y, M, D, hh + 5, mm, ss);
      return new Date(utcMs);
    }

    const m2 = s.match(/^(\d{2})\/(\d{2})\/(\d{4})(?:[ T](\d{2}):(\d{2})(?::(\d{2})(?:\.\d{1,9})?)?)?$/);
    if (m2) {
      const D = Number(m2[1]);
      const M = Number(m2[2]) - 1;
      const Y = Number(m2[3]);
      const hh = Number(m2[4] || "0");
      const mm = Number(m2[5] || "0");
      const ss = Number(m2[6] || "0");

      // Treat as Lima local time and convert to UTC.
      const utcMs = Date.UTC(Y, M, D, hh + 5, mm, ss);
      return new Date(utcMs);
    }

    const d = new Date(s);
    return Number.isNaN(d.getTime()) ? null : d;
  }

  function formatDateTime(value, withSeconds) {
    const date = parseToDate(value);
    if (!date) return "";

    const opts = {
      timeZone: "America/Lima",
      year: "numeric",
      month: "2-digit",
      day: "2-digit",
      hour: "2-digit",
      minute: "2-digit",
      hour12: false,
    };
    if (withSeconds) opts.second = "2-digit";

    return new Intl.DateTimeFormat("es-PE", opts).format(date).replace(",", "");
  }

  function formatDate(value) {
    if (!value) return "";
    if (typeof value === "string" && /^\d{2}\/\d{2}\/\d{4}/.test(value.trim())) {
      return value.trim().substring(0, 10);
    }
    const date = parseToDate(value);
    if (!date) return String(value);
    return new Intl.DateTimeFormat("es-PE", {
      timeZone: "America/Lima",
      year: "numeric",
      month: "2-digit",
      day: "2-digit",
    }).format(date);
  }

  global.DateUtils = global.DateUtils || {};
  global.DateUtils._parseToDate = parseToDate;
  global.DateUtils.formatDateTime = formatDateTime;
  global.DateUtils.formatDate = formatDate;
})(window);

if (window.AuthGuard && typeof window.AuthGuard.guardPage === "function") {
  window.AuthGuard.guardPage();
}

document.addEventListener("DOMContentLoaded", () => {
  showFlashIfAny();
  loadLayoutFragments()
    .catch((err) => console.error("Error cargando layout", err))
    .finally(() => {
      if (document.querySelector(".bx-sidebar")) {
        ensureOverlay();
        ensureActiveMenuOpen();
      }
      initHeaderNotifications();
      initHeaderV2();
    });
});

const UMBRAL_STOCK_ALERTA = 10;
const MAX_ALERTAS_HEADER = 20;
const headerProductosMap = new Map();
let movimientoRapidoModal = null;
let productoMovimientoSeleccionado = null;
const HEADER_ALERTA_REFRESH_MS = 10 * 60 * 1000; // 10 minutos entre actualizaciones
const HEADER_ALERT_CACHE_TTL_MS = 10 * 60 * 1000;
const HEADER_ALERT_STORAGE_KEY = "bxHeaderAlertasCache";
const ALMACENES_API_URL = "/api/almacenes";
const ALMACENES_CACHE_TTL_MS = 5 * 60 * 1000;
const DEFAULT_ALMACENES_HEADER = [
  { key: "stockAlmacen1", label: "Almacén 1" },
  { key: "stockAlmacen2", label: "Almacén 2" },
  { key: "stockAlmacen3", label: "Almacén 3" },
];
const LOGIN_URL = `${window.location.origin}/login`;
let headerAlmacenesConfig = null;
let headerAlertIntervalId = null;
let globalAlmacenesCache = {
  promise: null,
  data: null,
  timestamp: 0,
};
let headerAlertasCache = {
  promise: null,
  data: null,
  timestamp: 0,
};

inicializarHeaderAlertasDesdeStorage();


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
    const parsed = raw ? JSON.parse(raw) : null;
    if (!parsed || parsed.version !== BX_LAYOUT_CACHE_VERSION) {
      sessionStorage.removeItem("bxLayoutCache");
      return null;
    }
    return parsed;
  } catch (e) {
    console.warn("No se pudo leer el cache del layout", e);
    return null;
  }
}

function setLayoutCache(headerHtml, sidebarHtml) {
  try {
    sessionStorage.setItem("bxLayoutCache", JSON.stringify({
      version: BX_LAYOUT_CACHE_VERSION,
      headerHtml,
      sidebarHtml
    }));
  } catch (e) {
    console.warn("No se pudo guardar el cache del layout", e);
  }
}

// Carga los fragmentos Thymeleaf cuando la página es un recurso estático.
async function loadLayoutFragments() {
  const mainContent = document.querySelector("main.bx-content");
  if (!mainContent) return;
  if (!document.querySelector(".bx-wrapper")) return;

  const headerExists = !!document.querySelector("[data-bx-header], .bx-navbar");
  if (headerExists) return;

  const cached = getLayoutCache();
  if (cached) {
    if (cached.headerHtml && !headerExists) {
      document.body.insertAdjacentHTML("afterbegin", cached.headerHtml);
    }
    return;
  }

  try {
    const headerRes = await authFetch("/layout/header", {
      headers: { "X-Requested-With": "XMLHttpRequest" },
      credentials: "include",
    });

    if (headerRes.redirected || headerRes.url.includes("/login")) {
      if (window.AuthGuard) {
        AuthGuard.forceLogout();
        AuthGuard.redirectLogin();
      } else {
        window.location.href = LOGIN_URL;
      }
      return;
    }

    if (headerRes.status === 401 || headerRes.status === 403) {
      return;
    }

    if (!headerRes.ok) {
      console.error("No se pudieron cargar los fragmentos de layout.");
      return;
    }

    const headerHtml = await headerRes.text();

    if (headerHtml && !headerExists) {
      document.body.insertAdjacentHTML("afterbegin", headerHtml);
    }

    setLayoutCache(headerHtml, "");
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
  sessionStorage.removeItem("flashMessage");
  showToast(msg, 5000);
}

function obtenerAlmacenesGlobales(forceRefresh = false) {
  if (!forceRefresh && globalAlmacenesCache.data) {
    const idade = Date.now() - globalAlmacenesCache.timestamp;
    if (idade < ALMACENES_CACHE_TTL_MS) {
      return Promise.resolve(globalAlmacenesCache.data);
    }
  }
  if (!forceRefresh && globalAlmacenesCache.promise) {
    return globalAlmacenesCache.promise;
  }

  const previousData = globalAlmacenesCache.data;
  const promise = cargarAlmacenesDesdeAPI()
    .then(normalizarListadoAlmacenes)
    .then((listado) => {
      globalAlmacenesCache = {
        promise: null,
        data: listado,
        timestamp: Date.now(),
      };
      return listado;
    })
    .catch((error) => {
      globalAlmacenesCache.promise = null;
      if (previousData) {
        return previousData;
      }
      throw error;
    });

  globalAlmacenesCache.promise = promise;
  return promise;
}

function cargarAlmacenesDesdeAPI() {
  const httpClient = window.http?.get ? window.http : null;
  if (httpClient) {
    return httpClient.get(ALMACENES_API_URL)
      .then((res) => res?.data ?? res ?? {});
  }
  return authFetch(ALMACENES_API_URL, {
    method: "GET",
    credentials: "include",
    headers: { "X-Requested-With": "XMLHttpRequest" },
  }).then((res) => {
    if (res.redirected || res.url.includes("/login")) {
      if (window.AuthGuard) {
        AuthGuard.forceLogout();
        AuthGuard.redirectLogin();
      } else {
        window.location.href = LOGIN_URL;
      }
      throw new Error("No autorizado");
    }
    if (res.status === 401 || res.status === 403) {
      throw new Error("No autorizado");
    }
    if (!res.ok) {
      throw new Error("No se pudo cargar almacenes");
    }
    return res.json();
  });
}

function normalizarListadoAlmacenes(payload) {
  if (!payload) return [];
  if (Array.isArray(payload.content)) return payload.content;
  if (Array.isArray(payload.data)) return payload.data;
  if (Array.isArray(payload)) return payload;
  return [];
}

window.bxObtenerAlmacenesGlobales = obtenerAlmacenesGlobales;

function inicializarHeaderAlertasDesdeStorage() {
  if (typeof sessionStorage === "undefined") return;
  const raw = sessionStorage.getItem(HEADER_ALERT_STORAGE_KEY);
  if (!raw) return;
  try {
    const parsed = JSON.parse(raw);
    if (!parsed?.payload || typeof parsed.timestamp !== "number") return;
    const edad = Date.now() - parsed.timestamp;
    if (edad >= HEADER_ALERT_CACHE_TTL_MS) return;
    headerAlertasCache = {
      promise: null,
      data: parsed.payload,
      timestamp: parsed.timestamp,
    };
    if (parsed.payload?.almacenesConfig) {
      headerAlmacenesConfig = parsed.payload.almacenesConfig;
    }
  } catch (error) {
    console.warn("No se pudo cargar el cache de alertas del sessionStorage", error);
  }
}

function guardarAlertasEnStorage(payload) {
  if (typeof sessionStorage === "undefined" || !payload) return;
  try {
    const entry = {
      timestamp: Date.now(),
      payload,
    };
    sessionStorage.setItem(HEADER_ALERT_STORAGE_KEY, JSON.stringify(entry));
  } catch (error) {
    console.warn("No se pudo guardar el cache de alertas en sessionStorage", error);
  }
}

function obtenerAlertasBajoStock(forceRefresh = false) {
  if (!forceRefresh && headerAlertasCache.data) {
    const edad = Date.now() - headerAlertasCache.timestamp;
    if (edad < HEADER_ALERT_CACHE_TTL_MS) {
      return Promise.resolve(headerAlertasCache.data);
    }
  }
  if (!forceRefresh && headerAlertasCache.promise) {
    return headerAlertasCache.promise;
  }

  const promise = Promise.all([
    obtenerAlmacenesActivosHeader(forceRefresh),
    fetchInventarioProductos(),
  ]).then(([almacenesConfig, datos]) => {
    const productos = Array.isArray(datos) ? datos : (datos?.content || []);
    const alertas = construirAlertasBajoStock(productos, almacenesConfig);
    const payload = { productos, alertas, almacenesConfig };
    headerAlertasCache = {
      promise: null,
      data: payload,
      timestamp: Date.now(),
    };
    guardarAlertasEnStorage(payload);
    return payload;
  }).catch((error) => {
    headerAlertasCache.promise = null;
    throw error;
  });

  headerAlertasCache.promise = promise;
  return promise;
}

async function initHeaderNotifications() {
  const bell = document.getElementById("notificationBell");
  const list = document.getElementById("lista-alertas-container");
  const badge = document.getElementById("badge-total-alertas");
  if (!bell || !list || !badge) return;
  if (bell.dataset.alertasCargadas === "true") return;
  bell.dataset.alertasCargadas = "true";
  window.__bxHeaderNotificationsManaged = true;

  if (window.httpReady) {
    try {
      await window.httpReady;
    } catch (_) {
      // ignorar
    }
  }

  cargarAlertasHeader();
  startHeaderAlertAutoRefresh();
  initMovimientoRapido();
}

function initHeaderV2() {
  const header = document.querySelector("[data-bx-header-v2]");
  if (!header || header.dataset.bxHeaderV2Init === "true") return;
  header.dataset.bxHeaderV2Init = "true";

  const dropdowns = Array.from(header.querySelectorAll("[data-bx-dropdown]"));

  function getDropdownParts(dropdown) {
    const trigger = dropdown.querySelector("[data-bx-dropdown-trigger]");
    const menu = dropdown.querySelector("[data-bx-dropdown-menu]");
    if (!trigger || !menu) return null;
    return { trigger, menu };
  }

  function openDropdown(dropdown) {
    const parts = getDropdownParts(dropdown);
    if (!parts) return;
    dropdown.dataset.open = "true";
    parts.trigger.setAttribute("aria-expanded", "true");
    parts.menu.classList.remove("hidden");
    requestAnimationFrame(() => {
      parts.menu.classList.remove("opacity-0", "translate-y-1");
    });
  }

  function closeDropdown(dropdown) {
    const parts = getDropdownParts(dropdown);
    if (!parts) return;
    dropdown.dataset.open = "false";
    parts.trigger.setAttribute("aria-expanded", "false");
    parts.menu.classList.add("opacity-0", "translate-y-1");
    window.setTimeout(() => {
      if (dropdown.dataset.open === "false") {
        parts.menu.classList.add("hidden");
      }
    }, 150);
  }

  function closeAllDropdowns(except) {
    dropdowns.forEach((dropdown) => {
      if (dropdown === except) return;
      if (dropdown.dataset.open === "true") {
        closeDropdown(dropdown);
      }
    });
  }

  dropdowns.forEach((dropdown) => {
    const parts = getDropdownParts(dropdown);
    if (!parts) return;

    parts.trigger.addEventListener("click", (event) => {
      event.preventDefault();
      event.stopPropagation();
      const isOpen = dropdown.dataset.open === "true";
      if (isOpen) {
        closeDropdown(dropdown);
        return;
      }
      closeAllDropdowns(dropdown);
      openDropdown(dropdown);
    });

    parts.trigger.addEventListener("keydown", (event) => {
      if (event.key !== "ArrowDown") return;
      event.preventDefault();
      if (dropdown.dataset.open !== "true") {
        closeAllDropdowns(dropdown);
        openDropdown(dropdown);
      }
      const firstItem = parts.menu.querySelector("a, button");
      if (firstItem) firstItem.focus();
    });
  });

  const desktopNav = header.querySelector('nav[aria-label="Principal"]');
  const hoverDropdowns = dropdowns.filter((dropdown) => desktopNav && desktopNav.contains(dropdown));
  const hoverTimers = new Map();
  const isDesktop = () => window.matchMedia("(min-width: 1024px)").matches;

  function scheduleClose(dropdown) {
    const existing = hoverTimers.get(dropdown);
    if (existing) window.clearTimeout(existing);
    const timer = window.setTimeout(() => closeDropdown(dropdown), 140);
    hoverTimers.set(dropdown, timer);
  }

  function cancelClose(dropdown) {
    const existing = hoverTimers.get(dropdown);
    if (existing) {
      window.clearTimeout(existing);
      hoverTimers.delete(dropdown);
    }
  }

  hoverDropdowns.forEach((dropdown) => {
    dropdown.addEventListener("mouseenter", () => {
      if (!isDesktop()) return;
      cancelClose(dropdown);
      closeAllDropdowns(dropdown);
      openDropdown(dropdown);
    });
    dropdown.addEventListener("mouseleave", () => {
      if (!isDesktop()) return;
      scheduleClose(dropdown);
    });
  });

  let mobileOpen = false;
  const mobileToggle = header.querySelector("[data-bx-mobile-toggle]");
  const mobilePanel = header.querySelector("[data-bx-mobile-panel]");

  function openMobilePanel() {
    if (!mobileToggle || !mobilePanel || mobileOpen) return;
    mobileOpen = true;
    mobileToggle.setAttribute("aria-expanded", "true");
    mobilePanel.classList.add("is-open");
    mobilePanel.classList.remove("max-h-0", "opacity-0", "-translate-y-2", "pointer-events-none");
  }

  function closeMobilePanel() {
    if (!mobileToggle || !mobilePanel || !mobileOpen) return;
    mobileOpen = false;
    mobileToggle.setAttribute("aria-expanded", "false");
    mobilePanel.classList.remove("is-open");
    mobilePanel.classList.add("max-h-0", "opacity-0", "-translate-y-2", "pointer-events-none");
  }

  if (mobileToggle && mobilePanel) {
    mobileToggle.addEventListener("click", (event) => {
      event.preventDefault();
      if (mobileOpen) {
        closeMobilePanel();
      } else {
        closeAllDropdowns();
        openMobilePanel();
      }
    });

    mobilePanel.addEventListener("click", (event) => {
      if (event.target.closest("a")) {
        closeMobilePanel();
      }
    });
  }

  header.querySelectorAll("[data-bx-accordion-trigger]").forEach((trigger) => {
    const panelId = trigger.getAttribute("aria-controls");
    const panel = panelId ? header.querySelector(`#${panelId}`) : trigger.nextElementSibling;
    if (!panel) return;

    trigger.addEventListener("click", (event) => {
      event.preventDefault();
      const expanded = trigger.getAttribute("aria-expanded") === "true";
      trigger.setAttribute("aria-expanded", expanded ? "false" : "true");
      panel.classList.toggle("max-h-0", expanded);
      panel.classList.toggle("opacity-0", expanded);
      panel.classList.toggle("is-open", !expanded);
    });
  });

  header.addEventListener("click", (event) => {
    const link = event.target.closest("a");
    if (link) closeAllDropdowns();
  });

  document.addEventListener("click", (event) => {
    if (header.contains(event.target)) return;
    closeAllDropdowns();
    closeMobilePanel();
  });

  document.addEventListener("keydown", (event) => {
    if (event.key !== "Escape") return;
    closeAllDropdowns();
    closeMobilePanel();
  });

  applyActiveNav(header);
}

function applyActiveNav(header) {
  if (!header || !window.location) return;
  const path = window.location.pathname || "/";
  const links = Array.from(header.querySelectorAll("a[data-bx-nav][href]"));
  if (!links.length) return;

  const candidates = links.map((link) => {
    const rawHref = link.getAttribute("href");
    if (!rawHref || rawHref.startsWith("#")) return null;
    let linkPath = "";
    try {
      linkPath = new URL(rawHref, window.location.origin).pathname;
    } catch (_) {
      return null;
    }
    if (!linkPath) return null;
    const matches = linkPath === "/"
      ? path === "/"
      : path === linkPath || path.startsWith(`${linkPath}/`);
    if (!matches) return null;
    return { link, linkPath, score: linkPath.length };
  }).filter(Boolean);

  if (!candidates.length) return;
  const maxScore = Math.max(...candidates.map((item) => item.score));
  const activePaths = new Set(
    candidates.filter((item) => item.score === maxScore).map((item) => item.linkPath)
  );
  const activeClassAttr = header.getAttribute("data-bx-active-classes") || "";
  const activeClasses = activeClassAttr.split(/\s+/).filter(Boolean);
  const finalActiveClasses = activeClasses.length
    ? activeClasses
    : ["bg-white/10", "text-white/90"];

  candidates.forEach((item) => {
    if (!activePaths.has(item.linkPath)) return;
    finalActiveClasses.forEach((cls) => item.link.classList.add(cls));
    const dropdown = item.link.closest("[data-bx-dropdown]");
    if (dropdown) {
      const trigger = dropdown.querySelector("[data-bx-dropdown-trigger]");
      if (trigger) {
        finalActiveClasses.forEach((cls) => trigger.classList.add(cls));
      }
    }
  });
}

function startHeaderAlertAutoRefresh() {
  if (headerAlertIntervalId) return;
  headerAlertIntervalId = setInterval(() => {
    if (document.hidden) return;
    cargarAlertasHeader(true);
  }, HEADER_ALERTA_REFRESH_MS);
}

async function cargarAlertasHeader(forceRefresh = false) {
  const list = document.getElementById("lista-alertas-container");
  const badge = document.getElementById("badge-total-alertas");
  if (!list || !badge) return;

  try {
    const { productos = [], alertas = [] } = await obtenerAlertasBajoStock(forceRefresh);
    headerProductosMap.clear();
    productos.forEach((p) => {
      if (p?.id != null) {
        headerProductosMap.set(String(p.id), p);
      }
    });
    const mostrarAlertas = Array.isArray(alertas) ? alertas : [];

    if (!mostrarAlertas.length) {
      badge.style.display = "none";
      list.innerHTML = '<li class="rounded-xl border border-dashed border-slate-200 px-4 py-3 text-center text-sm text-slate-500">No hay stock bajo</li>';
      return;
    }

    badge.innerText = alertas.length;
    badge.style.display = "block";

    const items = mostrarAlertas.slice(0, MAX_ALERTAS_HEADER).map((a) => `
      <li>
        <button type="button"
          class="flex w-full items-start gap-3 rounded-xl border border-slate-200 bg-white px-3 py-3 text-left text-sm text-slate-700 shadow-sm transition hover:border-blue-200 hover:bg-blue-50/60 focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-blue-400"
          data-product-id="${bxEscAttr(a.id)}">
          <span class="flex h-9 w-9 items-center justify-center rounded-full bg-rose-100 text-rose-600">
            <svg class="h-4 w-4" viewBox="0 0 20 20" fill="currentColor" aria-hidden="true">
              <path fill-rule="evenodd"
                d="M8.257 3.099c.765-1.36 2.721-1.36 3.486 0l6.516 11.59c.75 1.334-.213 2.99-1.742 2.99H3.483c-1.529 0-2.492-1.656-1.742-2.99L8.257 3.1zM11 14a1 1 0 1 1-2 0 1 1 0 0 1 2 0zm-.25-6.75a.75.75 0 0 0-1.5 0v4a.75.75 0 0 0 1.5 0v-4z"
                clip-rule="evenodd" />
            </svg>
          </span>
          <span class="min-w-0 flex-1">
            <span class="block max-w-[12rem] truncate font-semibold text-slate-900">${bxEsc(a.nombre)}</span>
            <span class="block text-xs text-slate-500">SKU: ${bxEsc(a.codigo)}</span>
            ${a.almacenes.map((alm) => `
              <span class="block text-xs font-semibold ${alm.bajo ? "text-rose-600" : "text-slate-500"}">
                ${bxEsc(alm.label)}: ${bxFmtStock(alm.stock)} unidades
              </span>
            `).join("")}
          </span>
        </button>
      </li>
    `).join("");

    const extra = mostrarAlertas.length > MAX_ALERTAS_HEADER
      ? `<li class="rounded-xl border border-slate-200 bg-slate-50 px-3 py-2 text-center text-xs font-semibold text-slate-500">+ ${mostrarAlertas.length - MAX_ALERTAS_HEADER} más...</li>`
      : "";

    list.innerHTML = items + extra;
    bindAlertasHeader(list);
  } catch (error) {
    badge.style.display = "none";
    list.innerHTML = '<li class="rounded-xl border border-rose-200 bg-rose-50 px-4 py-3 text-center text-sm text-rose-600">No se pudieron cargar alertas</li>';
    console.error("Error cargando alertas de stock:", error);
  }
}

function bloquearArrastrarModal() {
    const modals = document.querySelectorAll(".modal");
    modals.forEach(modal => {
        modal.addEventListener("touchmove", event => {
            if (event.target.closest(".modal-content")) {
                event.stopPropagation();
            }
        }, { passive: false });
        const header = modal.querySelector(".modal-header");
        if (header) {
            header.addEventListener("touchmove", event => {
                event.preventDefault();
            }, { passive: false });
        }
    });
}

document.addEventListener("DOMContentLoaded", bloquearArrastrarModal);

function construirAlertasBajoStock(productos, almacenesConfig = DEFAULT_ALMACENES_HEADER) {
  return productos.map((p) => {
    if (p?.id == null) return null;
    const almacenes = almacenesConfig.map((alm) => {
      const stock = bxToNumber(p[alm.key]);
      return { label: alm.label, stock, bajo: stock < UMBRAL_STOCK_ALERTA };
    });
    const tieneBajoStock = almacenes.some((alm) => alm.bajo);
    if (!tieneBajoStock) return null;
    return {
      id: p.id,
      nombre: p.nombre || p.producto || "-",
      codigo: p.codigoInventario || p.codInventario || "-",
      almacenes,
    };
  }).filter(Boolean);
}

async function fetchInventarioProductos() {
  if (window.http?.get) {
    const res = await window.http.get("/api/inventario/productos");
    return res.data;
  }

  const response = await authFetch("/api/inventario/productos", {
    method: "GET",
    credentials: "include",
    headers: { "X-Requested-With": "XMLHttpRequest" },
  });

  if (response.redirected || response.url.includes("/login")) {
    if (window.AuthGuard) {
      AuthGuard.forceLogout();
      AuthGuard.redirectLogin();
    } else {
      window.location.href = LOGIN_URL;
    }
    return null;
  }

  if (response.status === 401 || response.status === 403) {
    return null;
  }

  if (!response.ok) {
    throw new Error("No se pudo cargar el inventario");
  }

  return response.json();
}

async function obtenerAlmacenesActivosHeader(forceRefresh = false) {
  if (headerAlmacenesConfig && !forceRefresh) return headerAlmacenesConfig;
  try {
    const listado = await obtenerAlmacenesGlobales(forceRefresh);
    const activos = listado
      .filter(a => normalizeEstado(a?.estado) === "activo")
      .map(a => ({
        numero: a.numero || a.id,
        nombre: a.nombre || a.descripcion || `Almacén ${a.numero || ""}`.trim(),
      }))
      .filter(a => a.numero != null);
    if (activos.length) {
      activos.sort((a, b) => Number(a.numero) - Number(b.numero));
      headerAlmacenesConfig = activos.map(a => ({
        key: `stockAlmacen${a.numero}`,
        label: a.nombre || `Almacén ${a.numero}`,
      }));
      return headerAlmacenesConfig;
    }
  } catch (err) {
    console.warn("No se pudo obtener la lista de almacenes activos para notificaciones", err);
  }
  headerAlmacenesConfig = DEFAULT_ALMACENES_HEADER;
  return headerAlmacenesConfig;
}

function normalizeEstado(value) {
  return (value || "").toString().trim().toLowerCase();
}

function bxToNumber(value) {
  const n = Number(value);
  return Number.isNaN(n) ? 0 : n;
}

function bxFmtStock(value) {
  const n = Number(value);
  return Number.isNaN(n) ? "-" : n.toLocaleString("es-PE");
}

function bxEsc(value) {
  const str = value == null ? "" : String(value);
  return str
    .replace(/&/g, "&amp;")
    .replace(/</g, "&lt;")
    .replace(/>/g, "&gt;")
    .replace(/\"/g, "&quot;")
    .replace(/'/g, "&#39;");
}

function bxEscAttr(value) {
  const str = value == null ? "" : String(value);
  return str.replace(/&/g, "&amp;").replace(/"/g, "&quot;").replace(/'/g, "&#39;");
}

function bxManejarClickAlerta(event) {
  const btn = event.target?.closest?.("[data-product-id]");
  if (!btn) return;
  const id = btn.dataset.productId;
  abrirMovimientoRapido(id);
}

function bindAlertasHeader(list) {
  if (!list || list.dataset.boundAlerts === "true") return;
  list.dataset.boundAlerts = "true";
  list.addEventListener("click", bxManejarClickAlerta);
}

function initMovimientoRapido() {
  const modalEl = document.getElementById("bxMovimientoModal");
  if (!modalEl || !window.bootstrap?.Modal) return;
  movimientoRapidoModal = new bootstrap.Modal(modalEl);

  const tipoSelect = document.getElementById("bxMovTipoSelect");
  const guardarBtn = document.getElementById("bxMovGuardarBtn");
  const ingresoAlmacen = document.getElementById("bxIngresoAlmacenSelect");
  const ingresoCantidad = document.getElementById("bxIngresoCantidad");
  const ingresoDetalleSelect = document.getElementById("bxIngresoDetalleSelect");
  const ingresoDetalleInput = document.getElementById("bxIngresoDetalleInput");
  const trasladoOrigen = document.getElementById("bxTrasladoOrigenSelect");
  const trasladoCantidad = document.getElementById("bxTrasladoCantidad");
  const trasladoDetalleSelect = document.getElementById("bxTrasladoDetalleSelect");
  const trasladoDetalleInput = document.getElementById("bxTrasladoDetalleInput");
  const ajusteAlmacen = document.getElementById("bxAjusteAlmacenSelect");
  const ajusteStockNuevo = document.getElementById("bxAjusteStockNuevo");
  const ajusteDetalleSelect = document.getElementById("bxAjusteDetalleSelect");
  const ajusteDetalleInput = document.getElementById("bxAjusteDetalleInput");

  tipoSelect?.addEventListener("change", () => {
    toggleSeccionMovimiento(tipoSelect.value);
    actualizarEstadoMovimiento();
  });
  ingresoAlmacen?.addEventListener("change", () => {
    actualizarIngresoStocks();
    actualizarEstadoMovimiento();
  });
  ingresoCantidad?.addEventListener("input", () => {
    actualizarIngresoStocks();
    actualizarEstadoMovimiento();
  });
  ingresoDetalleSelect?.addEventListener("change", () => {
    bxManejarDetalleOpcional(ingresoDetalleSelect, ingresoDetalleInput);
    actualizarEstadoMovimiento();
  });
  ingresoDetalleInput?.addEventListener("input", actualizarEstadoMovimiento);

  trasladoOrigen?.addEventListener("change", () => {
    actualizarTrasladoStocks();
    actualizarEstadoMovimiento();
  });
  trasladoCantidad?.addEventListener("input", () => {
    actualizarTrasladoStocks();
    actualizarEstadoMovimiento();
  });
  trasladoDetalleSelect?.addEventListener("change", () => {
    bxManejarDetalleOpcional(trasladoDetalleSelect, trasladoDetalleInput);
    actualizarEstadoMovimiento();
  });
  trasladoDetalleInput?.addEventListener("input", actualizarEstadoMovimiento);

  ajusteAlmacen?.addEventListener("change", () => {
    actualizarAjusteStock();
    actualizarEstadoMovimiento();
  });
  ajusteStockNuevo?.addEventListener("input", actualizarEstadoMovimiento);
  ajusteDetalleSelect?.addEventListener("change", () => {
    bxManejarDetalleOpcional(ajusteDetalleSelect, ajusteDetalleInput);
    actualizarEstadoMovimiento();
  });
  ajusteDetalleInput?.addEventListener("input", actualizarEstadoMovimiento);

  guardarBtn?.addEventListener("click", guardarMovimientoRapido);
}

function abrirMovimientoRapido(id) {
  if (!movimientoRapidoModal && window.bootstrap?.Modal) {
    initMovimientoRapido();
  }
  const producto = headerProductosMap.get(String(id));
  if (!producto || !movimientoRapidoModal) return;
  productoMovimientoSeleccionado = producto;

  const nombre = document.getElementById("bxMovProductoNombre");
  const codigo = document.getElementById("bxMovProductoCodigo");
  const tipoSelect = document.getElementById("bxMovTipoSelect");
  if (nombre) nombre.value = producto.nombre || "-";
  if (codigo) codigo.value = producto.codigoInventario || producto.codInventario || "-";
  if (tipoSelect) tipoSelect.value = "ingreso";

  resetMovimientoForm();
  toggleSeccionMovimiento("ingreso");
  actualizarIngresoStocks();
  actualizarTrasladoStocks();
  actualizarAjusteStock();
  actualizarEstadoMovimiento();
  movimientoRapidoModal.show();
}

function resetMovimientoForm() {
  const error = document.getElementById("bxMovError");
  if (error) error.textContent = "";

  const ingresoAlmacen = document.getElementById("bxIngresoAlmacenSelect");
  const trasladoOrigen = document.getElementById("bxTrasladoOrigenSelect");
  const trasladoDestino = document.getElementById("bxTrasladoDestinoSelect");
  const ajusteAlmacen = document.getElementById("bxAjusteAlmacenSelect");
  const ingresoCantidad = document.getElementById("bxIngresoCantidad");
  const ingresoDetalleSelect = document.getElementById("bxIngresoDetalleSelect");
  const ingresoDetalleInput = document.getElementById("bxIngresoDetalleInput");
  const trasladoCantidad = document.getElementById("bxTrasladoCantidad");
  const trasladoDetalleSelect = document.getElementById("bxTrasladoDetalleSelect");
  const trasladoDetalleInput = document.getElementById("bxTrasladoDetalleInput");
  const ajusteStockNuevo = document.getElementById("bxAjusteStockNuevo");
  const ajusteDetalleSelect = document.getElementById("bxAjusteDetalleSelect");
  const ajusteDetalleInput = document.getElementById("bxAjusteDetalleInput");

  if (ingresoAlmacen) ingresoAlmacen.value = "1";
  if (trasladoOrigen) trasladoOrigen.value = "1";
  if (trasladoDestino) trasladoDestino.value = "2";
  if (ajusteAlmacen) ajusteAlmacen.value = "1";
  if (ingresoCantidad) ingresoCantidad.value = "";
  if (ingresoDetalleSelect) ingresoDetalleSelect.value = "";
  if (ingresoDetalleInput) {
    ingresoDetalleInput.value = "";
    ingresoDetalleInput.disabled = true;
  }
  if (trasladoCantidad) trasladoCantidad.value = "";
  if (trasladoDetalleSelect) trasladoDetalleSelect.value = "";
  if (trasladoDetalleInput) {
    trasladoDetalleInput.value = "";
    trasladoDetalleInput.disabled = true;
  }
  if (ajusteStockNuevo) ajusteStockNuevo.value = "";
  if (ajusteDetalleSelect) ajusteDetalleSelect.value = "";
  if (ajusteDetalleInput) {
    ajusteDetalleInput.value = "";
    ajusteDetalleInput.disabled = true;
  }
}

function toggleSeccionMovimiento(tipo) {
  const ingreso = document.getElementById("bxMovIngresoSection");
  const traslado = document.getElementById("bxMovTrasladoSection");
  const ajuste = document.getElementById("bxMovAjusteSection");
  if (ingreso) ingreso.classList.toggle("d-none", tipo !== "ingreso");
  if (traslado) traslado.classList.toggle("d-none", tipo !== "traslado");
  if (ajuste) ajuste.classList.toggle("d-none", tipo !== "ajuste");
}

function actualizarIngresoStocks() {
  const almacenSelect = document.getElementById("bxIngresoAlmacenSelect");
  const stockActual = document.getElementById("bxIngresoStockActual");
  const stockFinal = document.getElementById("bxIngresoStockFinal");
  const cantidadInput = document.getElementById("bxIngresoCantidad");
  if (!almacenSelect || !stockActual || !stockFinal || !productoMovimientoSeleccionado) return;
  const almacen = almacenSelect.value === "2" ? "2" : "1";
  const stock = almacen === "2"
    ? Number(productoMovimientoSeleccionado.stockAlmacen2 || 0)
    : Number(productoMovimientoSeleccionado.stockAlmacen1 || 0);
  stockActual.value = bxFmtStock(stock);

  const cantidad = bxParseEntero(cantidadInput?.value, false);
  if (cantidad == null) {
    stockFinal.value = "";
  } else {
    stockFinal.value = bxFmtStock(stock + cantidad);
  }
}

function actualizarTrasladoStocks() {
  const origenSelect = document.getElementById("bxTrasladoOrigenSelect");
  const destinoSelect = document.getElementById("bxTrasladoDestinoSelect");
  const stockOrigen = document.getElementById("bxTrasladoStockOrigen");
  const stockDestino = document.getElementById("bxTrasladoStockDestino");
  const stockFinal = document.getElementById("bxTrasladoStockFinal");
  const cantidadInput = document.getElementById("bxTrasladoCantidad");
  if (!origenSelect || !destinoSelect || !stockOrigen || !stockDestino || !stockFinal || !productoMovimientoSeleccionado) return;

  if (destinoSelect.value === origenSelect.value) {
    destinoSelect.value = origenSelect.value === "1" ? "2" : "1";
  }
  destinoSelect.disabled = true;

  const origen = origenSelect.value === "2" ? "2" : "1";
  const destino = destinoSelect.value === "2" ? "2" : "1";
  const stockOrigenVal = origen === "2"
    ? Number(productoMovimientoSeleccionado.stockAlmacen2 || 0)
    : Number(productoMovimientoSeleccionado.stockAlmacen1 || 0);
  const stockDestinoVal = destino === "2"
    ? Number(productoMovimientoSeleccionado.stockAlmacen2 || 0)
    : Number(productoMovimientoSeleccionado.stockAlmacen1 || 0);

  stockOrigen.value = bxFmtStock(stockOrigenVal);
  stockDestino.value = bxFmtStock(stockDestinoVal);

  const cantidad = bxParseEntero(cantidadInput?.value, false);
  if (cantidad == null) {
    stockFinal.value = "";
  } else {
    stockFinal.value = bxFmtStock(stockDestinoVal + cantidad);
  }
}

function actualizarAjusteStock() {
  const almacenSelect = document.getElementById("bxAjusteAlmacenSelect");
  const stockActual = document.getElementById("bxAjusteStockActual");
  if (!almacenSelect || !stockActual || !productoMovimientoSeleccionado) return;
  const almacen = almacenSelect.value === "2" ? "2" : "1";
  const stock = almacen === "2"
    ? Number(productoMovimientoSeleccionado.stockAlmacen2 || 0)
    : Number(productoMovimientoSeleccionado.stockAlmacen1 || 0);
  stockActual.value = bxFmtStock(stock);
}

function actualizarEstadoMovimiento() {
  const btn = document.getElementById("bxMovGuardarBtn");
  const error = document.getElementById("bxMovError");
  const tipo = document.getElementById("bxMovTipoSelect")?.value || "ingreso";
  let msg = "";

  if (!productoMovimientoSeleccionado) {
    msg = "Selecciona un producto.";
  } else if (tipo === "ingreso") {
    const cantidad = bxParseEntero(document.getElementById("bxIngresoCantidad")?.value, false);
    const detalle = bxObtenerDetalleConOpcional(
      document.getElementById("bxIngresoDetalleSelect"),
      document.getElementById("bxIngresoDetalleInput")
    );
    if (cantidad == null || cantidad <= 0) {
      msg = "Ingresa una cantidad válida.";
    } else if (!detalle) {
      msg = "Selecciona el detalle.";
    }
  } else if (tipo === "traslado") {
    const origen = document.getElementById("bxTrasladoOrigenSelect")?.value === "2" ? "2" : "1";
    const destino = document.getElementById("bxTrasladoDestinoSelect")?.value === "2" ? "2" : "1";
    const cantidad = bxParseEntero(document.getElementById("bxTrasladoCantidad")?.value, false);
    const detalle = bxObtenerDetalleConOpcional(
      document.getElementById("bxTrasladoDetalleSelect"),
      document.getElementById("bxTrasladoDetalleInput")
    );
    if (origen === destino) {
      msg = "Origen y destino deben ser distintos.";
    } else if (cantidad == null || cantidad <= 0) {
      msg = "Ingresa una cantidad válida.";
    } else {
      const stockOrigen = origen === "2"
        ? Number(productoMovimientoSeleccionado.stockAlmacen2 || 0)
        : Number(productoMovimientoSeleccionado.stockAlmacen1 || 0);
      if (cantidad > stockOrigen) {
        msg = "No hay stock suficiente en el origen.";
      } else if (!detalle) {
        msg = "Selecciona el detalle.";
      }
    }
  } else {
    const almacen = document.getElementById("bxAjusteAlmacenSelect")?.value === "2" ? "2" : "1";
    const stockActual = almacen === "2"
      ? Number(productoMovimientoSeleccionado.stockAlmacen2 || 0)
      : Number(productoMovimientoSeleccionado.stockAlmacen1 || 0);
    const nuevoStockRaw = document.getElementById("bxAjusteStockNuevo")?.value ?? "";
    const nuevoStock = nuevoStockRaw === "" ? null : bxParseEntero(nuevoStockRaw, true);
    const detalle = bxObtenerDetalleConOpcional(
      document.getElementById("bxAjusteDetalleSelect"),
      document.getElementById("bxAjusteDetalleInput")
    );
    if (nuevoStock == null || nuevoStock < 0) {
      msg = "Ingresa un stock válido.";
    } else if (Number.isFinite(stockActual) && nuevoStock === stockActual) {
      msg = "El stock nuevo debe ser distinto.";
    } else if (!detalle) {
      msg = "Selecciona el detalle.";
    }
  }

  if (error) error.textContent = msg;
  if (btn) btn.disabled = !!msg;
}

async function guardarMovimientoRapido() {
  const tipo = document.getElementById("bxMovTipoSelect")?.value || "ingreso";
  if (!productoMovimientoSeleccionado) return;
  actualizarEstadoMovimiento();
  const error = document.getElementById("bxMovError");
  if (error?.textContent) return;

  try {
    if (tipo === "ingreso") {
      await bxRegistrarMovimientoStock(buildPayloadIngreso());
      showToast("Ingreso registrado.", 3500, "success");
    } else if (tipo === "traslado") {
      await registrarMovimientoTraslado();
      showToast("Traslado registrado.", 3500, "success");
    } else {
      await registrarMovimientoAjuste();
      showToast("Ajuste registrado.", 3500, "success");
    }
    movimientoRapidoModal?.hide();
    await cargarAlertasHeader(true);
  } catch (e) {
    if (error) error.textContent = "No se pudo guardar el movimiento.";
  }
}

function buildPayloadIngreso() {
  const almacen = document.getElementById("bxIngresoAlmacenSelect")?.value === "2" ? 2 : 1;
  const cantidad = bxParseEntero(document.getElementById("bxIngresoCantidad")?.value, false);
  const detalle = bxObtenerDetalleConOpcional(
    document.getElementById("bxIngresoDetalleSelect"),
    document.getElementById("bxIngresoDetalleInput")
  );
  return {
    productoId: productoMovimientoSeleccionado.id,
    almacenId: almacen,
    cantidad,
    tipoMovimientoId: 4,
    motivo: detalle,
    detalle: `Ingreso al almacén ${almacen} - ${detalle}`,
    salida: false,
  };
}

async function registrarMovimientoTraslado() {
  const origen = document.getElementById("bxTrasladoOrigenSelect")?.value === "2" ? 2 : 1;
  const destino = document.getElementById("bxTrasladoDestinoSelect")?.value === "2" ? 2 : 1;
  const cantidad = bxParseEntero(document.getElementById("bxTrasladoCantidad")?.value, false);
  const detalle = bxObtenerDetalleConOpcional(
    document.getElementById("bxTrasladoDetalleSelect"),
    document.getElementById("bxTrasladoDetalleInput")
  );
  await bxRegistrarTrasladoStock({
    productoId: productoMovimientoSeleccionado.id,
    almacenOrigenId: origen,
    almacenDestinoId: destino,
    cantidad,
    detalle,
  });
}

async function registrarMovimientoAjuste() {
  const almacen = document.getElementById("bxAjusteAlmacenSelect")?.value === "2" ? 2 : 1;
  const nuevoStock = bxParseEntero(document.getElementById("bxAjusteStockNuevo")?.value, true);
  const detalle = bxObtenerDetalleConOpcional(
    document.getElementById("bxAjusteDetalleSelect"),
    document.getElementById("bxAjusteDetalleInput")
  );
  const stockActual = almacen === 2
    ? Number(productoMovimientoSeleccionado.stockAlmacen2 || 0)
    : Number(productoMovimientoSeleccionado.stockAlmacen1 || 0);
  const delta = nuevoStock - stockActual;
  if (!delta) return;
  await bxRegistrarMovimientoStock({
    productoId: productoMovimientoSeleccionado.id,
    almacenId: almacen,
    cantidad: Math.abs(delta),
    tipoMovimientoId: 2,
    motivo: detalle,
    detalle: `Ajuste de stock - ${detalle}`,
    salida: delta < 0,
  });
}

function bxRegistrarMovimientoStock(payload) {
  if (window.http?.post) {
    return window.http.post("/api/movimientos", payload);
  }
  return authFetch("/api/movimientos", {
    method: "POST",
    credentials: "include",
    headers: {
      "Content-Type": "application/json",
      "X-Requested-With": "XMLHttpRequest",
    },
    body: JSON.stringify(payload),
  }).then((res) => {
    if (!res.ok) throw new Error("Error al guardar movimiento");
    return res.json();
  });
}

function bxRegistrarTrasladoStock(payload) {
  if (window.http?.post) {
    return window.http.post("/api/stock/traslados", payload);
  }
  return authFetch("/api/stock/traslados", {
    method: "POST",
    credentials: "include",
    headers: {
      "Content-Type": "application/json",
      "X-Requested-With": "XMLHttpRequest",
    },
    body: JSON.stringify(payload),
  }).then((res) => {
    if (!res.ok) throw new Error("Error al registrar traslado");
    return res.json();
  });
}

function bxObtenerDetalleConOpcional(select, input) {
  if (!select || !input) return null;
  const val = select.value;
  if (!val) return null;
  if (val === "otro") {
    const texto = (input.value || "").trim();
    return texto || null;
  }
  return select.options[select.selectedIndex]?.text || val;
}

function bxManejarDetalleOpcional(select, input) {
  if (!select || !input) return;
  if (select.value === "otro") {
    input.disabled = false;
    input.value = "";
    input.placeholder = "Escribe otro detalle";
    input.focus();
  } else if (select.value) {
    input.disabled = true;
    input.value = select.options[select.selectedIndex]?.text || select.value;
    input.placeholder = "Escribe otro detalle";
  } else {
    input.disabled = true;
    input.value = "";
    input.placeholder = "Escribe otro detalle";
  }
}

function bxParseEntero(valor, permitirCero) {
  if (valor === null || valor === undefined || valor === "") return permitirCero ? 0 : null;
  const n = Number(valor);
  if (!Number.isInteger(n)) return null;
  if (permitirCero) {
    return n >= 0 ? n : null;
  }
  return n > 0 ? n : null;
}

const BX_TOAST_MIN_DURATION = 6000;
let bxToastActive = null;
let bxToastHideTimer = null;

function normalizeToastDuration(duration) {
  const parsed = Number(duration);
  if (!Number.isFinite(parsed) || parsed <= 0) {
    return BX_TOAST_MIN_DURATION;
  }
  return Math.max(parsed, BX_TOAST_MIN_DURATION);
}

function applyToastType(toast, toastType) {
  if (!toast) return;
  toast.classList.remove("bx-toast-success", "bx-toast-warning", "bx-toast-info", "bx-toast-danger");
  toast.classList.add(`bx-toast-${toastType}`);
}

function scheduleToastHide(toast, duration) {
  if (bxToastHideTimer) {
    clearTimeout(bxToastHideTimer);
  }
  bxToastHideTimer = setTimeout(() => {
    toast.classList.remove("show");
    setTimeout(() => {
      toast.remove();
      if (bxToastActive === toast) {
        bxToastActive = null;
      }
    }, 300);
  }, duration);
}

function showToast(message, duration, type) {
  ensureToastStyles();
  const safeDuration = normalizeToastDuration(duration);
  const toastType = (type || "danger").toLowerCase();

  if (bxToastActive) {
    bxToastActive.textContent = message;
    applyToastType(bxToastActive, toastType);
    scheduleToastHide(bxToastActive, safeDuration);
    return;
  }

  const toast = document.createElement("div");
  toast.className = `bx-toast bx-toast-${toastType}`;
  toast.textContent = message;
  document.body.appendChild(toast);
  bxToastActive = toast;

  setTimeout(() => toast.classList.add("show"), 10);
  scheduleToastHide(toast, safeDuration);
}

function ensureToastStyles() {
  if (document.getElementById("bx-toast-style")) return;
  const style = document.createElement("style");
  style.id = "bx-toast-style";
  style.textContent = `
    .bx-toast {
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
    .bx-toast.bx-toast-success {
      background: rgba(21, 128, 61, 0.93);
    }
    .bx-toast.bx-toast-warning {
      background: rgba(255, 193, 7, 0.93);
      color: #222;
    }
    .bx-toast.bx-toast-info {
      background: rgba(13, 202, 240, 0.93);
      color: #111;
    }
    .bx-toast.show {
      opacity: 1;
      transform: translate(-50%, -50%);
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
    doLogout();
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

function doLogout() {
  if (window.AuthGuard?.logout) {
    AuthGuard.logout();
    return;
  }
  fetch("/api/auth/logout", {
    method: "POST",
    credentials: "include",
  })
    .catch(() => {})
    .finally(() => {
      sessionStorage.removeItem("bxLayoutCache");
      sessionStorage.removeItem("flashMessage");
      sessionStorage.removeItem("AUTH_TOKEN");
      localStorage.removeItem("bxLayoutCache");
      localStorage.removeItem("AUTH_TOKEN");
      window.location.href = LOGIN_URL;
    });
}

(function initPrimaryEnterHandler() {
  if (window.__bxPrimaryEnterBound) return;
  window.__bxPrimaryEnterBound = true;

  function isEditableTarget(target) {
    if (!target) return false;
    const tag = target.tagName ? target.tagName.toUpperCase() : "";
    return tag === "TEXTAREA" || target.isContentEditable;
  }

  function isVisible(el) {
    if (!el || el.disabled) return false;
    return Boolean(el.offsetWidth || el.offsetHeight || el.getClientRects().length);
  }

  function findFirstVisible(container, selector) {
    if (!container || !selector) return null;
    const list = container.querySelectorAll(selector);
    for (const el of list) {
      if (isVisible(el)) return el;
    }
    return null;
  }

  function findTopModal() {
    const modals = Array.from(document.querySelectorAll(".modal.show"));
    return modals.length ? modals[modals.length - 1] : null;
  }

  function resolvePrimaryButton(scope, modal) {
    const primary = findFirstVisible(scope, ".btn-primary-action, [data-primary='true']");
    if (primary) return primary;
    if (modal) {
      const modalPrimary = findFirstVisible(modal, ".modal-footer .btn.btn-primary:not([data-bs-dismiss])");
      if (modalPrimary) return modalPrimary;
    }
    const form = scope && scope.tagName === "FORM" ? scope : scope?.closest?.("form");
    const submit = form ? findFirstVisible(form, "button[type='submit'], input[type='submit']") : null;
    if (submit) return submit;
    return findFirstVisible(scope, ".btn.btn-primary:not([data-bs-dismiss])");
  }

  document.addEventListener("keydown", (event) => {
    if (event.key !== "Enter" || event.repeat || event.isComposing) return;
    const target = event.target;
    if (isEditableTarget(target) && !(event.ctrlKey || event.metaKey)) {
      return;
    }
    const modal = findTopModal();
    const scope = modal || target?.closest?.("form") || document;
    const primary = resolvePrimaryButton(scope, modal);
    if (!primary) return;
    event.preventDefault();
    event.stopPropagation();
    primary.focus();
    primary.click();
  }, true);
})();
