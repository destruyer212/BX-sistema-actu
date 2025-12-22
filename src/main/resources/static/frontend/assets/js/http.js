/**
 * Cliente HTTP centralizado con Axios (CDN).
 * Maneja 401/403 de forma consistente con toasts y redirección controlada.
 */
(function setupHttpClient() {
    const AXIOS_CDN = "https://cdn.jsdelivr.net/npm/axios@1.6.8/dist/axios.min.js";
    let lastAuthToast = { status: null, ts: 0 };

    function notify(msg) {
        if (typeof window.showToast === "function") {
            window.showToast(msg, 4000);
        } else {
            alert(msg);
        }
    }

    function shouldNotify(status) {
        const now = Date.now();
        if (lastAuthToast.status === status && now - lastAuthToast.ts < 3000) {
            return false;
        }
        lastAuthToast = { status, ts: now };
        return true;
    }

    function loadAxiosIfNeeded() {
        if (window.axios) return Promise.resolve();
        return new Promise((resolve, reject) => {
            const script = document.createElement("script");
            script.src = AXIOS_CDN;
            script.async = false; // mantener orden
            script.onload = resolve;
            script.onerror = () => reject(new Error("No se pudo cargar Axios"));
            document.head.appendChild(script);
        });
    }

    const readyPromise = loadAxiosIfNeeded().then(() => {
        const http = axios.create({
            baseURL: "/",
            withCredentials: true,
            headers: { "X-Requested-With": "XMLHttpRequest" }
        });

        http.interceptors.response.use(
            (response) => response,
            (error) => {
                const status = error?.response?.status;
                if (status === 401) {
                    if (shouldNotify(401)) {
                        notify("Tu sesión ha expirado. Inicia sesión nuevamente.");
                    }
                    try {
                        sessionStorage.clear();
                        localStorage.removeItem("AUTH_TOKEN");
                    } catch (_) {
                        // ignorar
                    }
                    setTimeout(() => window.location.href = `${window.location.origin}/login`, 200);
                } else if (status === 403) {
                    if (shouldNotify(403)) {
                        notify("No tienes permisos para realizar esta acción.");
                    }
                    try {
                        sessionStorage.clear();
                        localStorage.removeItem("AUTH_TOKEN");
                    } catch (_) {
                        // ignorar
                    }
                    setTimeout(() => window.location.href = `${window.location.origin}/login`, 200);
                }
                return Promise.reject(error);
            }
        );

        window.http = http;
        return http;
    }).catch((err) => {
        console.error("Error iniciando cliente HTTP", err);
        return null;
    });

    window.httpReady = readyPromise;
})();
