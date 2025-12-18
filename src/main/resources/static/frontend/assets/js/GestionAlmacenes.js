const exportColumns = [
    "ID",
    "Número",
    "Nombre",
    "Ubicación",
    "F. Creación",
    "Estado",
    "F. Baja"
];

const filtros = {
    nombre: "",
    estado: ""
};

let almacenes = [];
let siguienteNumero = 1;
let editarNumeroActual = null;
let almacenModalCrear;
let almacenModalEditar;

document.addEventListener("DOMContentLoaded", () => {
    almacenModalCrear = new bootstrap.Modal(document.getElementById("crearAlmacenModal"));
    almacenModalEditar = new bootstrap.Modal(document.getElementById("editarAlmacenModal"));
    cargarAlmacenes();
    inicializarFiltros();
    document.getElementById("numeroHelper").textContent = `Número disponible: ${siguienteNumero}`;
    document.getElementById("crearNumeroInput")?.addEventListener("input", validarNumeroInput);
    document.getElementById("crearUbicacionInput")?.addEventListener("input", validarNumeroInput);
    document.getElementById("crearAlmacenGuardarBtn")?.addEventListener("click", guardarAlmacenCrear);
    document.getElementById("editarAlmacenGuardarBtn")?.addEventListener("click", guardarAlmacenEditar);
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
        filtros.estado = (selectEstado.value || "").trim().toLowerCase();
        renderTabla();
    });

    btnLimpiar?.addEventListener("click", () => {
        if (inputNombre) inputNombre.value = "";
        if (selectEstado) selectEstado.value = "";
        filtros.nombre = "";
        filtros.estado = "";
        renderTabla();
    });

    btnPdf?.addEventListener("click", exportarPDF);
    btnExcelWin?.addEventListener("click", exportarExcelWindows);
    btnExcelMac?.addEventListener("click", exportarExcelMac);
}

function cargarAlmacenes() {
    http.get("/api/almacenes")
        .then(r => {
            const data = r.data || {};
            almacenes = data.content || [];
            actualizarSiguienteNumero();
            renderTabla();
        })
        .catch(() => renderError("No se pudieron cargar los almacenes"));
}

function actualizarSiguienteNumero() {
    const maxNumero = almacenes.reduce((acc, almacen) => {
        const num = Number(almacen?.numero);
        return Number.isFinite(num) ? Math.max(acc, num) : acc;
    }, 0);
    siguienteNumero = maxNumero + 1;
}

function renderTabla() {
    const tbody = document.getElementById("almacenesBody");
    if (!tbody) return;
    const lista = getAlmacenesFiltrados();
    if (!lista.length) {
        tbody.innerHTML = '<tr><td colspan="7" class="text-center text-muted">No hay almacenes</td></tr>';
        return;
    }
    tbody.innerHTML = lista.map(a => {
        const stockDisponible = Number(a.totalStock || 0);
        const tieneStock = Number.isFinite(stockDisponible) && stockDisponible > 0;
        const btnEstadoActivo = normalize(a.estado) === 'activo';
        const toggleDisabled = btnEstadoActivo && tieneStock;
        const toggleLabel = btnEstadoActivo ? 'INACTIVAR' : 'ACTIVAR';
        const toggleClass = btnEstadoActivo ? 'btn-danger' : 'btn-success';
        const toggleTitle = toggleDisabled
            ? `Hay ${esc(stockDisponible)} producto(s) en este almacén; no se puede desactivar`
            : "";
        const disabledAttr = toggleDisabled ? 'disabled' : '';
        const toggleButton = `
              <button class="btn btn-sm btn-toggle-estado ${toggleClass}"
                      onclick="toggleAlmacen(${a.id}, '${a.estado}')" ${disabledAttr}>
                ${toggleLabel}
              </button>`;
        const toggleWrapper = toggleDisabled ? `
              <span class="d-inline-block" data-bs-toggle="tooltip" data-bs-placement="top" title="${toggleTitle}">
                ${toggleButton}
              </span>` : toggleButton;

        return `
        <tr>
            <td>${esc(a.numero)}</td>
            <td>${esc(a.nombre)}</td>
            <td>${esc(a.ubicacion || "-")}</td>
            <td>${esc(fmt(a.fechaCreacion))}</td>
            <td><span class="badge estado-badge ${normalize(a.estado) === 'activo' ? 'estado-activo' : 'estado-inactivo'}">${esc(a.estado)}</span></td>
            <td>${esc(fmt(a.fechaBaja))}</td>
            <td class="d-flex bx-card-actions">
              <button class="btn btn-sm btn-outline-info btn-accion-table" onclick="openEditarAlmacenModal(${a.id})">EDITAR</button>
              ${toggleWrapper}
            </td>
        </tr>
        `;
    }).join("");
    inicializarTooltips();
}

function getAlmacenesFiltrados() {
    return almacenes.filter((almacen) => {
        const matchNombre = !filtros.nombre
            || (almacen.nombre || "").toLowerCase().includes(filtros.nombre);
        const matchUbicacion = !filtros.nombre
            || (almacen.ubicacion || "").toLowerCase().includes(filtros.nombre);
        const matchEstado = !filtros.estado || (almacen.estado || "").toLowerCase() === filtros.estado;
        return (matchNombre || matchUbicacion) && matchEstado;
    });
}

function openCrearAlmacenModal() {
    document.getElementById("crearAlmacenError").textContent = "";
    document.getElementById("crearAlmacenForm").reset();
    document.getElementById("crearNumeroInput").value = siguienteNumero;
    document.getElementById("crearUbicacionInput").value = "";
    document.getElementById("numeroHelper").textContent = `Número disponible: ${siguienteNumero}`;
    validarNumeroInput();
    almacenModalCrear.show();
}

function openEditarAlmacenModal(id) {
    const almacen = almacenes.find(x => x.id === id);
    if (!almacen) return;
    editarNumeroActual = almacen.numero;
    document.getElementById("editarAlmacenError").textContent = "";
    document.getElementById("editarAlmacenForm").reset();
    document.getElementById("editarAlmacenId").value = almacen.id;
    document.getElementById("editarUbicacionInput").value = almacen.ubicacion || "";
    almacenModalEditar.show();
}

function guardarAlmacenCrear() {
    const errorEl = document.getElementById("crearAlmacenError");
    errorEl.textContent = "";
    const btnGuardar = document.getElementById("crearAlmacenGuardarBtn");
    if (!btnGuardar) return;
    if (btnGuardar.disabled) return;
    btnGuardar.disabled = true;
    btnGuardar.innerHTML = '<span class="spinner-border spinner-border-sm me-1"></span>Guardando...';

    const payload = {
        numero: Number(document.getElementById("crearNumeroInput").value),
        ubicacion: document.getElementById("crearUbicacionInput").value.trim()
    };

    if (!payload.numero || !payload.ubicacion) {
        errorEl.textContent = "Completa los campos antes de guardar";
        resetBtn(btnGuardar);
        return;
    }

    http.post("/api/almacenes", payload)
        .then(() => {
            almacenModalCrear.hide();
            cargarAlmacenes();
        })
        .catch(() => {
            errorEl.textContent = "Error al guardar el almacén";
        })
        .finally(() => resetBtn(btnGuardar));
}

function guardarAlmacenEditar() {
    const errorEl = document.getElementById("editarAlmacenError");
    errorEl.textContent = "";
    const btnGuardar = document.getElementById("editarAlmacenGuardarBtn");
    if (!btnGuardar) return;
    btnGuardar.disabled = true;
    btnGuardar.innerHTML = '<span class="spinner-border spinner-border-sm me-1"></span>Guardando...';

    const id = document.getElementById("editarAlmacenId").value;
    const payload = {
        numero: editarNumeroActual,
        ubicacion: document.getElementById("editarUbicacionInput").value.trim()
    };

    if (!payload.ubicacion) {
        errorEl.textContent = "Completa la ubicación";
        resetBtn(btnGuardar);
        return;
    }

    http.put(`/api/almacenes/${id}`, payload)
        .then(() => {
            almacenModalEditar.hide();
            cargarAlmacenes();
        })
        .catch(() => {
            errorEl.textContent = "Error al actualizar el almacén";
        })
        .finally(() => resetBtn(btnGuardar));
}

function resetBtn(btn) {
    btn.disabled = false;
    btn.innerHTML = '<i class="bi bi-arrow-repeat"></i> GUARDAR';
}

function validarNumeroInput() {
    const numeroInput = document.getElementById("crearNumeroInput");
    const ubicacionInput = document.getElementById("crearUbicacionInput");
    const helper = document.getElementById("numeroHelper");
    const btnGuardar = document.getElementById("crearAlmacenGuardarBtn");
    if (!numeroInput || !btnGuardar || !helper) return;
    const rawNumero = (numeroInput.value || "").trim();
    const ubicacion = (ubicacionInput?.value || "").trim();
    if (!rawNumero || !ubicacion) {
        helper?.classList?.remove("text-success", "text-danger");
        helper?.classList?.add("text-muted");
        helper.textContent = `Completa todos los campos`;
        btnGuardar.disabled = true;
        return;
    }
    const numero = Number(rawNumero);
    if (!Number.isInteger(numero) || numero <= 0) {
        helper?.classList?.remove("text-success", "text-muted");
        helper?.classList?.add("text-danger");
        helper.textContent = "Solo enteros positivos";
        btnGuardar.disabled = true;
        return;
    }
    if (numero !== siguienteNumero) {
        helper?.classList?.remove("text-success", "text-muted");
        helper?.classList?.add("text-danger");
        helper.textContent = `Debes registrar el almacén número ${siguienteNumero}`;
        btnGuardar.disabled = true;
        return;
    }
    helper?.classList?.remove("text-danger", "text-muted");
    helper?.classList?.add("text-success");
    helper.textContent = `Número disponible: ${siguienteNumero}`;
    btnGuardar.disabled = false;
}

function toggleAlmacen(id, estadoActual) {
    const activar = normalize(estadoActual) === "inactivo";
    const mensaje = activar ? "¿Activar este almacén?" : "¿Inactivar este almacén?";
    mostrarConfirmacionAlmacen(mensaje, () => {
        http.post(`/api/almacenes/${id}/toggle-estado`)
            .then(() => cargarAlmacenes())
            .catch(() => alert("Error al actualizar estado"));
    });
}

function renderError(msg) {
    const tbody = document.getElementById("almacenesBody");
    if (tbody) {
        tbody.innerHTML = `<tr><td colspan="7" class="text-center text-danger">${esc(msg || "Error al cargar")}</td></tr>`;
    }
}

function normalize(value) {
    return (value || "").toString().trim().toLowerCase();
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

function exportarPDF() {
    const data = getAlmacenesFiltrados();
    if (!data.length) {
        notificar("No hay datos para exportar");
        return;
    }
    const filas = data.map(a => `
        <tr>
            <td>${a.numero}</td>
            <td>${esc(a.nombre)}</td>
            <td>${esc(a.ubicacion || "")}</td>
            <td>${esc(fmt(a.fechaCreacion))}</td>
            <td>${esc(a.estado)}</td>
            <td>${esc(fmt(a.fechaBaja))}</td>
        </tr>
    `).join("");
    const html = `
        <html>
        <head>
            <title>Almacenes</title>
            <style>
                body { font-family: Arial, sans-serif; margin: 20px; }
                table { width: 100%; border-collapse: collapse; }
                th, td { border: 1px solid #ccc; padding: 6px; font-size: 12px; }
                th { background: #f1f1f1; text-align: left; }
            </style>
        </head>
        <body>
            <h3>Almacenes</h3>
            <table>
                <thead>
                    <tr>
                        <th>Número</th><th>Nombre</th><th>Ubicación</th><th>F. Creación</th><th>Estado</th><th>F. Baja</th>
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
    exportarExcel("windows");
}

function exportarExcelMac() {
    exportarExcel("macos");
}

function exportarExcel(tipo) {
    const data = getAlmacenesFiltrados();
    if (!data.length) {
        notificar("No hay datos para exportar");
        return;
    }
    const filas = data.map(a => [
        a.numero ?? "",
        a.nombre || "",
        a.ubicacion || "",
        fmt(a.fechaCreacion),
        a.estado || "",
        fmt(a.fechaBaja)
    ]);
    const tablaHtml = `
        <table border="1">
            <tr>${exportColumns.map(h => `<th>${h}</th>`).join("")}</tr>
            ${filas.map(row => `<tr>${row.map(col => `<td>${(col ?? "").toString()}</td>`).join("")}</tr>`).join("")}
        </table>
    `;
    const blob = new Blob([`<html><head><meta charset="UTF-8"></head><body>${tablaHtml}</body></html>`], { type: "application/vnd.ms-excel" });
    const url = URL.createObjectURL(blob);
    const link = document.createElement("a");
    link.href = url;
    link.download = tipo === "macos" ? "almacenes_macos.xls" : "almacenes_windows.xls";
    document.body.appendChild(link);
    link.click();
    document.body.removeChild(link);
    URL.revokeObjectURL(url);
}

function inicializarTooltips() {
    if (!window.bootstrap?.Tooltip) {
        return;
    }
    document.querySelectorAll('[data-bs-toggle="tooltip"]').forEach((el) => {
        if (el._tooltipInstance) {
            el._tooltipInstance.dispose();
        }
        el._tooltipInstance = new bootstrap.Tooltip(el);
    });
}

function notificar(msg) {
    if (typeof window.showToast === "function") {
        window.showToast(msg, 4000);
    } else {
        alert(msg);
    }
}

function mostrarConfirmacionAlmacen(mensaje, onConfirm) {
    const modalId = "confirmModalAlmacenes";
    let modalEl = document.getElementById(modalId);
    if (!modalEl) {
        const html = `
        <div class="modal fade" id="${modalId}" tabindex="-1" aria-hidden="true">
          <div class="modal-dialog modal-dialog-centered">
            <div class="modal-content">
              <div class="modal-header bg-warning-subtle">
                <h6 class="modal-title fw-bold text-dark mb-0">Confirmar acción</h6>
                <button type="button" class="btn-close" data-bs-dismiss="modal" aria-label="Cerrar"></button>
              </div>
              <div class="modal-body">
                <p id="${modalId}Msg" class="mb-0"></p>
              </div>
              <div class="modal-footer">
                <button type="button" class="btn btn-secondary btn-sm" data-bs-dismiss="modal">Cancelar</button>
                <button type="button" class="btn btn-danger btn-sm" id="${modalId}Aceptar">Sí, continuar</button>
              </div>
            </div>
          </div>
        </div>`;
        document.body.insertAdjacentHTML("beforeend", html);
        modalEl = document.getElementById(modalId);
    }
    const msgEl = document.getElementById(`${modalId}Msg`);
    if (msgEl) {
        msgEl.textContent = mensaje || "¿Confirmar acción?";
    }
    const modalInstance = bootstrap.Modal.getOrCreateInstance(modalEl);
    const btnAceptar = document.getElementById(`${modalId}Aceptar`);
    const handleConfirm = () => {
        if (typeof onConfirm === "function") {
            onConfirm();
        }
        modalInstance.hide();
    };
    const limpiarHandler = () => {
        if (btnAceptar) {
            btnAceptar.removeEventListener("click", handleConfirm);
        }
    };
    modalEl.addEventListener("hidden.bs.modal", limpiarHandler, { once: true });
    if (btnAceptar) {
        btnAceptar.addEventListener("click", handleConfirm);
    }
    modalInstance.show();
}
