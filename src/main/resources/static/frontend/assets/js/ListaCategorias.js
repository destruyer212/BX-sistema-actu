let categorias = [];
let categoriaModal;
const filtros = { nombre: "", estado: "" };
const VALIDATE_DEBOUNCE_MS = 300;
let validarNombreTimer;
let validarNombreSeq = 0;
let nombreValidando = false;
let nombreDuplicado = false;
let guardandoCategoria = false;
let ultimoNombreValidado = "";
let ultimoExcludeId = "";

document.addEventListener("DOMContentLoaded", () => {
    categoriaModal = new bootstrap.Modal(document.getElementById("categoriaModal"));
    cargarCategorias();
    inicializarFiltros();
    inicializarValidacionNombre();
});

function inicializarFiltros() {
    const inputNombre = document.getElementById("filtroNombre");
    const selectEstado = document.getElementById("filtroEstado");
    const btnLimpiar = document.getElementById("btnLimpiar");
    const btnPdf = document.getElementById("btnPdf");
    const btnExcelWin = document.getElementById("btnExcelWin");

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
}

function cargarCategorias() {
    http.get("/api/categorias")
        .then(r => {
            const data = r.data || {};
            categorias = data.content || [];
            renderTabla();
        })
        .catch(() => renderError("No se pudieron cargar las categorías"));
}

function renderTabla() {
    const grid = document.getElementById("categoriasCardGrid");
    const tbody = document.getElementById("categoriasBody");
    if (!grid && !tbody) return;
    const lista = getCategoriasFiltradas();
    if (!lista.length) {
        if (grid) {
            grid.innerHTML = '<div class="categorias-item-card categorias-item-card--empty text-muted text-center">No hay categorías</div>';
        }
        if (tbody) {
            tbody.innerHTML = '<tr><td colspan="7" class="text-center text-muted">No hay categorías</td></tr>';
        }
        return;
    }
    if (grid) {
        grid.innerHTML = lista.map(c => {
            const estadoNormalizado = normalize(c.estado);
            const estadoClase = estadoNormalizado === "activo" ? "categorias-badge--active" : "categorias-badge--inactive";
            const detalle = c.detalle ? esc(c.detalle) : "-";
            return `
                <div class="categorias-item-card">
                    <div class="categorias-item-header">
                        <div>
                            <div class="categorias-item-name">${esc(c.nombre || "-")}</div>
                            <div class="categorias-item-subtitle">Catálogo</div>
                        </div>
                        <span class="categorias-badge ${estadoClase}">${esc(c.estado || "-")}</span>
                    </div>
                    <div class="categorias-item-meta">
                        <div class="categorias-meta-row categorias-meta-row--full">
                            <span class="categorias-meta-label">Detalle</span>
                            <div class="categorias-meta-value">${detalle}</div>
                        </div>
                        <div class="categorias-meta-row">
                            <span class="categorias-meta-label">Creación</span>
                            <div class="categorias-meta-value">${esc(fmt(c.fechaCreacion))}</div>
                            <div class="categorias-meta-sub">Registro</div>
                        </div>
                        <div class="categorias-meta-row">
                            <span class="categorias-meta-label">Edición</span>
                            <div class="categorias-meta-value">${esc(fmt(c.fechaEdicion))}</div>
                            <div class="categorias-meta-sub">Último cambio</div>
                        </div>
                        <div class="categorias-meta-row">
                            <span class="categorias-meta-label">Baja</span>
                            <div class="categorias-meta-value">${esc(fmt(c.fechaBaja))}</div>
                            <div class="categorias-meta-sub">Estado</div>
                        </div>
                    </div>
                    <div class="categorias-item-actions">
                        <button class="btn btn-sm btn-outline-info categorias-action-btn" onclick="editarCategoria(${c.id})">Editar</button>
                        <button class="btn btn-sm categorias-action-btn ${c.estado === 'Activo' ? 'btn-outline-danger' : 'btn-outline-success'}"
                                onclick="toggleCategoria(${c.id}, '${c.estado}')">
                            ${c.estado === 'Activo' ? 'Inactivar' : 'Activar'}
                        </button>
                    </div>
                </div>
            `;
        }).join("");
    }
    if (tbody) {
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
                  <button class="btn btn-sm btn-toggle-estado ${c.estado === 'Activo' ? 'btn-danger' : 'btn-success'}"
                          onclick="toggleCategoria(${c.id}, '${c.estado}')">
                    ${c.estado === 'Activo' ? 'INACTIVAR' : 'ACTIVAR'}
                  </button>
                </td>
            </tr>
        `).join("");
    }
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
    resetNombreValidacion();
    programarValidacionNombre(true);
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
    const nombre = getNombreCategoria();
    if (!nombre) {
        error.textContent = "Completa los campos obligatorios";
        actualizarEstadoBotonGuardar();
        return;
    }
    if (nombreValidando) {
        actualizarEstadoBotonGuardar();
        return;
    }
    if (nombreDuplicado) {
        mostrarErrorNombre(true);
        actualizarEstadoBotonGuardar();
        return;
    }
    setGuardandoCategoria(true);

    const payload = {
        nombre,
        detalle: (document.getElementById("detalleInput").value || "").trim(),
        estado: document.getElementById("estadoInput").value
    };

    if (!payload.nombre || !payload.estado) {
        error.textContent = "Completa los campos obligatorios";
        setGuardandoCategoria(false);
        return;
    }

    const id = document.getElementById("categoriaId").value;
    const method = id ? "put" : "post";
    const url = id ? `/api/categorias/${id}` : "/api/categorias";
    http[method](url, payload)
        .then(() => {
            categoriaModal.hide();
            cargarCategorias();
        })
        .catch((err) => {
            const message = err?.response?.data?.message || "";
            if (message === "Ya existe una categoría con ese nombre") {
                nombreDuplicado = true;
                mostrarErrorNombre(true);
                actualizarEstadoBotonGuardar();
                return;
            }
            error.textContent = "Error al guardar la categoría";
        })
        .finally(() => setGuardandoCategoria(false));
}

function toggleCategoria(id, estadoActual) {
    const activar = estadoActual === "Inactivo";
    const msg = activar ? "¿Activar esta categoría?" : "¿Inactivar esta categoría?";
    mostrarConfirmacionCategoria(msg, () => {
        http.post(`/api/categorias/${id}/toggle-estado`)
            .then(() => cargarCategorias())
            .catch(() => alert("Error al actualizar estado"));
    });
}

function renderError(msg) {
    const grid = document.getElementById("categoriasCardGrid");
    if (grid) {
        grid.innerHTML = `<div class="categorias-item-card categorias-item-card--empty text-danger text-center">${msg || "Error al cargar"}</div>`;
        return;
    }
    const tbody = document.getElementById("categoriasBody");
    if (tbody) {
        tbody.innerHTML = `<tr><td colspan="7" class="text-center text-danger">${msg || "Error al cargar"}</td></tr>`;
    }
}

function fmt(date) {
    if (!date) return "-";
    try {
        let d = date;
        if (Array.isArray(date)) {
            d = new Date(date[0], (date[1] || 1) - 1, date[2] || 1, date[3] || 0, date[4] || 0, date[5] || 0);
        }
        if (window.DateUtils?.formatDateTime) {
            return window.DateUtils.formatDateTime(d) || "-";
        }
        const parsed = new Date(d);
        return isNaN(parsed.getTime()) ? "-" : parsed.toLocaleString("es-PE", { timeZone: "America/Lima" });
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

function mostrarConfirmacionCategoria(mensaje, onConfirm) {
    let modalEl = document.getElementById("confirmModalCategoria");
    if (!modalEl) {
        const html = `
        <div class="modal fade" id="confirmModalCategoria" tabindex="-1" aria-hidden="true">
          <div class="modal-dialog modal-dialog-centered">
            <div class="modal-content">
              <div class="modal-header bg-warning-subtle">
                <h6 class="modal-title fw-bold text-dark mb-0">Confirmar acción</h6>
                <button type="button" class="btn-close" data-bs-dismiss="modal" aria-label="Close"></button>
              </div>
              <div class="modal-body">
                <p id="confirmModalCategoriaMsg" class="mb-0"></p>
              </div>
              <div class="modal-footer">
                <button type="button" class="btn btn-secondary btn-sm" data-bs-dismiss="modal">Cancelar</button>
                <button type="button" class="btn btn-danger btn-sm" id="confirmModalCategoriaAceptar">Sí, continuar</button>
              </div>
            </div>
          </div>
        </div>`;
        document.body.insertAdjacentHTML("beforeend", html);
        modalEl = document.getElementById("confirmModalCategoria");
    }
    const msgEl = document.getElementById("confirmModalCategoriaMsg");
    if (msgEl) msgEl.textContent = mensaje || "¿Confirmar acción?";
    const btnAceptar = document.getElementById("confirmModalCategoriaAceptar");
    const modal = new bootstrap.Modal(modalEl);
    if (btnAceptar) {
        const handler = () => {
            if (typeof onConfirm === "function") onConfirm();
            modal.hide();
            btnAceptar.removeEventListener("click", handler);
        };
        btnAceptar.addEventListener("click", handler);
    }
    modal.show();
}

function normalize(value) {
    return (value || "").toString().trim().toLowerCase();
}

function inicializarValidacionNombre() {
    const nombreInput = document.getElementById("nombreInput");
    if (!nombreInput) return;
    nombreInput.addEventListener("input", () => {
        programarValidacionNombre();
    });
}

function programarValidacionNombre(immediate) {
    if (validarNombreTimer) {
        clearTimeout(validarNombreTimer);
    }
    if (immediate) {
        validarNombreCategoria();
        return;
    }
    validarNombreTimer = setTimeout(validarNombreCategoria, VALIDATE_DEBOUNCE_MS);
}

function validarNombreCategoria() {
    const nombre = getNombreCategoria();
    if (!nombre) {
        nombreValidando = false;
        nombreDuplicado = false;
        mostrarErrorNombre(false);
        actualizarEstadoBotonGuardar();
        return;
    }
    const normalized = normalize(nombre);
    const excludeId = getCategoriaId();
    const excludeKey = excludeId ? String(excludeId) : "";
    if (normalized === ultimoNombreValidado && excludeKey === ultimoExcludeId) {
        actualizarEstadoBotonGuardar();
        return;
    }
    ultimoNombreValidado = normalized;
    ultimoExcludeId = excludeKey;
    nombreValidando = true;
    nombreDuplicado = false;
    mostrarErrorNombre(false);
    actualizarEstadoBotonGuardar();
    const seq = ++validarNombreSeq;
    const params = { nombre };
    if (excludeId) {
        params.excludeId = excludeId;
    }
    http.get("/api/categorias/exists", { params })
        .then((resp) => {
            if (seq !== validarNombreSeq) return;
            nombreDuplicado = !!resp?.data?.exists;
            mostrarErrorNombre(nombreDuplicado);
        })
        .catch(() => {
            if (seq !== validarNombreSeq) return;
            nombreDuplicado = false;
            mostrarErrorNombre(false);
        })
        .finally(() => {
            if (seq !== validarNombreSeq) return;
            nombreValidando = false;
            actualizarEstadoBotonGuardar();
        });
}

function resetNombreValidacion() {
    nombreValidando = false;
    nombreDuplicado = false;
    ultimoNombreValidado = "";
    ultimoExcludeId = "";
    mostrarErrorNombre(false);
    actualizarEstadoBotonGuardar();
}

function getNombreCategoria() {
    return (document.getElementById("nombreInput")?.value || "").trim();
}

function getCategoriaId() {
    const raw = document.getElementById("categoriaId")?.value;
    return raw ? Number(raw) : null;
}

function mostrarErrorNombre(mostrar) {
    const el = document.getElementById("categoriaNombreError");
    if (!el) return;
    if (mostrar) {
        el.textContent = "Ya existe una categoría con ese nombre";
        el.classList.remove("d-none");
    } else {
        el.textContent = "";
        el.classList.add("d-none");
    }
}

function actualizarEstadoBotonGuardar() {
    const btnGuardar = document.querySelector("#categoriaModal .btn-warning");
    if (!btnGuardar) return;
    const nombre = getNombreCategoria();
    const disabled = guardandoCategoria || nombreValidando || !nombre || nombreDuplicado;
    btnGuardar.disabled = disabled;
}

function setGuardandoCategoria(loading) {
    guardandoCategoria = loading;
    const btnGuardar = document.querySelector("#categoriaModal .btn-warning");
    if (!btnGuardar) return;
    if (loading) {
        btnGuardar.innerHTML = '<span class="spinner-border spinner-border-sm me-1"></span>Guardando...';
    } else {
        btnGuardar.innerHTML = '<i class="bi bi-arrow-repeat"></i> GUARDAR';
    }
    actualizarEstadoBotonGuardar();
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

function notificar(msg) {
    if (typeof window.showToast === "function") {
        window.showToast(msg, 4000);
    } else {
        alert(msg);
    }
}
