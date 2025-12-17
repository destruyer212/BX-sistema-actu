let productos = [];
let categorias = [];
let productoModal;
const filtros = { texto: "", categoria: "", estado: "" };

document.addEventListener("DOMContentLoaded", async () => {
    productoModal = new bootstrap.Modal(document.getElementById("productoModal"));
    await cargarCategorias();
    await cargarProductos();
    inicializarFiltros();
});

function inicializarFiltros() {
    const inputTexto = document.getElementById("filtroTexto");
    const selectCategoria = document.getElementById("filtroCategoria");
    const selectEstado = document.getElementById("filtroEstado");
    const btnLimpiar = document.getElementById("btnLimpiar");
    const btnPdf = document.getElementById("btnPdf");
    const btnExcelWin = document.getElementById("btnExcelWin");
    const btnExcelMac = document.getElementById("btnExcelMac");
    const tipoMovimiento = document.getElementById("tipoMovimientoSelect");
    const almacenOrigen = document.getElementById("almacenOrigenSelect");
    const almacenDestino = document.getElementById("almacenDestinoSelect");

    inputTexto?.addEventListener("input", () => {
        filtros.texto = (inputTexto.value || "").trim().toLowerCase();
        renderTabla();
    });
    selectCategoria?.addEventListener("change", () => {
        filtros.categoria = (selectCategoria.value || "").toLowerCase();
        renderTabla();
    });
    selectEstado?.addEventListener("change", () => {
        filtros.estado = (selectEstado.value || "").toLowerCase();
        renderTabla();
    });
    btnLimpiar?.addEventListener("click", limpiarFiltros);
    btnPdf?.addEventListener("click", exportarPDF);
    btnExcelWin?.addEventListener("click", exportarExcelWindows);
    btnExcelMac?.addEventListener("click", exportarExcelMac);
    tipoMovimiento?.addEventListener("change", toggleTrasladoCampos);
    almacenOrigen?.addEventListener("change", () => syncAlmacenes("origen"));
    almacenDestino?.addEventListener("change", () => syncAlmacenes("destino"));
}

function cargarCategorias() {
    return http.get("/api/categorias")
        .then(r => {
            const data = r.data || {};
            categorias = data.content || [];
            renderCategoriasSelects();
        })
        .catch(() => {
            categorias = [];
            renderCategoriasSelects();
        });
}

function renderCategoriasSelects() {
    const options = ['<option value="">Todas</option>'].concat(
        categorias.map(c => `<option value="${esc(c.nombre)}">${esc(c.nombre)}</option>`)
    ).join("");
    const filtro = document.getElementById("filtroCategoria");
    if (filtro) filtro.innerHTML = options;

    const modalSelect = document.getElementById("categoriaInput");
    if (modalSelect) {
        modalSelect.innerHTML = categorias.map(c => `<option value="${c.id}">${esc(c.nombre)}</option>`).join("");
    }
}

function cargarProductos() {
    return http.get("/api/productos")
        .then(r => {
            const data = r.data || {};
            productos = data.content || [];
            renderTabla();
        })
        .catch(() => renderError("No se pudieron cargar los productos"));
}

function renderTabla() {
    const tbody = document.getElementById("productosBody");
    if (!tbody) return;
    const lista = getProductosFiltrados();
    if (!lista.length) {
        tbody.innerHTML = '<tr><td colspan="9" class="text-center text-muted">No hay productos</td></tr>';
        return;
    }
    tbody.innerHTML = lista.map(p => `
        <tr>
            <td>${esc(p.codigoInventario || p.codInventario || "-")}</td>
            <td>${esc(p.nombre || p.descripcion || "-")}</td>
            <td>${esc(p.categoriaNombre || p.categoria || "-")}</td>
            <td><span class="badge estado-badge ${normalize(p.estado) === 'activo' ? 'estado-activo' : 'estado-inactivo'}">${esc(p.estado || "-")}</span></td>
            <td class="stock-col">${fmt(p.stockAlmacen1)}</td>
            <td class="stock-col">${fmt(p.stockAlmacen2)}</td>
            <td class="stock-col fw-bold">${fmt(p.stockTotal)}</td>
            <td>${esc(fmtFecha(p.fechaCreacion))}</td>
            <td class="d-flex bx-card-actions">
              <button class="btn btn-sm btn-outline-info btn-accion-table" onclick="editarProducto(${p.id})">EDITAR</button>
              <button class="btn btn-sm ${normalize(p.estado) === 'activo' ? 'btn-outline-danger' : 'btn-outline-success'} btn-accion-table"
                      onclick="toggleProducto(${p.id}, '${p.estado}')">
                ${normalize(p.estado) === 'activo' ? 'INACTIVAR' : 'ACTIVAR'}
              </button>
            </td>
        </tr>
    `).join("");
}

function getProductosFiltrados() {
    return productos.filter((p) => {
        const texto = filtros.texto;
        const matchTexto = !texto
            || (p.nombre || "").toLowerCase().includes(texto)
            || (p.descripcion || "").toLowerCase().includes(texto)
            || (p.codigoInventario || p.codInventario || "").toLowerCase().includes(texto);
        const matchCategoria = !filtros.categoria || normalize(p.categoriaNombre || p.categoria) === filtros.categoria;
        const matchEstado = !filtros.estado || normalize(p.estado) === filtros.estado;
        return matchTexto && matchCategoria && matchEstado;
    });
}

function limpiarFiltros() {
    const inputTexto = document.getElementById("filtroTexto");
    const selectCategoria = document.getElementById("filtroCategoria");
    const selectEstado = document.getElementById("filtroEstado");
    if (inputTexto) inputTexto.value = "";
    if (selectCategoria) selectCategoria.value = "";
    if (selectEstado) selectEstado.value = "";
    filtros.texto = "";
    filtros.categoria = "";
    filtros.estado = "";
    renderTabla();
}

function openProductoModal(producto) {
    document.getElementById("productoModalError").textContent = "";
    document.getElementById("productoForm").reset();
    document.getElementById("productoId").value = producto?.id || "";
    document.getElementById("codigoInput").value = producto?.codigoInventario || producto?.codInventario || "";
    document.getElementById("nombreInput").value = producto?.nombre || producto?.descripcion || "";
    document.getElementById("detalleInput").value = producto?.detalle || "";
    document.getElementById("categoriaInput").value = producto?.categoriaId || "";
    document.getElementById("precioUnitarioInput").value = producto?.precioUnitario ?? "";
    document.getElementById("precioCompraInput").value = producto?.precioCompra ?? "";
    document.getElementById("precioMayorInput").value = producto?.precioMayor ?? "";
    document.getElementById("precioPreferencialInput").value = producto?.precioPreferencial ?? "";
    document.getElementById("almacenStockSelect").value = "1";
    document.getElementById("stockInicialInput").value = "";
    document.getElementById("tipoMovimientoSelect").value = "ajuste";
    document.getElementById("almacenOrigenSelect").value = "";
    document.getElementById("almacenDestinoSelect").value = "";
    toggleTrasladoCampos();
    document.getElementById("productoModalTitle").textContent = producto ? "Editar Producto" : "Crear Producto";
    productoModal.show();
}

function editarProducto(id) {
    const p = productos.find(x => x.id === id);
    if (!p) return;
    openProductoModal(p);
}

function guardarProducto() {
    const error = document.getElementById("productoModalError");
    error.textContent = "";
    const btnGuardar = document.querySelector("#productoModal .btn-warning");
    btnGuardar.disabled = true;
    btnGuardar.innerHTML = '<span class="spinner-border spinner-border-sm me-1"></span>Guardando...';

    const almacenSeleccionado = document.getElementById("almacenStockSelect").value;
    const stockInicial = Number(document.getElementById("stockInicialInput").value) || 0;
    const esTraslado = document.getElementById("tipoMovimientoSelect").value === "traslado";
    const almacenOrigen = document.getElementById("almacenOrigenSelect").value;
    const almacenDestino = document.getElementById("almacenDestinoSelect").value;

    const payload = {
        codigoInventario: document.getElementById("codigoInput").value.trim(),
        nombre: document.getElementById("nombreInput").value.trim(),
        detalle: document.getElementById("detalleInput").value.trim(),
        categoriaId: document.getElementById("categoriaInput").value,
        precioUnitario: Number(document.getElementById("precioUnitarioInput").value),
        precioCompra: Number(document.getElementById("precioCompraInput").value) || 0,
        precioMayor: Number(document.getElementById("precioMayorInput").value) || 0,
        precioPreferencial: Number(document.getElementById("precioPreferencialInput").value) || 0,
        stockAlmacen1: esTraslado ? 0 : (almacenSeleccionado === "1" ? stockInicial : 0),
        stockAlmacen2: esTraslado ? 0 : (almacenSeleccionado === "2" ? stockInicial : 0),
        tipoMovimiento: document.getElementById("tipoMovimientoSelect").value,
        almacenOrigen: esTraslado ? almacenOrigen : null,
        almacenDestino: esTraslado ? almacenDestino : null
    };

    if (!payload.codigoInventario || !payload.nombre || !payload.categoriaId || payload.precioUnitario == null || isNaN(payload.precioUnitario)) {
        error.textContent = "Completa los campos obligatorios";
        resetBtn();
        return;
    }
    if (esTraslado) {
        if (!almacenOrigen || !almacenDestino || almacenOrigen === almacenDestino) {
            error.textContent = "Selecciona origen y destino distintos para traslado";
            resetBtn();
            return;
        }
    }

    const id = document.getElementById("productoId").value;
    const method = id ? "put" : "post";
    const url = id ? `/api/productos/${id}` : "/api/productos";
    http[method](url, payload)
        .then(() => {
            productoModal.hide();
            cargarProductos();
        })
        .catch(() => {
            error.textContent = "Error al guardar el producto";
        })
        .finally(resetBtn);

    function resetBtn() {
        btnGuardar.disabled = false;
        btnGuardar.innerHTML = '<i class="bi bi-arrow-repeat"></i> GUARDAR';
    }
}

function toggleTrasladoCampos() {
    const esTraslado = document.getElementById("tipoMovimientoSelect")?.value === "traslado";
    const origenGroup = document.getElementById("origenGroup");
    const destinoGroup = document.getElementById("destinoGroup");
    const grupoAlmacenInicial = document.getElementById("grupoAlmacenInicial");
    const grupoStockInicial = document.getElementById("grupoStockInicial");
    if (origenGroup) origenGroup.classList.toggle("d-none", !esTraslado);
    if (destinoGroup) destinoGroup.classList.toggle("d-none", !esTraslado);
    if (grupoAlmacenInicial) grupoAlmacenInicial.classList.toggle("d-none", esTraslado);
    if (grupoStockInicial) grupoStockInicial.classList.toggle("d-none", esTraslado);
    if (esTraslado) {
        syncAlmacenes();
    }
}

function syncAlmacenes(changed) {
    const origen = document.getElementById("almacenOrigenSelect");
    const destino = document.getElementById("almacenDestinoSelect");
    if (!origen || !destino) return;

    const origenVal = origen.value;
    const destinoVal = destino.value;

    if (changed === "origen" && origenVal && destinoVal === origenVal) {
        destino.value = "";
    }
    if (changed === "destino" && destinoVal && origenVal === destinoVal) {
        origen.value = "";
    }

    [...destino.options].forEach(opt => {
        opt.disabled = origenVal && opt.value === origenVal;
    });
    if (destino.value === origenVal) {
        const firstEnabled = [...destino.options].find(o => !o.disabled);
        destino.value = firstEnabled ? firstEnabled.value : "";
    }

    [...origen.options].forEach(opt => {
        opt.disabled = destinoVal && opt.value === destinoVal;
    });
    if (origen.value === destinoVal) {
        const firstEnabled = [...origen.options].find(o => !o.disabled);
        origen.value = firstEnabled ? firstEnabled.value : "";
    }
}

function toggleProducto(id, estadoActual) {
    const activar = normalize(estadoActual) === "inactivo";
    const msg = activar ? "¿Activar este producto?" : "¿Inactivar este producto?";
    if (!confirm(msg)) return;
    http.post(`/api/productos/${id}/toggle-estado`)
        .then(() => cargarProductos())
        .catch(() => alert("Error al actualizar estado"));
}

function renderError(msg) {
    const tbody = document.getElementById("productosBody");
    if (tbody) {
        tbody.innerHTML = `<tr><td colspan="9" class="text-center text-danger">${msg || "Error al cargar"}</td></tr>`;
    }
}

function fmt(value) {
    const n = Number(value);
    return isNaN(n) ? "-" : n.toLocaleString("es-PE");
}

function fmtFecha(date) {
    if (!date) return "-";
    try {
        let d;
        if (Array.isArray(date)) {
            d = new Date(date[0], (date[1] || 1) - 1, date[2] || 1, date[3] || 0, date[4] || 0, date[5] || 0);
        } else {
            d = new Date(date);
        }
        return isNaN(d.getTime()) ? "-" : d.toLocaleString("es-PE", { timeZone: "America/Lima" });
    } catch (e) {
        return "-";
    }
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

function exportarPDF() {
    const data = getProductosFiltrados();
    if (!data.length) {
        notificar("No hay datos para exportar");
        return;
    }
    const filas = data.map(p => `
        <tr>
            <td>${esc(p.codigoInventario || p.codInventario || "")}</td>
            <td>${esc(p.nombre || p.descripcion || "")}</td>
            <td>${esc(p.categoriaNombre || p.categoria || "")}</td>
            <td>${esc(p.estado || "")}</td>
            <td>${fmt(p.stockAlmacen1)}</td>
            <td>${fmt(p.stockAlmacen2)}</td>
            <td>${fmt(p.stockTotal)}</td>
            <td>${fmtFecha(p.fechaCreacion)}</td>
        </tr>
    `).join("");
    const html = `
        <html>
        <head>
            <title>Productos</title>
            <style>
                body { font-family: Arial, sans-serif; margin: 20px; }
                h3 { margin-bottom: 10px; }
                table { width: 100%; border-collapse: collapse; }
                th, td { border: 1px solid #ccc; padding: 6px; font-size: 12px; }
                th { background: #f1f1f1; text-align: left; }
            </style>
        </head>
        <body>
            <h3>Productos</h3>
            <table>
                <thead>
                    <tr>
                        <th>Código</th><th>Producto</th><th>Categoría</th><th>Estado</th><th>Almacén 1</th><th>Almacén 2</th><th>Total</th><th>F. Creación</th>
                    </tr>
                </thead>
                <tbody>${filas}</tbody>
            </table>
        </body>
        </html>
    `;
    const ventana = window.open("", "_blank");
    if (!ventana) {
        notificar("Habilita las ventanas emergentes para exportar");
        return;
    }
    ventana.document.write(html);
    ventana.document.close();
    ventana.focus();
    ventana.print();
}

function exportarExcelWindows() {
    const data = getProductosFiltrados();
    if (!data.length) {
        notificar("No hay datos para exportar");
        return;
    }
    const headers = ["Código","Producto","Categoría","Estado","Almacén 1","Almacén 2","Total","F. Creación"];
    const filas = data.map(p => [
        p.codigoInventario || p.codInventario || "",
        p.nombre || p.descripcion || "",
        p.categoriaNombre || p.categoria || "",
        p.estado || "",
        fmt(p.stockAlmacen1),
        fmt(p.stockAlmacen2),
        fmt(p.stockTotal),
        fmtFecha(p.fechaCreacion)
    ]);

    const tablaHtml = `
        <table border="1">
            <tr>${headers.map(h => `<th>${h}</th>`).join("")}</tr>
            ${filas.map(row => `<tr>${row.map(col => `<td>${(col ?? "").toString()}</td>`).join("")}</tr>`).join("")}
        </table>
    `;

    const blob = new Blob([`<html><head><meta charset="UTF-8"></head><body>${tablaHtml}</body></html>`], { type: "application/vnd.ms-excel" });
    const url = URL.createObjectURL(blob);
    const link = document.createElement("a");
    link.href = url;
    link.download = "productos_windows.xls";
    document.body.appendChild(link);
    link.click();
    document.body.removeChild(link);
    URL.revokeObjectURL(url);
}

function exportarExcelMac() {
    const data = getProductosFiltrados();
    if (!data.length) {
        notificar("No hay datos para exportar");
        return;
    }
    const headers = ["Código","Producto","Categoría","Estado","Almacén 1","Almacén 2","Total","F. Creación"];
    const filas = data.map(p => [
        p.codigoInventario || p.codInventario || "",
        p.nombre || p.descripcion || "",
        p.categoriaNombre || p.categoria || "",
        p.estado || "",
        fmt(p.stockAlmacen1),
        fmt(p.stockAlmacen2),
        fmt(p.stockTotal),
        fmtFecha(p.fechaCreacion)
    ]);

    const tablaHtml = `
        <table border="1">
            <tr>${headers.map(h => `<th>${h}</th>`).join("")}</tr>
            ${filas.map(row => `<tr>${row.map(col => `<td>${(col ?? "").toString()}</td>`).join("")}</tr>`).join("")}
        </table>
    `;

    const blob = new Blob([`<html><head><meta charset="UTF-8"></head><body>${tablaHtml}</body></html>`], { type: "application/vnd.ms-excel" });
    const url = URL.createObjectURL(blob);
    const link = document.createElement("a");
    link.href = url;
    link.download = "productos_macos.xls";
    document.body.appendChild(link);
    link.click();
    document.body.removeChild(link);
    URL.revokeObjectURL(url);
}

function notificar(msg) {
    if (typeof window.showToast === "function") {
        window.showToast(msg, 4000);
    } else {
        alert(msg);
    }
}
