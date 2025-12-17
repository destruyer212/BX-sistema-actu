/**
 * Cliente HTTP centralizado con Axios (CDN).
 * Configura credenciales, cabeceras y manejo de 401 para redirigir al login.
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
                    try {
                        sessionStorage.setItem("flashMessage", "Tu sesión expiró. Ingresa nuevamente.");
                    } catch (_) {
                        // ignorar
                    }
                    window.location.href = "/login";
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
