let usuarios = [];
let usuarioModal;
let usuarioActual = null;
const filtros = { usuario: "", estado: "", rol: "" };
const USUARIO_ACTUAL_CACHE_KEY = "bxUsuarioActualCache";

function obtenerUsuarioActualCache() {
    if (window.bxUsuarioActualCache && window.bxUsuarioActualCache.usuario) {
        return window.bxUsuarioActualCache.usuario;
    }
    if (typeof sessionStorage === "undefined") return null;
    const raw = sessionStorage.getItem(USUARIO_ACTUAL_CACHE_KEY);
    if (!raw) return null;
    try {
        const parsed = JSON.parse(raw);
        if (parsed && parsed.usuario) {
            window.bxUsuarioActualCache = { usuario: parsed.usuario };
            return parsed.usuario;
        }
    } catch {
        sessionStorage.removeItem(USUARIO_ACTUAL_CACHE_KEY);
    }
    return null;
}

function guardarUsuarioActualCache(usuario) {
    if (!usuario) return;
    window.bxUsuarioActualCache = { usuario };
    if (typeof sessionStorage === "undefined") return;
    try {
        sessionStorage.setItem(USUARIO_ACTUAL_CACHE_KEY, JSON.stringify({ usuario }));
    } catch (error) {
        console.warn("No se pudo guardar el cache del usuario actual", error);
    }
}

function limpiarUsuarioActualCache() {
    window.bxUsuarioActualCache = null;
    if (typeof sessionStorage === "undefined") return;
    sessionStorage.removeItem(USUARIO_ACTUAL_CACHE_KEY);
}

document.addEventListener("DOMContentLoaded", () => {
    usuarioModal = new bootstrap.Modal(document.getElementById("usuarioModal"));
    cargarUsuarioActual().then(() => cargarUsuarios());
    inicializarFiltros();
});

function cargarUsuarioActual() {
    const cached = obtenerUsuarioActualCache();
    if (cached) {
        usuarioActual = cached;
        return Promise.resolve();
    }
    return http.get("/api/usuarios/me")
        .then(r => {
            usuarioActual = r?.data?.usuario || null;
            guardarUsuarioActualCache(usuarioActual);
        })
        .catch(() => {
            usuarioActual = null;
            limpiarUsuarioActualCache();
        });
}

function inicializarFiltros() {
    const inputUsuario = document.getElementById("filtroUsuario");
    const selectEstado = document.getElementById("filtroEstado");
    const selectRol = document.getElementById("filtroRol");
    const btnLimpiar = document.getElementById("btnLimpiar");
    const btnPdf = document.getElementById("btnPdf");
    const btnExcelWin = document.getElementById("btnExcelWin");

    inputUsuario?.addEventListener("input", () => {
        filtros.usuario = (inputUsuario.value || "").trim().toLowerCase();
        renderTabla();
    });
    selectEstado?.addEventListener("change", () => {
        filtros.estado = (selectEstado.value || "").toLowerCase();
        renderTabla();
    });
    selectRol?.addEventListener("change", () => {
        filtros.rol = (selectRol.value || "").toLowerCase();
        renderTabla();
    });
    btnLimpiar?.addEventListener("click", limpiarFiltros);
    btnPdf?.addEventListener("click", exportarPDF);
    btnExcelWin?.addEventListener("click", exportarExcelWindows);
}

function cargarUsuarios() {
    http.get("/api/usuarios")
        .then(r => {
            const data = r.data || {};
            usuarios = data.content || [];
            renderTabla();
        })
        .catch(() => renderError("No se pudieron cargar los usuarios"));
}

function renderTabla() {
    const tbody = document.getElementById("usuariosBody");
    const lista = getUsuariosFiltrados();
    if (!lista.length) {
        tbody.innerHTML = '<tr><td colspan="9" class="text-center text-muted">No hay usuarios</td></tr>';
        return;
    }
    tbody.innerHTML = lista.map(u => `
        <tr>
            <td data-label="Usuario">${esc(u.usuario)}</td>
            <td data-label="Persona">${esc(u.persona)}</td>
            <td data-label="Rol"><span class="badge role-badge ${normalize(u.rol) === 'administrador' ? 'role-admin' : 'role-vendedor'}">${esc(u.rol)}</span></td>
            <td data-label="Estado"><span class="badge estado-badge ${normalize(u.estado) === 'activo' ? 'estado-activo' : 'estado-inactivo'}">${esc(u.estado)}</span></td>
            <td data-label="F. creación">${esc(fmt(u.fechaCreacion))}</td>
            <td data-label="F. actualización">${esc(fmt(u.fechaActualizacion))}</td>
            <td data-label="F. baja">${esc(fmt(u.fechaBaja))}</td>
            <td data-label="Acciones" class="d-flex bx-card-actions">
              <button class="btn btn-sm btn-outline-info btn-accion-table" onclick="editarUsuario(${u.id})">EDITAR</button>
              <button class="btn btn-sm btn-toggle-estado ${u.estado === 'Activo' ? 'btn-danger' : 'btn-success'} ${u.usuario === usuarioActual ? "disabled" : ""}"
                      ${u.usuario === usuarioActual ? "disabled aria-disabled=\"true\" title=\"No puedes cambiar tu propio estado\"" : ""}
                      onclick="toggleUsuario(${u.id}, '${u.estado}', '${escAttr(u.usuario)}')">
                ${u.estado === 'Activo' ? 'INACTIVAR' : 'ACTIVAR'}
              </button>
            </td>
        </tr>
    `).join("");
}

function getUsuariosFiltrados() {
    return usuarios.filter((u) => {
        const matchUsuario = !filtros.usuario || (u.usuario || "").toLowerCase().includes(filtros.usuario);
        const matchEstado = !filtros.estado || normalize(u.estado) === filtros.estado;
        const matchRol = !filtros.rol || normalize(u.rol) === filtros.rol;
        return matchUsuario && matchEstado && matchRol;
    });
}

function limpiarFiltros() {
    const inputUsuario = document.getElementById("filtroUsuario");
    const selectEstado = document.getElementById("filtroEstado");
    const selectRol = document.getElementById("filtroRol");
    if (inputUsuario) inputUsuario.value = "";
    if (selectEstado) selectEstado.value = "";
    if (selectRol) selectRol.value = "";
    filtros.usuario = "";
    filtros.estado = "";
    filtros.rol = "";
    renderTabla();
}

function openUserModal(usuario) {
    document.getElementById("usuarioModalError").textContent = "";
    document.getElementById("usuarioForm").reset();
    document.getElementById("usuarioId").value = usuario?.id || "";
    document.getElementById("usuarioInput").value = usuario?.usuario || "";
    document.getElementById("personaInput").value = usuario?.persona || "";
    document.getElementById("passwordInput").value = "";
    document.getElementById("passwordConfirmInput").value = "";
    document.getElementById("rolInput").value = usuario?.rol || "Administrador";
    document.getElementById("estadoInput").value = usuario?.estado || "Activo";
    document.getElementById("usuarioModalTitle").textContent = usuario ? "Editar Usuario" : "Crear Usuario";
    usuarioModal.show();
}

function editarUsuario(id) {
    const u = usuarios.find(x => x.id === id);
    if (!u) return;
    openUserModal(u);
}

function guardarUsuario() {
    const error = document.getElementById("usuarioModalError");
    error.textContent = "";
    const btnGuardar = document.querySelector("#usuarioModal .btn-warning");
    btnGuardar.disabled = true;
    btnGuardar.innerHTML = '<span class="spinner-border spinner-border-sm me-1"></span>Guardando...';

    const payload = {
        usuario: document.getElementById("usuarioInput").value.trim(),
        persona: document.getElementById("personaInput").value.trim(),
        password: document.getElementById("passwordInput").value,
        rol: document.getElementById("rolInput").value,
        estado: document.getElementById("estadoInput").value
    };
    const passwordConfirm = document.getElementById("passwordConfirmInput").value;

    if (!payload.usuario || !payload.persona || !payload.rol || !payload.estado || !payload.password) {
        error.textContent = "Completa los campos obligatorios";
        resetBtn();
        return;
    }
    if (payload.password !== passwordConfirm) {
        error.textContent = "Las contraseñas no coinciden";
        resetBtn();
        return;
    }

    const id = document.getElementById("usuarioId").value;
    const method = id ? "put" : "post";
    const url = id ? `/api/usuarios/${id}` : "/api/usuarios";
    http[method](url, payload)
        .then(() => {
            usuarioModal.hide();
            cargarUsuarios();
        })
        .catch(() => {
            error.textContent = "Error al guardar el usuario";
        })
        .finally(resetBtn);

    function resetBtn() {
        btnGuardar.disabled = false;
        btnGuardar.innerHTML = '<i class="bi bi-arrow-repeat"></i> GUARDAR';
    }
}

function toggleUsuario(id, estadoActual, usuarioNombre) {
    if (usuarioNombre && usuarioNombre === usuarioActual) {
        notificar("No puedes cambiar tu propio estado.");
        return;
    }
    const activar = estadoActual === "Inactivo";
    const msg = activar ? "¿Deseas activar este usuario?" : "¿Deseas inactivar este usuario?";
    mostrarConfirmacionCentro(msg, () => {
        http.post(`/api/usuarios/${id}/toggle-estado`)
            .then(() => cargarUsuarios())
            .catch(() => alert("Error al actualizar estado"));
    });
}

function renderError(msg) {
    const tbody = document.getElementById("usuariosBody");
    if (tbody) {
        tbody.innerHTML = `<tr><td colspan="9" class="text-center text-danger">${msg || "Error al cargar"}</td></tr>`;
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

function escAttr(value) {
    const str = value == null ? "" : String(value);
    return str.replace(/"/g, "&quot;").replace(/'/g, "&#39;");
}

function normalize(value) {
    return (value || "").toString().trim().toLowerCase();
}

function mostrarConfirmacionCentro(mensaje, onConfirm) {
    let modalEl = document.getElementById("confirmModalUsuarios");
    if (!modalEl) {
        const html = `
        <div class="modal fade" id="confirmModalUsuarios" tabindex="-1" aria-hidden="true">
          <div class="modal-dialog modal-dialog-centered">
            <div class="modal-content">
              <div class="modal-header bg-warning-subtle">
                <h6 class="modal-title fw-bold text-dark mb-0">Confirmar acción</h6>
                <button type="button" class="btn-close" data-bs-dismiss="modal" aria-label="Close"></button>
              </div>
              <div class="modal-body">
                <p id="confirmModalUsuariosMsg" class="mb-0"></p>
              </div>
              <div class="modal-footer">
                <button type="button" class="btn btn-secondary btn-sm" data-bs-dismiss="modal">Cancelar</button>
                <button type="button" class="btn btn-danger btn-sm" id="confirmModalUsuariosAceptar">Sí, continuar</button>
              </div>
            </div>
          </div>
        </div>`;
        document.body.insertAdjacentHTML("beforeend", html);
        modalEl = document.getElementById("confirmModalUsuarios");
    }
    const msgEl = document.getElementById("confirmModalUsuariosMsg");
    if (msgEl) msgEl.textContent = mensaje || "¿Confirmar acción?";
    const btnAceptar = document.getElementById("confirmModalUsuariosAceptar");
    if (btnAceptar) {
        const handler = () => {
            if (typeof onConfirm === "function") onConfirm();
            confirmModal.hide();
            btnAceptar.removeEventListener("click", handler);
        };
        btnAceptar.addEventListener("click", handler);
    }
    const confirmModal = new bootstrap.Modal(modalEl);
    confirmModal.show();
}

function exportarPDF() {
    const data = getUsuariosFiltrados();
    if (!data.length) {
        notificar("No hay datos para exportar");
        return;
    }
    const filas = data.map(u => `
        <tr>
            <td>${u.id}</td>
            <td>${u.usuario}</td>
            <td>${u.persona}</td>
            <td>${u.rol}</td>
            <td>${u.estado}</td>
            <td>${fmt(u.fechaCreacion)}</td>
            <td>${fmt(u.fechaActualizacion)}</td>
            <td>${fmt(u.fechaBaja)}</td>
        </tr>
    `).join("");
    const html = `
        <html>
        <head>
            <title>Usuarios</title>
            <style>
                body { font-family: Arial, sans-serif; margin: 20px; }
                h3 { margin-bottom: 10px; }
                table { width: 100%; border-collapse: collapse; }
                th, td { border: 1px solid #ccc; padding: 6px; font-size: 12px; }
                th { background: #f1f1f1; text-align: left; }
            </style>
        </head>
        <body>
            <h3>Usuarios</h3>
            <table>
                <thead>
                    <tr>
                        <th>ID</th><th>Usuario</th><th>Persona</th><th>Rol</th><th>Estado</th><th>F. Creación</th><th>F. Actualización</th><th>F. Baja</th>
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
    const data = getUsuariosFiltrados();
    if (!data.length) {
        notificar("No hay datos para exportar");
        return;
    }
    const headers = ["ID","Usuario","Persona","Rol","Estado","F. Creación","F. Actualización","F. Baja"];
    const filas = data.map(u => [
        u.id,
        u.usuario || "",
        u.persona || "",
        u.rol || "",
        u.estado || "",
        fmt(u.fechaCreacion),
        fmt(u.fechaActualizacion),
        fmt(u.fechaBaja)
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
    link.download = "usuarios_windows.xls";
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
