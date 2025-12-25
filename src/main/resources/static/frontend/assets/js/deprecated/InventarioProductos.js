let inventario = [];
let tiposMovimiento = [];
let almacenes = [];
let ajusteModal;

document.addEventListener("DOMContentLoaded", async () => {
    ajusteModal = new bootstrap.Modal(document.getElementById("ajusteModal"));
    await Promise.all([cargarTiposMovimiento(), cargarAlmacenes(), cargarInventario()]);
    inicializarBotones();
});

function inicializarBotones() {
    document.getElementById("btnRefrescar")?.addEventListener("click", cargarInventario);
}

function cargarInventario() {
    return http.get("/api/inventario/productos")
        .then(r => {
            const data = r.data || [];
            inventario = Array.isArray(data) ? data : (data.content || []);
            renderTabla();
        })
        .catch(() => renderError("No se pudo cargar inventario"));
}

function cargarTiposMovimiento() {
    return http.get("/api/tipos-movimiento")
        .then(r => {
            tiposMovimiento = r.data || [];
            renderOptions("tipoMovimientoInput", tiposMovimiento, "id", "nombre");
        })
        .catch(() => renderOptions("tipoMovimientoInput", [], "id", "nombre"));
}

function cargarAlmacenes() {
    return http.get("/api/almacenes")
        .then(r => {
            almacenes = r.data || [];
            renderOptions("almacenInput", almacenes, "id", "nombre");
        })
        .catch(() => renderOptions("almacenInput", [], "id", "nombre"));
}

function renderOptions(selectId, data, valueKey, labelKey) {
    const select = document.getElementById(selectId);
    if (!select) return;
    select.innerHTML = data.map(item =>
        `<option value="${esc(item[valueKey])}">${esc(item[labelKey])}</option>`
    ).join("");
}

function renderTabla() {
    const tbody = document.getElementById("inventarioBody");
    if (!tbody) return;
    if (!inventario.length) {
        tbody.innerHTML = '<tr><td colspan="9" class="text-center text-muted">Sin productos</td></tr>';
        return;
    }
    tbody.innerHTML = inventario.map(p => `
        <tr>
            <td>${esc(p.codigoInventario || p.codInventario || "-")}</td>
            <td>${esc(p.nombre || p.descripcion || "-")}</td>
            <td>${esc(p.categoriaNombre || p.categoria || "-")}</td>
            <td><span class="badge ${normalize(p.estado) === 'activo' ? 'badge-estado-activo' : 'badge-estado-inactivo'}">${esc(p.estado || "-")}</span></td>
            <td class="stock-col">${fmtStock(p.stockAlmacen1)}</td>
            <td class="stock-col">${fmtStock(p.stockAlmacen2)}</td>
            <td class="stock-col fw-bold">${fmtStock(p.stockTotal)}</td>
            <td class="d-flex inv-actions">
                <button class="btn btn-sm btn-outline-info" onclick="abrirAjuste(${p.id})">EDITAR</button>
            </td>
        </tr>
    `).join("");
}

function abrirAjuste(productoId) {
    const prod = inventario.find(p => p.id === productoId);
    if (!prod) return;
    document.getElementById("ajusteProductoId").value = prod.id;
    document.getElementById("ajusteProductoNombre").textContent = prod.nombre || prod.descripcion || "-";
    document.getElementById("ajusteProductoCodigo").textContent = prod.codigoInventario || prod.codInventario || "-";
    document.getElementById("ajusteCantidad").value = "";
    document.getElementById("ajusteDetalle").value = "";
    ajusteModal.show();
}

function guardarAjuste() {
    const productoId = document.getElementById("ajusteProductoId").value;
    const tipoMovimientoId = document.getElementById("tipoMovimientoInput").value;
    const almacenId = document.getElementById("almacenInput").value;
    const cantidad = Number(document.getElementById("ajusteCantidad").value);
    const detalle = document.getElementById("ajusteDetalle").value.trim();
    const errorBox = document.getElementById("ajusteError");

    errorBox.textContent = "";
    if (!productoId || !tipoMovimientoId || !almacenId || !cantidad || isNaN(cantidad) || cantidad <= 0) {
        errorBox.textContent = "Completa los campos obligatorios con valores válidos.";
        return;
    }

    const payload = {
        productoId,
        tipoMovimientoId,
        almacenId,
        cantidad,
        motivo: detalle || "AJUSTE",
        detalle: detalle || "Ajuste de stock",
    };
    const btn = document.getElementById("ajusteGuardarBtn");
    btn.disabled = true;
    btn.innerHTML = '<span class="spinner-border spinner-border-sm me-1"></span>Guardando...';

    http.post("/api/movimientos", payload)
        .then(() => {
            ajusteModal.hide();
            return cargarInventario();
        })
        .catch(() => {
            errorBox.textContent = "Error al guardar el movimiento.";
        })
        .finally(() => {
            btn.disabled = false;
            btn.innerHTML = '<i class="bi bi-arrow-repeat"></i> GUARDAR';
        });
}

function renderError(msg) {
    const tbody = document.getElementById("inventarioBody");
    if (tbody) {
        tbody.innerHTML = `<tr><td colspan="9" class="text-center text-danger">${msg || "Error"}</td></tr>`;
    }
}

function fmtStock(value) {
    const n = Number(value);
    return isNaN(n) ? "0" : n.toLocaleString("es-PE");
}

function esc(value) {
    const str = value == null ? "" : String(value);
    return str
        .replace(/&/g, "&amp;")
        .replace(/</g, "&lt;")
        .replace(/>/g, "&gt;")
        .replace(/"/g, "&quot;")
        .replace(/'/g, "&#39;");
}

function normalize(value) {
    return (value || "").toString().trim().toLowerCase();
}
