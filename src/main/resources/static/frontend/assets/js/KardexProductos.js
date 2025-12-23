let movimientos = [];
let movimientosCache = null;
const CACHE_TTL_MS = 60000; // 1 minute
let filtros = { texto: "", almacenId: "", fechaInicio: null, fechaFin: null, tipo: "" };
let filtroTimer = null;
let modalComprobantes;
let modalAprobar;
let modalCancelar;
let movimientoSeleccionadoId = null;
const API_MOVIMIENTOS = "/api/movimientos";
const API_INVENTARIOS_PENDIENTES = "/api/inventarios/pendientes";
const API_INVENTARIOS_CONFIRMAR = "/api/inventarios/confirmar";
const INVENTARIO_POLL_INTERVAL_MS = 800;
let stockEventSourceKardex = null;
let stockEventRetryKardex = 2000;
let pendingKardexRefresh = false;
const comprobantesCacheKardex = new Map(); // cache por movimiento
let highlightMovimientoId = null;
let comprobantesActualesKardex = [];
let inventarioModal;
let inventarioPendientes = [];
let inventarioJobState = { jobId: null, total: 0, done: 0, running: false, dias: 3, poller: null };

document.addEventListener("DOMContentLoaded", async () => {
    if (window.httpReady) {
        await window.httpReady;
    }
    modalComprobantes = new bootstrap.Modal(document.getElementById("comprobantesModal"));
    modalAprobar = new bootstrap.Modal(document.getElementById("aprobarModal"));
    modalCancelar = new bootstrap.Modal(document.getElementById("cancelarModal"));
    inventarioModal = new bootstrap.Modal(document.getElementById("inventariosPendientesModal"));
    const btnImprimir = document.getElementById("btnImprimirComprobantesKardex");
    btnImprimir?.addEventListener("click", () => imprimirComprobantes(comprobantesActualesKardex));
    inicializarFiltros();
    document.getElementById("btnInventariosPendientes")?.addEventListener("click", abrirInventariosPendientesModal);
    document.getElementById("movimientosTableBody")?.addEventListener("click", handleActionClick);
    await Promise.all([cargarAlmacenes(), cargarMovimientos()]);
    inicializarEventosStockKardex();
    inicializarInventarioModal();
});

function inicializarFiltros() {
    const texto = document.getElementById("filtroTexto");
    const almacen = document.getElementById("filtroAlmacen");
    const fechaInicio = document.getElementById("filtroFechaInicio");
    const fechaFin = document.getElementById("filtroFechaFin");
    const fechaHoy = document.getElementById("filtroFechaHoy");
    const fecha30 = document.getElementById("filtroFecha30");
    const btnLimpiar = document.getElementById("btnLimpiarFiltros");
    const btnExcel = document.getElementById("btnExcel");

    texto?.addEventListener("input", () => {
        filtros.texto = (texto.value || "").trim();
        programarRecarga();
    });
    almacen?.addEventListener("change", () => {
        filtros.almacenId = almacen.value || "";
        cargarMovimientos(true);
    });
    fechaInicio?.addEventListener("change", () => {
        filtros.fechaInicio = fechaInicio.value || null;
        validarRangoFechas();
        cargarMovimientos(true);
    });
    fechaFin?.addEventListener("change", () => {
        filtros.fechaFin = fechaFin.value || null;
        validarRangoFechas();
        cargarMovimientos(true);
    });
    fechaHoy?.addEventListener("click", () => setRangoRapidoFecha("hoy"));
    fecha30?.addEventListener("click", () => setRangoRapidoFecha("30"));
    btnLimpiar?.addEventListener("click", limpiarFiltros);
    btnExcel?.addEventListener("click", exportarExcel);

    document.querySelectorAll(".mov-type-toggle").forEach(btn => {
        btn.addEventListener("click", () => {
            const tipo = btn.dataset.type;
            if (!tipo) return;
            const activar = filtros.tipo !== tipo;
            filtros.tipo = activar ? tipo : "";
            document.querySelectorAll(".mov-type-toggle").forEach(b => b.classList.toggle("active", activar && b === btn));
            renderTabla();
        });
    });

    document.getElementById("btnAprobarConfirmar").addEventListener("click", () => confirmarEstado("aprobar"));
    document.getElementById("btnCancelarConfirmar").addEventListener("click", () => confirmarEstado("cancelar"));

}

function inicializarInventarioModal() {
    const modalEl = document.getElementById("inventariosPendientesModal");
    if (!modalEl) return;
    modalEl.addEventListener("hide.bs.modal", (event) => {
        if (inventarioJobState.running) {
            event.preventDefault();
        }
    });
    document.getElementById("inventarioConfirmarBtn")?.addEventListener("click", iniciarConfirmacionInventarios);
    document.getElementById("inventarioReintentarBtn")?.addEventListener("click", iniciarConfirmacionInventarios);
}

function abrirInventariosPendientesModal() {
    resetInventarioEstado();
    inventarioModal.show();
    cargarInventariosPendientes();
}

function resetInventarioEstado() {
    inventarioPendientes = [];
    inventarioJobState = { jobId: null, total: 0, done: 0, running: false, dias: inventarioJobState.dias || 3, poller: null };
    actualizarProgresoInventario(0, 0);
    mostrarErroresInventario([]);
    setInventarioModalLocked(false);
    document.getElementById("inventarioReintentarBtn").disabled = true;
    document.getElementById("inventarioConfirmarBtn").disabled = false;
}

async function cargarInventariosPendientes() {
    const tbody = document.getElementById("inventarioPendientesBody");
    if (tbody) {
        tbody.innerHTML = '<tr><td colspan="9" class="text-center text-muted py-3">Cargando...</td></tr>';
    }
    try {
        const resp = await window.http.get(API_INVENTARIOS_PENDIENTES, { params: { dias: inventarioJobState.dias } });
        const data = resp?.data || {};
        inventarioPendientes = Array.isArray(data.movimientos) ? data.movimientos : [];
        inventarioJobState.dias = Number(data.diasFiltro || inventarioJobState.dias || 3);
        document.getElementById("inventarioPendientesDias").textContent = inventarioJobState.dias;
        document.getElementById("inventarioPendientesCount").textContent = data.totalPendientes ?? inventarioPendientes.length;
        renderInventariosPendientes();
    } catch (error) {
        if (tbody) {
            tbody.innerHTML = '<tr><td colspan="9" class="text-center text-danger py-3">No se pudieron cargar los inventarios pendientes.</td></tr>';
        }
        mostrarToast("No se pudo cargar inventarios pendientes.", "danger");
    }
}

function renderInventariosPendientes() {
    const tbody = document.getElementById("inventarioPendientesBody");
    if (!tbody) return;
    if (!inventarioPendientes.length) {
        tbody.innerHTML = '<tr><td colspan="9" class="text-center text-muted py-3">Sin inventarios pendientes.</td></tr>';
        if (!inventarioJobState.running) {
            document.getElementById("inventarioConfirmarBtn").disabled = true;
        }
        return;
    }
    const filas = [];
    inventarioPendientes.forEach((mov) => {
        const detalles = Array.isArray(mov.detalle) ? mov.detalle : [];
        detalles.forEach((det) => {
            filas.push(`
                <tr>
                    <td>${fmtFechaHora(mov.fechaCreacion)}</td>
                    <td>${esc(mov.usuario || "-")}</td>
                    <td>${esc(mov.almacen || "-")}</td>
                    <td>${esc(det.sku || "-")}</td>
                    <td>${esc(det.nombre || "-")}</td>
                    <td class="text-end">${fmtNumero(det.stockAnterior)}</td>
                    <td class="text-end">${fmtNumero(det.stockContado)}</td>
                    <td class="text-end">${fmtNumero(det.diferencia)}</td>
                    <td>${renderEstadoDetalle(det.estadoDetalle)}</td>
                </tr>
            `);
        });
    });
    tbody.innerHTML = filas.join("");
    if (!inventarioJobState.running) {
        document.getElementById("inventarioConfirmarBtn").disabled = false;
    }
}

function renderEstadoDetalle(estado) {
    if (!estado) return "<span class=\"badge bg-secondary\">-</span>";
    const value = estado.toString().toUpperCase();
    if (value === "APROBADO") return "<span class=\"badge bg-success\">Aprobado</span>";
    if (value === "PENDIENTE") return "<span class=\"badge bg-warning text-dark\">Pendiente</span>";
    if (value === "ERROR") return "<span class=\"badge bg-danger\">Error</span>";
    return `<span class="badge bg-secondary">${esc(estado)}</span>`;
}

async function iniciarConfirmacionInventarios() {
    if (inventarioJobState.running) return;
    setInventarioModalLocked(true);
    document.getElementById("inventarioReintentarBtn").disabled = true;
    document.getElementById("inventarioConfirmarBtn").disabled = true;
    mostrarErroresInventario([]);
    actualizarProgresoInventario(0, 0);
    try {
        const resp = await window.http.post(API_INVENTARIOS_CONFIRMAR, { dias: inventarioJobState.dias });
        const data = resp?.data || {};
        inventarioJobState.jobId = data.jobId;
        inventarioJobState.total = data.total || 0;
        inventarioJobState.done = 0;
        inventarioJobState.running = true;
        iniciarPollingInventario();
    } catch (error) {
        setInventarioModalLocked(false);
        document.getElementById("inventarioConfirmarBtn").disabled = false;
        mostrarToast("No se pudo iniciar la confirmacion de inventarios.", "danger");
    }
}

function iniciarPollingInventario() {
    detenerPollingInventario();
    inventarioJobState.poller = setInterval(async () => {
        try {
            const resp = await window.http.get(`${API_INVENTARIOS_CONFIRMAR}/${inventarioJobState.jobId}/progreso`);
            const data = resp?.data || {};
            inventarioJobState.total = data.total != null ? data.total : inventarioJobState.total;
            inventarioJobState.done = data.done != null ? data.done : 0;
            actualizarProgresoInventario(inventarioJobState.done, inventarioJobState.total);

            if (data.estado === "DONE") {
                finalizarConfirmacionInventario(true, []);
            } else if (data.estado === "ERROR") {
                finalizarConfirmacionInventario(false, data.errores || []);
            }
        } catch (error) {
            finalizarConfirmacionInventario(false, [{ mensaje: "Error consultando progreso." }]);
        }
    }, INVENTARIO_POLL_INTERVAL_MS);
}

function detenerPollingInventario() {
    if (inventarioJobState.poller) {
        clearInterval(inventarioJobState.poller);
        inventarioJobState.poller = null;
    }
}

function finalizarConfirmacionInventario(exitoso, errores) {
    if (!inventarioJobState.running) return;
    inventarioJobState.running = false;
    detenerPollingInventario();
    setInventarioModalLocked(false);
    document.getElementById("inventarioConfirmarBtn").disabled = false;
    if (exitoso) {
        mostrarToast("Inventarios aprobados correctamente.", "success");
        cargarInventariosPendientes();
    } else {
        mostrarErroresInventario(errores);
        document.getElementById("inventarioReintentarBtn").disabled = false;
    }
}

function actualizarProgresoInventario(done, total) {
    const bar = document.getElementById("inventarioProgresoBar");
    const text = document.getElementById("inventarioProgresoText");
    const safeTotal = total || 0;
    const safeDone = done || 0;
    if (bar) {
        const percent = safeTotal > 0 ? Math.min(100, Math.round((safeDone / safeTotal) * 100)) : 0;
        bar.style.width = `${percent}%`;
    }
    if (text) {
        text.textContent = `${safeDone}/${safeTotal} aprobados`;
    }
}

function mostrarErroresInventario(errores) {
    const box = document.getElementById("inventarioPendientesError");
    if (!box) return;
    if (!errores || !errores.length) {
        box.classList.add("d-none");
        box.innerHTML = "";
        return;
    }
    const lista = errores.map((err) => {
        const nombre = err.producto || err.productoId || "item";
        const mensaje = err.mensaje || err.message || "Error";
        return `<li>Fallo en ${esc(nombre)}: ${esc(mensaje)}</li>`;
    }).join("");
    box.innerHTML = `<strong>Falló la confirmación:</strong><ul class="mb-0">${lista}</ul>`;
    box.classList.remove("d-none");
}

function setInventarioModalLocked(lock) {
    const modalEl = document.getElementById("inventariosPendientesModal");
    const closeBtn = document.getElementById("inventariosPendientesCloseBtn");
    if (modalEl) {
        modalEl.classList.toggle("inventario-modal-locked", lock);
    }
    if (closeBtn) {
        closeBtn.disabled = lock;
    }
}

function programarRecarga() {
    if (filtroTimer) {
        clearTimeout(filtroTimer);
    }
    filtroTimer = setTimeout(() => cargarMovimientos(), 350);
}

async function cargarMovimientos(force) {
    const tbody = document.getElementById("movimientosTableBody");
    if (tbody) {
        tbody.innerHTML = '<tr><td colspan="9" class="text-center text-muted py-4">Cargando movimientos...</td></tr>';
    }
    const params = {};
    if (filtros.texto) params.texto = filtros.texto;
    if (filtros.almacenId) params.almacenId = filtros.almacenId;
    if (filtros.fechaInicio) params.fechaInicio = filtros.fechaInicio;
    if (filtros.fechaFin) params.fechaFin = filtros.fechaFin;
    const cacheKey = JSON.stringify(params);

    try {
        if (!force) {
            const cached = movimientosCache;
            if (cached && Date.now() - cached.timestamp < CACHE_TTL_MS && cached.key === cacheKey) {
                movimientos = cached.data;
                renderTabla();
                return;
            }
        }
        const respuesta = await window.http.get(API_MOVIMIENTOS, { params });
        movimientos = Array.isArray(respuesta.data) ? respuesta.data : (respuesta.data?.content || []);
        movimientosCache = { data: movimientos.slice(), timestamp: Date.now(), key: cacheKey };
        renderTabla();
    } catch (error) {
        console.error("Error al cargar movimientos", error);
        if (tbody) {
            tbody.innerHTML = '<tr><td colspan="9" class="text-center text-danger py-4">No se pudieron cargar los movimientos.</td></tr>';
        }
    }
}

function renderTabla() {
    const tbody = document.getElementById("movimientosTableBody");
    if (!tbody) return;
    const lista = ordenarMovimientos(getMovimientosFiltrados());
    if (!lista.length) {
        tbody.innerHTML = '<tr><td colspan="9" class="text-center text-muted py-4">Sin movimientos para los filtros seleccionados.</td></tr>';
        return;
    }

    tbody.innerHTML = lista.map(mov => crearFilaMovimiento(mov)).join("");
}

function getMovimientosFiltrados() {
    return movimientos.filter(mov => {
        if (!filtros.tipo) return true;
        const slug = obtenerSlugTipo(mov.tipoMovimiento);
        return slug === filtros.tipo;
    });
}

function crearFilaMovimiento(mov) {
    const tipoSlug = obtenerSlugTipo(mov.tipoMovimiento);
    const detalles = renderMovimientoDetalle(mov);
    const estadoBadge = renderEstadoBadge(mov.estado);
    const cantidad = mov.cantidad != null ? mov.cantidad.toLocaleString("es-PE") : "-";
    const acciones = renderAcciones(mov);
    const nombreProducto = `
        <div class="fw-semibold">${esc(mov.producto || "-")}</div>
        <div class="small text-muted">${esc(mov.codigoInventario || "-")}</div>
    `;
    const highlightClass = mov.id && mov.id === highlightMovimientoId ? "mov-highlight" : "";
    return `
        <tr class="${highlightClass}">
            <td>${mov.id || "-"}</td>
            <td>${nombreProducto}</td>
            <td>${detalles}</td>
            <td>${esc(mov.almacen || "-")}</td>
            <td>${fmtFecha(mov.fechaMovimiento)}</td>
            <td>${cantidad}</td>
            <td><span class="mov-type-badge ${tipoSlug}">${iconoTipo(tipoSlug)}<span class="mov-type-text"><span class="mov-type-name">${esc(mov.tipoMovimiento || "-")}</span></span></span></td>
            <td>${estadoBadge}</td>
            <td>${acciones}</td>
        </tr>
    `;
}

function renderAcciones(mov) {
    const acciones = [];
    if (mov.estado === "PENDIENTE") {
        acciones.push(`<button class="btn btn-sm btn-success" data-action="aprobar" data-id="${mov.id}"><i class="bi bi-check-lg"></i> Aprobar</button>`);
        acciones.push(`<button class="btn btn-sm btn-warning" data-action="cancelar" data-id="${mov.id}"><i class="bi bi-x-lg"></i> Cancelar</button>`);
    }
    if (esMovimientoCompra(mov)) {
        acciones.push(`<button class="btn btn-sm btn-outline-secondary" data-action="comprobantes" data-id="${mov.id}"><i class="bi bi-card-image"></i> Ver comprobantes</button>`);
    }
    return `<div class="d-flex flex-wrap gap-1">${acciones.join("")}</div>`;
}

function renderMovimientoDetalle(mov) {
    const detalle = mov.detalle || mov.motivo || "-";
    const esTraslado = obtenerSlugTipo(mov.tipoMovimiento).includes("transfer");
    if (!esTraslado) {
        return `<div>${esc(detalle)}</div>`;
    }
    const rol = (mov.direccion || "").toLowerCase() === "salida" ? "ORIGEN" : "DESTINO";
    const rolClass = rol === "ORIGEN" ? "rol-traslado rol-origen" : "rol-traslado rol-destino";
    return `
        <div class="d-flex flex-column">
            <span class="${rolClass}">${rol}</span>
            <span>${esc(detalle)}</span>
        </div>
    `;
}

function renderEstadoBadge(estado) {
    if (!estado) return "<span class=\"badge bg-secondary\">-</span>";
    switch (estado.toUpperCase()) {
        case "PENDIENTE":
            return "<span class=\"badge bg-warning text-dark\">Pendiente</span>";
        case "APROBADO":
            return "<span class=\"badge bg-success\">Aprobado</span>";
        case "CANCELADO":
            return "<span class=\"badge bg-danger\">Cancelado</span>";
        default:
            return `<span class=\"badge bg-secondary\">${esc(estado)}</span>`;
    }
}

function obtenerSlugTipo(tipo) {
    const nombre = (tipo || "").toString().toLowerCase();
    if (nombre.includes("venta")) return "mov-sale";
    if (nombre.includes("traslado") || nombre.includes("transfer")) return "mov-transfer";
    if (nombre.includes("ajuste")) return "mov-adjust";
    if (nombre.includes("inventario")) return "mov-inventory";
    if (nombre.includes("salida") || nombre.includes("egreso")) return "mov-out";
    return "mov-in";
}

function esMovimientoCompra(mov) {
    if (!mov) return false;
    const tipoId = mov.tipoMovimientoId ?? mov.tipoMovimiento?.id;
    if (String(tipoId || "") === "1") return true;
    const nombre = mov.tipoMovimiento?.nombre || mov.tipoMovimiento || "";
    const upper = (nombre || "").toString().trim().toUpperCase();
    return upper === "COMPRA" || upper === "ENTRADA";
}

function iconoTipo(slug) {
    switch (slug) {
        case "mov-sale": return "<i class=\"bi bi-bag-check-fill\"></i> ";
        case "mov-transfer": return "<i class=\"bi bi-arrow-left-right\"></i> ";
        case "mov-adjust": return "<i class=\"bi bi-sliders\"></i> ";
        case "mov-inventory": return "<i class=\"bi bi-clipboard-check-fill\"></i> ";
        case "mov-out": return "<i class=\"bi bi-arrow-up-circle-fill\"></i> ";
        default: return "<i class=\"bi bi-arrow-down-circle-fill\"></i> ";
    }
}

function inicializarEventosStockKardex() {
    if (!window.EventSource) return;
    try {
        stockEventSourceKardex?.close();
    } catch (_) { /* ignore */ }
    const es = new EventSource("/api/stock/events");
    stockEventSourceKardex = es;
    es.onmessage = (ev) => procesarEventoStockKardex(ev.data);
    es.addEventListener("stock-updated", (ev) => procesarEventoStockKardex(ev.data));
    es.onerror = () => {
        es.close();
        setTimeout(inicializarEventosStockKardex, stockEventRetryKardex);
        stockEventRetryKardex = Math.min(stockEventRetryKardex * 2, 30000);
    };
    es.onopen = () => {
        stockEventRetryKardex = 2000;
    };
    ["aprobarModal", "cancelarModal", "comprobantesModal", "inventariosPendientesModal"].forEach(id => {
        const modalEl = document.getElementById(id);
        if (!modalEl) return;
        modalEl.addEventListener("hidden.bs.modal", () => {
            if (pendingKardexRefresh) {
                pendingKardexRefresh = false;
                cargarMovimientos(true);
            }
        });
    });
}

function procesarEventoStockKardex(raw) {
    let data = null;
    try {
        data = typeof raw === "string" ? JSON.parse(raw) : raw;
    } catch (_) {
        // ignore
    }
    if (!data || data.type !== "stock-updated") return;
    const hayModal = ["aprobarModal", "cancelarModal", "comprobantesModal", "inventariosPendientesModal"].some(id => {
        const el = document.getElementById(id);
        return el && el.classList.contains("show");
    });
    if (hayModal) {
        pendingKardexRefresh = true;
        return;
    }
    limpiarCachesMovimientos();
    cargarMovimientos(true);
}

function renderComprobantesGaleria(lista) {
    const gallery = document.getElementById("comprobantesGallery");
    const empty = document.getElementById("comprobantesEmpty");
    const btnImprimir = document.getElementById("btnImprimirComprobantesKardex");
    if (!gallery) return;
    gallery.innerHTML = (lista || []).map(archivo => `
        <div class="ratio ratio-4x3">
            <img src="${esc(archivo)}" alt="Comprobante" class="img-fluid rounded" loading="lazy">
        </div>
        <div class="d-flex justify-content-between align-items-center gap-2">
            <small class="text-muted text-truncate">${esc(archivo)}</small>
            <div class="d-flex gap-2">
                <a href="${esc(archivo)}" target="_blank" class="small text-primary">Abrir</a>
            </div>
        </div>
    `).join("");
    if (btnImprimir) {
        btnImprimir.disabled = !(lista && lista.length);
    }
    if (empty) {
        empty.classList.toggle("d-none", !!(lista && lista.length));
    }
}

function imprimirComprobantes(lista) {
    if (!Array.isArray(lista) || !lista.length) return;
    const win = window.open("", "_blank");
    if (!win) return;
    const paginas = lista.map(url => {
        const safeUrl = esc(url);
        return `
            <div class="comprobante-page">
                <img src="${safeUrl}" alt="Comprobante" class="comprobante-img">
            </div>
        `;
    }).join("");
    win.document.write(`
        <html>
            <head>
                <title>Imprimir comprobantes</title>
                <style>
                    body { margin: 0; background: #f8f9fa; }
                    .comprobante-page {
                        min-height: 100vh;
                        display: flex;
                        align-items: center;
                        justify-content: center;
                        padding: 12px;
                        box-sizing: border-box;
                    }
                    .comprobante-img {
                        max-width: 100%;
                        max-height: 95vh;
                        object-fit: contain;
                        display: block;
                        margin: 0 auto;
                    }
                    @media print {
                        .comprobante-page { break-after: page; page-break-after: always; }
                        .comprobante-page:last-child { break-after: auto; page-break-after: auto; }
                    }
                </style>
            </head>
            <body>
                ${paginas}
                <script>
                    window.onload = function() {
                        window.focus();
                        window.print();
                    };
                </script>
            </body>
        </html>
    `);
    win.document.close();
}

function abrirModalComprobantes(id) {
    movimientoSeleccionadoId = id;
    modalComprobantes.show();
    const loader = document.getElementById("comprobantesLoader");
    const gallery = document.getElementById("comprobantesGallery");
    const empty = document.getElementById("comprobantesEmpty");
    const btnImprimir = document.getElementById("btnImprimirComprobantesKardex");
    comprobantesActualesKardex = [];
    if (btnImprimir) btnImprimir.disabled = true;
    if (loader) loader.classList.remove("d-none");
    if (gallery) gallery.innerHTML = "";
    if (empty) empty.classList.add("d-none");

    // Usa cache si ya existe para este movimiento
    if (comprobantesCacheKardex.has(id)) {
        const lista = comprobantesCacheKardex.get(id);
        comprobantesActualesKardex = Array.isArray(lista) ? lista : [];
        renderComprobantesGaleria(comprobantesActualesKardex);
        if (loader) loader.classList.add("d-none");
        return;
    }

    window.http.get(`${API_MOVIMIENTOS}/${id}/comprobantes`)
        .then(r => {
            const lista = Array.isArray(r.data) ? r.data : [];
            comprobantesCacheKardex.set(id, lista);
            comprobantesActualesKardex = lista;
            renderComprobantesGaleria(lista);
            if (!lista.length && empty) {
                empty.classList.remove("d-none");
            }
        })
        .catch(() => {
            if (empty) {
                empty.textContent = "No se pudieron cargar los comprobantes.";
                empty.classList.remove("d-none");
            }
        })
        .finally(() => {
            if (loader) loader.classList.add("d-none");
        });
}

function abrirModalAprobar(id) {
    movimientoSeleccionadoId = id;
    document.getElementById("motivoAprobacion").value = "";
    modalAprobar.show();
}

function abrirModalCancelar(id) {
    movimientoSeleccionadoId = id;
    document.getElementById("motivoCancelacion").value = "";
    modalCancelar.show();
}

function confirmarEstado(tipoAccion) {
    if (!movimientoSeleccionadoId) return;
    const motivo = tipoAccion === "aprobar"
        ? document.getElementById("motivoAprobacion").value.trim()
        : document.getElementById("motivoCancelacion").value.trim();
    const endpoint = `${API_MOVIMIENTOS}/${movimientoSeleccionadoId}/${tipoAccion === "aprobar" ? "aprobar" : "cancelar"}`;
    const payload = tipoAccion === "aprobar"
        ? { motivoAprobacion: motivo || null }
        : { motivoCancelacion: motivo || null };
    window.http.post(endpoint, payload)
        .then((resp) => {
            const actualizado = resp?.data;
            if (actualizado) {
                actualizarMovimientoLocal(actualizado);
                highlightMovimiento(actualizado.id);
                renderTabla();
            }
            mostrarToast(`Movimiento ${tipoAccion === "aprobar" ? "aprobado" : "cancelado"} correctamente.`, "success");
        })
        .catch((err) => {
            const status = err?.response?.status;
            if (status === 403) {
                mostrarToast("No tienes permisos para realizar esta acción.", "warning");
            } else if (status !== 401) {
                mostrarToast("No se pudo actualizar el estado del movimiento.", "danger");
            }
        })
        .finally(() => {
            if (tipoAccion === "aprobar") {
                modalAprobar.hide();
            } else {
                modalCancelar.hide();
            }
            movimientoSeleccionadoId = null;
        });
}

function handleActionClick(event) {
    const btn = event.target.closest("button[data-action]");
    if (!btn) return;
    const id = Number(btn.dataset.id);
    const accion = btn.dataset.action;
    if (!id || !accion) return;
    if (accion === "aprobar") {
        abrirModalAprobar(id);
    } else if (accion === "cancelar") {
        abrirModalCancelar(id);
    } else if (accion === "comprobantes") {
        abrirModalComprobantes(id);
    }
}

function limpiarCachesMovimientos() {
    movimientosCache = null;
    comprobantesCacheKardex.clear();
}

function cargarAlmacenes() {
    const obtenerAlmacenes = window.bxObtenerAlmacenesGlobales
        ? window.bxObtenerAlmacenesGlobales
        : () => {
            if (!window.http?.get) return Promise.resolve([]);
            return window.http.get("/api/almacenes").then(r => {
                const payload = r?.data ?? r ?? {};
                const listado = Array.isArray(payload.content) ? payload.content : (Array.isArray(payload) ? payload : []);
                return listado;
            });
        };

    return obtenerAlmacenes()
        .then(almacenes => {
            const select = document.getElementById("filtroAlmacen");
            if (!select) return;
            select.innerHTML = '<option value="">Todos</option>' + (almacenes || []).map(a => `<option value="${esc(a.id)}">${esc(a.nombre || `Almacén ${a.id}`)}</option>`).join("");
        })
        .catch(() => {
            // mantener opción por defecto
        });
}

function mostrarToast(mensaje, tipo = "info") {
    if (typeof window.showToast === "function") {
        window.showToast(mensaje, 4000, tipo);
        return;
    }
    alert(mensaje);
}

function limpiarFiltros() {
    document.getElementById("filtroTexto").value = "";
    document.getElementById("filtroAlmacen").value = "";
    document.getElementById("filtroFechaInicio").value = "";
    document.getElementById("filtroFechaFin").value = "";
    document.getElementById("filtroFechaHoy")?.classList.remove("active");
    document.getElementById("filtroFecha30")?.classList.remove("active");
    filtros = { texto: "", almacenId: "", fechaInicio: null, fechaFin: null, tipo: "" };
    document.querySelectorAll(".mov-type-toggle").forEach(btn => btn.classList.remove("active"));
    cargarMovimientos();
}

function ordenarMovimientos(lista) {
    const copia = Array.isArray(lista) ? lista.slice() : [];
    return copia.sort((a, b) => {
        const fa = new Date(a?.fechaMovimiento || 0).getTime();
        const fb = new Date(b?.fechaMovimiento || 0).getTime();
        if (fa !== fb) return fb - fa;
        const ida = Number(a?.id || 0);
        const idb = Number(b?.id || 0);
        return idb - ida;
    });
}

function actualizarMovimientoLocal(actualizado) {
    const idx = movimientos.findIndex(m => Number(m.id) === Number(actualizado.id));
    if (idx >= 0) {
        movimientos[idx] = { ...movimientos[idx], ...actualizado };
    } else {
        movimientos.unshift(actualizado);
    }
    movimientosCache = null;
}

function highlightMovimiento(id) {
    highlightMovimientoId = id;
    setTimeout(() => {
        if (highlightMovimientoId === id) {
            highlightMovimientoId = null;
            renderTabla();
        }
    }, 2000);
}

function setRangoRapidoFecha(opcion) {
    const hoy = new Date();
    const inicio = new Date();
    const fin = new Date();
    fin.setDate(hoy.getDate() + 1);
    if (opcion === "hoy") {
        filtros.fechaInicio = hoy.toISOString().slice(0, 10);
        filtros.fechaFin = fin.toISOString().slice(0, 10);
    } else {
        inicio.setDate(hoy.getDate() - 29);
        filtros.fechaInicio = inicio.toISOString().slice(0, 10);
        filtros.fechaFin = fin.toISOString().slice(0, 10);
    }
    document.getElementById("filtroFechaInicio").value = filtros.fechaInicio;
    document.getElementById("filtroFechaFin").value = filtros.fechaFin;
    document.getElementById("filtroFechaHoy").classList.toggle("active", opcion === "hoy");
    document.getElementById("filtroFecha30").classList.toggle("active", opcion === "30");
    cargarMovimientos();
}

function validarRangoFechas() {
    const inicio = document.getElementById("filtroFechaInicio");
    const fin = document.getElementById("filtroFechaFin");
    if (!inicio || !fin) return;
    if (inicio.value && fin.value && new Date(inicio.value) > new Date(fin.value)) {
        fin.value = inicio.value;
        filtros.fechaFin = inicio.value;
    }
    if (inicio.value) fin.min = inicio.value;
    if (fin.value) inicio.max = fin.value;
}

function exportarExcel() {
    if (!movimientos.length) {
        mostrarToast("No hay datos para exportar", "warning");
        return;
    }
    const headers = ["ID", "Producto", "Movimiento", "Almacén", "Fecha", "Tipo", "Cantidad", "Estado"];
    const filas = getMovimientosFiltrados().map(mov => [
        mov.id || "",
        mov.producto || mov.codigoInventario || "",
        mov.detalle || mov.motivo || "",
        mov.almacen || "",
        fmtFecha(mov.fechaMovimiento),
        mov.tipoMovimiento || "",
        mov.cantidad == null ? "" : mov.cantidad,
        mov.estado || ""
    ]);
    const tabla = `
        <table border="1">
            <tr>${headers.map(h => `<th>${esc(h)}</th>`).join("")}</tr>
            ${filas.map(fila => `<tr>${fila.map(col => `<td>${esc(col)}</td>`).join("")}</tr>`).join("")}
        </table>
    `;
    const blob = new Blob([`<html><head><meta charset="UTF-8"></head><body>${tabla}</body></html>`], { type: "application/vnd.ms-excel" });
    const url = URL.createObjectURL(blob);
    const link = document.createElement("a");
    link.href = url;
    link.download = "kardex.movimientos.xls";
    document.body.appendChild(link);
    link.click();
    document.body.removeChild(link);
    URL.revokeObjectURL(url);
}

function deepEqualParams(a = {}, b = {}) {
    const keysA = Object.keys(a);
    const keysB = Object.keys(b);
    if (keysA.length !== keysB.length) return false;
    return keysA.every((key) => String(a[key] ?? "") === String(b[key] ?? ""));
}

function fmtFecha(valor) {
    if (!valor) return "-";
    const fecha = new Date(valor);
    if (Number.isNaN(fecha.getTime())) return "-";
    return fecha.toLocaleDateString("es-PE");
}

function fmtFechaHora(valor) {
    if (!valor) return "-";
    const fecha = new Date(valor);
    if (Number.isNaN(fecha.getTime())) return "-";
    return `${fecha.toLocaleDateString("es-PE")} ${fecha.toLocaleTimeString("es-PE", { hour: "2-digit", minute: "2-digit" })}`;
}

function fmtNumero(valor) {
    if (valor == null || valor === "") return "-";
    const num = Number(valor);
    if (Number.isNaN(num)) return "-";
    return num.toLocaleString("es-PE");
}

function esc(valor) {
    if (valor == null) return "";
    return String(valor)
        .replace(/&/g, "&amp;")
        .replace(/</g, "&lt;")
        .replace(/>/g, "&gt;")
        .replace(/\"/g, "&quot;")
        .replace(/'/g, "&#39;");
}
