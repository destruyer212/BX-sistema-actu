const API_OPERACIONES = "/api/compras/operaciones";
const API_PRODUCTOS = "/api/almacen/compras/productos";
const API_EVIDENCIAS = "/api/compras/operaciones";
const API_PROVEEDORES = "/api/proveedores";
const API_UPLOAD = "/api/upload/evidencia";
const UPLOAD_FOLDER = "compras/comprobantes";

let operaciones = [];
const detalleCache = new Map();
let proveedores = [];
let productos = [];
let modalRegularizar;
let modalHistorial;
let modalEvidencias;
let operacionRegularizar = null;
let productoHistorial = null;
let tabActivo = "operaciones";
let productosNeedsReload = true;
let operacionPendiente = null;
const historialState = {
    items: [],
    limit: 20,
    page: 0,
    hasMore: false
};

const filtros = {
    fechaInicio: null,
    fechaFin: null,
    origen: "",
    estado: ""
};
const filtrosProductos = {
    fechaInicio: null,
    fechaFin: null,
    proveedorId: null,
    origen: "",
    soloPendientesHistorial: false
};

document.addEventListener("DOMContentLoaded", async () => {
    if (window.httpReady) {
        await window.httpReady;
    }
    modalRegularizar = new bootstrap.Modal(document.getElementById("regularizarModal"));
    const historialModalEl = document.getElementById("historialProductoModal");
    if (historialModalEl) {
        modalHistorial = new bootstrap.Modal(historialModalEl);
        historialModalEl.addEventListener("hidden.bs.modal", resetHistorialModal);
    }
    const evidenciasModalEl = document.getElementById("evidenciasModal");
    if (evidenciasModalEl) {
        modalEvidencias = new bootstrap.Modal(evidenciasModalEl);
    }
    inicializarTabs();
    inicializarFiltros();
    inicializarFiltrosProductos();
    inicializarRegularizacion();
    inicializarHistorial();
    await cargarProveedores();
    prepararOperacionQuery();
    await cargarOperaciones();
});

function inicializarFiltros() {
    const fechaInicio = document.getElementById("filtroFechaInicio");
    const fechaFin = document.getElementById("filtroFechaFin");
    const origen = document.getElementById("filtroOrigen");
    const estado = document.getElementById("filtroEstado");
    const btnHoy = document.getElementById("btnFechaHoy");
    const btn7 = document.getElementById("btnFecha7");
    const btn30 = document.getElementById("btnFecha30");
    const btnLimpiar = document.getElementById("btnLimpiarFiltros");

    fechaInicio?.addEventListener("change", () => {
        filtros.fechaInicio = fechaInicio.value || null;
        cargarOperaciones();
    });
    fechaFin?.addEventListener("change", () => {
        filtros.fechaFin = fechaFin.value || null;
        cargarOperaciones();
    });
    origen?.addEventListener("change", () => {
        filtros.origen = origen.value || "";
        cargarOperaciones();
    });
    estado?.addEventListener("change", () => {
        filtros.estado = estado.value || "";
        cargarOperaciones();
    });
    btnHoy?.addEventListener("click", () => setRangoRapido("hoy"));
    btn7?.addEventListener("click", () => setRangoRapido("7"));
    btn30?.addEventListener("click", () => setRangoRapido("30"));
    btnLimpiar?.addEventListener("click", limpiarFiltros);

    document.getElementById("comprasBody")?.addEventListener("click", manejarAccionTabla);
}

function inicializarTabs() {
    document.querySelectorAll(".compras-tab").forEach((btn) => {
        btn.addEventListener("click", () => activarTab(btn.dataset.tab));
    });
    activarTab("operaciones");
}

function activarTab(tab) {
    if (!tab) return;
    tabActivo = tab;
    document.querySelectorAll(".compras-tab").forEach((btn) => {
        const active = btn.dataset.tab === tab;
        btn.classList.toggle("is-active", active);
        btn.setAttribute("aria-selected", active ? "true" : "false");
    });
    document.querySelectorAll(".compras-tab-panel").forEach((panel) => {
        const active = panel.id === `comprasTab${tab.charAt(0).toUpperCase()}${tab.slice(1)}`;
        panel.classList.toggle("is-active", active);
    });
    if (tab === "productos" && productosNeedsReload) {
        cargarProductos();
    }
}

function inicializarFiltrosProductos() {
    const fechaInicio = document.getElementById("filtroProductoFechaInicio");
    const fechaFin = document.getElementById("filtroProductoFechaFin");
    const proveedor = document.getElementById("filtroProductoProveedor");
    const origen = document.getElementById("filtroProductoOrigen");
    const sinHistorial = document.getElementById("filtroProductoSinHistorial");
    const btnHoy = document.getElementById("btnProductoFechaHoy");
    const btn30 = document.getElementById("btnProductoFecha30");
    const btnLimpiar = document.getElementById("btnProductoLimpiar");

    fechaInicio?.addEventListener("change", () => {
        filtrosProductos.fechaInicio = fechaInicio.value || null;
        marcarProductosPendientes();
    });
    fechaFin?.addEventListener("change", () => {
        filtrosProductos.fechaFin = fechaFin.value || null;
        marcarProductosPendientes();
    });
    proveedor?.addEventListener("change", () => {
        const value = proveedor.value || null;
        filtrosProductos.proveedorId = value ? Number(value) : null;
        marcarProductosPendientes();
    });
    origen?.addEventListener("change", () => {
        filtrosProductos.origen = origen.value || "";
        marcarProductosPendientes();
    });
    sinHistorial?.addEventListener("change", () => {
        filtrosProductos.soloPendientesHistorial = !!sinHistorial.checked;
        marcarProductosPendientes();
    });
    btnHoy?.addEventListener("click", () => setRangoRapidoProductos("hoy"));
    btn30?.addEventListener("click", () => setRangoRapidoProductos("30"));
    btnLimpiar?.addEventListener("click", limpiarFiltrosProductos);

    document.getElementById("comprasProductosBody")?.addEventListener("click", manejarAccionProductos);
}

function inicializarHistorial() {
    const btnAnterior = document.getElementById("btnHistorialAnterior");
    const btnSiguiente = document.getElementById("btnHistorialSiguiente");
    const btnDetalle = document.getElementById("btnHistorialVerDetalle");
    btnAnterior?.addEventListener("click", () => moverHistorialPagina(-1));
    btnSiguiente?.addEventListener("click", () => moverHistorialPagina(1));
    btnDetalle?.addEventListener("click", abrirDetalleProducto);
    document.getElementById("historialProductoBody")?.addEventListener("click", manejarAccionHistorial);
}

function inicializarRegularizacion() {
    const btnAplicarCosto = document.getElementById("btnAplicarCostoGlobal");
    btnAplicarCosto?.addEventListener("click", aplicarCostoGlobal);
    const btnGuardar = document.getElementById("btnGuardarRegularizacion");
    btnGuardar?.addEventListener("click", guardarRegularizacion);

    const evidenciaInput = document.getElementById("regularizarEvidencias");
    evidenciaInput?.addEventListener("change", () => renderEvidenciasSeleccionadas(evidenciaInput.files));
}

async function cargarProveedores() {
    try {
        const resp = await window.http.get(API_PROVEEDORES, { params: { estado: "ACTIVO" } });
        proveedores = Array.isArray(resp?.data) ? resp.data : [];
        renderProveedores();
    } catch (error) {
        toastError("No se pudieron cargar proveedores.");
    }
}

function renderProveedores() {
    renderProveedorSelect("regularizarProveedor", "Seleccionar proveedor");
    renderProveedorSelect("filtroProductoProveedor", "Todos");
}

function renderProveedorSelect(selectId, emptyLabel) {
    const select = document.getElementById(selectId);
    if (!select) return;
    const current = select.value;
    const options = [`<option value="">${esc(emptyLabel)}</option>`];
    proveedores.forEach((prov) => {
        const label = `${esc(prov.nombre || "-")} ${prov.numeroDocumento ? `(${esc(prov.numeroDocumento)})` : ""}`;
        options.push(`<option value="${prov.id}">${label}</option>`);
    });
    select.innerHTML = options.join("");
    if (current) {
        select.value = current;
    }
}

async function cargarOperaciones() {
    const loading = document.getElementById("comprasLoading");
    if (loading) loading.classList.remove("d-none");
    try {
        const params = {};
        if (filtros.fechaInicio) params.fechaInicio = filtros.fechaInicio;
        if (filtros.fechaFin) params.fechaFin = filtros.fechaFin;
        if (filtros.origen) params.origen = filtros.origen;
        if (filtros.estado) params.estado = filtros.estado;
        const resp = await window.http.get(API_OPERACIONES, { params });
        operaciones = Array.isArray(resp?.data) ? resp.data : [];
        renderOperaciones();
        await abrirOperacionDesdeQuery();
    } catch (error) {
        operaciones = [];
        renderOperaciones("No se pudieron cargar las operaciones.");
        toastError("No se pudieron cargar las operaciones.");
    } finally {
        if (loading) loading.classList.add("d-none");
    }
}

function renderOperaciones(mensajeVacio) {
    const body = document.getElementById("comprasBody");
    if (!body) return;
    if (!operaciones.length) {
        const msg = mensajeVacio || "Sin operaciones para los filtros.";
        body.innerHTML = `<tr><td colspan="9" class="text-center text-muted py-4">${esc(msg)}</td></tr>`;
        actualizarMetricas();
        actualizarRangoInfo();
        return;
    }
    const rows = operaciones.map((op) => {
        const estado = op.estadoRegularizacion || (op.proveedorId ? "REGULARIZADA" : "PENDIENTE");
        const proveedor = op.proveedorNombre || "Sin proveedor";
        const origen = renderOrigen(op.origen);
        const fecha = fmtFechaHora(op.fechaOperacion);
        const cantidad = fmtNumero(op.cantidadTotal);
        const totalMovs = fmtNumero(op.totalMovimientos);
        const puedeRegularizar = estado === "PENDIENTE";
        const btnRegularizar = puedeRegularizar
            ? `<button class="btn btn-sm btn-primary" data-action="regularizar" data-id="${op.operacionId}">Regularizar</button>`
            : `<span class="text-muted small">-</span>`;
        return `
            <tr class="compras-row" data-operacion-id="${op.operacionId}">
                <td>
                    <button class="btn btn-sm btn-outline-secondary compras-toggle" data-action="toggle" data-id="${op.operacionId}" aria-expanded="false">
                        <i class="bi bi-chevron-down"></i>
                    </button>
                </td>
                <td class="fw-semibold">#${op.operacionId}</td>
                <td>${fecha}</td>
                <td>${origen}</td>
                <td>${esc(proveedor)}</td>
                <td class="text-end">${cantidad}</td>
                <td class="text-end">${totalMovs}</td>
                <td>${renderEstadoBadge(estado)}</td>
                <td class="text-end">${btnRegularizar}</td>
            </tr>
            <tr class="compras-detail-row">
                <td colspan="9">
                    <div id="detalle-${op.operacionId}" class="collapse compras-detail">
                        <div class="compras-detail-loading">Cargando detalle...</div>
                    </div>
                </td>
            </tr>
        `;
    });
    body.innerHTML = rows.join("");
    actualizarMetricas();
    actualizarRangoInfo();
}

function actualizarMetricas() {
    const total = operaciones.length;
    const pendientes = operaciones.filter(op => (op.estadoRegularizacion || (op.proveedorId ? "REGULARIZADA" : "PENDIENTE")) === "PENDIENTE").length;
    const regularizadas = total - pendientes;
    const cantidadTotal = operaciones.reduce((acc, op) => acc + (op.cantidadTotal || 0), 0);
    setText("comprasTotal", fmtNumero(total));
    setText("comprasPendientes", fmtNumero(pendientes));
    setText("comprasRegularizadas", fmtNumero(regularizadas));
    setText("comprasCantidadTotal", fmtNumero(cantidadTotal));
}

function actualizarRangoInfo() {
    const info = document.getElementById("comprasRangeInfo");
    if (!info) return;
    info.textContent = `Mostrando ${operaciones.length} operaciones`;
}

function prepararOperacionQuery() {
    const params = new URLSearchParams(window.location.search);
    const opId = params.get("operacionId");
    if (opId) {
        const parsed = Number(opId);
        operacionPendiente = Number.isNaN(parsed) ? null : parsed;
    }
}

async function abrirOperacionDesdeQuery() {
    if (!operacionPendiente) return;
    const row = document.querySelector(`.compras-row[data-operacion-id="${operacionPendiente}"]`);
    const btn = row?.querySelector('[data-action="toggle"]');
    if (!btn) return;
    await toggleDetalle(String(operacionPendiente), btn);
    row.classList.add("compras-row--focus");
    row.scrollIntoView({ behavior: "smooth", block: "center" });
    operacionPendiente = null;
}

function marcarProductosPendientes() {
    productosNeedsReload = true;
    if (tabActivo === "productos") {
        cargarProductos();
    }
}

async function cargarProductos() {
    const loading = document.getElementById("comprasProductosLoading");
    if (loading) loading.classList.remove("d-none");
    try {
        const params = {};
        if (filtrosProductos.fechaInicio) params.fechaInicio = filtrosProductos.fechaInicio;
        if (filtrosProductos.fechaFin) params.fechaFin = filtrosProductos.fechaFin;
        if (filtrosProductos.origen) params.origen = filtrosProductos.origen;
        if (filtrosProductos.proveedorId) params.proveedorId = filtrosProductos.proveedorId;
        if (filtrosProductos.soloPendientesHistorial) params.soloPendientesHistorial = true;
        const resp = await window.http.get(API_PRODUCTOS, { params });
        productos = Array.isArray(resp?.data) ? resp.data : [];
        renderProductos();
        productosNeedsReload = false;
    } catch (error) {
        productos = [];
        renderProductos("No se pudieron cargar los productos.");
        toastError("No se pudieron cargar los productos.");
    } finally {
        if (loading) loading.classList.add("d-none");
    }
}

function renderProductos(mensajeVacio) {
    const body = document.getElementById("comprasProductosBody");
    if (!body) return;
    if (!productos.length) {
        const msg = mensajeVacio || "Sin productos para los filtros.";
        body.innerHTML = `<tr><td colspan="8" class="text-center text-muted py-4">${esc(msg)}</td></tr>`;
        actualizarRangoProductos();
        return;
    }
    const rows = productos.map((item) => {
        const codigo = item.codigoInventario || "-";
        const nombre = item.nombre || "Producto";
        const comprado = fmtNumero(item.cantidadTotal || 0);
        const ultimoCosto = item.ultimoCosto != null ? fmtMoneda(item.ultimoCosto) : "-";
        const ultimoProveedor = item.ultimoProveedorNombre || "Sin proveedor";
        const fechaUltima = item.fechaUltimaCompra ? fmtFecha(item.fechaUltimaCompra) : "-";
        const estado = item.estadoHistorial || (item.ultimoCosto != null ? "Con historial" : "Sin historial");
        const estadoBadge = renderEstadoHistorial(estado);
        return `
            <tr>
                <td class="fw-semibold">${esc(codigo)}</td>
                <td>${esc(nombre)}</td>
                <td class="text-end">${comprado}</td>
                <td class="text-end">${ultimoCosto}</td>
                <td>${esc(ultimoProveedor)}</td>
                <td>${fechaUltima}</td>
                <td>${estadoBadge}</td>
                <td class="text-end">
                    <button class="btn btn-sm btn-outline-primary" data-action="historial"
                        data-id="${item.productoId}" data-codigo="${esc(codigo)}" data-nombre="${esc(nombre)}">
                        Historial
                    </button>
                </td>
            </tr>
        `;
    });
    body.innerHTML = rows.join("");
    actualizarRangoProductos();
}

function actualizarRangoProductos() {
    const info = document.getElementById("comprasProductosRangeInfo");
    if (!info) return;
    info.textContent = `Mostrando ${productos.length} productos`;
}

function renderEstadoHistorial(estado) {
    if (estado && estado.toLowerCase() === "con historial") {
        return '<span class="badge bg-success">Con historial</span>';
    }
    return '<span class="badge bg-secondary">Sin historial</span>';
}

function manejarAccionProductos(event) {
    const btn = event.target.closest("[data-action]");
    if (!btn) return;
    const accion = btn.dataset.action;
    if (accion === "historial") {
        abrirHistorialProducto(btn.dataset.id, btn.dataset.nombre, btn.dataset.codigo);
    }
}

function abrirHistorialProducto(id, nombre, codigo) {
    if (!id || !modalHistorial) return;
    productoHistorial = {
        id: Number(id),
        nombre: nombre || "",
        codigo: codigo || ""
    };
    resetHistorialState();
    setText("historialProductoCodigo", productoHistorial.codigo || "-");
    setText("historialProductoNombre", productoHistorial.nombre || "-");
    modalHistorial.show();
    cargarHistorial(true);
}

function abrirDetalleProducto() {
    if (!productoHistorial || !productoHistorial.id) return;
    const url = `/almacen/compras/productos/${productoHistorial.id}/historial`;
    window.open(url, "_blank");
}

function moverHistorialPagina(delta) {
    const nextPage = historialState.page + delta;
    if (nextPage < 0) return;
    if (delta > 0 && !historialState.hasMore) return;
    historialState.page = nextPage;
    cargarHistorial(false);
}

function manejarAccionHistorial(event) {
    const btn = event.target.closest("[data-action]");
    if (!btn) return;
    const accion = btn.dataset.action;
    if (accion === "ver-operacion") {
        const operacionId = Number(btn.dataset.operacion);
        if (!operacionId) {
            toastWarning("Operacion no disponible.");
            return;
        }
        window.open(`/almacen/compras?operacionId=${operacionId}`, "_blank");
        return;
    }
    if (accion === "ver-evidencias") {
        const operacionId = Number(btn.dataset.operacion);
        if (!operacionId) {
            toastWarning("No hay evidencias disponibles.");
            return;
        }
        abrirEvidencias(operacionId);
        return;
    }
    if (accion === "copiar") {
        const index = Number(btn.dataset.index);
        const item = historialState.items[index];
        if (!item) return;
        copiarResumenHistorial(item);
    }
}

async function abrirEvidencias(operacionId) {
    if (!modalEvidencias) return;
    const loading = document.getElementById("evidenciasLoading");
    const body = document.getElementById("evidenciasBody");
    if (loading) loading.classList.remove("d-none");
    if (body) body.textContent = "Cargando evidencias...";
    modalEvidencias.show();
    try {
        const resp = await window.http.get(`${API_EVIDENCIAS}/${operacionId}/comprobantes`);
        const evidencias = Array.isArray(resp?.data) ? resp.data : [];
        if (!evidencias.length) {
            if (body) body.textContent = "Sin evidencias registradas.";
            return;
        }
        const items = evidencias.map((url) => `<li>${renderLink(url)}</li>`).join("");
        if (body) body.innerHTML = `<ul class="evidencias-list">${items}</ul>`;
    } catch (error) {
        if (error?.response?.status === 404) {
            if (body) body.textContent = "Sin evidencias registradas.";
        } else {
            if (body) body.textContent = "No se pudo cargar las evidencias.";
        }
    } finally {
        if (loading) loading.classList.add("d-none");
    }
}

function copiarResumenHistorial(item) {
    const fecha = item.fecha ? fmtFechaHora(item.fecha) : "-";
    const proveedor = item.proveedorNombre || "Sin proveedor";
    const precio = item.precio != null ? fmtMoneda(item.precio) : "-";
    const observacion = item.observacion ? item.observacion : "-";
    const movIds = formatMovIds(item.movimientoIds);
    const operacion = item.operacionCompraId ? `#${item.operacionCompraId}` : "-";
    const resumen = `${fecha} - ${proveedor} - ${precio} - ${observacion} - ${movIds} - ${operacion}`;
    if (navigator.clipboard?.writeText) {
        navigator.clipboard.writeText(resumen)
            .then(() => toastSuccess("Resumen copiado."))
            .catch(() => fallbackCopiar(resumen));
        return;
    }
    fallbackCopiar(resumen);
}

function fallbackCopiar(texto) {
    const temp = document.createElement("textarea");
    temp.value = texto;
    temp.setAttribute("readonly", "");
    temp.style.position = "absolute";
    temp.style.left = "-9999px";
    document.body.appendChild(temp);
    temp.select();
    try {
        document.execCommand("copy");
        toastSuccess("Resumen copiado.");
    } catch (e) {
        toastError("No se pudo copiar el resumen.");
    } finally {
        document.body.removeChild(temp);
    }
}

async function cargarHistorial(reset) {
    if (!productoHistorial || !productoHistorial.id) return;
    const loading = document.getElementById("historialProductoLoading");
    if (loading) loading.classList.remove("d-none");
    if (reset) {
        resetHistorialState();
        renderHistorial();
    }
    try {
        const offset = historialState.page * historialState.limit;
        const params = {
            limit: historialState.limit,
            offset
        };
        const resp = await window.http.get(`${API_PRODUCTOS}/${productoHistorial.id}/historial`, { params });
        const data = resp?.data || {};
        const items = Array.isArray(data.items) ? data.items : [];
        historialState.items = items;
        historialState.hasMore = !!data.hasMore;
        renderHistorial();
    } catch (error) {
        toastError("No se pudo cargar el historial.");
    } finally {
        if (loading) loading.classList.add("d-none");
    }
}

function renderHistorial() {
    const body = document.getElementById("historialProductoBody");
    const empty = document.getElementById("historialProductoEmpty");
    const btnAnterior = document.getElementById("btnHistorialAnterior");
    const btnSiguiente = document.getElementById("btnHistorialSiguiente");
    if (!body) return;
    if (!historialState.items.length) {
        body.innerHTML = '<tr><td colspan="8" class="text-center text-muted py-3">Sin registros.</td></tr>';
        empty?.classList.remove("d-none");
        if (btnAnterior) btnAnterior.disabled = true;
        if (btnSiguiente) btnSiguiente.disabled = true;
        return;
    }
    const rows = historialState.items.map((item, index) => {
        const fecha = item.fecha ? fmtFechaHora(item.fecha) : "-";
        const proveedor = item.proveedorNombre || "Sin proveedor";
        const precio = item.precio != null ? fmtMoneda(item.precio) : "-";
        const cantidad = item.cantidadTotal != null ? fmtNumero(item.cantidadTotal) : "-";
        const registrado = item.registradoPorNombre || "-";
        const observacion = item.observacion ? esc(item.observacion) : "-";
        const movIds = formatMovIds(item.movimientoIds);
        const almacenes = item.almacenes ? `<div class="text-muted small">${esc(item.almacenes)}</div>` : "";
        const operacionId = item.operacionCompraId || "";
        const disabled = operacionId ? "" : "disabled";
        return `
            <tr>
                <td>${fecha}</td>
                <td>${esc(proveedor)}</td>
                <td class="text-end">${precio}</td>
                <td class="text-end">${cantidad}</td>
                <td>${esc(registrado)}</td>
                <td>${observacion}</td>
                <td>
                    <div>${movIds}</div>
                    ${almacenes}
                </td>
                <td class="text-end">
                    <div class="historial-actions">
                        <button class="btn btn-outline-secondary btn-sm" data-action="ver-operacion"
                            data-operacion="${operacionId}" ${disabled}>Operacion</button>
                        <button class="btn btn-outline-secondary btn-sm" data-action="ver-evidencias"
                            data-operacion="${operacionId}" ${disabled}>Evidencias</button>
                        <button class="btn btn-outline-primary btn-sm" data-action="copiar"
                            data-index="${index}">Copiar</button>
                    </div>
                </td>
            </tr>
        `;
    }).join("");
    body.innerHTML = rows;
    empty?.classList.add("d-none");
    if (btnAnterior) btnAnterior.disabled = historialState.page <= 0;
    if (btnSiguiente) btnSiguiente.disabled = !historialState.hasMore;
}

function resetHistorialState() {
    historialState.items = [];
    historialState.page = 0;
    historialState.hasMore = false;
}

function resetHistorialModal() {
    productoHistorial = null;
    resetHistorialState();
    renderHistorial();
    setText("historialProductoCodigo", "-");
    setText("historialProductoNombre", "-");
}

function manejarAccionTabla(event) {
    const btn = event.target.closest("[data-action]");
    if (!btn) return;
    const accion = btn.dataset.action;
    const id = btn.dataset.id;
    if (!id) return;
    if (accion === "toggle") {
        toggleDetalle(id, btn);
    } else if (accion === "regularizar") {
        abrirRegularizacion(id);
    }
}

async function toggleDetalle(id, btn) {
    const container = document.getElementById(`detalle-${id}`);
    if (!container) return;
    const collapse = bootstrap.Collapse.getOrCreateInstance(container, { toggle: false });
    const isOpen = container.classList.contains("show");
    if (isOpen) {
        collapse.hide();
        actualizarIconoToggle(btn, false);
        return;
    }
    collapse.show();
    actualizarIconoToggle(btn, true);
    if (!detalleCache.has(Number(id))) {
        await cargarDetalle(id);
    } else {
        renderDetalle(id, detalleCache.get(Number(id)));
    }
}

function actualizarIconoToggle(btn, abierto) {
    const icon = btn.querySelector("i");
    if (!icon) return;
    icon.classList.toggle("bi-chevron-down", !abierto);
    icon.classList.toggle("bi-chevron-up", abierto);
}

async function cargarDetalle(id) {
    const container = document.getElementById(`detalle-${id}`);
    if (!container) return;
    container.innerHTML = '<div class="compras-detail-loading">Cargando detalle...</div>';
    try {
        const resp = await window.http.get(`${API_OPERACIONES}/${id}`);
        const detalle = resp?.data;
        detalleCache.set(Number(id), detalle);
        renderDetalle(id, detalle);
    } catch (error) {
        container.innerHTML = '<div class="compras-detail-loading text-danger">No se pudo cargar el detalle.</div>';
    }
}

function renderDetalle(id, detalle) {
    const container = document.getElementById(`detalle-${id}`);
    if (!container || !detalle) return;
    const movimientos = Array.isArray(detalle.movimientos) ? detalle.movimientos : [];
    const grupos = agruparMovimientosPorProducto(movimientos);
    const totalCantidad = grupos.reduce((acc, grupo) => acc + (grupo.cantidadTotal || 0), 0);
    const totalCosto = grupos.reduce((acc, grupo) => acc + (grupo.subtotal || 0), 0);
    const totalCostoCompleto = grupos.length > 0 && grupos.every(grupo => grupo.subtotal != null);
    const comprobantes = Array.isArray(detalle.comprobantes) ? detalle.comprobantes : [];

    const filas = grupos.length
        ? grupos.map((grupo) => {
            const productoNombre = grupo.productoNombre || "Producto";
            const productoCodigo = grupo.productoCodigo || "";
            const productoHtml = `
                <div class="fw-semibold">${esc(productoNombre)}</div>
                ${productoCodigo ? `<div class="text-muted small">${esc(productoCodigo)}</div>` : ""}
            `;
            const cantidad = fmtNumero(grupo.cantidadTotal);
            const costo = grupo.costoUnitario != null
                ? fmtMoneda(grupo.costoUnitario)
                : (grupo.costoMixto ? '<span class="badge bg-secondary">Variado</span>' : "-");
            const subtotal = grupo.subtotal != null ? fmtMoneda(grupo.subtotal) : "-";
            return `
                <tr>
                    <td>${productoHtml}</td>
                    <td class="text-end">${cantidad}</td>
                    <td class="text-end">${costo}</td>
                    <td class="text-end">${subtotal}</td>
                    <td>${renderDesgloseAlmacenes(grupo.almacenes)}</td>
                </tr>
            `;
        }).join("")
        : '<tr><td colspan="5" class="text-center text-muted py-3">Sin movimientos.</td></tr>';

    const comprobantesHtml = comprobantes.length
        ? `<ul class="mb-0">${comprobantes.map((c) => `<li>${renderLink(c)}</li>`).join("")}</ul>`
        : "<span class=\"text-muted\">Sin comprobantes registrados.</span>";

    container.innerHTML = `
        <div class="compras-detail-header">
            <div class="compras-detail-pill">
                <span>Proveedor</span>
                <strong>${esc(detalle.proveedorNombre || "Sin proveedor")}</strong>
            </div>
            <div class="compras-detail-pill">
                <span>Estado</span>
                <strong>${esc(detalle.estadoRegularizacion || "PENDIENTE")}</strong>
            </div>
            <div class="compras-detail-pill">
                <span>Cantidad total</span>
                <strong>${fmtNumero(totalCantidad)}</strong>
            </div>
            <div class="compras-detail-pill">
                <span>Total costo</span>
                <strong>${totalCostoCompleto ? fmtMoneda(totalCosto) : "-"}</strong>
            </div>
        </div>
        <div class="table-responsive">
            <table class="table table-sm compras-detail-table align-middle">
                <thead>
                <tr>
                    <th>Producto</th>
                    <th class="text-end">Cantidad total</th>
                    <th class="text-end">Costo unitario</th>
                    <th class="text-end">Subtotal</th>
                    <th>Almacenes</th>
                </tr>
                </thead>
                <tbody>
                    ${filas}
                </tbody>
            </table>
        </div>
        <div class="mt-2">
            <strong class="small text-muted d-block mb-1">Comprobantes</strong>
            ${comprobantesHtml}
        </div>
    `;
}

async function abrirRegularizacion(id) {
    const opId = Number(id);
    let detalle = detalleCache.get(opId);
    if (!detalle) {
        await cargarDetalle(id);
        detalle = detalleCache.get(opId);
    }
    if (!detalle) {
        toastError("No se pudo cargar la operacion.");
        return;
    }
    operacionRegularizar = { id: opId, detalle };
    llenarModalRegularizacion(detalle);
    modalRegularizar.show();
}

function llenarModalRegularizacion(detalle) {
    setText("regularizarOperacionLabel", `#${detalle.operacionId}`);
    setText("regularizarOrigenLabel", renderOrigen(detalle.origen));
    setText("regularizarFechaLabel", fmtFechaHora(detalle.fechaOperacion));
    setText("regularizarCantidadLabel", fmtNumero(detalle.cantidadTotal));
    const proveedorSelect = document.getElementById("regularizarProveedor");
    if (proveedorSelect) {
        proveedorSelect.value = "";
    }
    const observacionInput = document.getElementById("regularizarObservacion");
    if (observacionInput) {
        observacionInput.value = "";
    }
    const costoGlobalInput = document.getElementById("regularizarCostoGlobal");
    if (costoGlobalInput) {
        costoGlobalInput.value = "";
    }
    const evidenciaInput = document.getElementById("regularizarEvidencias");
    if (evidenciaInput) {
        evidenciaInput.value = "";
        renderEvidenciasSeleccionadas([]);
    }
    renderMovimientosRegularizar(detalle.movimientos || []);
    renderComprobantesActuales(detalle.comprobantes || []);
}

function renderMovimientosRegularizar(movimientos) {
    const body = document.getElementById("regularizarMovimientosBody");
    if (!body) return;
    if (!movimientos.length) {
        body.innerHTML = '<tr><td colspan="3" class="text-center text-muted py-3">Sin movimientos.</td></tr>';
        return;
    }
    const grupos = agruparMovimientosPorProducto(movimientos);
    const filas = grupos.map((grupo) => {
        const productoNombre = grupo.productoNombre || "Producto";
        const productoCodigo = grupo.productoCodigo || "";
        const productoHtml = `
            <div class="fw-semibold">${esc(productoNombre)}</div>
            ${productoCodigo ? `<div class="text-muted small">${esc(productoCodigo)}</div>` : ""}
        `;
        return `
            <tr>
                <td>${productoHtml}</td>
                <td class="text-end">${fmtNumero(grupo.cantidadTotal)}</td>
                <td>${renderDesgloseAlmacenesInputs(grupo.almacenes)}</td>
            </tr>
        `;
    }).join("");
    body.innerHTML = filas;
}

function agruparMovimientosPorProducto(movimientos) {
    const map = new Map();
    (movimientos || []).forEach((mov, index) => {
        const productoId = mov?.productoId ?? null;
        const key = productoId != null ? `prod-${productoId}` : `idx-${index}`;
        let grupo = map.get(key);
        if (!grupo) {
            grupo = {
                productoId,
                productoCodigo: mov?.productoCodigo || "",
                productoNombre: mov?.productoNombre || "",
                cantidadTotal: 0,
                almacenes: []
            };
            map.set(key, grupo);
        }
        const cantidad = normalizarNumero(mov?.cantidad);
        grupo.cantidadTotal += cantidad;
        grupo.almacenes.push({
            movimientoId: mov?.movimientoId,
            almacenId: mov?.almacenId ?? null,
            almacenNombre: mov?.almacenNombre || "-",
            cantidad,
            costoUnitario: mov?.costoUnitario ?? null
        });
    });

    const grupos = Array.from(map.values());
    grupos.forEach((grupo) => {
        const costos = grupo.almacenes
            .map(item => normalizarCosto(item.costoUnitario))
            .filter(value => value != null);
        const allHaveCost = costos.length === grupo.almacenes.length && grupo.almacenes.length > 0;
        if (allHaveCost) {
            const base = costos[0];
            const mismo = costos.every(value => Math.abs(value - base) < 0.0001);
            grupo.costoUnitario = mismo ? base : null;
            grupo.costoMixto = !mismo;
            grupo.subtotal = grupo.almacenes.reduce((acc, item) => {
                const costo = normalizarCosto(item.costoUnitario);
                if (costo == null) return acc;
                return acc + costo * normalizarNumero(item.cantidad);
            }, 0);
        } else if (costos.length > 0) {
            grupo.costoUnitario = null;
            grupo.costoMixto = true;
            grupo.subtotal = null;
        } else {
            grupo.costoUnitario = null;
            grupo.costoMixto = false;
            grupo.subtotal = null;
        }
    });
    return grupos;
}

function renderDesgloseAlmacenes(almacenes) {
    const items = Array.isArray(almacenes) ? almacenes : [];
    if (!items.length) {
        return '<span class="text-muted small">Sin almacenes.</span>';
    }
    const filas = items.map((item) => `
        <li class="compras-breakdown-item">
            <span class="compras-breakdown-label">${esc(item.almacenNombre || "Almacen")}</span>
            <span class="compras-breakdown-qty">${fmtNumero(item.cantidad)}</span>
        </li>
    `).join("");
    return `<ul class="compras-breakdown">${filas}</ul>`;
}

function renderDesgloseAlmacenesInputs(almacenes) {
    const items = Array.isArray(almacenes) ? almacenes : [];
    if (!items.length) {
        return '<span class="text-muted small">Sin almacenes.</span>';
    }
    const filas = items.map((item) => {
        const costo = item.costoUnitario != null ? item.costoUnitario : "";
        return `
            <li class="compras-breakdown-item">
                <span class="compras-breakdown-label">${esc(item.almacenNombre || "Almacen")}</span>
                <span class="compras-breakdown-qty">${fmtNumero(item.cantidad)}</span>
                <input type="number" class="form-control form-control-sm compras-breakdown-input text-end"
                    min="0" step="0.01" data-mov-id="${item.movimientoId}" value="${costo}">
            </li>
        `;
    }).join("");
    return `<ul class="compras-breakdown compras-breakdown--inputs">${filas}</ul>`;
}

function normalizarNumero(value) {
    const num = Number(value);
    return Number.isNaN(num) ? 0 : num;
}

function normalizarCosto(value) {
    if (value == null || value === "") return null;
    const num = Number(value);
    return Number.isNaN(num) ? null : num;
}

function renderComprobantesActuales(comprobantes) {
    const contenedor = document.getElementById("regularizarComprobantesActuales");
    if (!contenedor) return;
    if (!comprobantes.length) {
        contenedor.innerHTML = "No hay comprobantes registrados.";
        return;
    }
    contenedor.innerHTML = `<ul class="mb-0">${comprobantes.map((c) => `<li>${renderLink(c)}</li>`).join("")}</ul>`;
}

function renderEvidenciasSeleccionadas(files) {
    const lista = document.getElementById("regularizarEvidenciasLista");
    if (!lista) return;
    const arr = Array.from(files || []);
    if (!arr.length) {
        lista.innerHTML = "";
        return;
    }
    lista.innerHTML = arr.map(file => `<li>${esc(file.name)}</li>`).join("");
}

function aplicarCostoGlobal() {
    const costoInput = document.getElementById("regularizarCostoGlobal");
    if (!costoInput) return;
    const value = costoInput.value;
    if (!value) {
        toastWarning("Ingrese un costo global valido.");
        return;
    }
    document.querySelectorAll("#regularizarMovimientosBody input[data-mov-id]").forEach((input) => {
        input.value = value;
    });
}

async function guardarRegularizacion() {
    if (!operacionRegularizar) {
        toastError("No hay operacion seleccionada.");
        return;
    }
    const proveedorSelect = document.getElementById("regularizarProveedor");
    const proveedorId = proveedorSelect ? Number(proveedorSelect.value) : null;
    if (!proveedorId) {
        toastWarning("Seleccione un proveedor.");
        return;
    }
    const items = [];
    let costoInvalido = false;
    document.querySelectorAll("#regularizarMovimientosBody input[data-mov-id]").forEach((input) => {
        const movId = Number(input.dataset.movId);
        const valor = input.value;
        const costo = valor === "" ? null : Number(valor);
        if (!movId || costo == null || Number.isNaN(costo) || costo <= 0) {
            costoInvalido = true;
            return;
        }
        items.push({ movimientoStockId: movId, costoUnitario: costo });
    });
    if (costoInvalido || !items.length) {
        toastWarning("Ingrese costo unitario valido para cada linea.");
        return;
    }
    const observacion = document.getElementById("regularizarObservacion")?.value?.trim() || null;
    const evidenciaInput = document.getElementById("regularizarEvidencias");
    const archivos = evidenciaInput?.files || [];
    const spinner = document.getElementById("regularizarSpinner");
    setLoading(spinner, true);
    try {
        const nuevasEvidencias = await subirComprobantes(archivos);
        const comprobantesActuales = Array.isArray(operacionRegularizar.detalle?.comprobantes)
            ? operacionRegularizar.detalle.comprobantes
            : [];
        const payload = {
            proveedorId,
            observacion,
            items,
            comprobantes: [...comprobantesActuales, ...nuevasEvidencias]
        };
        const resp = await window.http.post(`${API_OPERACIONES}/${operacionRegularizar.id}/regularizar`, payload);
        const detalle = resp?.data;
        if (detalle) {
            detalleCache.set(operacionRegularizar.id, detalle);
            renderDetalle(operacionRegularizar.id, detalle);
        }
        toastSuccess("Regularizacion registrada.");
        modalRegularizar.hide();
        await cargarOperaciones();
    } catch (error) {
        toastError(error?.response?.data?.message || "No se pudo regularizar la operacion.");
    } finally {
        setLoading(spinner, false);
    }
}

async function subirComprobantes(files) {
    const list = Array.from(files || []);
    if (!list.length) return [];
    const uploads = [];
    for (const file of list) {
        uploads.push(uploadArchivo(file));
    }
    return Promise.all(uploads);
}

async function uploadArchivo(file) {
    const formData = new FormData();
    formData.append("file", file);
    formData.append("folder", UPLOAD_FOLDER);
    const fetchFn = window.authFetch || fetch;
    const resp = await fetchFn(API_UPLOAD, { method: "POST", body: formData });
    if (!resp.ok) {
        const detail = await resp.json().catch(() => ({}));
        const msg = detail?.message || "No se pudo subir el comprobante.";
        throw new Error(msg);
    }
    const data = await resp.json();
    const url = data?.url || data?.key;
    if (!url) {
        throw new Error("El upload no devolvio una URL.");
    }
    return url;
}

function limpiarFiltros() {
    filtros.fechaInicio = null;
    filtros.fechaFin = null;
    filtros.origen = "";
    filtros.estado = "";
    setValue("filtroFechaInicio", "");
    setValue("filtroFechaFin", "");
    setValue("filtroOrigen", "");
    setValue("filtroEstado", "");
    cargarOperaciones();
}

function limpiarFiltrosProductos() {
    filtrosProductos.fechaInicio = null;
    filtrosProductos.fechaFin = null;
    filtrosProductos.proveedorId = null;
    filtrosProductos.origen = "";
    filtrosProductos.soloPendientesHistorial = false;
    setValue("filtroProductoFechaInicio", "");
    setValue("filtroProductoFechaFin", "");
    setValue("filtroProductoProveedor", "");
    setValue("filtroProductoOrigen", "");
    const check = document.getElementById("filtroProductoSinHistorial");
    if (check) check.checked = false;
    marcarProductosPendientes();
}

function setRangoRapido(tipo) {
    const hoy = new Date();
    let desde = new Date(hoy);
    if (tipo === "7") {
        desde.setDate(hoy.getDate() - 6);
    } else if (tipo === "30") {
        desde.setDate(hoy.getDate() - 29);
    }
    const inicio = formatDateInput(desde);
    const fin = formatDateInput(hoy);
    setValue("filtroFechaInicio", inicio);
    setValue("filtroFechaFin", fin);
    filtros.fechaInicio = inicio;
    filtros.fechaFin = fin;
    cargarOperaciones();
}

function setRangoRapidoProductos(tipo) {
    const hoy = new Date();
    let desde = new Date(hoy);
    if (tipo === "30") {
        desde.setDate(hoy.getDate() - 29);
    }
    const inicio = formatDateInput(desde);
    const fin = formatDateInput(hoy);
    setValue("filtroProductoFechaInicio", inicio);
    setValue("filtroProductoFechaFin", fin);
    filtrosProductos.fechaInicio = inicio;
    filtrosProductos.fechaFin = fin;
    marcarProductosPendientes();
}

function renderOrigen(origen) {
    if (!origen) return "-";
    if (origen === "COMPRA_DIRECTA") return "Compra directa";
    if (origen === "INVENTARIO") return "Inventario";
    return origen;
}

function renderEstadoBadge(estado) {
    if (estado === "REGULARIZADA") {
        return '<span class="badge bg-success">Regularizada</span>';
    }
    return '<span class="badge bg-warning text-dark">Pendiente</span>';
}

function fmtFechaHora(value) {
    if (!value) return "-";
    const fecha = new Date(value);
    if (Number.isNaN(fecha.getTime())) return "-";
    return fecha.toLocaleString("es-PE", {
        year: "numeric",
        month: "2-digit",
        day: "2-digit",
        hour: "2-digit",
        minute: "2-digit"
    });
}

function fmtFecha(value) {
    if (!value) return "-";
    const fecha = new Date(value);
    if (Number.isNaN(fecha.getTime())) return "-";
    return fecha.toLocaleDateString("es-PE", {
        year: "numeric",
        month: "2-digit",
        day: "2-digit"
    });
}

function fmtNumero(value) {
    if (value == null) return "-";
    return new Intl.NumberFormat("es-PE").format(value);
}

function fmtMoneda(value) {
    if (value == null) return "-";
    return new Intl.NumberFormat("es-PE", {
        style: "currency",
        currency: "PEN",
        minimumFractionDigits: 2
    }).format(value);
}

function formatMovIds(value) {
    if (!value) return "-";
    const ids = String(value)
        .split(",")
        .map((id) => id.trim())
        .filter((id) => id.length);
    if (!ids.length) return "-";
    return ids.map((id) => (id.startsWith("#") ? id : `#${id}`)).join(", ");
}

function renderLink(url) {
    if (!url) return "-";
    const safe = esc(url);
    const isLink = /^https?:\/\//i.test(url) || url.startsWith("/");
    if (!isLink) return safe;
    return `<a href="${safe}" target="_blank" rel="noopener">${safe}</a>`;
}

function esc(value) {
    return String(value || "")
        .replace(/&/g, "&amp;")
        .replace(/</g, "&lt;")
        .replace(/>/g, "&gt;")
        .replace(/"/g, "&quot;")
        .replace(/'/g, "&#39;");
}

function setValue(id, value) {
    const el = document.getElementById(id);
    if (el) el.value = value;
}

function setText(id, value) {
    const el = document.getElementById(id);
    if (el) el.textContent = value;
}

function setLoading(spinner, visible) {
    if (!spinner) return;
    spinner.classList.toggle("d-none", !visible);
}

function formatDateInput(date) {
    const year = date.getFullYear();
    const month = `${date.getMonth() + 1}`.padStart(2, "0");
    const day = `${date.getDate()}`.padStart(2, "0");
    return `${year}-${month}-${day}`;
}

function toastSuccess(message) {
    if (window.UIFeedback?.toastSuccess) {
        window.UIFeedback.toastSuccess(message);
    }
}

function toastError(message) {
    if (window.UIFeedback?.toastError) {
        window.UIFeedback.toastError(message);
    }
}

function toastWarning(message) {
    if (window.UIFeedback?.toastWarning) {
        window.UIFeedback.toastWarning(message);
    }
}
