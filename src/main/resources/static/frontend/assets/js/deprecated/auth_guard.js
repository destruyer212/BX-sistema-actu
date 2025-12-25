(function (global) {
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
