let usuarios = [];
let roles = [];
let permisos = [];
let usuarioModal;
let rolModal;
let permisosModal;
let usuarioActual = null;
const filtros = { usuario: "", estado: "", rol: "" };
const USUARIO_ACTUAL_CACHE_KEY = "bxUsuarioActualCache";
let usuarioNombreOriginal = "";
let usuarioNombreValido = true;
let usuarioNombreValidando = false;
let usuarioNombreTimer = null;
let usuarioNombreToken = 0;
let usuarioGuardando = false;
const USUARIO_DEBOUNCE_MS = 400;

document.addEventListener("DOMContentLoaded", () => {
    usuarioModal = new bootstrap.Modal(document.getElementById("usuarioModal"));
    rolModal = new bootstrap.Modal(document.getElementById("gestionRolModal"));
    permisosModal = new bootstrap.Modal(document.getElementById("gestionPermisosModal"));
    inicializarFiltros();
    inicializarValidacionUsuario();
    Promise.all([cargarUsuarioActual(), cargarRoles(), cargarPermisos()])
        .catch(() => renderError("No se pudieron cargar datos iniciales"))
        .finally(() => cargarUsuarios());
});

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

function cargarRoles() {
    return http.get("/api/roles")
        .then(r => {
            roles = r.data || [];
            renderOpcionesRoles();
        })
        .catch(() => {
            roles = [];
            renderOpcionesRoles();
            notificar("No se pudieron cargar los roles");
        });
}

function cargarPermisos() {
    return http.get("/api/permisos")
        .then(r => {
            permisos = r.data || [];
        })
        .catch(() => {
            permisos = [];
            notificar("No se pudieron cargar los permisos");
        });
}

function renderOpcionesRoles() {
    renderSelectRoles("rolInput", true);
    renderSelectRoles("rolUsuarioSelect", false);
    renderSelectRoles("filtroRol", true, true);
}

function renderSelectRoles(selectId, includePlaceholder = false, includeTodos = false) {
    const select = document.getElementById(selectId);
    if (!select) return;
    const current = select.value;
    const options = [];
    if (includeTodos) {
        options.push('<option value="">Todos</option>');
    } else if (includePlaceholder) {
        options.push('<option value="">Selecciona un rol</option>');
    }
    options.push(...roles.map(r => `<option value="${r.id}">${esc(r.nombre)}</option>`));
    select.innerHTML = options.join("");
    if (current) {
        select.value = current;
    } else if (selectId === "rolInput" && roles.length) {
        select.value = roles[0].id;
    }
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
    const grid = document.getElementById("usuariosCardGrid");
    const tbody = document.getElementById("usuariosBody");
    const lista = getUsuariosFiltrados();
    if (!grid && !tbody) return;
    if (!lista.length) {
        if (grid) {
            grid.innerHTML = '<div class="usuarios-item-card usuarios-item-card--empty text-muted text-center">No hay usuarios</div>';
        }
        if (tbody) {
            tbody.innerHTML = '<tr><td colspan="9" class="text-center text-muted">No hay usuarios</td></tr>';
        }
        return;
    }
    if (grid) {
        grid.innerHTML = lista.map(u => {
            const rolNormalizado = normalize(u.rolNombre);
            const rolClase = rolNormalizado === "administrador" ? "usuarios-role-badge--admin" : "usuarios-role-badge";
            const estadoNormalizado = normalize(u.estado);
            const estadoClase = estadoNormalizado === "activo" ? "usuarios-badge--active" : "usuarios-badge--inactive";
            const estadoDisabled = u.usuario === usuarioActual;
            return `
                <div class="usuarios-item-card">
                    <div class="usuarios-item-header">
                        <div>
                            <div class="usuarios-item-name">${esc(u.usuario || "-")}</div>
                            <div class="usuarios-item-subtitle">${esc(u.persona || "-")}</div>
                        </div>
                        <span class="usuarios-badge ${estadoClase}">${esc(u.estado || "-")}</span>
                    </div>
                    <div class="usuarios-item-meta">
                        <div class="usuarios-meta-row">
                            <span class="usuarios-meta-label">Rol</span>
                            <div class="usuarios-meta-value">
                                <span class="usuarios-badge ${rolClase}">${esc(u.rolNombre || "-")}</span>
                            </div>
                            <div class="usuarios-meta-sub">Acceso</div>
                        </div>
                        <div class="usuarios-meta-row">
                            <span class="usuarios-meta-label">Creación</span>
                            <div class="usuarios-meta-value">${esc(fmt(u.fechaCreacion))}</div>
                            <div class="usuarios-meta-sub">Registro</div>
                        </div>
                        <div class="usuarios-meta-row">
                            <span class="usuarios-meta-label">Actualización</span>
                            <div class="usuarios-meta-value">${esc(fmt(u.fechaActualizacion))}</div>
                            <div class="usuarios-meta-sub">Último cambio</div>
                        </div>
                        <div class="usuarios-meta-row">
                            <span class="usuarios-meta-label">Baja</span>
                            <div class="usuarios-meta-value">${esc(fmt(u.fechaBaja))}</div>
                            <div class="usuarios-meta-sub">Estado</div>
                        </div>
                    </div>
                    <div class="usuarios-item-actions">
                        <button class="btn btn-sm btn-outline-primary usuarios-action-btn" onclick="abrirGestionRol(${u.id})">Gestionar rol</button>
                        <button class="btn btn-sm btn-outline-secondary usuarios-action-btn" onclick="abrirGestionPermisos(${u.id})">Permisos</button>
                        <button class="btn btn-sm btn-outline-info usuarios-action-btn" onclick="editarUsuario(${u.id})">Editar</button>
                        <button class="btn btn-sm usuarios-action-btn btn-toggle-estado ${u.estado === 'Activo' ? 'btn-outline-danger' : 'btn-outline-success'} ${estadoDisabled ? "disabled" : ""}"
                                ${estadoDisabled ? "disabled aria-disabled=\"true\" title=\"No puedes cambiar tu propio estado\"" : ""}
                                onclick="toggleUsuario(${u.id}, '${u.estado}', '${escAttr(u.usuario)}')">
                            ${u.estado === 'Activo' ? 'Inactivar' : 'Activar'}
                        </button>
                    </div>
                </div>
            `;
        }).join("");
    }
    if (tbody) {
        tbody.innerHTML = lista.map(u => `
            <tr>
                <td data-label="Usuario">${esc(u.usuario)}</td>
                <td data-label="Persona">${esc(u.persona)}</td>
                <td data-label="Rol"><span class="badge role-badge ${normalize(u.rolNombre) === 'administrador' ? 'role-admin' : 'role-vendedor'}">${esc(u.rolNombre || "-")}</span></td>
                <td data-label="Estado"><span class="badge estado-badge ${normalize(u.estado) === 'activo' ? 'estado-activo' : 'estado-inactivo'}">${esc(u.estado)}</span></td>
                <td data-label="F. creación">${esc(fmt(u.fechaCreacion))}</td>
                <td data-label="F. actualización">${esc(fmt(u.fechaActualizacion))}</td>
                <td data-label="F. baja">${esc(fmt(u.fechaBaja))}</td>
                <td data-label="Acciones" class="d-flex bx-card-actions flex-wrap gap-1">
                  <button class="btn btn-sm btn-outline-primary btn-accion-table" onclick="abrirGestionRol(${u.id})">GESTIONAR ROL</button>
                  <button class="btn btn-sm btn-outline-secondary btn-accion-table" onclick="abrirGestionPermisos(${u.id})">GESTIONAR PERMISOS</button>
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
}

function getUsuariosFiltrados() {
    return usuarios.filter((u) => {
        const matchUsuario = !filtros.usuario || (u.usuario || "").toLowerCase().includes(filtros.usuario);
        const matchEstado = !filtros.estado || normalize(u.estado) === filtros.estado;
        const matchRol = !filtros.rol || normalize(u.rolNombre) === filtros.rol;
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
    usuarioNombreOriginal = usuario?.usuario || "";
    document.getElementById("personaInput").value = usuario?.persona || "";
    document.getElementById("passwordInput").value = "";
    document.getElementById("passwordConfirmInput").value = "";
    renderSelectRoles("rolInput", true);
    document.getElementById("rolInput").value = usuario?.rolId || document.getElementById("rolInput").value;
    document.getElementById("estadoInput").value = usuario?.estado || "Activo";
    document.getElementById("usuarioModalTitle").textContent = usuario ? "Editar Usuario" : "Crear Usuario";
    resetValidacionUsuario();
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
    if (!usuarioNombreValido || usuarioNombreValidando) {
        error.textContent = "El nombre de usuario ya existe o no se pudo validar";
        return;
    }
    usuarioGuardando = true;
    btnGuardar.disabled = true;
    btnGuardar.innerHTML = '<span class="spinner-border spinner-border-sm me-1"></span>Guardando...';

    const rolIdValue = document.getElementById("rolInput").value;
    const payload = {
        usuario: document.getElementById("usuarioInput").value.trim(),
        persona: document.getElementById("personaInput").value.trim(),
        password: document.getElementById("passwordInput").value,
        rolId: rolIdValue ? Number(rolIdValue) : null,
        estado: document.getElementById("estadoInput").value
    };
    const passwordConfirm = document.getElementById("passwordConfirmInput").value;

    if (!payload.usuario || !payload.persona || !payload.rolId || !payload.estado || !payload.password) {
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
        .catch((err) => {
            const msg = err?.response?.data?.message || err?.response?.data || "Error al guardar el usuario";
            error.textContent = typeof msg === "string" ? msg : "Error al guardar el usuario";
        })
        .finally(resetBtn);

    function resetBtn() {
        usuarioGuardando = false;
        btnGuardar.disabled = false;
        btnGuardar.innerHTML = '<i class="bi bi-arrow-repeat"></i> GUARDAR';
    }
}

function inicializarValidacionUsuario() {
    const input = document.getElementById("usuarioInput");
    if (!input) return;
    input.addEventListener("input", () => validarUsuarioExistencia(false));
    input.addEventListener("blur", () => validarUsuarioExistencia(true));
}

function resetValidacionUsuario() {
    if (usuarioNombreTimer) {
        clearTimeout(usuarioNombreTimer);
        usuarioNombreTimer = null;
    }
    usuarioNombreToken++;
    usuarioNombreValido = true;
    usuarioNombreValidando = false;
    const input = document.getElementById("usuarioInput");
    if (input) {
        input.classList.remove("is-invalid");
    }
    const errorEl = document.getElementById("usuarioInputError");
    if (errorEl) {
        errorEl.textContent = "";
    }
    actualizarEstadoGuardarUsuario();
}

function validarUsuarioExistencia(immediate) {
    const input = document.getElementById("usuarioInput");
    if (!input) return;
    const valor = (input.value || "").trim();
    if (!valor) {
        usuarioNombreValido = true;
        usuarioNombreValidando = false;
        setUsuarioError("");
        actualizarEstadoGuardarUsuario();
        return;
    }
    if (usuarioNombreOriginal && valor.toLowerCase() === usuarioNombreOriginal.toLowerCase()) {
        usuarioNombreValido = true;
        usuarioNombreValidando = false;
        setUsuarioError("");
        actualizarEstadoGuardarUsuario();
        return;
    }
    if (usuarioNombreTimer) {
        clearTimeout(usuarioNombreTimer);
    }
    if (immediate) {
        ejecutarValidacionUsuario(valor);
        return;
    }
    usuarioNombreValidando = true;
    actualizarEstadoGuardarUsuario();
    usuarioNombreTimer = setTimeout(() => ejecutarValidacionUsuario(valor), USUARIO_DEBOUNCE_MS);
}

function ejecutarValidacionUsuario(valor) {
    const input = document.getElementById("usuarioInput");
    if (!input) return;
    const token = ++usuarioNombreToken;
    usuarioNombreValidando = true;
    actualizarEstadoGuardarUsuario();
    http.get(`/api/usuarios/existe?username=${encodeURIComponent(valor)}`)
        .then(r => {
            if (token !== usuarioNombreToken) return;
            const existe = Boolean(r?.data?.existe);
            usuarioNombreValido = !existe;
            setUsuarioError(existe ? "El nombre de usuario ya existe" : "");
        })
        .catch(() => {
            if (token !== usuarioNombreToken) return;
            usuarioNombreValido = false;
            setUsuarioError("No se pudo validar el nombre de usuario");
        })
        .finally(() => {
            if (token !== usuarioNombreToken) return;
            usuarioNombreValidando = false;
            actualizarEstadoGuardarUsuario();
        });
}

function setUsuarioError(mensaje) {
    const input = document.getElementById("usuarioInput");
    const errorEl = document.getElementById("usuarioInputError");
    if (input) {
        input.classList.toggle("is-invalid", Boolean(mensaje));
    }
    if (errorEl) {
        errorEl.textContent = mensaje || "";
    }
}

function actualizarEstadoGuardarUsuario() {
    const btn = document.querySelector("#usuarioModal .btn-warning");
    if (!btn) return;
    if (usuarioGuardando) return;
    btn.disabled = usuarioNombreValidando || !usuarioNombreValido;
}

function abrirGestionRol(usuarioId) {
    const usuario = usuarios.find(u => u.id === usuarioId);
    if (!usuario) return;
    document.getElementById("rolUsuarioId").value = usuario.id;
    document.getElementById("rolUsuarioNombre").textContent = esc(usuario.usuario);
    document.getElementById("rolUsuarioActual").textContent = esc(usuario.rolNombre || "-");
    document.getElementById("rolCambioMotivo").value = "";
    renderSelectRoles("rolUsuarioSelect", true);
    const select = document.getElementById("rolUsuarioSelect");
    if (select) {
        select.value = usuario.rolId || "";
        select.onchange = () => renderPermisosDeRol(select.value);
        renderPermisosDeRol(select.value);
    }
    cargarHistorialRol(usuario.id);
    rolModal.show();
}

function renderPermisosDeRol(rolId) {
    const permisosList = document.getElementById("rolPermisosList");
    if (!permisosList) return;
    const rol = roles.find(r => String(r.id) === String(rolId));
    if (!rol || !rol.permisos || !rol.permisos.length) {
        permisosList.innerHTML = '<li class="list-group-item text-muted">Este rol no tiene permisos configurados.</li>';
        return;
    }
    const permisosOrdenados = [...rol.permisos].sort((a, b) => (a.codigo || "").localeCompare(b.codigo || ""));
    permisosList.innerHTML = permisosOrdenados.map(p => `
        <li class="list-group-item d-flex justify-content-between align-items-start">
            <div>
                <div class="fw-semibold">${esc(p.codigo)}</div>
                <div class="small text-muted">${esc(p.descripcion || "")}</div>
            </div>
            <span class="badge bg-secondary">${esc(p.modulo || "-")}</span>
        </li>
    `).join("");
}

function cargarHistorialRol(usuarioId) {
    const tbody = document.getElementById("historialRolBody");
    if (tbody) {
        tbody.innerHTML = '<tr><td colspan="5" class="text-center text-muted">Cargando historial...</td></tr>';
    }
    http.get(`/api/usuarios/${usuarioId}/rol-historial`)
        .then(r => {
            const data = r.data || [];
            if (!data.length) {
                tbody.innerHTML = '<tr><td colspan="5" class="text-center text-muted">Sin cambios registrados</td></tr>';
                return;
            }
            tbody.innerHTML = data.map(item => `
                <tr>
                    <td>${esc(item.rolAnteriorNombre || "-")}</td>
                    <td>${esc(item.rolNuevoNombre || "-")}</td>
                    <td>${esc(item.cambiadoPorUsuario || "-")}</td>
                    <td>${fmt(item.fechaCambio)}</td>
                    <td>${esc(item.motivo || "-")}</td>
                </tr>
            `).join("");
        })
        .catch(() => {
            if (tbody) {
                tbody.innerHTML = '<tr><td colspan="5" class="text-center text-danger">No se pudo cargar el historial</td></tr>';
            }
        });
}

function guardarCambioRol() {
    const usuarioId = document.getElementById("rolUsuarioId").value;
    const rolIdValue = document.getElementById("rolUsuarioSelect").value;
    const motivo = document.getElementById("rolCambioMotivo").value;
    if (!usuarioId || !rolIdValue) {
        notificar("Selecciona un rol para continuar");
        return;
    }
    const btn = document.getElementById("btnGuardarRolCambio");
    if (btn) {
        btn.disabled = true;
        btn.innerHTML = '<span class="spinner-border spinner-border-sm me-1"></span>Guardando...';
    }
    http.put(`/api/usuarios/${usuarioId}/rol`, { rolId: Number(rolIdValue), motivo })
        .then(() => {
            notificar("Rol actualizado");
            rolModal.hide();
            cargarUsuarios();
        })
        .catch(() => notificar("No se pudo actualizar el rol"))
        .finally(() => {
            if (btn) {
                btn.disabled = false;
                btn.innerHTML = '<i class="bi bi-shield-check"></i> GUARDAR CAMBIO';
            }
        });
}

function abrirGestionPermisos(usuarioId) {
    const usuario = usuarios.find(u => u.id === usuarioId);
    if (!usuario) return;
    const rol = roles.find(r => String(r.id) === String(usuario.rolId));
    document.getElementById("permisosRolNombre").textContent = rol ? esc(rol.nombre) : "-";
    document.getElementById("permisosUsuarioNombre").textContent = esc(usuario.usuario);
    renderPermisosCheckboxes(rol);
    document.getElementById("permisosRolId").value = rol ? rol.id : "";
    const btnGuardar = document.getElementById("btnGuardarPermisos");
    if (btnGuardar) {
        btnGuardar.onclick = () => guardarPermisosRol(rol?.id);
    }
    permisosModal.show();
}

function renderPermisosCheckboxes(rol) {
    const contenedor = document.getElementById("listaPermisosRol");
    if (!contenedor) return;
    if (!permisos.length) {
        contenedor.innerHTML = '<div class="text-muted small">No hay permisos disponibles.</div>';
        return;
    }
    const actuales = rol?.permisos?.map(p => String(p.id)) || [];
    contenedor.innerHTML = permisos.map(p => {
        const checked = actuales.includes(String(p.id)) ? "checked" : "";
        return `
        <div class="form-check form-check-sm me-3 mb-2 permiso-item">
            <input class="form-check-input" type="checkbox" value="${p.id}" id="perm-${p.id}" ${checked}>
            <label class="form-check-label" for="perm-${p.id}">
                <span class="fw-semibold">${esc(p.codigo)}</span>
                <span class="text-muted small d-block">${esc(p.descripcion || "")}</span>
            </label>
        </div>`;
    }).join("");
}

function guardarPermisosRol(rolId) {
    if (!rolId) {
        notificar("No se encontró el rol del usuario.");
        return;
    }
    const checkboxes = document.querySelectorAll("#listaPermisosRol input[type='checkbox']");
    const seleccionados = Array.from(checkboxes)
        .filter(ch => ch.checked)
        .map(ch => Number(ch.value));
    const btn = document.getElementById("btnGuardarPermisos");
    if (btn) {
        btn.disabled = true;
        btn.innerHTML = '<span class="spinner-border spinner-border-sm me-1"></span>Guardando...';
    }
    http.put(`/api/roles/${rolId}/permisos`, { permisoIds: seleccionados })
        .then(() => {
            notificar("Permisos actualizados para el rol");
            return Promise.all([cargarRoles(), cargarUsuarios()]);
        })
        .catch(() => notificar("No se pudo actualizar los permisos"))
        .finally(() => {
            if (btn) {
                btn.disabled = false;
                btn.innerHTML = '<i class="bi bi-shield-lock"></i> GUARDAR PERMISOS';
            }
        });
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
    const grid = document.getElementById("usuariosCardGrid");
    if (grid) {
        grid.innerHTML = `<div class="usuarios-item-card usuarios-item-card--empty text-danger text-center">${msg || "Error al cargar"}</div>`;
        return;
    }
    const tbody = document.getElementById("usuariosBody");
    if (tbody) {
        tbody.innerHTML = `<tr><td colspan="9" class="text-center text-danger">${msg || "Error al cargar"}</td></tr>`;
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
            <td>${u.rolNombre || "-"}</td>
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
        u.rolNombre || "",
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
