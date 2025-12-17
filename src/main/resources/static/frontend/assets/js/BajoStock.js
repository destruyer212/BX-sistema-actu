const UMBRAL_STOCK = 10;

document.addEventListener("DOMContentLoaded", async () => {
    if (window.httpReady) await window.httpReady;
    cargarBajoStock();
});

function cargarBajoStock() {
    const body1 = document.getElementById("almacen1Body");
    const body2 = document.getElementById("almacen2Body");
    if (body1) body1.innerHTML = '<tr><td colspan="3" class="text-center text-muted">Cargando...</td></tr>';
    if (body2) body2.innerHTML = '<tr><td colspan="3" class="text-center text-muted">Cargando...</td></tr>';

    http.get("/api/inventario/productos")
        .then(r => {
            const data = Array.isArray(r.data) ? r.data : (r.data?.content || []);
            renderAlmacen(data, "almacen1Body", "stockAlmacen1");
            renderAlmacen(data, "almacen2Body", "stockAlmacen2");
        })
        .catch(() => {
            if (body1) body1.innerHTML = '<tr><td colspan="4" class="text-center text-danger">No se pudo cargar</td></tr>';
            if (body2) body2.innerHTML = '<tr><td colspan="4" class="text-center text-danger">No se pudo cargar</td></tr>';
        });
}

function renderAlmacen(productos, tbodyId, stockKey) {
    const tbody = document.getElementById(tbodyId);
    if (!tbody) return;
    const items = productos.filter(p => Number(p[stockKey] || 0) < UMBRAL_STOCK);
    if (!items.length) {
        tbody.innerHTML = '<tr><td colspan="3" class="text-center text-success">Sin productos bajo stock</td></tr>';
        return;
    }
    tbody.innerHTML = items.map(p => {
        const stock = Number(p[stockKey] || 0);
        return `
            <tr class="${stock < UMBRAL_STOCK ? "low-stock-row" : ""}">
                <td>${esc(p.codigoInventario || p.codInventario || "-")}</td>
                <td>${esc(p.nombre || "-")}</td>
                <td class="stock-col fw-bold text-danger">${fmt(stock)} uds</td>
            </tr>
        `;
    }).join("");
}

function fmt(value) {
    const n = Number(value);
    return isNaN(n) ? "-" : n.toLocaleString("es-PE");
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
