let marcas = [];
let marcaModal;
const filtrosMarcas = { nombre: "", estado: "" };
const MARCA_DEBOUNCE_MS = 400;
let marcaNombreTimer = null;
let marcaNombreToken = 0;
let marcaNombreValidando = false;
let marcaNombreValido = true;
let marcaNombreOriginal = "";
let marcaGuardando = false;

document.addEventListener("DOMContentLoaded", () => {
    marcaModal = new bootstrap.Modal(document.getElementById("marcaModal"));
    cargarMarcas();
    inicializarFiltrosMarcas();
    configurarValidacionNombreMarca();
});

function inicializarFiltrosMarcas() {
    const inputNombre = document.getElementById("filtroNombre");
    const selectEstado = document.getElementById("filtroEstado");
    const btnLimpiar = document.getElementById("btnLimpiar");
    const btnPdf = document.getElementById("btnPdf");
    const btnExcelWin = document.getElementById("btnExcelWin");

    inputNombre?.addEventListener("input", () => {
        filtrosMarcas.nombre = (inputNombre.value || "").trim().toLowerCase();
        renderTablaMarcas();
    });
    selectEstado?.addEventListener("change", () => {
        filtrosMarcas.estado = (selectEstado.value || "").toLowerCase();
        renderTablaMarcas();
    });
    btnLimpiar?.addEventListener("click", limpiarFiltrosMarcas);
    btnPdf?.addEventListener("click", exportarPDFMarcas);
    btnExcelWin?.addEventListener("click", exportarExcelMarcas);
}

function cargarMarcas() {
    http.get("/api/marcas")
        .then(r => {
            const data = r.data || {};
            marcas = data.content || [];
            renderTablaMarcas();
        })
        .catch(() => renderErrorMarcas("No se pudieron cargar las marcas"));
}

function renderTablaMarcas() {
    const grid = document.getElementById("marcasCardGrid");
    const tbody = document.getElementById("marcasBody");
    if (!grid && !tbody) return;
    const lista = getMarcasFiltradas();
    if (!lista.length) {
        if (grid) {
            grid.innerHTML = '<div class="marcas-item-card marcas-item-card--empty text-muted text-center">No hay marcas</div>';
        }
        if (tbody) {
            tbody.innerHTML = '<tr><td colspan="7" class="text-center text-muted">No hay marcas</td></tr>';
        }
        return;
    }
    if (grid) {
        grid.innerHTML = lista.map(m => {
            const estadoNormalizado = normalize(m.estado);
            const estadoClase = estadoNormalizado === "activo" ? "marcas-badge--active" : "marcas-badge--inactive";
            const detalle = m.detalle ? esc(m.detalle) : "-";
            return `
                <div class="marcas-item-card">
                    <div class="marcas-item-header">
                        <div>
                            <div class="marcas-item-name">${esc(m.nombre || "-")}</div>
                            <div class="marcas-item-subtitle">Catálogo</div>
                        </div>
                        <span class="marcas-badge ${estadoClase}">${esc(m.estado || "-")}</span>
                    </div>
                    <div class="marcas-item-meta">
                        <div class="marcas-meta-row marcas-meta-row--full">
                            <span class="marcas-meta-label">Detalle</span>
                            <div class="marcas-meta-value">${detalle}</div>
                        </div>
                        <div class="marcas-meta-row">
                            <span class="marcas-meta-label">Creación</span>
                            <div class="marcas-meta-value">${esc(fmt(m.fechaCreacion))}</div>
                            <div class="marcas-meta-sub">Registro</div>
                        </div>
                        <div class="marcas-meta-row">
                            <span class="marcas-meta-label">Edición</span>
                            <div class="marcas-meta-value">${esc(fmt(m.fechaEdicion))}</div>
                            <div class="marcas-meta-sub">Último cambio</div>
                        </div>
                        <div class="marcas-meta-row">
                            <span class="marcas-meta-label">Baja</span>
                            <div class="marcas-meta-value">${esc(fmt(m.fechaBaja))}</div>
                            <div class="marcas-meta-sub">Estado</div>
                        </div>
                    </div>
                    <div class="marcas-item-actions">
                        <button class="btn btn-sm btn-outline-info marcas-action-btn" onclick="editarMarca(${m.id})">Editar</button>
                        <button class="btn btn-sm marcas-action-btn ${m.estado === 'Activo' ? 'btn-outline-danger' : 'btn-outline-success'}"
                                onclick="toggleMarca(${m.id}, '${m.estado}')">
                            ${m.estado === 'Activo' ? 'Inactivar' : 'Activar'}
                        </button>
                    </div>
                </div>
            `;
        }).join("");
    }
    if (tbody) {
        tbody.innerHTML = lista.map(m => `
            <tr>
                <td>${esc(m.nombre)}</td>
                <td>${esc(m.detalle || "-")}</td>
                <td><span class="badge estado-badge ${normalize(m.estado) === 'activo' ? 'estado-activo' : 'estado-inactivo'}">${esc(m.estado)}</span></td>
                <td>${esc(fmt(m.fechaCreacion))}</td>
                <td>${esc(fmt(m.fechaEdicion))}</td>
                <td>${esc(fmt(m.fechaBaja))}</td>
                <td class="d-flex bx-card-actions">
                  <button class="btn btn-sm btn-outline-info btn-accion-table" onclick="editarMarca(${m.id})">EDITAR</button>
                  <button class="btn btn-sm btn-toggle-estado ${m.estado === 'Activo' ? 'btn-danger' : 'btn-success'}"
                          onclick="toggleMarca(${m.id}, '${m.estado}')">
                    ${m.estado === 'Activo' ? 'INACTIVAR' : 'ACTIVAR'}
                  </button>
                </td>
            </tr>
        `).join("");
    }
}

function getMarcasFiltradas() {
    return marcas.filter(m => {
        const matchNombre = !filtrosMarcas.nombre
            || (m.nombre || "").toLowerCase().includes(filtrosMarcas.nombre)
            || (m.detalle || "").toLowerCase().includes(filtrosMarcas.nombre);
        const matchEstado = !filtrosMarcas.estado || normalize(m.estado) === filtrosMarcas.estado;
        return matchNombre && matchEstado;
    });
}

function limpiarFiltrosMarcas() {
    const inputNombre = document.getElementById("filtroNombre");
    const selectEstado = document.getElementById("filtroEstado");
    if (inputNombre) inputNombre.value = "";
    if (selectEstado) selectEstado.value = "";
    filtrosMarcas.nombre = "";
    filtrosMarcas.estado = "";
    renderTablaMarcas();
}

function openMarcaModal(marca) {
    document.getElementById("marcaModalError").textContent = "";
    document.getElementById("marcaForm").reset();
    document.getElementById("marcaId").value = marca?.id || "";
    document.getElementById("nombreInput").value = marca?.nombre || "";
    document.getElementById("detalleInput").value = marca?.detalle || "";
    document.getElementById("estadoInput").value = marca?.estado || "Activo";
    document.getElementById("marcaModalTitle").textContent = marca ? "Editar Marca" : "Crear Marca";
    resetValidacionNombreMarca(marca?.nombre || "");
    marcaModal.show();
}

function editarMarca(id) {
    const marca = marcas.find(x => x.id === id);
    if (!marca) return;
    openMarcaModal(marca);
}

async function guardarMarca() {
    const error = document.getElementById("marcaModalError");
    error.textContent = "";
    if (marcaGuardando) return;

    if (marcaNombreTimer) {
        clearTimeout(marcaNombreTimer);
        marcaNombreTimer = null;
    }
    const btnGuardar = document.querySelector("#marcaModal .btn-warning");
    const nombreInput = document.getElementById("nombreInput");
    const nombreNormalizado = normalizarNombreMarca(nombreInput.value);
    nombreInput.value = nombreNormalizado;

    const nombreOk = await validarNombreMarca({ normalizeInput: false });
    if (!nombreOk) {
        error.textContent = "La marca ya existe";
        return;
    }
    if (marcaNombreValidando) {
        error.textContent = "Validando nombre, espera un momento.";
        return;
    }

    const payload = {
        nombre: nombreNormalizado,
        detalle: (document.getElementById("detalleInput").value || "").trim(),
        estado: document.getElementById("estadoInput").value
    };

    if (!payload.nombre || !payload.estado) {
        error.textContent = "Completa los campos obligatorios";
        return;
    }

    marcaGuardando = true;
    if (btnGuardar) {
        btnGuardar.disabled = true;
        btnGuardar.innerHTML = '<span class="spinner-border spinner-border-sm me-1"></span>Guardando...';
    }
    const id = document.getElementById("marcaId").value;
    const method = id ? "put" : "post";
    const url = id ? `/api/marcas/${id}` : "/api/marcas";
    try {
        await http[method](url, payload);
        marcaModal.hide();
        cargarMarcas();
    } catch (err) {
        const status = err?.response?.status;
        const message = err?.response?.data?.message || "Error al guardar la marca";
        error.textContent = message;
        if (status === 409) {
            marcaNombreValido = false;
            setMarcaNombreError("La marca ya existe");
        }
    } finally {
        marcaGuardando = false;
        if (btnGuardar) {
            btnGuardar.innerHTML = '<i class="bi bi-arrow-repeat"></i> GUARDAR';
        }
        updateMarcaGuardarState();
    }
}

function configurarValidacionNombreMarca() {
    const input = document.getElementById("nombreInput");
    if (!input) return;
    input.addEventListener("input", () => {
        if (marcaNombreTimer) clearTimeout(marcaNombreTimer);
        marcaNombreTimer = setTimeout(() => {
            validarNombreMarca({ normalizeInput: false });
        }, MARCA_DEBOUNCE_MS);
    });
    input.addEventListener("blur", () => {
        if (marcaNombreTimer) clearTimeout(marcaNombreTimer);
        validarNombreMarca({ normalizeInput: true });
    });
}

function resetValidacionNombreMarca(nombreOriginal) {
    marcaNombreOriginal = nombreOriginal || "";
    marcaNombreValidando = false;
    marcaNombreValido = true;
    marcaNombreToken += 1;
    if (marcaNombreTimer) {
        clearTimeout(marcaNombreTimer);
        marcaNombreTimer = null;
    }
    setMarcaNombreError("");
    updateMarcaGuardarState();
}

async function validarNombreMarca({ normalizeInput }) {
    const input = document.getElementById("nombreInput");
    if (!input) return true;
    const normalizado = normalizarNombreMarca(input.value);
    if (normalizeInput) {
        input.value = normalizado;
    }
    if (!normalizado) {
        marcaNombreValidando = false;
        marcaNombreValido = true;
        setMarcaNombreError("");
        updateMarcaGuardarState();
        return true;
    }
    const originalClave = normalizarNombreClave(marcaNombreOriginal);
    const clave = normalizarNombreClave(normalizado);
    if (clave === originalClave) {
        marcaNombreValidando = false;
        marcaNombreValido = true;
        setMarcaNombreError("");
        updateMarcaGuardarState();
        return true;
    }

    const token = ++marcaNombreToken;
    marcaNombreValidando = true;
    updateMarcaGuardarState();
    try {
        const id = obtenerMarcaIdActual();
        const resp = await http.get("/api/marcas/existe", {
            params: { nombre: normalizado, excluirId: id || undefined }
        });
        if (token !== marcaNombreToken) {
            return marcaNombreValido;
        }
        const existe = !!(resp?.data?.existe);
        marcaNombreValido = !existe;
        setMarcaNombreError(existe ? "La marca ya existe" : "");
        return marcaNombreValido;
    } catch (err) {
        if (token !== marcaNombreToken) {
            return marcaNombreValido;
        }
        marcaNombreValido = true;
        setMarcaNombreError("");
        return true;
    } finally {
        if (token === marcaNombreToken) {
            marcaNombreValidando = false;
            updateMarcaGuardarState();
        }
    }
}

function updateMarcaGuardarState() {
    const btnGuardar = document.querySelector("#marcaModal .btn-warning");
    if (!btnGuardar) return;
    btnGuardar.disabled = marcaGuardando || marcaNombreValidando || !marcaNombreValido;
}

function setMarcaNombreError(msg) {
    const input = document.getElementById("nombreInput");
    const error = document.getElementById("marcaNombreError");
    if (input) {
        if (msg) {
            input.classList.add("is-invalid");
        } else {
            input.classList.remove("is-invalid");
        }
    }
    if (error) {
        error.textContent = msg || "";
    }
}

function normalizarNombreMarca(value) {
    return (value || "").toString().trim().replace(/\s+/g, " ");
}

function normalizarNombreClave(value) {
    return normalizarNombreMarca(value).toLowerCase();
}

function obtenerMarcaIdActual() {
    const id = document.getElementById("marcaId")?.value;
    if (!id) return null;
    const parsed = Number(id);
    return Number.isNaN(parsed) ? null : parsed;
}

function toggleMarca(id, estadoActual) {
    const activar = estadoActual === "Inactivo";
    const msg = activar ? "¿Activar esta marca?" : "¿Inactivar esta marca?";
    mostrarConfirmacionMarcas(msg, () => {
        http.post(`/api/marcas/${id}/toggle-estado`)
            .then(() => cargarMarcas())
            .catch(() => alert("Error al actualizar estado"));
    });
}

function renderErrorMarcas(msg) {
    const grid = document.getElementById("marcasCardGrid");
    if (grid) {
        grid.innerHTML = `<div class="marcas-item-card marcas-item-card--empty text-danger text-center">${msg || "Error al cargar"}</div>`;
        return;
    }
    const tbody = document.getElementById("marcasBody");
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

function normalize(value) {
    return (value || "").toString().trim().toLowerCase();
}

function mostrarConfirmacionMarcas(mensaje, onConfirm) {
    let modalEl = document.getElementById("confirmModalMarcas");
    if (!modalEl) {
        const html = `
        <div class="modal fade" id="confirmModalMarcas" tabindex="-1" aria-hidden="true">
          <div class="modal-dialog modal-dialog-centered">
            <div class="modal-content">
              <div class="modal-header bg-warning-subtle">
                <h6 class="modal-title fw-bold text-dark mb-0">Confirmar acción</h6>
                <button type="button" class="btn-close" data-bs-dismiss="modal" aria-label="Close"></button>
              </div>
              <div class="modal-body">
                <p id="confirmModalMarcasMsg" class="mb-0"></p>
              </div>
              <div class="modal-footer">
                <button type="button" class="btn btn-secondary btn-sm" data-bs-dismiss="modal">Cancelar</button>
                <button type="button" class="btn btn-danger btn-sm" id="confirmModalMarcasAceptar">Sí, continuar</button>
              </div>
            </div>
          </div>
        </div>`;
        document.body.insertAdjacentHTML("beforeend", html);
        modalEl = document.getElementById("confirmModalMarcas");
    }
    const msgEl = document.getElementById("confirmModalMarcasMsg");
    if (msgEl) msgEl.textContent = mensaje || "¿Confirmar acción?";
    const btnAceptar = document.getElementById("confirmModalMarcasAceptar");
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

function exportarPDFMarcas() {
    const data = getMarcasFiltradas();
    if (!data.length) {
        notificar("No hay datos para exportar");
        return;
    }
    const filas = data.map(m => `
        <tr>
            <td>${m.id}</td>
            <td>${esc(m.nombre)}</td>
            <td>${esc(m.detalle || "")}</td>
            <td>${esc(m.estado)}</td>
            <td>${fmt(m.fechaCreacion)}</td>
            <td>${fmt(m.fechaEdicion)}</td>
            <td>${fmt(m.fechaBaja)}</td>
        </tr>
    `).join("");
    const html = `
        <html>
        <head>
            <title>Marcas</title>
            <style>
                body { font-family: Arial, sans-serif; margin: 20px; }
                h3 { margin-bottom: 10px; }
                table { width: 100%; border-collapse: collapse; }
                th, td { border: 1px solid #ccc; padding: 6px; font-size: 12px; }
                th { background: #f1f1f1; text-align: left; }
            </style>
        </head>
        <body>
            <h3>Marcas</h3>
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

function exportarExcelMarcas() {
    const data = getMarcasFiltradas();
    if (!data.length) {
        notificar("No hay datos para exportar");
        return;
    }
    const headers = ["ID","Nombre","Detalle","Estado","F. Creación","F. Edición","F. Baja"];
    const filas = data.map(m => [
        m.id,
        m.nombre || "",
        m.detalle || "",
        m.estado || "",
        fmt(m.fechaCreacion),
        fmt(m.fechaEdicion),
        fmt(m.fechaBaja)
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
    link.download = "marcas_windows.xls";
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
