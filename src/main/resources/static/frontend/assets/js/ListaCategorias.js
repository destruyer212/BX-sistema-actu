let categorias = [];
let categoriaModal;
const filtros = { nombre: "", estado: "" };

document.addEventListener("DOMContentLoaded", () => {
    categoriaModal = new bootstrap.Modal(document.getElementById("categoriaModal"));
    cargarCategorias();
    inicializarFiltros();
});

function inicializarFiltros() {
    const inputNombre = document.getElementById("filtroNombre");
    const selectEstado = document.getElementById("filtroEstado");
    const btnLimpiar = document.getElementById("btnLimpiar");
    const btnPdf = document.getElementById("btnPdf");
    const btnExcelWin = document.getElementById("btnExcelWin");
    const btnExcelMac = document.getElementById("btnExcelMac");

    inputNombre?.addEventListener("input", () => {
        filtros.nombre = (inputNombre.value || "").trim().toLowerCase();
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
}

function cargarCategorias() {
    fetch("/api/categorias", { headers: buildHeaders(), credentials: "include" })
        .then(r => r.ok ? r.json() : Promise.reject())
        .then(data => {
            categorias = data.content || [];
            renderTabla();
        })
        .catch(() => renderError("No se pudieron cargar las categorías"));
}

function renderTabla() {
    const tbody = document.getElementById("categoriasBody");
    const lista = getCategoriasFiltradas();
    if (!lista.length) {
        tbody.innerHTML = '<tr><td colspan="7" class="text-center text-muted">No hay categorías</td></tr>';
        return;
    }
    tbody.innerHTML = lista.map(c => `
        <tr>
            <td>${esc(c.nombre)}</td>
            <td>${esc(c.detalle || "-")}</td>
            <td><span class="badge estado-badge ${normalize(c.estado) === 'activo' ? 'estado-activo' : 'estado-inactivo'}">${esc(c.estado)}</span></td>
            <td>${esc(fmt(c.fechaCreacion))}</td>
            <td>${esc(fmt(c.fechaEdicion))}</td>
            <td>${esc(fmt(c.fechaBaja))}</td>
            <td class="d-flex bx-card-actions">
              <button class="btn btn-sm btn-outline-info btn-accion-table" onclick="editarCategoria(${c.id})">EDITAR</button>
              <button class="btn btn-sm ${c.estado === 'Activo' ? 'btn-outline-danger' : 'btn-outline-success'} btn-accion-table"
                      onclick="toggleCategoria(${c.id}, '${c.estado}')">
                ${c.estado === 'Activo' ? 'INACTIVAR' : 'ACTIVAR'}
              </button>
            </td>
        </tr>
    `).join("");
}

function getCategoriasFiltradas() {
    return categorias.filter((c) => {
        const matchNombre = !filtros.nombre
            || (c.nombre || "").toLowerCase().includes(filtros.nombre)
            || (c.detalle || "").toLowerCase().includes(filtros.nombre);
        const matchEstado = !filtros.estado || normalize(c.estado) === filtros.estado;
        return matchNombre && matchEstado;
    });
}

function limpiarFiltros() {
    const inputNombre = document.getElementById("filtroNombre");
    const selectEstado = document.getElementById("filtroEstado");
    if (inputNombre) inputNombre.value = "";
    if (selectEstado) selectEstado.value = "";
    filtros.nombre = "";
    filtros.estado = "";
    renderTabla();
}

function openCategoriaModal(categoria) {
    document.getElementById("categoriaModalError").textContent = "";
    document.getElementById("categoriaForm").reset();
    document.getElementById("categoriaId").value = categoria?.id || "";
    document.getElementById("nombreInput").value = categoria?.nombre || "";
    document.getElementById("detalleInput").value = categoria?.detalle || "";
    document.getElementById("estadoInput").value = categoria?.estado || "Activo";
    document.getElementById("categoriaModalTitle").textContent = categoria ? "Editar Categoría" : "Crear Categoría";
    categoriaModal.show();
}

function editarCategoria(id) {
    const cat = categorias.find(x => x.id === id);
    if (!cat) return;
    openCategoriaModal(cat);
}

function guardarCategoria() {
    const error = document.getElementById("categoriaModalError");
    error.textContent = "";
    const btnGuardar = document.querySelector("#categoriaModal .btn-warning");
    btnGuardar.disabled = true;
    btnGuardar.innerHTML = '<span class="spinner-border spinner-border-sm me-1"></span>Guardando...';

    const payload = {
        nombre: document.getElementById("nombreInput").value.trim(),
        detalle: document.getElementById("detalleInput").value.trim(),
        estado: document.getElementById("estadoInput").value
    };

    if (!payload.nombre || !payload.estado) {
        error.textContent = "Completa los campos obligatorios";
        resetBtn();
        return;
    }

    const id = document.getElementById("categoriaId").value;
    const method = id ? "PUT" : "POST";
    const url = id ? `/api/categorias/${id}` : "/api/categorias";
    fetch(url, {
        method,
        headers: buildHeaders({ "Content-Type": "application/json" }),
        credentials: "include",
        body: JSON.stringify(payload)
    }).then(r => r.ok ? r.json() : r.json().catch(() => ({})).then(x => Promise.reject(x)))
            .then(() => {
                categoriaModal.hide();
                cargarCategorias();
            })
            .catch(() => {
                error.textContent = "Error al guardar la categoría";
            })
            .finally(resetBtn);

    function resetBtn() {
        btnGuardar.disabled = false;
        btnGuardar.innerHTML = '<i class="bi bi-arrow-repeat"></i> GUARDAR';
    }
}

function toggleCategoria(id, estadoActual) {
    const activar = estadoActual === "Inactivo";
    const msg = activar ? "¿Activar esta categoría?" : "¿Inactivar esta categoría?";
    if (!confirm(msg)) return;
    fetch(`/api/categorias/${id}/toggle-estado`, {
        method: "POST",
        headers: buildHeaders(),
        credentials: "include"
    }).then(r => r.ok ? r.json() : Promise.reject())
            .then(() => cargarCategorias())
            .catch(() => alert("Error al actualizar estado"));
}

function buildHeaders(extra = {}) {
    return { ...extra };
}

function renderError(msg) {
    const tbody = document.getElementById("categoriasBody");
    if (tbody) {
        tbody.innerHTML = `<tr><td colspan="7" class="text-center text-danger">${msg || "Error al cargar"}</td></tr>`;
    }
}

function fmt(date) {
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
    const data = getCategoriasFiltradas();
    if (!data.length) {
        notificar("No hay datos para exportar");
        return;
    }
    const filas = data.map(c => `
        <tr>
            <td>${c.id}</td>
            <td>${esc(c.nombre)}</td>
            <td>${esc(c.detalle || "")}</td>
            <td>${esc(c.estado)}</td>
            <td>${fmt(c.fechaCreacion)}</td>
            <td>${fmt(c.fechaEdicion)}</td>
            <td>${fmt(c.fechaBaja)}</td>
        </tr>
    `).join("");
    const html = `
        <html>
        <head>
            <title>Categorías</title>
            <style>
                body { font-family: Arial, sans-serif; margin: 20px; }
                h3 { margin-bottom: 10px; }
                table { width: 100%; border-collapse: collapse; }
                th, td { border: 1px solid #ccc; padding: 6px; font-size: 12px; }
                th { background: #f1f1f1; text-align: left; }
            </style>
        </head>
        <body>
            <h3>Categorías</h3>
            <table>
                <thead>
                    <tr>
                        <th>ID</th><th>Nombre</th><th>Detalle</th><th>Estado</th><th>F. Creación</th><th>F. Edición</th><th>F. Baja</th>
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
    const data = getCategoriasFiltradas();
    if (!data.length) {
        notificar("No hay datos para exportar");
        return;
    }
    const headers = ["ID","Nombre","Detalle","Estado","F. Creación","F. Edición","F. Baja"];
    const filas = data.map(c => [
        c.id,
        c.nombre || "",
        c.detalle || "",
        c.estado || "",
        fmt(c.fechaCreacion),
        fmt(c.fechaEdicion),
        fmt(c.fechaBaja)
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
    link.download = "categorias_windows.xls";
    document.body.appendChild(link);
    link.click();
    document.body.removeChild(link);
    URL.revokeObjectURL(url);
}

function exportarExcelMac() {
    const data = getCategoriasFiltradas();
    if (!data.length) {
        notificar("No hay datos para exportar");
        return;
    }
    const headers = ["ID","Nombre","Detalle","Estado","F. Creación","F. Edición","F. Baja"];
    const filas = data.map(c => [
        c.id,
        c.nombre || "",
        c.detalle || "",
        c.estado || "",
        fmt(c.fechaCreacion),
        fmt(c.fechaEdicion),
        fmt(c.fechaBaja)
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
    link.download = "categorias_macos.xls";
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
