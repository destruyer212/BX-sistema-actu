const API_PRODUCTOS = "/api/almacen/compras/productos";
const API_PROVEEDORES = "/api/proveedores";
const API_EVIDENCIAS = "/api/compras/operaciones";

let productoId = null;
let proveedores = [];
let modalEvidencias;

const filtros = {
    fechaInicio: null,
    fechaFin: null,
    proveedorId: null,
    origen: ""
};

const pagina = {
    page: 0,
    size: 20,
    total: 0,
    totalPages: 0,
    items: []
};

document.addEventListener("DOMContentLoaded", async () => {
    if (window.httpReady) {
        await window.httpReady;
    }
    modalEvidencias = new bootstrap.Modal(document.getElementById("evidenciasModal"));
    productoId = resolverProductoId();
    if (!productoId) {
        toastError("No se pudo resolver el producto.");
        return;
    }
    inicializarFiltros();
    inicializarAcciones();
    await cargarProveedores();
    await cargarProductoInfo();
    await cargarHistorial();
});

function resolverProductoId() {
    const match = window.location.pathname.match(/\/almacen\/compras\/productos\/(\d+)\/historial/);
    if (!match) return null;
    const id = Number(match[1]);
    return Number.isNaN(id) ? null : id;
}

function inicializarFiltros() {
    const fechaInicio = document.getElementById("hpFechaInicio");
    const fechaFin = document.getElementById("hpFechaFin");
    const proveedor = document.getElementById("hpProveedor");
    const origen = document.getElementById("hpOrigen");
    const btnHoy = document.getElementById("hpBtnHoy");
    const btn30 = document.getElementById("hpBtn30");
    const btnLimpiar = document.getElementById("hpLimpiar");

    fechaInicio?.addEventListener("change", () => {
        filtros.fechaInicio = fechaInicio.value || null;
        resetPagina();
        cargarHistorial();
    });
    fechaFin?.addEventListener("change", () => {
        filtros.fechaFin = fechaFin.value || null;
        resetPagina();
        cargarHistorial();
    });
    proveedor?.addEventListener("change", () => {
        const value = proveedor.value || null;
        filtros.proveedorId = value ? Number(value) : null;
        resetPagina();
        cargarHistorial();
    });
    origen?.addEventListener("change", () => {
        filtros.origen = origen.value || "";
        resetPagina();
        cargarHistorial();
    });
    btnHoy?.addEventListener("click", () => setRangoRapido("hoy"));
    btn30?.addEventListener("click", () => setRangoRapido("30"));
    btnLimpiar?.addEventListener("click", limpiarFiltros);
}

function inicializarAcciones() {
    document.getElementById("hpPrev")?.addEventListener("click", () => moverPagina(-1));
    document.getElementById("hpNext")?.addEventListener("click", () => moverPagina(1));
    document.getElementById("hpExportCsv")?.addEventListener("click", exportarCsv);
    document.getElementById("hpBody")?.addEventListener("click", manejarAccionTabla);
}

async function cargarProveedores() {
    try {
        const resp = await window.http.get(API_PROVEEDORES, { params: { estado: "ACTIVO" } });
        proveedores = Array.isArray(resp?.data) ? resp.data : [];
        const select = document.getElementById("hpProveedor");
        if (!select) return;
        const options = ['<option value="">Todos</option>'];
        proveedores.forEach((prov) => {
            const label = `${esc(prov.nombre || "-")} ${prov.numeroDocumento ? `(${esc(prov.numeroDocumento)})` : ""}`;
            options.push(`<option value="${prov.id}">${label}</option>`);
        });
        select.innerHTML = options.join("");
    } catch (error) {
        toastError("No se pudieron cargar proveedores.");
    }
}

async function cargarProductoInfo() {
    try {
        const resp = await window.http.get(`${API_PRODUCTOS}/${productoId}/info`);
        const info = resp?.data || {};
        setText("hpCodigo", info.codigoInventario || "-");
        setText("hpNombre", info.nombre || "-");
        setText("hpCategoria", info.categoria || "-");
        setText("hpModelo", info.modelo || "-");
    } catch (error) {
        toastError("No se pudo cargar la informacion del producto.");
    }
}

async function cargarHistorial() {
    const loading = document.getElementById("hpLoading");
    if (loading) loading.classList.remove("d-none");
    try {
        const params = {
            page: pagina.page,
            size: pagina.size
        };
        if (filtros.fechaInicio) params.fechaInicio = filtros.fechaInicio;
        if (filtros.fechaFin) params.fechaFin = filtros.fechaFin;
        if (filtros.proveedorId) params.proveedorId = filtros.proveedorId;
        if (filtros.origen) params.origen = filtros.origen;

        const resp = await window.http.get(`${API_PRODUCTOS}/${productoId}/historial-detalle`, { params });
        const data = resp?.data || {};
        pagina.items = Array.isArray(data.items) ? data.items : [];
        pagina.total = data.total || 0;
        pagina.totalPages = data.totalPages || 0;
        renderHistorial();
    } catch (error) {
        pagina.items = [];
        renderHistorial("No se pudo cargar el historial.");
        toastError("No se pudo cargar el historial.");
    } finally {
        if (loading) loading.classList.add("d-none");
    }
}

function renderHistorial(mensajeVacio) {
    const body = document.getElementById("hpBody");
    if (!body) return;
    if (!pagina.items.length) {
        const msg = mensajeVacio || "Sin historial para los filtros.";
        body.innerHTML = `<tr><td colspan="10" class="text-center text-muted py-4">${esc(msg)}</td></tr>`;
        actualizarPaginacion();
        actualizarRango();
        return;
    }

    const rows = pagina.items.map((item) => {
        const fecha = item.fecha ? fmtFechaHora(item.fecha) : "-";
        const origen = renderOrigen(item.origen);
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
                <td>${origen}</td>
                <td>${esc(proveedor)}</td>
                <td class="text-end">${precio}</td>
                <td class="text-end">${cantidad}</td>
                <td>${esc(registrado)}</td>
                <td>${observacion}</td>
                <td>
                    <div>${movIds}</div>
                    ${almacenes}
                </td>
                <td class="text-end">${operacionId ? `#${operacionId}` : "-"}</td>
                <td class="text-end">
                    <div class="historial-actions">
                        <button class="btn btn-outline-secondary btn-sm" data-action="ver-operacion"
                            data-operacion="${operacionId}" ${disabled}>Operacion</button>
                        <button class="btn btn-outline-secondary btn-sm" data-action="ver-evidencias"
                            data-operacion="${operacionId}" ${disabled}>Evidencias</button>
                    </div>
                </td>
            </tr>
        `;
    }).join("");

    body.innerHTML = rows;
    actualizarPaginacion();
    actualizarRango();
}

function actualizarPaginacion() {
    const prev = document.getElementById("hpPrev");
    const next = document.getElementById("hpNext");
    const info = document.getElementById("hpPageInfo");
    const totalPages = pagina.totalPages || 1;
    if (info) {
        info.textContent = `Pagina ${pagina.page + 1} de ${totalPages}`;
    }
    if (prev) prev.disabled = pagina.page <= 0;
    if (next) next.disabled = pagina.page + 1 >= totalPages;
}

function actualizarRango() {
    const info = document.getElementById("hpRangeInfo");
    if (!info) return;
    info.textContent = `Mostrando ${pagina.items.length} de ${pagina.total} registros`;
}

function moverPagina(delta) {
    const nextPage = pagina.page + delta;
    if (nextPage < 0 || nextPage >= pagina.totalPages) return;
    pagina.page = nextPage;
    cargarHistorial();
}

function resetPagina() {
    pagina.page = 0;
}

function setRangoRapido(tipo) {
    const hoy = new Date();
    let desde = new Date(hoy);
    if (tipo === "30") {
        desde.setDate(hoy.getDate() - 29);
    }
    const inicio = formatDateInput(desde);
    const fin = formatDateInput(hoy);
    setValue("hpFechaInicio", inicio);
    setValue("hpFechaFin", fin);
    filtros.fechaInicio = inicio;
    filtros.fechaFin = fin;
    resetPagina();
    cargarHistorial();
}

function limpiarFiltros() {
    filtros.fechaInicio = null;
    filtros.fechaFin = null;
    filtros.proveedorId = null;
    filtros.origen = "";
    setValue("hpFechaInicio", "");
    setValue("hpFechaFin", "");
    setValue("hpProveedor", "");
    setValue("hpOrigen", "");
    resetPagina();
    cargarHistorial();
}

function manejarAccionTabla(event) {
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

function exportarCsv() {
    if (!pagina.items.length) {
        toastWarning("No hay datos para exportar.");
        return;
    }
    const headers = ["Fecha", "Origen", "Proveedor", "Precio", "Cantidad", "Registrado por", "Observacion", "Mov IDs", "Operacion"];
    const rows = pagina.items.map((item) => {
        return [
            item.fecha ? fmtFechaHora(item.fecha) : "",
            renderOrigen(item.origen),
            item.proveedorNombre || "",
            item.precio != null ? item.precio : "",
            item.cantidadTotal != null ? item.cantidadTotal : "",
            item.registradoPorNombre || "",
            item.observacion || "",
            formatMovIds(item.movimientoIds),
            item.operacionCompraId ? `#${item.operacionCompraId}` : ""
        ];
    });
    const csv = [headers, ...rows]
        .map((line) => line.map(valorCsv).join(","))
        .join("\n");
    const blob = new Blob([csv], { type: "text/csv;charset=utf-8;" });
    const link = document.createElement("a");
    link.href = URL.createObjectURL(blob);
    link.download = `historial_producto_${productoId}.csv`;
    document.body.appendChild(link);
    link.click();
    document.body.removeChild(link);
    URL.revokeObjectURL(link.href);
}

function valorCsv(value) {
    const str = value == null ? "" : String(value);
    if (str.includes(",") || str.includes("\"") || str.includes("\n")) {
        return `"${str.replace(/\"/g, "\"\"")}"`;
    }
    return str;
}

function renderOrigen(origen) {
    if (!origen) return "-";
    if (origen === "COMPRA_DIRECTA") return "Compra directa";
    if (origen === "INVENTARIO") return "Inventario";
    return origen;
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
        .replace(/\"/g, "&quot;")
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
