/**
 * Cliente HTTP centralizado con Axios (CDN).
 * Maneja 401/403 de forma consistente con redireccion controlada.
 */
(function setupHttpClient() {
    const AXIOS_CDN = "https://cdn.jsdelivr.net/npm/axios@1.6.8/dist/axios.min.js";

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

    function getAuthToken() {
        if (window.AuthGuard?.getToken) {
            return window.AuthGuard.getToken();
        }
        try {
            return localStorage.getItem("AUTH_TOKEN");
        } catch (_) {
            return null;
        }
    }

    function fallbackLogout() {
        try {
            sessionStorage.removeItem("AUTH_TOKEN");
            localStorage.removeItem("AUTH_TOKEN");
        } catch (_) {
            // ignore
        }
        window.location.href = `${window.location.origin}/login`;
    }

    const readyPromise = loadAxiosIfNeeded().then(() => {
        const http = axios.create({
            baseURL: "/",
            withCredentials: true,
            headers: { "X-Requested-With": "XMLHttpRequest" }
        });

        http.interceptors.request.use((config) => {
            const token = getAuthToken();
            if (token && !config.headers?.Authorization) {
                config.headers = config.headers || {};
                config.headers.Authorization = `Bearer ${token}`;
            }
            return config;
        });

        http.interceptors.response.use(
            (response) => response,
            (error) => {
                const status = error?.response?.status;
                if (status === 401 || status === 403) {
                    if (window.AuthGuard?.handleAuthError) {
                        window.AuthGuard.handleAuthError(error.response);
                    } else {
                        fallbackLogout();
                    }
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
