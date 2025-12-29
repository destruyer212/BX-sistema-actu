let modelos = [];
let marcasModelos = [];
let modeloModal;
const filtrosModelos = { nombre: "", estado: "", marcaId: "" };

document.addEventListener("DOMContentLoaded", async () => {
    modeloModal = new bootstrap.Modal(document.getElementById("modeloModal"));
    await cargarMarcasModelos();
    await cargarModelos();
    inicializarFiltrosModelos();
});

function inicializarFiltrosModelos() {
    const inputNombre = document.getElementById("filtroNombre");
    const selectEstado = document.getElementById("filtroEstado");
    const selectMarca = document.getElementById("filtroMarca");
    const btnLimpiar = document.getElementById("btnLimpiar");
    const btnPdf = document.getElementById("btnPdf");
    const btnExcelWin = document.getElementById("btnExcelWin");

    inputNombre?.addEventListener("input", () => {
        filtrosModelos.nombre = (inputNombre.value || "").trim().toLowerCase();
        renderTablaModelos();
    });
    selectEstado?.addEventListener("change", () => {
        filtrosModelos.estado = (selectEstado.value || "").toLowerCase();
        renderTablaModelos();
    });
    selectMarca?.addEventListener("change", () => {
        filtrosModelos.marcaId = selectMarca.value || "";
        renderTablaModelos();
    });
    btnLimpiar?.addEventListener("click", limpiarFiltrosModelos);
    btnPdf?.addEventListener("click", exportarPDFModelos);
    btnExcelWin?.addEventListener("click", exportarExcelModelos);
}

function cargarMarcasModelos() {
    return http.get("/api/marcas", { params: { estado: "activo", size: 500 } })
        .then(r => {
            const data = r.data || {};
            marcasModelos = data.content || data || [];
            renderSelectMarcas();
        })
        .catch(() => {
            marcasModelos = [];
            renderSelectMarcas();
        });
}

function renderSelectMarcas() {
    const filtro = document.getElementById("filtroMarca");
    const modalSelect = document.getElementById("marcaInput");
    const optionsFiltro = ['<option value="">Todas</option>'].concat(
        marcasModelos.map(m => `<option value="${escAttr(m.id)}">${esc(m.nombre)}</option>`)
    );
    if (filtro) {
        filtro.innerHTML = optionsFiltro.join("");
        filtro.value = filtrosModelos.marcaId || "";
    }
    if (modalSelect) {
        const optionsModal = ['<option value="">Selecciona marca</option>'].concat(
            marcasModelos.map(m => `<option value="${escAttr(m.id)}">${esc(m.nombre)}</option>`)
        );
        modalSelect.innerHTML = optionsModal.join("");
    }
}

function cargarModelos() {
    return http.get("/api/modelos")
        .then(r => {
            const data = r.data || {};
            modelos = data.content || [];
            renderTablaModelos();
        })
        .catch(() => renderErrorModelos("No se pudieron cargar los modelos"));
}

function renderTablaModelos() {
    const grid = document.getElementById("modelosCardGrid");
    const tbody = document.getElementById("modelosBody");
    if (!grid && !tbody) return;
    const lista = getModelosFiltrados();
    if (!lista.length) {
        if (grid) {
            grid.innerHTML = '<div class="modelos-item-card modelos-item-card--empty text-muted text-center">No hay modelos</div>';
        }
        if (tbody) {
            tbody.innerHTML = '<tr><td colspan="8" class="text-center text-muted">No hay modelos</td></tr>';
        }
        return;
    }
    if (grid) {
        grid.innerHTML = lista.map(m => {
            const estadoNormalizado = normalize(m.estado);
            const estadoClase = estadoNormalizado === "activo" ? "modelos-badge--active" : "modelos-badge--inactive";
            const marcaTexto = esc(m.marcaNombre || "Sin marca");
            const detalleTexto = m.detalle ? esc(m.detalle) : "-";
            const nombreTexto = esc(m.nombre || "-");
            return `
                <div class="modelos-item-card">
                    <div class="modelos-item-header">
                        <div>
                            <div class="modelos-item-name">${nombreTexto}</div>
                            <div class="modelos-item-subtitle">Marca: ${marcaTexto}</div>
                        </div>
                        <span class="modelos-badge ${estadoClase}">${esc(m.estado || "-")}</span>
                    </div>
                    <div class="modelos-item-meta">
                        <div class="modelos-meta-row modelos-meta-row--full">
                            <span class="modelos-meta-label">Detalle</span>
                            <div class="modelos-meta-value">${detalleTexto}</div>
                        </div>
                        <div class="modelos-meta-row">
                            <span class="modelos-meta-label">Creación</span>
                            <div class="modelos-meta-value">${esc(fmt(m.fechaCreacion))}</div>
                            <div class="modelos-meta-sub">Registro</div>
                        </div>
                        <div class="modelos-meta-row">
                            <span class="modelos-meta-label">Edición</span>
                            <div class="modelos-meta-value">${esc(fmt(m.fechaEdicion))}</div>
                            <div class="modelos-meta-sub">Último cambio</div>
                        </div>
                        <div class="modelos-meta-row">
                            <span class="modelos-meta-label">Baja</span>
                            <div class="modelos-meta-value">${esc(fmt(m.fechaBaja))}</div>
                            <div class="modelos-meta-sub">Estado</div>
                        </div>
                    </div>
                    <div class="modelos-item-actions">
                        <button class="btn btn-sm btn-outline-info modelos-action-btn" onclick="editarModelo(${m.id})">Editar</button>
                        <button class="btn btn-sm modelos-action-btn ${m.estado === 'Activo' ? 'btn-outline-danger' : 'btn-outline-success'}"
                                onclick="toggleModelo(${m.id}, '${m.estado}')">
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
                <td>${esc(m.marcaNombre || "-")}</td>
                <td>${esc(m.nombre || "-")}</td>
                <td>${esc(m.detalle || "-")}</td>
                <td><span class="modelos-badge ${normalize(m.estado) === 'activo' ? 'modelos-badge--active' : 'modelos-badge--inactive'}">${esc(m.estado)}</span></td>
                <td>${esc(fmt(m.fechaCreacion))}</td>
                <td>${esc(fmt(m.fechaEdicion))}</td>
                <td>${esc(fmt(m.fechaBaja))}</td>
                <td class="d-flex bx-card-actions">
                  <button class="btn btn-sm btn-outline-info modelos-action-btn" onclick="editarModelo(${m.id})">EDITAR</button>
                  <button class="btn btn-sm modelos-action-btn ${m.estado === 'Activo' ? 'btn-outline-danger' : 'btn-outline-success'}"
                          onclick="toggleModelo(${m.id}, '${m.estado}')">
                    ${m.estado === 'Activo' ? 'INACTIVAR' : 'ACTIVAR'}
                  </button>
                </td>
            </tr>
        `).join("");
    }
}

function getModelosFiltrados() {
    return modelos.filter(m => {
        const texto = filtrosModelos.nombre;
        const matchNombre = !texto
            || (m.nombre || "").toLowerCase().includes(texto)
            || (m.detalle || "").toLowerCase().includes(texto);
        const matchEstado = !filtrosModelos.estado || normalize(m.estado) === filtrosModelos.estado;
        const matchMarca = !filtrosModelos.marcaId || String(m.marcaId || "") === filtrosModelos.marcaId;
        return matchNombre && matchEstado && matchMarca;
    });
}

function limpiarFiltrosModelos() {
    const inputNombre = document.getElementById("filtroNombre");
    const selectEstado = document.getElementById("filtroEstado");
    const selectMarca = document.getElementById("filtroMarca");
    if (inputNombre) inputNombre.value = "";
    if (selectEstado) selectEstado.value = "";
    if (selectMarca) selectMarca.value = "";
    filtrosModelos.nombre = "";
    filtrosModelos.estado = "";
    filtrosModelos.marcaId = "";
    renderTablaModelos();
}

function openModeloModal(modelo) {
    document.getElementById("modeloModalError").textContent = "";
    document.getElementById("modeloForm").reset();
    document.getElementById("modeloId").value = modelo?.id || "";
    const marcaSelect = document.getElementById("marcaInput");
    if (marcaSelect) {
        marcaSelect.value = modelo?.marcaId || "";
    }
    document.getElementById("nombreInput").value = modelo?.nombre || "";
    document.getElementById("detalleInput").value = modelo?.detalle || "";
    document.getElementById("estadoInput").value = modelo?.estado || "Activo";
    document.getElementById("modeloModalTitle").textContent = modelo ? "Editar Modelo" : "Crear Modelo";
    modeloModal.show();
}

function editarModelo(id) {
    const modelo = modelos.find(x => x.id === id);
    if (!modelo) return;
    openModeloModal(modelo);
}

function guardarModelo() {
    const error = document.getElementById("modeloModalError");
    error.textContent = "";
    const btnGuardar = document.querySelector("#modeloModal .btn-warning");
    btnGuardar.disabled = true;
    btnGuardar.innerHTML = '<span class="spinner-border spinner-border-sm me-1"></span>Guardando...';

    const payload = {
        marcaId: Number(document.getElementById("marcaInput").value),
        nombre: document.getElementById("nombreInput").value.trim(),
        detalle: document.getElementById("detalleInput").value.trim(),
        estado: document.getElementById("estadoInput").value
    };

    if (!payload.marcaId || !payload.nombre || !payload.estado) {
        error.textContent = "Completa los campos obligatorios";
        resetBtn();
        return;
    }

    const id = document.getElementById("modeloId").value;
    const method = id ? "put" : "post";
    const url = id ? `/api/modelos/${id}` : "/api/modelos";
    http[method](url, payload)
        .then(() => {
            modeloModal.hide();
            return cargarModelos();
        })
        .catch(err => {
            error.textContent = err?.response?.data?.message || "Error al guardar el modelo";
        })
        .finally(resetBtn);

    function resetBtn() {
        btnGuardar.disabled = false;
        btnGuardar.innerHTML = '<i class="bi bi-arrow-repeat"></i> GUARDAR';
    }
}

function toggleModelo(id, estadoActual) {
    const activar = estadoActual === "Inactivo";
    const msg = activar ? "¿Activar este modelo?" : "¿Inactivar este modelo?";
    mostrarConfirmacionModelos(msg, () => {
        http.post(`/api/modelos/${id}/toggle-estado`)
            .then(() => cargarModelos())
            .catch(() => alert("Error al actualizar estado"));
    });
}

function renderErrorModelos(msg) {
    const grid = document.getElementById("modelosCardGrid");
    if (grid) {
        grid.innerHTML = `<div class="modelos-item-card modelos-item-card--empty text-danger text-center">${esc(msg || "Error al cargar")}</div>`;
        return;
    }
    const tbody = document.getElementById("modelosBody");
    if (tbody) {
        tbody.innerHTML = `<tr><td colspan="8" class="text-center text-danger">${msg || "Error al cargar"}</td></tr>`;
    }
}

function mostrarConfirmacionModelos(mensaje, onConfirm) {
    let modalEl = document.getElementById("confirmModalModelos");
    if (!modalEl) {
        const html = `
        <div class="modal fade" id="confirmModalModelos" tabindex="-1" aria-hidden="true">
          <div class="modal-dialog modal-dialog-centered">
            <div class="modal-content">
              <div class="modal-header bg-warning-subtle">
                <h6 class="modal-title fw-bold text-dark mb-0">Confirmar acción</h6>
                <button type="button" class="btn-close" data-bs-dismiss="modal" aria-label="Close"></button>
              </div>
              <div class="modal-body">
                <p id="confirmModalModelosMsg" class="mb-0"></p>
              </div>
              <div class="modal-footer">
                <button type="button" class="btn btn-secondary btn-sm" data-bs-dismiss="modal">Cancelar</button>
                <button type="button" class="btn btn-danger btn-sm" id="confirmModalModelosAceptar">Sí, continuar</button>
              </div>
            </div>
          </div>
        </div>`;
        document.body.insertAdjacentHTML("beforeend", html);
        modalEl = document.getElementById("confirmModalModelos");
    }
    const msgEl = document.getElementById("confirmModalModelosMsg");
    if (msgEl) msgEl.textContent = mensaje || "¿Confirmar acción?";
    const btnAceptar = document.getElementById("confirmModalModelosAceptar");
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

function exportarPDFModelos() {
    const data = getModelosFiltrados();
    if (!data.length) {
        notificar("No hay datos para exportar");
        return;
    }
    const filas = data.map(m => `
        <tr>
            <td>${m.id}</td>
            <td>${esc(m.marcaNombre || "")}</td>
            <td>${esc(m.nombre || "")}</td>
            <td>${esc(m.detalle || "")}</td>
            <td>${esc(m.estado || "")}</td>
            <td>${fmt(m.fechaCreacion)}</td>
            <td>${fmt(m.fechaEdicion)}</td>
            <td>${fmt(m.fechaBaja)}</td>
        </tr>
    `).join("");
    const html = `
        <html>
        <head>
            <title>Modelos</title>
            <style>
                body { font-family: Arial, sans-serif; margin: 20px; }
                h3 { margin-bottom: 10px; }
                table { width: 100%; border-collapse: collapse; }
                th, td { border: 1px solid #ccc; padding: 6px; font-size: 12px; }
                th { background: #f1f1f1; text-align: left; }
            </style>
        </head>
        <body>
            <h3>Modelos</h3>
            <table>
                <thead>
                    <tr>
                        <th>ID</th><th>Marca</th><th>Modelo</th><th>Detalle</th><th>Estado</th><th>F. Creación</th><th>F. Edición</th><th>F. Baja</th>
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

function exportarExcelModelos() {
    const data = getModelosFiltrados();
    if (!data.length) {
        notificar("No hay datos para exportar");
        return;
    }
    const headers = ["ID","Marca","Modelo","Detalle","Estado","F. Creación","F. Edición","F. Baja"];
    const filas = data.map(m => [
        m.id,
        m.marcaNombre || "",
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
    link.download = "modelos_windows.xls";
    document.body.appendChild(link);
    link.click();
    document.body.removeChild(link);
    URL.revokeObjectURL(url);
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

function escAttr(value) {
    return esc(value).replace(/"/g, "&quot;");
}

function normalize(value) {
    return (value || "").toString().trim().toLowerCase();
}

function notificar(msg) {
    if (typeof window.showToast === "function") {
        window.showToast(msg, 4000);
    } else {
        alert(msg);
    }
}
