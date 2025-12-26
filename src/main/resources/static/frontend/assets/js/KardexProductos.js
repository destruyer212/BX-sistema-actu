let movimientos = [];
let movimientosCache = null;
const CACHE_TTL_MS = 60000; // 1 minute
const DEFAULT_PAGE_SIZE = 50;
const MAX_PAGE_LINKS = 5;
const DEFAULT_SORT = "fechaMovimiento,desc";
let paging = { page: 0, size: DEFAULT_PAGE_SIZE, totalPages: 0, totalElements: 0 };
let filtros = { texto: "", almacenId: "", fechaInicio: null, fechaFin: null, tipo: "" };
let filtroTimer = null;
let modalComprobantes;
let modalAprobar;
let modalCancelar;
let movimientoSeleccionadoId = null;
const API_MOVIMIENTOS = "/api/movimientos";
const API_INVENTARIOS_PENDIENTES = "/api/inventarios/pendientes";
const API_INVENTARIOS_CONFIRMAR = "/api/inventarios/confirmar";
let stockEventSourceKardex = null;
let stockEventRetryKardex = 2000;
let pendingKardexRefresh = false;
const comprobantesCacheKardex = new Map(); // cache por movimiento
let highlightMovimientoId = null;
let comprobantesActualesKardex = [];
let inventarioModal;
let inventarioPendientes = [];
let inventarioPendientesState = { dias: 3 };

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
    document.getElementById("kardexPagination")?.addEventListener("click", handlePaginationClick);
    document.getElementById("btnInventariosPendientes")?.addEventListener("click", abrirInventariosPendientesModal);
    document.getElementById("movimientosTableBody")?.addEventListener("click", handleActionClick);
    setRangoRapidoFecha("30", false);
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
        resetPagina();
        cargarMovimientos(true);
    });
    fechaInicio?.addEventListener("change", () => {
        filtros.fechaInicio = fechaInicio.value || null;
        validarRangoFechas();
        resetPagina();
        cargarMovimientos(true);
    });
    fechaFin?.addEventListener("change", () => {
        filtros.fechaFin = fechaFin.value || null;
        validarRangoFechas();
        resetPagina();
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
    inventarioPendientesState = { dias: inventarioPendientesState.dias || 3 };
    actualizarProgresoInventario(0, 0);
    renderResultadoConfirmacion(null);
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
        const resp = await window.http.get(API_INVENTARIOS_PENDIENTES, { params: { dias: inventarioPendientesState.dias } });
        const data = resp?.data || {};
        inventarioPendientes = Array.isArray(data.movimientos) ? data.movimientos : [];
        inventarioPendientesState.dias = Number(data.diasFiltro || inventarioPendientesState.dias || 3);
        document.getElementById("inventarioPendientesDias").textContent = inventarioPendientesState.dias;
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
        document.getElementById("inventarioConfirmarBtn").disabled = true;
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
    document.getElementById("inventarioConfirmarBtn").disabled = false;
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
    if (inventarioPendientesState.confirmando) return;
    inventarioPendientesState.confirmando = true;
    setInventarioModalLocked(true);
    document.getElementById("inventarioReintentarBtn").disabled = true;
    document.getElementById("inventarioConfirmarBtn").disabled = true;
    renderResultadoConfirmacion(null);
    actualizarProgresoInventario(0, 0);
    try {
        const resp = await window.http.post(API_INVENTARIOS_CONFIRMAR, { dias: inventarioPendientesState.dias });
        const data = resp?.data || {};
        const total = Number(data.totalPendientes || 0);
        const aprobados = Number(data.aprobados || 0);
        actualizarProgresoInventario(aprobados, total);
        renderResultadoConfirmacion(data);
        if (data.detalleErrores && data.detalleErrores.length) {
            document.getElementById("inventarioReintentarBtn").disabled = false;
        }
        await cargarInventariosPendientes();
    } catch (error) {
        renderResultadoConfirmacion({
            totalPendientes: 0,
            aprobados: 0,
            sinCambio: 0,
            errores: 1,
            detalleErrores: [{ mensaje: "No se pudo confirmar inventarios pendientes." }],
        });
    } finally {
        setInventarioModalLocked(false);
        document.getElementById("inventarioConfirmarBtn").disabled = false;
        inventarioPendientesState.confirmando = false;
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

function renderResultadoConfirmacion(data) {
    const box = document.getElementById("inventarioPendientesError");
    if (!box) return;
    if (!data) {
        box.classList.add("d-none");
        box.innerHTML = "";
        return;
    }

    const total = Number(data.totalPendientes || 0);
    const aprobados = Number(data.aprobados || 0);
    const sinCambio = Number(data.sinCambio || 0);
    const erroresCount = Number(
        data.errores != null ? data.errores : (Array.isArray(data.detalleErrores) ? data.detalleErrores.length : 0)
    );
    const mensaje = data.mensaje ? esc(data.mensaje) : "";
    const detalleErrores = Array.isArray(data.detalleErrores) ? data.detalleErrores : [];

    const isInfo = mensaje && total === 0 && erroresCount === 0;
    const isError = erroresCount > 0;
    const alertClass = isError ? "alert-danger" : (isInfo ? "alert-info" : "alert-success");

    box.classList.remove("d-none", "alert-danger", "alert-info", "alert-success");
    box.classList.add(alertClass);

    let html = "";
    if (mensaje) {
        html += `<div class="mb-1">${mensaje}</div>`;
    }
    html += `<div class="fw-semibold">Resumen de confirmación</div>`;
    html += `<div class="small">Pendientes encontrados: ${total} · Aprobados: ${aprobados} · Sin cambio: ${sinCambio} · Errores: ${erroresCount}</div>`;

    if (detalleErrores.length) {
        const resumen = detalleErrores.slice(0, 8).map((err) => {
            const productoId = err.productoId != null ? err.productoId : "-";
            const almacenId = err.almacenId != null ? err.almacenId : "-";
            const motivo = err.mensaje || err.message || "Error";
            return `<li>Prod ${esc(productoId)} · Alm ${esc(almacenId)} · ${esc(motivo)}</li>`;
        }).join("");
        html += `<ul class="mb-0 mt-2">${resumen}</ul>`;
        if (detalleErrores.length > 8) {
            html += `<div class="small text-muted mt-1">+${detalleErrores.length - 8} más...</div>`;
        }
    }

    box.innerHTML = html;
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
    resetPagina();
    filtroTimer = setTimeout(() => cargarMovimientos(), 350);
}

function resetPagina() {
    paging.page = 0;
}

function handlePaginationClick(event) {
    const link = event.target.closest("a[data-page]");
    if (!link) return;
    event.preventDefault();
    const page = Number(link.dataset.page);
    if (Number.isNaN(page) || page === paging.page) return;
    paging.page = page;
    cargarMovimientos(true);
}

async function cargarMovimientos(force) {
    const tbody = document.getElementById("movimientosTableBody");
    if (tbody) {
        tbody.innerHTML = '<tr><td colspan="9" class="text-center text-muted py-4">Cargando kardex...</td></tr>';
    }
    const params = buildParams();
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
                if (cached.paging) {
                    paging = { ...paging, ...cached.paging };
                }
                renderTabla();
                renderPaginacion();
                return;
            }
        }
        const respuesta = await window.http.get(API_MOVIMIENTOS, { params });
        const payload = respuesta?.data || {};
        movimientos = Array.isArray(payload.content) ? payload.content : (Array.isArray(payload) ? payload : []);
        actualizarPaginacion(payload, movimientos.length);
        movimientosCache = {
            data: movimientos.slice(),
            timestamp: Date.now(),
            key: cacheKey,
            paging: { ...paging },
        };
        renderTabla();
        renderPaginacion();
    } catch (error) {
        console.error("Error al cargar movimientos", error);
        if (tbody) {
            tbody.innerHTML = '<tr><td colspan="9" class="text-center text-danger py-4">No se pudieron cargar los movimientos.</td></tr>';
        }
    }
}

function buildParams() {
    return {
        page: paging.page || 0,
        size: paging.size || DEFAULT_PAGE_SIZE,
        sort: DEFAULT_SORT,
    };
}

function actualizarPaginacion(payload, fallbackCount) {
    const page = Number(payload.page);
    const size = Number(payload.size);
    const totalElements = Number(payload.totalElements);
    const totalPages = Number(payload.totalPages);
    if (!Number.isNaN(page)) paging.page = page;
    if (!Number.isNaN(size) && size > 0) paging.size = size;
    if (!Number.isNaN(totalElements)) paging.totalElements = totalElements;
    if (!Number.isNaN(totalPages)) {
        paging.totalPages = totalPages;
    } else {
        paging.totalPages = paging.size > 0 ? Math.ceil((fallbackCount || 0) / paging.size) : 0;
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

function renderPaginacion() {
    const container = document.getElementById("kardexPagination");
    if (!container) return;
    const totalPages = paging.totalPages || 0;
    if (totalPages <= 1) {
        container.innerHTML = "";
        return;
    }
    const current = paging.page || 0;
    const maxLinks = MAX_PAGE_LINKS;
    let start = Math.max(0, current - Math.floor(maxLinks / 2));
    let end = Math.min(totalPages - 1, start + maxLinks - 1);
    if (end - start < maxLinks - 1) {
        start = Math.max(0, end - (maxLinks - 1));
    }

    const items = [];
    const prevDisabled = current <= 0;
    items.push(buildPageItem("«", current - 1, prevDisabled, false));
    for (let i = start; i <= end; i += 1) {
        items.push(buildPageItem(String(i + 1), i, false, i === current));
    }
    const nextDisabled = current >= totalPages - 1;
    items.push(buildPageItem("»", current + 1, nextDisabled, false));
    container.innerHTML = items.join("");
}

function buildPageItem(label, page, disabled, active) {
    const liClass = [
        "page-item",
        disabled ? "disabled" : "",
        active ? "active" : "",
    ].filter(Boolean).join(" ");
    const safePage = disabled ? "" : String(page);
    return `
        <li class="${liClass}">
            <a class="page-link" href="#" data-page="${safePage}">${label}</a>
        </li>
    `;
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
    filtros = { texto: "", almacenId: "", fechaInicio: null, fechaFin: null, tipo: "" };
    document.querySelectorAll(".mov-type-toggle").forEach(btn => btn.classList.remove("active"));
    setRangoRapidoFecha("30", false);
    resetPagina();
    cargarMovimientos(true);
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

function setRangoRapidoFecha(opcion, autoLoad = true) {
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
    if (autoLoad) {
        resetPagina();
        cargarMovimientos(true);
    }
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
    if (window.DateUtils?.formatDate) {
        const formatted = window.DateUtils.formatDate(valor);
        return formatted || "-";
    }
    if (!valor) return "-";
    return String(valor);
}

function fmtFechaHora(valor) {
    if (window.DateUtils?.formatDateTime) {
        const formatted = window.DateUtils.formatDateTime(valor);
        return formatted || "-";
    }
    if (!valor) return "-";
    return String(valor);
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
