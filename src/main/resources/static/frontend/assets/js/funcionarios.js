const DIGITOS_DNI = 8;
const DIGITOS_RUC = 11;
const MESES_NACIMIENTO = [
    { valor: "01", etiqueta: "Enero" },
    { valor: "02", etiqueta: "Febrero" },
    { valor: "03", etiqueta: "Marzo" },
    { valor: "04", etiqueta: "Abril" },
    { valor: "05", etiqueta: "Mayo" },
    { valor: "06", etiqueta: "Junio" },
    { valor: "07", etiqueta: "Julio" },
    { valor: "08", etiqueta: "Agosto" },
    { valor: "09", etiqueta: "Setiembre" },
    { valor: "10", etiqueta: "Octubre" },
    { valor: "11", etiqueta: "Noviembre" },
    { valor: "12", etiqueta: "Diciembre" }
];
const MESES_ANIO_ANTERIOR = 80;
const DOMINIOS_EMAIL = ["gmail.com"];

let funcionarios = [];
let catalogos = {};
let filtros = { termino: "", estado: "", tipoFuncionarioId: "" };
let paginaActual = 1;
const PAGE_SIZE = 8;
let funcionarioModal;
let guardarFuncionarioBtn;
let catalogosPromise;
let recursosFormularioPromise = null;
const camposObligatorios = [
    "funcTipoFuncionario",
    "funcTipoDocumento",
    "funcTipoPersona",
    "funcNumeroDocumento",
    "funcApellidoPaterno",
    "funcApellidoMaterno",
    "funcNombres"
];
const emailPattern = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;
const funcionarioState = {
    departamentosPromise: null
};

function normalizarCodigoCatalogo(valor) {
    return String(valor || "")
        .trim()
        .normalize("NFD")
        .replace(/[\u0300-\u036f]/g, "")
        .toLowerCase();
}

function esPersonaNatural(item) {
    if (!item) return false;
    const codigo = normalizarCodigoCatalogo(item.codigo);
    const nombre = normalizarCodigoCatalogo(item.nombre);
    return codigo.includes("natural") || nombre.includes("natural");
}

function esDocumentoDni(item) {
    if (!item) return false;
    const codigo = normalizarCodigoCatalogo(item.codigo);
    const nombre = normalizarCodigoCatalogo(item.nombre);
    return codigo === "dni" || nombre.includes("dni");
}

function obtenerTipoPersonaNaturalId() {
    const natural = (catalogos.tiposPersona || []).find(esPersonaNatural);
    return natural?.id ?? null;
}

function obtenerTipoDocumentoDniId() {
    const dni = (catalogos.tiposDocumento || []).find(esDocumentoDni);
    return dni?.id ?? null;
}

function forzarTipoPersonaNatural() {
    const select = document.getElementById("funcTipoPersona");
    if (!select) return;
    setSelectByCodigo("funcTipoPersona", "NATURAL", catalogos.tiposPersona || []);
    if (!select.value) {
        const option = Array.from(select.options).find(opt => opt.value);
        if (option) select.value = option.value;
    }
    select.disabled = true;
}

function forzarTipoDocumentoDni() {
    const select = document.getElementById("funcTipoDocumento");
    if (!select) return;
    setSelectByCodigo("funcTipoDocumento", "DNI", catalogos.tiposDocumento || []);
    if (!select.value) {
        const option = Array.from(select.options).find(opt => opt.value);
        if (option) select.value = option.value;
    }
    select.disabled = true;
    if (select.value) {
        aplicarRestriccionesDocumento(select.value);
    }
}

function bloquearRucFuncionario() {
    const input = document.getElementById("funcRuc");
    if (!input) return;
    input.value = "";
    input.disabled = true;
}

function asegurarRecursosFormulario(force = false) {
    if (!force && recursosFormularioPromise) {
        return recursosFormularioPromise;
    }
    recursosFormularioPromise = Promise.all([
        cargarCatalogos(force),
        cargarDepartamentosFuncionarios(force)
    ]).catch(error => {
        recursosFormularioPromise = null;
        throw error;
    });
    return recursosFormularioPromise;
}

document.addEventListener("DOMContentLoaded", () => {
    funcionarioModal = new bootstrap.Modal(document.getElementById("funcionarioModal"));
    const modalEl = document.getElementById("funcionarioModal");
    if (modalEl && modalEl.parentElement !== document.body) {
        document.body.appendChild(modalEl);
    }
    guardarFuncionarioBtn = document.querySelector("#funcionarioModal .btn-warning");
    inicializarFiltros();
    inicializarSelectNacimiento();
    cargarCatalogos().catch(() => {});
    cargarFuncionarios();
    actualizarEstadoGuardar();
    document.getElementById("btnNuevoFuncionario")?.addEventListener("click", () => openFuncionarioModal());
    document.getElementById("funcTipoDocumento")?.addEventListener("change", () => {
        const tipoId = document.getElementById("funcTipoDocumento")?.value;
        aplicarReglaPersonaPorDocumento(tipoId);
        aplicarRestriccionesDocumento(tipoId);
        actualizarEstadoGuardar();
    });
    const numeroDocumentoInput = document.getElementById("funcNumeroDocumento");
    aplicarSoloNumeros(numeroDocumentoInput);
    numeroDocumentoInput?.addEventListener("input", actualizarEstadoGuardar);
    aplicarSoloNumeros(document.getElementById("funcRuc"));
    aplicarSoloNumeros(document.getElementById("funcTelefono"), 7);
    aplicarSoloNumeros(document.getElementById("funcCelular"), 9);
    ["funcApellidoPaterno", "funcApellidoMaterno", "funcNombres"].forEach(id => {
        const field = document.getElementById(id);
        field?.addEventListener("input", () => {
            permitirSoloLetras(field);
            actualizarEstadoGuardar();
        });
    });
    ["funcNacimientoDay", "funcNacimientoMonth", "funcNacimientoYear"].forEach(id => {
        const select = document.getElementById(id);
        select?.addEventListener("change", () => {
            if (select === document.getElementById("funcNacimientoDay")) {
                actualizarValorNacimiento();
            } else {
                actualizarDiasNacimiento();
                actualizarValorNacimiento();
            }
        });
    });
    document.getElementById("funcDepartamento")?.addEventListener("change", () => {
        const deptId = Number(document.getElementById("funcDepartamento")?.value);
        cargarProvinciasFuncionarios(deptId, null).then(() => cargarDistritosFuncionarios(null, null));
    });
    document.getElementById("funcProvincia")?.addEventListener("change", () => {
        const provId = Number(document.getElementById("funcProvincia")?.value);
        cargarDistritosFuncionarios(provId, null);
    });
    camposObligatorios.forEach(id => {
        const element = document.getElementById(id);
        const eventName = element?.tagName === "SELECT" ? "change" : "input";
        element?.addEventListener(eventName, actualizarEstadoGuardar);
    });
});

function inicializarFiltros() {
    const inputTermino = document.getElementById("filtroFuncionario");
    const selectEstado = document.getElementById("filtroEstado");
    const selectTipoFuncionario = document.getElementById("filtroTipoFuncionario");
    const btnLimpiar = document.getElementById("btnLimpiarFiltros");
    const btnPdf = document.getElementById("btnPdfFuncionarios");
    const btnExcelWin = document.getElementById("btnExcelFuncionariosWin");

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
    selectTipoFuncionario?.addEventListener("change", () => {
        filtros.tipoFuncionarioId = selectTipoFuncionario.value || "";
        paginaActual = 1;
        renderTabla();
    });
    btnLimpiar?.addEventListener("click", () => {
        limpiarFiltros();
        inputTermino?.focus();
    });
    btnPdf?.addEventListener("click", exportarPDFFuncionarios);
    btnExcelWin?.addEventListener("click", () => exportarExcelFuncionarios("funcionarios_windows.xls"));
}

function limpiarFiltros() {
    const inputTermino = document.getElementById("filtroFuncionario");
    const selectEstado = document.getElementById("filtroEstado");
    const selectTipoFuncionario = document.getElementById("filtroTipoFuncionario");
    if (inputTermino) {
        inputTermino.value = "";
        filtros.termino = "";
    }
    if (selectEstado) {
        selectEstado.value = "";
        filtros.estado = "";
    }
    if (selectTipoFuncionario) {
        selectTipoFuncionario.value = "";
        filtros.tipoFuncionarioId = "";
    }
    paginaActual = 1;
    renderTabla();
}

function cargarCatalogos(force = false) {
    if (!force && catalogosPromise) {
        return catalogosPromise;
    }
    catalogosPromise = http.get("/api/funcionarios/catalogos")
        .then(res => {
            catalogos = res?.data || {};
            poblarSelect("funcTipoFuncionario", catalogos.tiposFuncionario, "Selecciona tipo de funcionario");
            poblarSelect("funcTipoPersona", (catalogos.tiposPersona || []).filter(esPersonaNatural), "Persona natural");
            poblarSelect("funcTipoDocumento", (catalogos.tiposDocumento || []).filter(esDocumentoDni), "DNI");
            poblarSelectFiltro("filtroTipoFuncionario", catalogos.tiposFuncionario, "Todos los cargos");
            forzarTipoPersonaNatural();
            forzarTipoDocumentoDni();
            bloquearRucFuncionario();
            return catalogos;
        })
        .catch(() => {
            catalogos = {};
            setSelectPlaceholder("funcTipoFuncionario", "Sin datos");
            setSelectPlaceholder("funcTipoPersona", "Sin datos");
            setSelectPlaceholder("funcTipoDocumento", "Sin datos");
            setSelectPlaceholder("filtroTipoFuncionario", "Sin datos");
            const filtro = document.getElementById("filtroTipoFuncionario");
            if (filtro) filtro.disabled = true;
            catalogosPromise = null;
        });
    return catalogosPromise;
}

function cargarFuncionarios() {
    http.get("/api/funcionarios")
        .then(res => {
            funcionarios = res?.data || [];
            paginaActual = 1;
            renderTabla();
        })
        .catch(() => {
            renderError("No se pudieron cargar los funcionarios");
        });
}

function renderTabla() {
    const grid = document.getElementById("funcionariosCardGrid");
    const tbody = document.getElementById("funcionariosBody");
    if (!grid && !tbody) return;
    const lista = obtenerFuncionariosFiltrados();
    if (!lista.length) {
        paginaActual = 1;
        renderPagination(0, 0);
        if (grid) {
            grid.innerHTML = '<div class="funcionarios-item-card funcionarios-item-card--empty text-muted text-center">No hay funcionarios</div>';
        }
        if (tbody) {
            tbody.innerHTML = '<tr><td colspan="7" class="text-center text-muted">No hay funcionarios</td></tr>';
        }
        return;
    }
    const pagina = aplicarPaginacion(lista);
    if (!pagina.length) {
        if (grid) {
            grid.innerHTML = '<div class="funcionarios-item-card funcionarios-item-card--empty text-muted text-center">No hay funcionarios</div>';
        }
        if (tbody) {
            tbody.innerHTML = '<tr><td colspan="7" class="text-center text-muted">No hay funcionarios</td></tr>';
        }
        return;
    }
    if (grid) {
        grid.innerHTML = pagina.map(funcionario => {
            const nombre = `${funcionario.apellidoPaterno || ""} ${funcionario.apellidoMaterno || ""} ${funcionario.nombres || ""}`.trim();
            const estadoNormalizado = normalize(funcionario.estado);
            const estadoClase = estadoNormalizado === "activo" ? "funcionarios-badge--active" : "funcionarios-badge--inactive";
            const documento = funcionario.numeroDocumento ? esc(funcionario.numeroDocumento) : "--";
            const tipoDocumento = esc(funcionario.tipoDocumentoNombre || "");
            const cargo = esc(funcionario.tipoFuncionarioNombre || "--");
            const sexo = funcionario.sexo ? esc(funcionario.sexo) : "--";
            const nacimiento = formatFecha(funcionario.fechaNacimiento) || "-";
            return `
                <div class="funcionarios-item-card">
                    <div class="funcionarios-item-header">
                        <div>
                            <div class="funcionarios-item-name">${esc(nombre || "Sin nombre")}</div>
                            <div class="funcionarios-item-subtitle">${cargo}</div>
                        </div>
                        <span class="funcionarios-badge ${estadoClase}">${esc(funcionario.estado || "Sin estado")}</span>
                    </div>
                    <div class="funcionarios-item-meta">
                        <div class="funcionarios-meta-row">
                            <span class="funcionarios-meta-label">Documento</span>
                            <div class="funcionarios-meta-value">${documento}</div>
                            <div class="funcionarios-meta-sub">${tipoDocumento || "Sin tipo"}</div>
                        </div>
                        <div class="funcionarios-meta-row">
                            <span class="funcionarios-meta-label">Cargo</span>
                            <div class="funcionarios-meta-value">${cargo}</div>
                            <div class="funcionarios-meta-sub">Rol</div>
                        </div>
                        <div class="funcionarios-meta-row">
                            <span class="funcionarios-meta-label">Sexo</span>
                            <div class="funcionarios-meta-value">${sexo}</div>
                            <div class="funcionarios-meta-sub">Registro</div>
                        </div>
                        <div class="funcionarios-meta-row">
                            <span class="funcionarios-meta-label">Nacimiento</span>
                            <div class="funcionarios-meta-value">${nacimiento}</div>
                            <div class="funcionarios-meta-sub">Fecha</div>
                        </div>
                    </div>
                    <div class="funcionarios-item-actions">
                        <button class="btn btn-sm btn-outline-info funcionarios-action-btn" type="button" onclick="editarFuncionario(${funcionario.id})">
                            Editar
                        </button>
                        <button class="btn btn-sm ${estadoNormalizado === "activo" ? "btn-outline-danger" : "btn-outline-success"} funcionarios-action-btn"
                                type="button"
                                onclick="toggleFuncionarioEstado(${funcionario.id}, '${escAttr(funcionario.estado)}')">
                            ${estadoNormalizado === "activo" ? "Inactivar" : "Activar"}
                        </button>
                    </div>
                </div>
            `;
        }).join("");
    }
    if (tbody) {
        tbody.innerHTML = pagina.map(funcionario => `
            <tr>
                <td data-label="Funcionario">
                    <div class="fw-semibold">${esc(`${funcionario.apellidoPaterno || ""} ${funcionario.apellidoMaterno || ""} ${funcionario.nombres || ""}`.trim())}</div>
                    <div class="small text-muted">${esc(funcionario.tipoFuncionarioNombre || "")}</div>
                </td>
                <td data-label="Documento">
                    <div class="fw-semibold">${esc(funcionario.numeroDocumento)}</div>
                    <div class="small text-muted">${esc(funcionario.tipoDocumentoNombre || "")}</div>
                </td>
                <td data-label="Cargo">${esc(funcionario.tipoFuncionarioNombre)}</td>
                <td data-label="Sexo">${esc(funcionario.sexo)}</td>
                <td data-label="Nacimiento">${formatFecha(funcionario.fechaNacimiento)}</td>
                <td data-label="Estado">
                    <span class="badge ${normalize(funcionario.estado) === "activo" ? "badge-estado-activo" : "badge-estado-inactivo"}">
                        ${esc(funcionario.estado)}
                    </span>
                </td>
                <td class="acciones-col d-flex gap-2" data-label="Acciones">
                    <button class="btn btn-sm btn-outline-info" type="button" onclick="editarFuncionario(${funcionario.id})">
                        EDITAR
                    </button>
                    <button class="btn btn-sm ${normalize(funcionario.estado) === "activo" ? "btn-outline-danger" : "btn-outline-success"}"
                            type="button"
                            onclick="toggleFuncionarioEstado(${funcionario.id}, '${escAttr(funcionario.estado)}')">
                        ${normalize(funcionario.estado) === "activo" ? "INACTIVAR" : "ACTIVAR"}
                    </button>
                </td>
            </tr>
        `).join("");
    }
    renderPagination(lista.length, PAGE_SIZE);
}

function obtenerFuncionariosFiltrados() {
    return funcionarios.filter(funcionario => {
        if (filtros.estado && normalize(funcionario.estado) !== filtros.estado) {
            return false;
        }
        if (filtros.tipoFuncionarioId && String(funcionario.tipoFuncionarioId || "") !== String(filtros.tipoFuncionarioId)) {
            return false;
        }
        if (!filtros.termino) {
            return true;
        }
        return [funcionario.tipoFuncionarioNombre, funcionario.apellidoPaterno, funcionario.apellidoMaterno, funcionario.nombres, funcionario.numeroDocumento]
            .some(valor => valor && valor.toLowerCase().includes(filtros.termino));
    });
}

function aplicarPaginacion(lista) {
    const inicio = (paginaActual - 1) * PAGE_SIZE;
    return lista.slice(inicio, inicio + PAGE_SIZE);
}

function renderPagination(totalItems, pageSize) {
    const pagination = document.getElementById("funcionariosPagination");
    if (!pagination) return;
    const totalPaginas = pageSize ? Math.ceil(totalItems / pageSize) : 0;
    if (!totalPaginas) {
        pagination.innerHTML = "";
        return;
    }
    const paginas = [];
    for (let i = 1; i <= totalPaginas; i++) {
        paginas.push(`
            <li class="page-item ${paginaActual === i ? "active" : ""}">
                <button class="page-link" type="button" data-page="${i}">${i}</button>
            </li>
        `);
    }
    pagination.innerHTML = paginas.join("");
}

function handlePaginationClick(event) {
    const button = event.target.closest("button[data-page]");
    if (!button) return;
    const page = Number(button.getAttribute("data-page"));
    if (!page || page === paginaActual) return;
    paginaActual = page;
    renderTabla();
}

function openFuncionarioModal(funcionario = null) {
    asegurarRecursosFormulario().catch(() => {});
    const modalTitle = document.getElementById("funcionarioModalTitle");
    const funcionarioId = document.getElementById("funcionarioId");
    const form = document.getElementById("funcionarioForm");
    const modalError = document.getElementById("funcionarioModalError");
    if (modalError) {
        modalError.textContent = "";
    }
    cancelarErrores();
    bootstrap.Tab.getOrCreateInstance(document.getElementById("func-tab-generales")).show();
    if (funcionario) {
        modalTitle.innerHTML = '<i class="bi bi-pencil-square me-2"></i> EDITAR FUNCIONARIO';
        modalTitle.parentElement?.classList.replace("bg-success", "bg-primary");
        funcionarioId.value = funcionario.id;
        llenarCamposFuncionario(funcionario);
    } else {
        modalTitle.innerHTML = '<i class="bi bi-person-badge me-2"></i> CREAR FUNCIONARIO';
        modalTitle.parentElement?.classList.replace("bg-primary", "bg-success");
        funcionarioId.value = "";
        form?.reset();
        reiniciarSelectNacimiento();
        limpiarUbigeosFuncionarios();
    }
    forzarTipoPersonaNatural();
    forzarTipoDocumentoDni();
    bloquearRucFuncionario();
    funcionarioModal.show();
}

function editarFuncionario(id) {
    const funcionario = funcionarios.find(item => item.id === id);
    if (!funcionario) {
        notificar("No se encontró el funcionario seleccionado");
        return;
    }
    openFuncionarioModal(funcionario);
}

function llenarCamposFuncionario(funcionario) {
    document.getElementById("funcTipoFuncionario").value = funcionario.tipoFuncionarioId || "";
    document.getElementById("funcTipoPersona").value = funcionario.tipoPersonaId || "";
    document.getElementById("funcTipoDocumento").value = funcionario.tipoDocumentoId || "";
    document.getElementById("funcNumeroDocumento").value = funcionario.numeroDocumento || "";
    document.getElementById("funcRuc").value = funcionario.ruc || "";
    document.getElementById("funcApellidoPaterno").value = funcionario.apellidoPaterno || "";
    document.getElementById("funcApellidoMaterno").value = funcionario.apellidoMaterno || "";
    document.getElementById("funcNombres").value = funcionario.nombres || "";
    document.getElementById("funcSexo").value = funcionario.sexo || "";
    document.getElementById("funcDireccion").value = funcionario.direccion || "";
    document.getElementById("funcTelefono").value = funcionario.telefono || "";
    document.getElementById("funcCelular").value = funcionario.celular || "";
    document.getElementById("funcEmail").value = funcionario.email || "";
    establecerFechaNacimientoEnSelects(funcionario.fechaNacimiento);

    funcionarioState.departamentosPromise?.then(() => {
        llenarUbigeosFuncionario(funcionario.departamentoId, funcionario.provinciaId, funcionario.distritoId);
    }).catch(() => {
        llenarUbigeosFuncionario(funcionario.departamentoId, funcionario.provinciaId, funcionario.distritoId);
    });
    forzarTipoPersonaNatural();
    forzarTipoDocumentoDni();
    bloquearRucFuncionario();
    cancelarErrores();
}

function llenarUbigeosFuncionario(departamentoId, provinciaId, distritoId) {
    if (!departamentoId) {
        limpiarUbigeosFuncionarios();
        return;
    }
    document.getElementById("funcDepartamento").value = departamentoId;
    cargarProvinciasFuncionarios(departamentoId, provinciaId)
        .then(() => {
            if (provinciaId) {
                return cargarDistritosFuncionarios(provinciaId, distritoId);
            }
        });
}

function limpiarUbigeosFuncionarios() {
    document.getElementById("funcDepartamento").value = "";
    setSelectPlaceholder("funcProvincia", "Selecciona un departamento primero");
    setSelectPlaceholder("funcDistrito", "Selecciona una provincia primero");
}

function guardarFuncionario() {
    const modalError = document.getElementById("funcionarioModalError");
    if (!actualizarEstadoGuardar()) {
        if (modalError) {
            modalError.textContent = "Completa los campos obligatorios antes de continuar.";
        }
        return;
    }
    if (modalError) {
        modalError.textContent = "";
    }
    const payload = construirPayload();
    const funcionarioId = Number(document.getElementById("funcionarioId")?.value);
    const accion = funcionarioId ? http.put(`/api/funcionarios/${funcionarioId}`, payload) : http.post("/api/funcionarios", payload);
    const btn = guardarFuncionarioBtn;
    if (btn) {
        btn.disabled = true;
        btn.innerHTML = '<i class="bi bi-arrow-repeat"></i> Guardando...';
    }
    accion
        .then(() => {
            funcionarioModal.hide();
            cargarFuncionarios();
        })
        .catch(err => {
            if (modalError) {
                modalError.textContent = getErrorMessage(err) || "No se pudo guardar el funcionario";
            }
        })
        .finally(() => {
            if (btn) {
                btn.disabled = false;
                btn.innerHTML = '<i class="bi bi-arrow-repeat"></i> Guardar';
            }
        });
}

function construirPayload() {
    const tipoPersonaId = obtenerTipoPersonaNaturalId() || Number(document.getElementById("funcTipoPersona")?.value) || null;
    const tipoDocumentoId = obtenerTipoDocumentoDniId() || Number(document.getElementById("funcTipoDocumento")?.value) || null;
    return {
        tipoFuncionarioId: Number(document.getElementById("funcTipoFuncionario")?.value) || null,
        tipoPersonaId: tipoPersonaId,
        tipoDocumentoId: tipoDocumentoId,
        numeroDocumento: (document.getElementById("funcNumeroDocumento")?.value || "").trim(),
        ruc: null,
        apellidoPaterno: (document.getElementById("funcApellidoPaterno")?.value || "").trim(),
        apellidoMaterno: (document.getElementById("funcApellidoMaterno")?.value || "").trim(),
        nombres: (document.getElementById("funcNombres")?.value || "").trim(),
        sexo: (document.getElementById("funcSexo")?.value || "").trim(),
        fechaNacimiento: document.getElementById("funcNacimiento")?.value || null,
        departamentoId: Number(document.getElementById("funcDepartamento")?.value) || null,
        provinciaId: Number(document.getElementById("funcProvincia")?.value) || null,
        distritoId: Number(document.getElementById("funcDistrito")?.value) || null,
        direccion: (document.getElementById("funcDireccion")?.value || "").trim(),
        telefono: (document.getElementById("funcTelefono")?.value || "").trim(),
        celular: (document.getElementById("funcCelular")?.value || "").trim(),
        email: (document.getElementById("funcEmail")?.value || "").trim()
    };
}

function aplicarRestriccionesDocumento(tipoId) {
    const input = document.getElementById("funcNumeroDocumento");
    if (!input) return;
    const tipo = (catalogos.tiposDocumento || []).find(item => String(item.id) === String(tipoId));
    const texto = `${tipo?.codigo || ""} ${tipo?.nombre || ""}`.toUpperCase();
    let longitud = null;
    if (texto.includes("DNI")) {
        longitud = DIGITOS_DNI;
    } else if (texto.includes("RUC")) {
        longitud = DIGITOS_RUC;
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

function aplicarReglaPersonaPorDocumento(tipoId) {
    forzarTipoPersonaNatural();
}

function inicializarSelectNacimiento() {
    llenarMesesNacimiento();
    llenarAnioNacimiento();
    actualizarDiasNacimiento();
    reiniciarSelectNacimiento();
}

function llenarMesesNacimiento() {
    const monthSelect = document.getElementById("funcNacimientoMonth");
    if (!monthSelect) return;
    const options = [`<option value="">Mes</option>`];
    MESES_NACIMIENTO.forEach(mes => {
        options.push(`<option value="${mes.valor}">${mes.etiqueta}</option>`);
    });
    monthSelect.innerHTML = options.join("");
}

function llenarAnioNacimiento() {
    const yearSelect = document.getElementById("funcNacimientoYear");
    if (!yearSelect) return;
    const currentYear = new Date().getFullYear();
    const options = [`<option value="">Año</option>`];
    for (let year = currentYear; year >= currentYear - MESES_ANIO_ANTERIOR; year--) {
        options.push(`<option value="${year}">${year}</option>`);
    }
    yearSelect.innerHTML = options.join("");
}

function actualizarDiasNacimiento() {
    const daySelect = document.getElementById("funcNacimientoDay");
    const month = document.getElementById("funcNacimientoMonth")?.value;
    const year = document.getElementById("funcNacimientoYear")?.value;
    if (!daySelect) return;
    const maxDays = month && year ? obtenerDiasMes(Number(month), Number(year)) : 31;
    const currentValue = daySelect.value;
    const options = [`<option value="">Día</option>`];
    for (let day = 1; day <= maxDays; day++) {
        const valor = String(day).padStart(2, "0");
        options.push(`<option value="${valor}">${day}</option>`);
    }
    daySelect.innerHTML = options.join("");
    if (currentValue && Number(currentValue) <= maxDays) {
        daySelect.value = currentValue;
    }
}

function reiniciarSelectNacimiento() {
    ["funcNacimientoDay", "funcNacimientoMonth", "funcNacimientoYear"].forEach(id => {
        const select = document.getElementById(id);
        if (select) {
            select.value = "";
        }
    });
    const hidden = document.getElementById("funcNacimiento");
    if (hidden) {
        hidden.value = "";
    }
}

function establecerFechaNacimientoEnSelects(valor) {
    const limpio = normalizarFechaString(valor);
    if (!limpio) {
        reiniciarSelectNacimiento();
        return;
    }
    const partes = limpio.split("-");
    if (partes.length < 3) {
        reiniciarSelectNacimiento();
        return;
    }
    const [anio, mes, dia] = partes;
    const monthSelect = document.getElementById("funcNacimientoMonth");
    const yearSelect = document.getElementById("funcNacimientoYear");
    const daySelect = document.getElementById("funcNacimientoDay");
    if (monthSelect) monthSelect.value = mes;
    if (yearSelect) yearSelect.value = anio;
    if (monthSelect && yearSelect) {
        actualizarDiasNacimiento();
    }
    if (daySelect) {
        daySelect.value = dia;
    }
    const hidden = document.getElementById("funcNacimiento");
    if (hidden) {
        hidden.value = limpio;
    }
}

function actualizarValorNacimiento() {
    const day = document.getElementById("funcNacimientoDay")?.value;
    const month = document.getElementById("funcNacimientoMonth")?.value;
    const year = document.getElementById("funcNacimientoYear")?.value;
    const hidden = document.getElementById("funcNacimiento");
    if (hidden) {
        hidden.value = (day && month && year) ? `${year}-${month}-${day}` : "";
    }
    actualizarEstadoGuardar();
}

function normalizarFechaString(valor) {
    if (valor == null) {
        return "";
    }
    if (typeof valor === "string") {
        if (valor.includes("/")) {
            const partes = valor.split("/");
            if (partes.length === 3) {
                return `${partes[2]}-${partes[1].padStart(2, "0")}-${partes[0].padStart(2, "0")}`;
            }
        }
        if (valor.includes("-")) {
            const partes = valor.split("T")[0].split("-");
            if (partes.length >= 3) {
                return `${partes[0]}-${partes[1].padStart(2, "0")}-${partes[2].padStart(2, "0")}`;
            }
            return valor.split("T")[0];
        }
        const date = new Date(valor);
        if (!Number.isNaN(date.getTime())) {
            return date.toISOString().split("T")[0];
        }
        return "";
    }
    if (Array.isArray(valor) && valor.length >= 3) {
        const [year, month, day] = valor;
        return `${String(year).padStart(4, "0")}-${String(month).padStart(2, "0")}-${String(day).padStart(2, "0")}`;
    }
    if (valor instanceof Date) {
        if (!Number.isNaN(valor.getTime())) {
            return valor.toISOString().split("T")[0];
        }
        return "";
    }
    if (typeof valor === "object" && valor.year && valor.month && valor.day) {
        return `${String(valor.year).padStart(4, "0")}-${String(valor.month).padStart(2, "0")}-${String(valor.day).padStart(2, "0")}`;
    }
    const texto = valor.toString();
    const date = new Date(texto);
    if (!Number.isNaN(date.getTime())) {
        return date.toISOString().split("T")[0];
    }
    return "";
}

function obtenerDiasMes(mes, anio) {
    return new Date(anio, mes, 0).getDate();
}

function cargarDepartamentosFuncionarios(force = false) {
    if (!force && funcionarioState.departamentosPromise) {
        return funcionarioState.departamentosPromise;
    }
    const promise = http.get("/api/ubicaciones/departamentos")
        .then(response => {
            poblarSelect("funcDepartamento", response?.data || [], "Selecciona un departamento");
            return response?.data || [];
        })
        .catch(() => {
            setSelectPlaceholder("funcDepartamento", "Sin datos");
            funcionarioState.departamentosPromise = null;
        });
    funcionarioState.departamentosPromise = promise;
    return promise;
}

function cargarProvinciasFuncionarios(departamentoId, seleccionId) {
    if (!departamentoId) {
        setSelectPlaceholder("funcProvincia", "Selecciona un departamento primero");
        return Promise.resolve();
    }
    return http.get(`/api/ubicaciones/provincias?departamentoId=${departamentoId}`)
        .then(response => {
            poblarSelect("funcProvincia", response?.data || [], "Selecciona una provincia");
            if (seleccionId) {
                document.getElementById("funcProvincia").value = seleccionId;
            }
            return response?.data || [];
        })
        .catch(() => {
            setSelectPlaceholder("funcProvincia", "Sin datos");
        });
}

function cargarDistritosFuncionarios(provinciaId, seleccionId) {
    if (!provinciaId) {
        setSelectPlaceholder("funcDistrito", "Selecciona una provincia primero");
        return Promise.resolve();
    }
    return http.get(`/api/ubicaciones/distritos?provinciaId=${provinciaId}`)
        .then(response => {
            poblarSelect("funcDistrito", response?.data || [], "Selecciona un distrito");
            if (seleccionId) {
                document.getElementById("funcDistrito").value = seleccionId;
            }
        })
        .catch(() => {
            setSelectPlaceholder("funcDistrito", "Sin datos");
        });
}

function validarFormulario() {
    let valido = validarCamposObligatorios();
    if (!validarDocumento()) {
        valido = false;
    }
    if (!validarMediosContacto()) {
        valido = false;
    }
    return valido;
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
    return valido;
}

function validarDocumento() {
    const input = document.getElementById("funcNumeroDocumento");
    if (!input) return true;
    const valor = (input.value || "").trim();
    if (!valor) {
        mostrarMensajeCampo("funcNumeroDocumento", "Completa este campo");
        return false;
    }
    const maxAttr = Number(input.dataset.maxlength);
    if (!Number.isNaN(maxAttr) && maxAttr > 0 && valor.length !== maxAttr) {
        mostrarMensajeCampo("funcNumeroDocumento", `El documento debe tener ${maxAttr} dígitos`);
        return false;
    }
    limpiarMensajeCampo("funcNumeroDocumento");
    return true;
}

function validarMediosContacto() {
    let valido = true;
    const telefonoInput = document.getElementById("funcTelefono");
    const celularInput = document.getElementById("funcCelular");
    const emailInput = document.getElementById("funcEmail");
    if (telefonoInput) {
        const telefono = (telefonoInput.value || "").trim();
        if (telefono && !/^\d{7}$/.test(telefono)) {
            mostrarMensajeCampo("funcTelefono", "Ingresa un teléfono fijo válido de 7 dígitos");
            valido = false;
        } else {
            limpiarMensajeCampo("funcTelefono");
        }
    }
    if (celularInput) {
        const celular = (celularInput.value || "").trim();
        if (celular && !/^\d{9}$/.test(celular)) {
            mostrarMensajeCampo("funcCelular", "Ingresa un celular válido de 9 dígitos");
            valido = false;
        } else {
            limpiarMensajeCampo("funcCelular");
        }
    }
    if (emailInput) {
        const correo = (emailInput.value || "").trim();
        if (correo) {
            if (!emailPattern.test(correo)) {
                mostrarMensajeCampo("funcEmail", "Ingresa un correo electrónico válido");
                valido = false;
            } else {
                const dominio = correo.split("@")[1]?.toLowerCase() || "";
                if (!DOMINIOS_EMAIL.includes(dominio)) {
                    mostrarMensajeCampo("funcEmail", "Solo se aceptan correos @gmail.com válidos");
                    valido = false;
                } else {
                    limpiarMensajeCampo("funcEmail");
                }
            }
        } else {
            limpiarMensajeCampo("funcEmail");
        }
    }
    return valido;
}

function actualizarEstadoGuardar() {
    if (!guardarFuncionarioBtn) return false;
    const formularioValido = validarFormulario();
    guardarFuncionarioBtn.disabled = !formularioValido;
    return formularioValido;
}

function cancelarErrores() {
    camposObligatorios.forEach(id => limpiarMensajeCampo(id));
    limpiarMensajeCampo("funcNumeroDocumento");
    limpiarMensajeCampo("funcTelefono");
    limpiarMensajeCampo("funcCelular");
    limpiarMensajeCampo("funcEmail");
    limpiarMensajeCampo("funcNacimiento");
}

function mostrarMensajeCampo(id, mensaje) {
    const errorEl = document.querySelector(`[data-field="${id}"]`);
    if (errorEl) {
        errorEl.textContent = mensaje || "";
    }
}

function limpiarMensajeCampo(id) {
    mostrarMensajeCampo(id, "");
}

function aplicarSoloNumeros(element, maxLength) {
    if (!element) return;
    element.inputMode = "numeric";
    if (typeof maxLength === "number" && maxLength > 0) {
        element.maxLength = maxLength;
    }
    element.addEventListener("input", () => {
        let valor = (element.value || "").replace(/\D/g, "");
        if (typeof maxLength === "number" && maxLength > 0) {
            valor = valor.slice(0, maxLength);
        }
        element.value = valor;
        actualizarEstadoGuardar();
    });
}

function permitirSoloLetras(input) {
    if (!input) return;
    const valor = (input.value || "").replace(/[^A-Za-zÁÉÍÓÚáéíóúÑñ\s]/g, "");
    if (valor !== input.value) {
        input.value = valor;
    }
}

function poblarSelect(id, items = [], placeholder) {
    const select = document.getElementById(id);
    if (!select) return;
    const options = [];
    options.push(`<option value="">${escapeHtml(placeholder || "Selecciona una opción")}</option>`);
    items.forEach(item => {
        const label = escapeHtml(item.nombre || item.codigo || "");
        options.push(`<option value="${escAttr(item.id)}" data-codigo="${escAttr(item.codigo)}">${label}</option>`);
    });
    select.innerHTML = options.join("");
}

function poblarSelectFiltro(id, items = [], placeholder) {
    poblarSelect(id, items, placeholder);
    const select = document.getElementById(id);
    if (select) {
        select.disabled = !items || items.length === 0;
    }
}

function setSelectPlaceholder(id, placeholder) {
    const select = document.getElementById(id);
    if (select) {
        select.innerHTML = `<option value="">${escapeHtml(placeholder)}</option>`;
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

function formatFecha(valor) {
    if (!valor) {
        return "-";
    }
    const partes = valor.toString().split("T")[0].split("-");
    if (partes.length !== 3) {
        return valor;
    }
    return `${partes[2]}/${partes[1]}/${partes[0]}`;
}

function toggleFuncionarioEstado(id, estadoActual) {
    const activar = normalize(estadoActual) === "inactivo";
    const mensaje = activar ? "¿Deseas activar este funcionario?" : "¿Deseas inactivar este funcionario?";
    mostrarConfirmacionCentro(mensaje, () => {
        http.post(`/api/funcionarios/${id}/toggle-estado`)
            .then(() => cargarFuncionarios())
            .catch(() => notificar("No se pudo actualizar el estado"));
    });
}

function mostrarConfirmacionCentro(mensaje, onConfirm) {
    let modalEl = document.getElementById("confirmModalFuncionarios");
    if (!modalEl) {
        const html = `
        <div class="modal fade" id="confirmModalFuncionarios" tabindex="-1" aria-hidden="true">
          <div class="modal-dialog modal-dialog-centered">
            <div class="modal-content">
              <div class="modal-header bg-warning-subtle">
                <h6 class="modal-title fw-bold text-dark mb-0">Confirmar acción</h6>
                <button type="button" class="btn-close" data-bs-dismiss="modal" aria-label="Close"></button>
              </div>
              <div class="modal-body">
                <p id="confirmModalFuncionariosMsg" class="mb-0"></p>
              </div>
              <div class="modal-footer">
                <button type="button" class="btn btn-secondary btn-sm" data-bs-dismiss="modal">Cancelar</button>
                <button type="button" class="btn btn-danger btn-sm" id="confirmModalFuncionariosAceptar">Sí, continuar</button>
              </div>
            </div>
          </div>
        </div>`;
        document.body.insertAdjacentHTML("beforeend", html);
        modalEl = document.getElementById("confirmModalFuncionarios");
    }
    const msgEl = document.getElementById("confirmModalFuncionariosMsg");
    if (msgEl) msgEl.textContent = mensaje || "¿Confirmar acción?";
    const btnAceptar = document.getElementById("confirmModalFuncionariosAceptar");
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

function exportarPDFFuncionarios() {
    const data = obtenerFuncionariosFiltrados();
    if (!data.length) {
        notificar("No hay datos para exportar");
        return;
    }
    const filas = data.map(funcionario => `
        <tr>
            <td>${esc(funcionario.numeroDocumento)}</td>
            <td>${esc(`${funcionario.apellidoPaterno || ""} ${funcionario.apellidoMaterno || ""} ${funcionario.nombres || ""}`.trim())}</td>
            <td>${esc(funcionario.tipoFuncionarioNombre)}</td>
            <td>${esc(funcionario.estado)}</td>
        </tr>
    `).join("");
    const html = `
        <html>
        <head>
            <title>Funcionarios</title>
            <style>
                body { font-family: Arial, sans-serif; margin: 20px; }
                table { width: 100%; border-collapse: collapse; }
                th, td { border: 1px solid #ccc; padding: 6px; font-size: 12px; }
                th { background: #f1f1f1; text-align: left; }
            </style>
        </head>
        <body>
            <h3>Funcionarios</h3>
            <table>
                <thead>
                    <tr>
                        <th>Documento</th><th>Funcionario</th><th>Cargo</th><th>Estado</th>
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

function exportarExcelFuncionarios(nombreArchivo) {
    const data = obtenerFuncionariosFiltrados();
    if (!data.length) {
        notificar("No hay datos para exportar");
        return;
    }
    const filas = data.map(funcionario => [
        funcionario.id,
        `${funcionario.apellidoPaterno || ""} ${funcionario.apellidoMaterno || ""} ${funcionario.nombres || ""}`.trim(),
        funcionario.numeroDocumento,
        funcionario.tipoFuncionarioNombre,
        funcionario.estado
    ]);
    const csvContent = [
        ["ID", "Funcionario", "Documento", "Cargo", "Estado"],
        ...filas
    ].map(fila => fila.map(valor => `"${(valor || "").toString().replace(/"/g, '""')}"`).join(",")).join("\n");
    const blob = new Blob([csvContent], { type: "text/csv;charset=utf-8;" });
    const url = URL.createObjectURL(blob);
    const link = document.createElement("a");
    link.href = url;
    link.download = nombreArchivo;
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

function escapeHtml(value) {
    return esc(value);
}

function normalize(value) {
    return (value || "").toString().trim().toLowerCase();
}

function getErrorMessage(error) {
    return error?.response?.data?.message || error?.message || "";
}

function renderError(msg) {
    const grid = document.getElementById("funcionariosCardGrid");
    if (grid) {
        grid.innerHTML = `<div class="funcionarios-item-card funcionarios-item-card--empty text-danger text-center">${msg || "Error al cargar"}</div>`;
        return;
    }
    const tbody = document.getElementById("funcionariosBody");
    if (tbody) {
        tbody.innerHTML = `<tr><td colspan="7" class="text-center text-danger">${msg || "Error al cargar"}</td></tr>`;
    }
}
