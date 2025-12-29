let proveedores = [];
let catalogos = {};
let filtros = { termino: "", estado: "" };
let proveedorModal;
let catalogosPromise;
let recursosFormularioPromise = null;
let guardarProveedorBtn;
const MAX_CUENTAS = 4;
const camposObligatorios = ["provTipoDocumento", "provNumeroDocumento", "provTipoPersona", "provNombre", "provDireccion", "provTipoProveedor"];
const emailPattern = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;
const PAGE_SIZE = 8;
let paginaActual = 1;

document.addEventListener("DOMContentLoaded", () => {
    proveedorModal = new bootstrap.Modal(document.getElementById("proveedorModal"));
    const modalEl = document.getElementById("proveedorModal");
    if (modalEl && modalEl.parentElement !== document.body) {
        document.body.appendChild(modalEl);
    }
    guardarProveedorBtn = document.querySelector("#proveedorModal .btn-warning");
    inicializarFiltros();
    inicializarSeccionCuentas();
    cargarProveedores();
    actualizarEstadoGuardar();
    const paginationEl = document.getElementById("proveedoresPagination");
    paginationEl?.addEventListener("click", handlePaginationClick);
});

function inicializarFiltros() {
    const inputTermino = document.getElementById("filtroProveedor");
    const selectEstado = document.getElementById("filtroEstado");
    const btnNuevo = document.getElementById("btnNuevoProveedor");
    const btnLimpiar = document.getElementById("btnLimpiarFiltros");
    const btnPdf = document.getElementById("btnPdfProveedores");
    const btnExcelWin = document.getElementById("btnExcelProveedoresWin");

    inputTermino?.addEventListener("input", () => {
        filtros.termino = (inputTermino.value || "").trim().toLowerCase();
        paginaActual = 1;
        renderTabla();
    });
    selectEstado?.addEventListener("change", () => {
        filtros.estado = (selectEstado.value || "").trim().toLowerCase();
        paginaActual = 1;
        renderTabla();
    });
    btnNuevo?.addEventListener("click", () => openProveedorModal());
    btnLimpiar?.addEventListener("click", () => {
        limpiarFiltros();
        inputTermino?.focus();
    });
    btnPdf?.addEventListener("click", exportarPDF);
    document.getElementById("provTipoDocumento")?.addEventListener("change", (event) => {
        aplicarReglaPersonaPorDocumento(event.target?.value);
        aplicarRestriccionesDocumento(event.target?.value);
        actualizarEstadoGuardar();
    });
    btnExcelWin?.addEventListener("click", exportarExcelWindows);
    camposObligatorios.forEach(id => {
        const element = document.getElementById(id);
        const eventName = element?.tagName === "SELECT" ? "change" : "input";
        if (element && eventName) {
            element.addEventListener(eventName, actualizarEstadoGuardar);
        }
    });
    const numeroDocumentoInput = document.getElementById("provNumeroDocumento");
    aplicarSoloNumeros(numeroDocumentoInput);
    aplicarSoloNumeros(document.getElementById("provTelefono"), 7);
    const celularInput = document.getElementById("provCelular");
    aplicarSoloNumeros(celularInput, 9);
    celularInput?.addEventListener("input", () => {
        validarCelular();
    });
    document.getElementById("provCorreo")?.addEventListener("input", () => {
        validarCorreo();
        actualizarEstadoGuardar();
    });
}

function inicializarSeccionCuentas() {
    const btnAgregar = document.getElementById("btnAgregarCuenta");
    btnAgregar?.addEventListener("click", () => agregarCuentaRow());
}

function inicializarSeccionCuentas() {
    const btnAgregar = document.getElementById("btnAgregarCuenta");
    btnAgregar?.addEventListener("click", () => agregarCuentaRow());
}

function cargarCatalogos() {
    catalogosPromise = http.get("/api/proveedores/catalogos")
        .then(r => {
            catalogos = r?.data || {};
            poblarSelect("provTipoDocumento", catalogos.tiposDocumento, "Selecciona un documento");
            poblarSelect("provTipoPersona", catalogos.tiposPersona, "Selecciona tipo de persona");
            poblarSelect("provTipoProveedor", catalogos.tiposProveedor, "Selecciona tipo de proveedor");
            actualizarOpcionesCuentas();
            return catalogos;
        })
        .catch(() => {
            catalogos = {};
            setSelectPlaceholder("provTipoDocumento", "Sin datos");
            setSelectPlaceholder("provTipoPersona", "Sin datos");
            setSelectPlaceholder("provTipoProveedor", "Sin datos");
            actualizarOpcionesCuentas();
            catalogosPromise = null;
        });
    return catalogosPromise;
}

function asegurarRecursosFormularioProveedores(force = false) {
    if (!force && recursosFormularioPromise) {
        return recursosFormularioPromise;
    }
    recursosFormularioPromise = cargarCatalogos(force).catch(error => {
        recursosFormularioPromise = null;
        throw error;
    });
    return recursosFormularioPromise;
}

function poblarSelect(id, items = [], placeholder) {
    const select = document.getElementById(id);
    if (!select) return;
    const options = [];
    options.push(`<option value="">${placeholder || "Selecciona una opción"}</option>`);
    items.forEach(item => {
        options.push(`<option value="${escAttr(item.id)}">${esc(item.nombre || item.codigo)}</option>`);
    });
    select.innerHTML = options.join("");
}

function setSelectPlaceholder(id, placeholder) {
    const select = document.getElementById(id);
    if (select) {
        select.innerHTML = `<option value="">${placeholder}</option>`;
    }
}

function cargarProveedores() {
    http.get("/api/proveedores")
        .then(r => {
            proveedores = r?.data || [];
            paginaActual = 1;
            renderTabla();
        })
        .catch(() => {
            renderError("No se pudieron cargar los proveedores");
        });
}

function renderTabla() {
    const grid = document.getElementById("proveedoresCardGrid");
    const tbody = document.getElementById("proveedoresBody");
    if (!grid && !tbody) return;
    const lista = obtenerProveedoresFiltrados();
    if (!lista.length) {
        paginaActual = 1;
        renderPagination(0, 0);
        if (grid) {
            grid.innerHTML = '<div class="proveedores-item-card proveedores-item-card--empty text-muted text-center">No hay proveedores</div>';
        }
        if (tbody) {
            tbody.innerHTML = '<tr><td colspan="9" class="text-center text-muted">No hay proveedores</td></tr>';
        }
        return;
    }
    const pagina = aplicarPaginacion(lista);
    if (!pagina.length) {
        if (grid) {
            grid.innerHTML = '<div class="proveedores-item-card proveedores-item-card--empty text-muted text-center">No hay proveedores</div>';
        }
        if (tbody) {
            tbody.innerHTML = '<tr><td colspan="9" class="text-center text-muted">No hay proveedores</td></tr>';
        }
        return;
    }
    if (grid) {
        grid.innerHTML = pagina.map(p => {
            const estadoNormalizado = normalize(p.estado);
            const estadoClase = estadoNormalizado === "activo" ? "proveedores-badge--active" : "proveedores-badge--inactive";
            const documento = p.numeroDocumento ? esc(p.numeroDocumento) : "--";
            const tipoDocumento = esc(p.tipoDocumentoNombre || "");
            const direccion = p.direccion ? esc(p.direccion) : "--";
            const telefono = p.telefono ? esc(p.telefono) : "--";
            const celular = p.celular ? esc(p.celular) : "--";
            const correo = p.correo ? esc(p.correo) : "--";
            const responsable = p.responsable ? esc(p.responsable) : "--";
            return `
                <div class="proveedores-item-card">
                    <div class="proveedores-item-header">
                        <div>
                            <div class="proveedores-item-name">${esc(p.nombre || "Sin nombre")}</div>
                            <div class="proveedores-item-subtitle">${esc(p.tipoProveedorNombre || "Sin tipo")}</div>
                        </div>
                        <span class="proveedores-badge ${estadoClase}">${esc(p.estado || "Sin estado")}</span>
                    </div>
                    <div class="proveedores-item-meta">
                        <div class="proveedores-meta-row">
                            <span class="proveedores-meta-label">Documento</span>
                            <div class="proveedores-meta-value">${documento}</div>
                            <div class="proveedores-meta-sub">${tipoDocumento || "Sin tipo"}</div>
                        </div>
                        <div class="proveedores-meta-row">
                            <span class="proveedores-meta-label">Responsable</span>
                            <div class="proveedores-meta-value">${responsable}</div>
                            <div class="proveedores-meta-sub">Contacto</div>
                        </div>
                        <div class="proveedores-meta-row proveedores-meta-row--full">
                            <span class="proveedores-meta-label">Dirección</span>
                            <div class="proveedores-meta-value">${direccion}</div>
                        </div>
                        <div class="proveedores-meta-row">
                            <span class="proveedores-meta-label">Teléfono</span>
                            <div class="proveedores-meta-value">${telefono}</div>
                            <div class="proveedores-meta-sub">Fijo</div>
                        </div>
                        <div class="proveedores-meta-row">
                            <span class="proveedores-meta-label">Celular</span>
                            <div class="proveedores-meta-value">${celular}</div>
                            <div class="proveedores-meta-sub">Móvil</div>
                        </div>
                        <div class="proveedores-meta-row proveedores-meta-row--full">
                            <span class="proveedores-meta-label">Correo</span>
                            <div class="proveedores-meta-value">${correo}</div>
                        </div>
                    </div>
                    <div class="proveedores-item-accounts">
                        <div class="proveedores-account">
                            <span class="proveedores-meta-label">Cuenta</span>
                            <div class="proveedores-account-control">${renderCuentaNumero(p.cuentas)}</div>
                        </div>
                        <div class="proveedores-account">
                            <span class="proveedores-meta-label">CCI</span>
                            <div class="proveedores-account-control">${renderCuentaCci(p.cuentas)}</div>
                        </div>
                    </div>
                    <div class="proveedores-item-actions">
                        <button class="btn btn-sm btn-outline-info proveedores-action-btn" type="button" onclick="editarProveedor(${p.id})">
                            Editar
                        </button>
                        <button class="btn btn-sm ${estadoNormalizado === 'activo' ? 'btn-outline-danger' : 'btn-outline-success'} proveedores-action-btn"
                                type="button"
                                onclick="toggleProveedorEstado(${p.id}, '${escAttr(p.estado)}')">
                            ${estadoNormalizado === 'activo' ? 'Inactivar' : 'Activar'}
                        </button>
                    </div>
                </div>
            `;
        }).join("");
    }
    if (tbody) {
        tbody.innerHTML = pagina.map(p => `
            <tr>
                <td data-label="Proveedor">
                    <div class="fw-semibold">${esc(p.nombre)}</div>
                    <div class="small text-muted">${esc(p.tipoProveedorNombre || "")}</div>
                </td>
                <td data-label="Documento">
                    <div class="fw-semibold">${esc(p.numeroDocumento)}</div>
                    <div class="small text-muted">${esc(p.tipoDocumentoNombre || "")}</div>
                </td>
                <td data-label="Dirección">
                    <div class="small text-muted">${esc(p.direccion)}</div>
                </td>
                <td data-label="Teléfono fijo">${esc(p.telefono)}</td>
                <td data-label="Celular">${esc(p.celular)}</td>
                <td data-label="Correo">${esc(p.correo)}</td>
                <td data-label="Nro. cuenta">${renderCuentaNumero(p.cuentas)}</td>
                <td data-label="CCI">${renderCuentaCci(p.cuentas)}</td>
                <td class="acciones-col d-flex gap-2" data-label="Acciones">
                    <button class="btn btn-sm btn-outline-info" type="button" onclick="editarProveedor(${p.id})">
                        EDITAR
                    </button>
                    <button class="btn btn-sm ${normalize(p.estado) === 'activo' ? 'btn-outline-danger' : 'btn-outline-success'}"
                            type="button"
                            onclick="toggleProveedorEstado(${p.id}, '${escAttr(p.estado)}')">
                        ${normalize(p.estado) === 'activo' ? 'INACTIVAR' : 'ACTIVAR'}
                    </button>
                </td>
            </tr>
        `).join("");
    }
}

function renderCuentaNumero(cuentas) {
    return renderCuentaDropdown(cuentas, {
        campo: "numeroCuenta",
        emptyLabel: "Sin cuentas registradas",
        fallbackLabel: "Sin número disponible"
    });
}

function renderCuentaCci(cuentas) {
    return renderCuentaDropdown(cuentas, {
        campo: "numeroCci",
        emptyLabel: "Sin cuentas registradas",
        fallbackLabel: "Sin CCI disponible"
    });
}

function renderCuentaDropdown(cuentas, { campo, emptyLabel, fallbackLabel }) {
    if (!cuentas || !cuentas.length) {
        return `<span class="text-muted">${emptyLabel}</span>`;
    }
    const items = cuentas.map(c => {
        const valor = campo === "numeroCuenta" ? (c.numeroCuenta || "") : (c.numeroCci || "");
        const banco = c.bancoNombre ? `${c.bancoNombre} · ` : "";
        const labelValue = valor || fallbackLabel;
        return {
            label: `${banco}${labelValue}`,
            hasValue: Boolean(valor),
            rawValue: valor
        };
    });
    const primary = items.find(item => item.hasValue) || items[0];
    const hasDropdown = items.length > 1;
    const buttonClass = hasDropdown ? "dropdown-toggle" : "";
    const buttonAttrs = hasDropdown ? 'data-bs-toggle="dropdown" data-bs-boundary="viewport" aria-expanded="false"' : "";
    const listItems = hasDropdown ? items.map(item => `
        <li>
            <div class="d-flex justify-content-between align-items-center gap-2 px-2">
                <span class="dropdown-item-text flex-grow-1">
                    ${esc(item.label)}
                </span>
                ${item.hasValue ? `<button type="button" class="btn btn-outline-secondary btn-sm copy-account-btn" data-value="${escAttr(item.rawValue)}" onclick="copiarCuenta(event)"><i class="bi bi-clipboard"></i></button>` : ""}
            </div>
        </li>
    `).join("") : "";
    const copyButton = primary?.hasValue ? `<button type="button" class="btn btn-outline-secondary btn-sm copy-account-btn ms-2" data-value="${escAttr(primary.rawValue)}" onclick="copiarCuenta(event)"><i class="bi bi-clipboard"></i></button>` : "";
    if (hasDropdown) {
        return `
            <div class="dropdown cuenta-dropdown">
                <button class="btn btn-outline-secondary btn-sm text-start w-100 ${buttonClass}" type="button" ${buttonAttrs}>
                    ${esc(primary.label)}
                </button>
                ${hasDropdown ? `<ul class="dropdown-menu">${listItems}</ul>` : ""}
            </div>
        `;
    }
    return `
        <div class="cuenta-dropdown cuenta-dropdown--single d-flex align-items-center gap-1">
            <button class="btn btn-outline-secondary btn-sm text-start w-100" type="button">
                ${esc(primary.label)}
            </button>
            ${copyButton}
        </div>
    `;
}

function aplicarPaginacion(lista) {
    const totalItems = lista.length;
    if (!totalItems) {
        renderPagination(0, 0);
        return [];
    }
    const totalPages = Math.max(Math.ceil(totalItems / PAGE_SIZE), 1);
    if (paginaActual > totalPages) {
        paginaActual = totalPages;
    }
    renderPagination(totalItems, totalPages);
    const inicio = (paginaActual - 1) * PAGE_SIZE;
    return lista.slice(inicio, inicio + PAGE_SIZE);
}

function renderPagination(totalItems, totalPages) {
    const paginationEl = document.getElementById("proveedoresPagination");
    if (!paginationEl) return;
    if (!totalItems || totalPages <= 1) {
        paginationEl.innerHTML = "";
        return;
    }
    const pageNumbers = generarNumerosPaginacion(totalPages, paginaActual);
    const items = [];
    items.push(`<li class="page-item ${paginaActual === 1 ? "disabled" : ""}">
        <button class="page-link" type="button" data-page="${paginaActual - 1}" aria-label="Anterior" ${paginaActual === 1 ? "disabled" : ""}>
            <span aria-hidden="true">&lsaquo;</span>
        </button>
    </li>`);
    pageNumbers.forEach(page => {
        if (page === "...") {
            items.push(`<li class="page-item disabled"><span class="page-link">…</span></li>`);
            return;
        }
        items.push(`<li class="page-item ${page === paginaActual ? "active" : ""}">
            <button class="page-link" type="button" data-page="${page}" ${page === paginaActual ? 'aria-current="page"' : ""}>
                ${page}
            </button>
        </li>`);
    });
    items.push(`<li class="page-item ${paginaActual === totalPages ? "disabled" : ""}">
        <button class="page-link" type="button" data-page="${paginaActual + 1}" aria-label="Siguiente" ${paginaActual === totalPages ? "disabled" : ""}>
            <span aria-hidden="true">&rsaquo;</span>
        </button>
    </li>`);
    paginationEl.innerHTML = items.join("");
}

function generarNumerosPaginacion(totalPages, currentPage) {
    const pages = [];
    const delta = 1;
    if (totalPages <= 1) {
        return pages;
    }
    const left = Math.max(2, currentPage - delta);
    const right = Math.min(totalPages - 1, currentPage + delta);
    pages.push(1);
    if (left > 2) {
        pages.push("...");
    }
    for (let i = left; i <= right; i++) {
        pages.push(i);
    }
    if (right < totalPages - 1) {
        pages.push("...");
    }
    if (totalPages > 1) {
        pages.push(totalPages);
    }
    return pages;
}

function handlePaginationClick(event) {
    const boton = event.target.closest("button[data-page]");
    if (!boton) return;
    const page = Number(boton.dataset.page);
    if (!page || page < 1) return;
    paginaActual = page;
    event.preventDefault();
    renderTabla();
}

document.addEventListener("show.bs.dropdown", event => {
    const dropdown = event.target;
    if (!dropdown || !dropdown.classList.contains("cuenta-dropdown")) {
        return;
    }
    const toggle = dropdown.querySelector("[data-bs-toggle='dropdown']");
    const menu = dropdown.querySelector(".dropdown-menu");
    if (!toggle || !menu) {
        return;
    }
    moveDropdownMenuToBody(menu, toggle);
});

document.addEventListener("hidden.bs.dropdown", event => {
    const dropdown = event.target;
    if (!dropdown || !dropdown.classList.contains("cuenta-dropdown")) {
        return;
    }
    const placeholderId = dropdown.dataset.menuPlaceholderId;
    const menu = placeholderId ? document.querySelector(`[data-placeholder-id="${placeholderId}"]`) : null;
    if (!menu || menu.getAttribute("data-fixed-position") !== "true") {
        return;
    }
    restoreDropdownMenu(menu);
    delete dropdown.dataset.menuPlaceholderId;
});

function moveDropdownMenuToBody(menu, toggle) {
    if (!menu || !toggle) return;
    if (!menu.dataset.placeholderId) {
        const placeholder = document.createElement("div");
        placeholder.style.display = "none";
        const parent = menu.parentElement;
        if (parent) {
            parent.insertBefore(placeholder, menu);
            const placeholderId = `placeholder-${Date.now()}-${Math.random().toString(36).slice(2)}`;
            menu.dataset.placeholderId = placeholderId;
            placeholder.dataset.placeholderFor = placeholderId;
        }
    }
    if (menu.dataset.placeholderId) {
        document.body.appendChild(menu);
        const placeholderId = menu.dataset.placeholderId;
        const dropdown = toggle.closest(".cuenta-dropdown");
        if (dropdown) {
            dropdown.dataset.menuPlaceholderId = placeholderId;
        }
    }
    const rect = toggle.getBoundingClientRect();
    menu.style.position = "fixed";
    menu.style.left = `${rect.left}px`;
    menu.style.top = `${rect.bottom}px`;
    menu.style.minWidth = `${Math.max(rect.width, 200)}px`;
    menu.style.zIndex = "2055";
    menu.setAttribute("data-fixed-position", "true");
}

function restoreDropdownMenu(menu) {
    if (!menu) {
        return;
    }
    const placeholderId = menu.dataset.placeholderId;
    let placeholder = null;
    if (placeholderId) {
        placeholder = document.querySelector(`[data-placeholder-for="${placeholderId}"]`);
    }
    if (placeholder && placeholder.parentElement) {
        placeholder.parentElement.insertBefore(menu, placeholder);
        placeholder.remove();
    }
    menu.style.position = "";
    menu.style.left = "";
    menu.style.top = "";
    menu.style.minWidth = "";
    menu.style.zIndex = "";
    menu.removeAttribute("data-fixed-position");
    delete menu.dataset.placeholderId;
}

function copiarCuenta(event) {
    const target = event?.currentTarget;
    if (!target) return;
    const valor = target.dataset.value;
    if (!valor) return;
    if (navigator.clipboard && navigator.clipboard.writeText) {
        navigator.clipboard.writeText(valor)
            .then(() => notificar("Número copiado"))
            .catch(() => notificar("No se pudo copiar"));
    } else {
        const textarea = document.createElement("textarea");
        textarea.value = valor;
        textarea.style.position = "fixed";
        textarea.style.opacity = "0";
        document.body.appendChild(textarea);
        textarea.focus();
        textarea.select();
        try {
            document.execCommand("copy");
            notificar("Número copiado");
        } catch {
            notificar("No se pudo copiar");
        } finally {
            document.body.removeChild(textarea);
        }
    }
}

function obtenerProveedoresFiltrados() {
    return proveedores.filter(p => {
        const cumpleTermino = !filtros.termino || (
            (p.nombre || "").toLowerCase().includes(filtros.termino) ||
            (p.numeroDocumento || "").toLowerCase().includes(filtros.termino) ||
            (p.responsable || "").toLowerCase().includes(filtros.termino)
        );
        const cumpleEstado = !filtros.estado || normalize(p.estado) === filtros.estado;
        return cumpleTermino && cumpleEstado;
    });
}

function limpiarFiltros() {
    const inputTermino = document.getElementById("filtroProveedor");
    const selectEstado = document.getElementById("filtroEstado");
    if (inputTermino) inputTermino.value = "";
    if (selectEstado) selectEstado.value = "";
    filtros.termino = "";
    filtros.estado = "";
    paginaActual = 1;
    renderTabla();
}

function editarProveedor(id) {
    const proveedor = proveedores.find(p => p.id === id);
    if (!proveedor) return;
    openProveedorModal(proveedor);
}

function openProveedorModal(proveedor) {
    asegurarRecursosFormularioProveedores().catch(() => null).then(() => {
        document.getElementById("proveedorModalError").textContent = "";
        const form = document.getElementById("proveedorForm");
        if (form) form.reset();
        if (proveedor) {
            document.getElementById("proveedorId").value = proveedor.id;
            setSelectValue("provTipoDocumento", proveedor.tipoDocumentoId);
            setSelectValue("provTipoPersona", proveedor.tipoPersonaId);
            setSelectValue("provTipoProveedor", proveedor.tipoProveedorId);
            document.getElementById("provNumeroDocumento").value = proveedor.numeroDocumento || "";
            document.getElementById("provNombre").value = proveedor.nombre || "";
            document.getElementById("provDireccion").value = proveedor.direccion || "";
            document.getElementById("provTelefono").value = proveedor.telefono || "";
            document.getElementById("provCelular").value = proveedor.celular || "";
            document.getElementById("provCorreo").value = proveedor.correo || "";
            document.getElementById("provResponsable").value = proveedor.responsable || "";
            document.getElementById("provPaginaWeb").value = proveedor.paginaWeb || "";
            renderCuentasEnFormulario(proveedor.cuentas);
            document.getElementById("proveedorModalTitle").textContent = "Editar proveedor";
        } else {
            document.getElementById("proveedorId").value = "";
            renderCuentasEnFormulario([]);
            document.getElementById("proveedorModalTitle").textContent = "Crear proveedor";
        }
        proveedorModal.show();
    });
}

function setSelectValue(id, value) {
    const select = document.getElementById(id);
    if (select && value != null) {
        select.value = value;
    }
}

function guardarProveedor() {
    const errorElem = document.getElementById("proveedorModalError");
    if (errorElem) errorElem.textContent = "";
    const btnGuardar = guardarProveedorBtn || document.querySelector("#proveedorModal .btn-warning");
    if (!btnGuardar) return;
    btnGuardar.disabled = true;
    btnGuardar.innerHTML = '<span class="spinner-border spinner-border-sm me-1"></span>Guardando...';

    if (!validarFormulario()) {
        if (errorElem) errorElem.textContent = "Completa los campos marcados antes de guardar";
        resetGuardar();
        return;
    }

    const cuentas = obtenerCuentasDesdeForm();
    const payload = {
        tipoProveedorId: obtenerValorNumerico("provTipoProveedor"),
        tipoPersonaId: obtenerValorNumerico("provTipoPersona"),
        tipoDocumentoId: obtenerValorNumerico("provTipoDocumento"),
        numeroDocumento: document.getElementById("provNumeroDocumento").value.trim(),
        nombre: document.getElementById("provNombre").value.trim(),
        direccion: document.getElementById("provDireccion").value.trim(),
        telefono: document.getElementById("provTelefono").value.trim(),
        celular: document.getElementById("provCelular").value.trim(),
        correo: document.getElementById("provCorreo").value.trim(),
        responsable: document.getElementById("provResponsable").value.trim(),
        paginaWeb: document.getElementById("provPaginaWeb").value.trim(),
        cuentas
    };

    if (!payload.tipoProveedorId || !payload.tipoPersonaId || !payload.tipoDocumentoId ||
        !payload.numeroDocumento || !payload.nombre) {
        if (errorElem) errorElem.textContent = "Completa los campos obligatorios marcados con *";
        resetGuardar();
        return;
    }

    const id = document.getElementById("proveedorId").value;
    const metodo = id ? "put" : "post";
    const url = id ? `/api/proveedores/${id}` : "/api/proveedores";

    http[metodo](url, payload)
        .then(() => {
            proveedorModal.hide();
            cargarProveedores();
        })
        .catch(() => {
            if (errorElem) errorElem.textContent = "Error al guardar el proveedor";
        })
        .finally(resetGuardar);

    function resetGuardar() {
        btnGuardar.disabled = false;
        btnGuardar.innerHTML = '<i class="bi bi-arrow-repeat"></i> Guardar';
        actualizarEstadoGuardar();
    }
}

function obtenerValorNumerico(id) {
    const valor = document.getElementById(id)?.value;
    if (!valor) return null;
    const numero = Number(valor);
    return Number.isNaN(numero) ? null : numero;
}

function aplicarSoloNumeros(element, defaultMaxLength) {
    if (!element) return;
    element.inputMode = "numeric";
    if (defaultMaxLength) {
        element.dataset.maxlength = defaultMaxLength;
        element.maxLength = defaultMaxLength;
    }
    element.addEventListener("input", () => {
        const maxAttr = Number(element.dataset.maxlength);
        let value = element.value.replace(/\D/g, "");
        if (!Number.isNaN(maxAttr) && maxAttr > 0) {
            value = value.slice(0, maxAttr);
        }
        element.value = value;
        actualizarEstadoGuardar();
    });
}

function aplicarRestriccionesDocumento(tipoId) {
    const input = document.getElementById("provNumeroDocumento");
    if (!input) return;
    const tipo = (catalogos.tiposDocumento || []).find(item => String(item.id) === String(tipoId));
    const normalizado = `${tipo?.codigo || ""} ${tipo?.nombre || ""}`.toUpperCase();
    let longitud = null;
    if (normalizado.includes("DNI")) {
        longitud = 8;
    } else if (normalizado.includes("RUC") || normalizado.includes("FACTURA")) {
        longitud = 11;
    }
    if (longitud) {
        input.dataset.maxlength = longitud;
        input.maxLength = longitud;
    } else {
        delete input.dataset.maxlength;
        input.removeAttribute("maxlength");
    }
    input.dispatchEvent(new Event("input"));
}

function actualizarEstadoGuardar() {
    if (!guardarProveedorBtn) return false;
    const formularioValido = validarFormulario();
    guardarProveedorBtn.disabled = !formularioValido;
    return formularioValido;
}

function validarFormulario() {
    const campos = validarCamposObligatorios();
    const cuentas = validarCuentas();
    return campos && cuentas;
}

function validarCamposObligatorios() {
    let valido = true;
    camposObligatorios.forEach(id => {
        const element = document.getElementById(id);
        if (!element || !(element.value || "").trim()) {
            mostrarMensajeCampo(id, element?.tagName === "SELECT" ? "Selecciona una opción" : "Completa este campo");
            valido = false;
        } else {
            limpiarMensajeCampo(id);
        }
    });
    if (!validarDocumento()) {
        valido = false;
    }
    const correoValido = validarCorreo();
    if (!correoValido) {
        valido = false;
    } else if (!validarContactoUnico("provCorreo", "correo", "Este correo ya pertenece a otro proveedor")) {
        valido = false;
    }
    const celularValido = validarCelular();
    if (!celularValido) {
        valido = false;
    } else if (!validarContactoUnico("provCelular", "celular", "Este celular ya pertenece a otro proveedor")) {
        valido = false;
    }
    if (!validarContactoUnico("provTelefono", "telefono", "Este teléfono ya pertenece a otro proveedor")) {
        valido = false;
    }
    return valido;
}

function validarDocumento() {
    const input = document.getElementById("provNumeroDocumento");
    if (!input) return true;
    const valor = (input.value || "").trim();
    if (!valor) {
        mostrarMensajeCampo("provNumeroDocumento", "Completa este campo");
        return false;
    }
    const maxAttr = Number(input.dataset.maxlength);
    if (!Number.isNaN(maxAttr) && maxAttr > 0 && valor.length !== maxAttr) {
        mostrarMensajeCampo("provNumeroDocumento", `El documento debe tener ${maxAttr} dígitos`);
        return false;
    }
    limpiarMensajeCampo("provNumeroDocumento");
    return true;
}

function validarCorreo() {
    const input = document.getElementById("provCorreo");
    if (!input) return true;
    const valor = (input.value || "").trim();
    if (!valor) {
        limpiarMensajeCampo("provCorreo");
        return true;
    }
    if (!emailPattern.test(valor)) {
        mostrarMensajeCampo("provCorreo", "Ingresa un correo válido");
        return false;
    }
    limpiarMensajeCampo("provCorreo");
    return true;
}

function validarCelular() {
    const input = document.getElementById("provCelular");
    if (!input) return true;
    const valor = (input.value || "").trim();
    if (!valor) {
        limpiarMensajeCampo("provCelular");
        return true;
    }
    if (valor.length !== 9) {
        mostrarMensajeCampo("provCelular", "El celular debe tener 9 dígitos");
        return false;
    }
    limpiarMensajeCampo("provCelular");
    return true;
}

function validarCuentas() {
    const container = document.getElementById("cuentasContainer");
    const rows = container ? Array.from(container.querySelectorAll(".cuenta-row")) : [];
    let valido = true;
    let tieneBancoSeleccionado = false;
    const bancosSeleccionados = new Set();
    const numerosSeleccionados = new Set();
    rows.forEach(row => {
        const bancoSelect = row.querySelector(".cuenta-banco");
        const bancoId = obtenerValorNumericoElement(bancoSelect);
        if (!bancoId) {
            mostrarErrorCuenta(row, "banco", "");
            mostrarErrorCuenta(row, "numero", "");
            mostrarErrorCuenta(row, "cci", "");
            return;
        }
        let bancoValido = true;
        if (bancosSeleccionados.has(bancoId)) {
            mostrarErrorCuenta(row, "banco", "Este banco ya fue agregado");
            valido = false;
            bancoValido = false;
        } else {
            bancosSeleccionados.add(bancoId);
        }
        tieneBancoSeleccionado = true;
        if (bancoValido) {
            mostrarErrorCuenta(row, "banco", "");
        }
        const numero = row.querySelector(".cuenta-numero")?.value.trim() || "";
        if (!numero) {
            mostrarErrorCuenta(row, "numero", "Ingresa el número de cuenta");
            valido = false;
        } else if (numero.length < 6) {
            mostrarErrorCuenta(row, "numero", "El número debe tener al menos 6 dígitos");
            valido = false;
        } else {
            let numeroValido = true;
            if (numerosSeleccionados.has(numero)) {
                mostrarErrorCuenta(row, "numero", "El número ya fue ingresado");
                valido = false;
                numeroValido = false;
            } else {
                numerosSeleccionados.add(numero);
            }
            if (numeroValido) {
                mostrarErrorCuenta(row, "numero", "");
            }
        }
        const cci = row.querySelector(".cuenta-cci")?.value.trim();
        if (cci && cci.length < 6) {
            mostrarErrorCuenta(row, "cci", "El CCI debe tener al menos 6 dígitos");
            valido = false;
        } else {
            mostrarErrorCuenta(row, "cci", "");
        }
    });
    return tieneBancoSeleccionado ? valido : true;
}

function mostrarMensajeCampo(fieldId, mensaje) {
    const errorEl = document.querySelector(`[data-field="${fieldId}"]`);
    if (errorEl) {
        errorEl.textContent = mensaje || "";
    }
}

function limpiarMensajeCampo(fieldId) {
    mostrarMensajeCampo(fieldId, "");
}

function mostrarErrorCuenta(row, tipo, mensaje) {
    if (!row) return;
    const errorEl = row.querySelector(`.cuenta-${tipo}-error`);
    if (errorEl) {
        errorEl.textContent = mensaje || "";
    }
}

function validarContactoUnico(fieldId, propiedad, mensaje) {
    const input = document.getElementById(fieldId);
    if (!input) return true;
    const valor = (input.value || "").trim();
    const errorEl = document.querySelector(`[data-field="${fieldId}"]`);
    if (!valor) {
        if (errorEl && errorEl.textContent === mensaje) {
            errorEl.textContent = "";
        }
        return true;
    }
    const proveedorId = document.getElementById("proveedorId")?.value;
    const existe = proveedores.some(p => {
        const existente = (p[propiedad] || "").trim();
        if (!existente) {
            return false;
        }
        if (proveedorId && String(p.id) === String(proveedorId)) {
            return false;
        }
        return existente === valor;
    });
    if (existe) {
        mostrarMensajeCampo(fieldId, mensaje);
        return false;
    }
    if (errorEl && errorEl.textContent === mensaje) {
        errorEl.textContent = "";
    }
    return true;
}

function toggleProveedorEstado(id, estadoActual) {
    const activar = normalize(estadoActual) === "inactivo";
    const mensaje = activar ? "¿Deseas activar este proveedor?" : "¿Deseas inactivar este proveedor?";
    mostrarConfirmacionCentro(mensaje, () => {
        http.post(`/api/proveedores/${id}/toggle-estado`)
            .then(() => cargarProveedores())
            .catch(() => notificar("No se pudo actualizar el estado"));
    });
}

function exportarPDF() {
    const data = obtenerProveedoresFiltrados();
    if (!data.length) {
        notificar("No hay datos para exportar");
        return;
    }
    const filas = data.map(p => `
        <tr>
            <td>${esc(p.numeroDocumento)}</td>
            <td>${esc(p.nombre)}</td>
            <td>${esc(p.telefono)}</td>
            <td>${esc(p.celular)}</td>
            <td>${esc(p.correo)}</td>
            <td>${esc(p.estado)}</td>
        </tr>
    `).join("");
    const html = `
        <html>
        <head>
            <title>Proveedores</title>
            <style>
                body { font-family: Arial, sans-serif; margin: 20px; }
                table { width: 100%; border-collapse: collapse; }
                th, td { border: 1px solid #ccc; padding: 6px; font-size: 12px; }
                th { background: #f1f1f1; text-align: left; }
            </style>
        </head>
        <body>
            <h3>Proveedores</h3>
            <table>
                <thead>
                    <tr>
                        <th>Documento</th><th>Proveedor</th><th>Teléfono</th><th>Celular</th><th>Correo</th><th>Estado</th>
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
    exportarExcelDenormalizado("proveedores_windows.xls");
}

function exportarExcelDenormalizado(nombreArchivo) {
    http.get("/api/proveedores/export/denormalizado")
        .then(res => {
            const data = res?.data || [];
            if (!data.length) {
                notificar("No hay datos para exportar");
                return;
            }
            const bankMap = new Map();
            data.forEach(proveedor => {
                (proveedor.cuentas || []).forEach(cuenta => {
                    const nombreBanco = (cuenta.banco || "").trim();
                    if (!nombreBanco) return;
                    const key = nombreBanco.toLowerCase();
                    if (!bankMap.has(key)) {
                        bankMap.set(key, nombreBanco);
                    }
                });
            });
            const bankKeys = Array.from(bankMap.keys()).sort((a, b) => bankMap.get(a).localeCompare(bankMap.get(b)));
            const headers = ["ID", "Proveedor", "Documento", "Dirección", "Teléfono", "Celular", "Correo"];
            bankKeys.forEach(key => {
                const display = bankMap.get(key);
                headers.push(`Cuenta - ${display}`);
                headers.push(`CCI - ${display}`);
            });
            const filas = data.map(proveedor => {
                const fila = [];
                fila.push(proveedor.id);
                fila.push(proveedor.nombre);
                const documentoText = [proveedor.tipoDocumento, proveedor.numeroDocumento].filter(Boolean).join(" ");
                fila.push(documentoText);
                fila.push(proveedor.direccion);
                fila.push(proveedor.telefono);
                fila.push(proveedor.celular);
                fila.push(proveedor.correo);
                bankKeys.forEach(key => {
                    const cuentasBanco = (proveedor.cuentas || []).filter(c => {
                        const nombreBanco = (c.banco || "").trim().toLowerCase();
                        return nombreBanco === key;
                    });
                    const cuentasTexto = cuentasBanco.map(c => esc(c.numeroCuenta)).filter(Boolean).join("\n");
                    const ccisTexto = cuentasBanco.map(c => esc(c.numeroCci)).filter(Boolean).join("\n");
                    fila.push(cuentasTexto);
                    fila.push(ccisTexto);
                });
                return fila;
            });
            const tablaHtml = `
                <table border="1">
                    <tr>${headers.map(h => `<th>${h}</th>`).join("")}</tr>
                    ${filas.map(row => `
                        <tr>
                            ${row.map(col => {
                                const cell = esc(col);
                                return `<td>${cell.replace(/\\n/g, "<br>")}</td>`;
                            }).join("")}
                        </tr>
                    `).join("")}
                </table>
            `;
            const blob = new Blob([`<html><head><meta charset="UTF-8"></head><body>${tablaHtml}</body></html>`], { type: "application/vnd.ms-excel" });
            const url = URL.createObjectURL(blob);
            const link = document.createElement("a");
            link.href = url;
            link.download = nombreArchivo;
            document.body.appendChild(link);
            link.click();
            document.body.removeChild(link);
            URL.revokeObjectURL(url);
        })
        .catch(() => {
            notificar("No se pudieron obtener los proveedores para exportar");
        });
}

function aplicarReglaPersonaPorDocumento(documentoId) {
    if (!catalogos.tiposDocumento || !catalogos.tiposPersona) return;
    const tipo = catalogos.tiposDocumento.find(item => String(item.id) === String(documentoId));
    if (!tipo) return;
    const texto = `${tipo.codigo || ""} ${tipo.nombre || ""}`.toLowerCase();
    if (texto.includes("dni")) {
        setSelectByCodigo("provTipoPersona", "NATURAL", catalogos.tiposPersona);
        return;
    }
    if (texto.includes("factura") || texto.includes("ruc")) {
        setSelectByCodigo("provTipoPersona", "JURIDICA", catalogos.tiposPersona);
    }
}

function setSelectByCodigo(id, codigo, lista) {
    const select = document.getElementById(id);
    if (!select || !Array.isArray(lista) || !codigo) return;
    const objetivo = lista.find(item => (item.codigo || "").toString().toLowerCase() === codigo.toLowerCase());
    if (objetivo && objetivo.id != null) {
        select.value = objetivo.id;
    }
}

function mostrarConfirmacionCentro(mensaje, onConfirm) {
    let modalEl = document.getElementById("confirmModalProveedores");
    if (!modalEl) {
        const html = `
        <div class="modal fade" id="confirmModalProveedores" tabindex="-1" aria-hidden="true">
          <div class="modal-dialog modal-dialog-centered">
            <div class="modal-content">
              <div class="modal-header bg-warning-subtle">
                <h6 class="modal-title fw-bold text-dark mb-0">Confirmar acción</h6>
                <button type="button" class="btn-close" data-bs-dismiss="modal" aria-label="Close"></button>
              </div>
              <div class="modal-body">
                <p id="confirmModalProveedoresMsg" class="mb-0"></p>
              </div>
              <div class="modal-footer">
                <button type="button" class="btn btn-secondary btn-sm" data-bs-dismiss="modal">Cancelar</button>
                <button type="button" class="btn btn-danger btn-sm" id="confirmModalProveedoresAceptar">Sí, continuar</button>
              </div>
            </div>
          </div>
        </div>`;
        document.body.insertAdjacentHTML("beforeend", html);
        modalEl = document.getElementById("confirmModalProveedores");
    }
    const msgEl = document.getElementById("confirmModalProveedoresMsg");
    if (msgEl) msgEl.textContent = mensaje || "¿Confirmar acción?";
    const btnAceptar = document.getElementById("confirmModalProveedoresAceptar");
    if (btnAceptar) {
        btnAceptar.onclick = () => {
            if (typeof onConfirm === "function") onConfirm();
            confirmModal.hide();
        };
    }
    const confirmModal = new bootstrap.Modal(modalEl);
    confirmModal.show();
}

function notificar(msg) {
    if (typeof window.showToast === "function") {
        window.showToast(msg, 4000);
    } else {
        alert(msg);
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

function renderError(msg) {
    const grid = document.getElementById("proveedoresCardGrid");
    if (grid) {
        grid.innerHTML = `<div class="proveedores-item-card proveedores-item-card--empty text-danger text-center">${msg || "Error al cargar"}</div>`;
        return;
    }
    const tbody = document.getElementById("proveedoresBody");
    if (tbody) {
        tbody.innerHTML = `<tr><td colspan="9" class="text-center text-danger">${msg || "Error al cargar"}</td></tr>`;
    }
}

function limpiarCuentasForm() {
    const container = document.getElementById("cuentasContainer");
    if (container) {
        container.innerHTML = "";
    }
    actualizarBotonAgregarCuenta();
}

function renderCuentasEnFormulario(cuentas = []) {
    limpiarCuentasForm();
    if (!cuentas.length) {
        agregarCuentaRow();
        actualizarEstadoGuardar();
        return;
    }
    cuentas.forEach(cuenta => agregarCuentaRow(cuenta));
    actualizarEstadoGuardar();
}

function agregarCuentaRow(cuenta = {}) {
    const container = document.getElementById("cuentasContainer");
    if (!container) return;
    const existente = container.querySelectorAll(".cuenta-row").length;
    if (existente >= MAX_CUENTAS) {
        return;
    }
    const row = document.createElement("div");
    row.className = "cuenta-row row g-2 align-items-end border rounded-3 p-2 mb-2";
    const options = generarOptionsBancos(cuenta.bancoId);
    row.innerHTML = `
        <div class="col-md-4">
            <label class="form-label small fw-semibold mb-1">Banco *</label>
            <select class="form-select form-select-sm cuenta-banco" required>
                ${options}
            </select>
            <div class="field-error text-danger small mt-1 cuenta-banco-error"></div>
        </div>
        <div class="col-md-4">
            <label class="form-label small fw-semibold mb-1">Nro. cuenta</label>
            <input type="text" class="form-control form-control-sm cuenta-numero" value="${esc(cuenta.numeroCuenta)}">
            <div class="field-error text-danger small mt-1 cuenta-numero-error"></div>
        </div>
        <div class="col-md-3">
            <label class="form-label small fw-semibold mb-1">CCI</label>
            <input type="text" class="form-control form-control-sm cuenta-cci" value="${esc(cuenta.numeroCci)}">
            <div class="field-error text-danger small mt-1 cuenta-cci-error"></div>
        </div>
        <div class="col-auto d-flex align-items-end">
            <button type="button" class="btn btn-sm btn-outline-danger" onclick="removerCuentaRow(this)">
                <i class="bi bi-trash3"></i>
            </button>
        </div>
    `;
    container.appendChild(row);
    const numeroInput = row.querySelector(".cuenta-numero");
    const cciInput = row.querySelector(".cuenta-cci");
    aplicarSoloNumeros(numeroInput, 20);
    aplicarSoloNumeros(cciInput, 20);
    const bancoSelect = row.querySelector(".cuenta-banco");
    bancoSelect?.addEventListener("change", actualizarEstadoGuardar);
    actualizarOpcionesCuentas();
    actualizarEstadoGuardar();
    actualizarBotonAgregarCuenta();
}

function removerCuentaRow(btn) {
    const container = document.getElementById("cuentasContainer");
    const row = btn?.closest(".cuenta-row");
    if (!row || !container) return;
    row.remove();
    if (!container.querySelector(".cuenta-row")) {
        agregarCuentaRow();
    }
    actualizarEstadoGuardar();
    actualizarBotonAgregarCuenta();
}

function actualizarBotonAgregarCuenta() {
    const container = document.getElementById("cuentasContainer");
    const btn = document.getElementById("btnAgregarCuenta");
    if (!btn) {
        return;
    }
    const cantidad = container ? container.querySelectorAll(".cuenta-row").length : 0;
    btn.disabled = cantidad >= MAX_CUENTAS;
}

function generarOptionsBancos(seleccionado) {
    const bancos = Array.isArray(catalogos.bancos) ? catalogos.bancos : [];
    if (!bancos.length) {
        return `<option value="">${seleccionado ? "Cargando..." : "Sin bancos"}</option>`;
    }
    const options = [`<option value="">Selecciona un banco</option>`];
    bancos.forEach(banco => {
        const isSelected = String(banco.id) === String(seleccionado);
        options.push(`<option value="${escAttr(banco.id)}"${isSelected ? " selected" : ""}>${esc(banco.nombre || banco.codigo)}</option>`);
    });
    return options.join("");
}

function actualizarOpcionesCuentas() {
    const selects = document.querySelectorAll(".cuenta-banco");
    selects.forEach(select => {
        const valorActual = select.value;
        select.innerHTML = generarOptionsBancos(valorActual);
        select.value = valorActual;
    });
}

function obtenerCuentasDesdeForm() {
    const container = document.getElementById("cuentasContainer");
    if (!container) return [];
    const rows = Array.from(container.querySelectorAll(".cuenta-row"));
    const cuentas = [];
    rows.forEach(row => {
        const bancoSelect = row.querySelector(".cuenta-banco");
        const bancoId = obtenerValorNumericoElement(bancoSelect);
        if (!bancoId) return;
        cuentas.push({
            bancoId,
            numeroCuenta: row.querySelector(".cuenta-numero")?.value.trim() || null,
            numeroCci: row.querySelector(".cuenta-cci")?.value.trim() || null
        });
    });
    return cuentas;
}

function obtenerValorNumericoElement(elem) {
    const valor = elem?.value;
    if (!valor) return null;
    const numero = Number(valor);
    return Number.isNaN(numero) ? null : numero;
}
