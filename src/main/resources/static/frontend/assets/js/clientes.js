const DIGITOS_DNI = 8;
const DIGITOS_RUC = 11;
const DOC_EXTRANJERO_MIN = 6;
const DOC_EXTRANJERO_MAX = 20;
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

let clientes = [];
let catalogos = {};
let filtros = {
    termino: "",
    estado: "",
    tipoPersonaId: "",
    departamentoId: "",
    provinciaId: "",
    distritoId: ""
};
const PAGE_SIZE = 8;
let clientesVisibleCount = PAGE_SIZE;
let clientesScrollEl = null;
let clienteModal;
let guardarClienteBtn;
let catalogosPromise;
let recursosFormularioPromise = null;
let tipoDocumentoDniId = null;
let tipoDocumentoRucId = null;
let ultimoTipoPersonaCodigo = "";
let clienteCargaToken = 0;
const camposObligatorios = [
    "cliTipoCliente",
    "cliTipoDocumento",
    "cliTipoPersona",
    "cliNumeroDocumento",
    "cliRuc",
    "cliRucNatural",
    "cliRepresentanteDni",
    "cliRepresentanteNombres",
    "cliRazonSocial",
    "cliApellidoPaterno",
    "cliApellidoMaterno",
    "cliNombres",
    "cliSexo",
    "cliDepartamento",
    "cliProvincia",
    "cliDistrito",
    "cliDireccion"
];
const emailPattern = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;
const clienteState = {
    departamentosPromise: null
};
const cacheProvinciasPorDep = new Map();
const cacheDistritosPorProv = new Map();
let departamentosCache = [];

function asegurarRecursosFormularioClientes(force = false) {
    if (!force && recursosFormularioPromise) {
        return recursosFormularioPromise;
    }
    recursosFormularioPromise = Promise.all([
        cargarCatalogos(force),
        cargarDepartamentosClientes(force)
    ]).catch(error => {
        recursosFormularioPromise = null;
        throw error;
    });
    return recursosFormularioPromise;
}

document.addEventListener("DOMContentLoaded", () => {
    clienteModal = new bootstrap.Modal(document.getElementById("clienteModal"));
    const modalEl = document.getElementById("clienteModal");
    if (modalEl && modalEl.parentElement !== document.body) {
        document.body.appendChild(modalEl);
    }
    guardarClienteBtn = document.querySelector("#clienteModal .btn-warning");
    inicializarFiltros();
    inicializarSelectNacimiento();
    cargarClientes();
    actualizarEstadoGuardar();
    clientesScrollEl = document.getElementById("clientesListScroll");
    clientesScrollEl?.addEventListener("scroll", handleClientesScroll);

    document.getElementById("cliTipoDocumento")?.addEventListener("change", () => {
        const tipoId = document.getElementById("cliTipoDocumento")?.value;
        forzarTipoDocumentoSegunPersona(tipoId);
        aplicarRestriccionesDocumento(document.getElementById("cliTipoDocumento")?.value);
        forzarDocumentoRepresentante(document.getElementById("cliTipoDocumento")?.value);
        actualizarEstadoGuardar();
    });
    document.getElementById("cliTipoCliente")?.addEventListener("change", () => {
        actualizarMensajeTipoCliente();
        actualizarEstadoGuardar();
    });
    document.getElementById("cliTipoPersona")?.addEventListener("change", () => {
        aplicarReglasTipoPersona();
        actualizarEstadoGuardar();
    });
    const numeroDocumentoInput = document.getElementById("cliNumeroDocumento");
    numeroDocumentoInput?.addEventListener("input", () => {
        normalizarNumeroDocumento();
        actualizarEstadoGuardar();
    });
    aplicarSoloNumeros(document.getElementById("cliRuc"), DIGITOS_RUC);
    aplicarSoloNumeros(document.getElementById("cliRucNatural"), DIGITOS_RUC);
    aplicarSoloNumeros(document.getElementById("cliRepresentanteDni"), DIGITOS_DNI);
    aplicarSoloNumeros(document.getElementById("cliTelefono"));
    aplicarSoloNumeros(document.getElementById("cliCelular"), 9);

    ["cliApellidoPaterno", "cliApellidoMaterno", "cliNombres"].forEach(id => {
        const field = document.getElementById(id);
        field?.addEventListener("input", () => {
            permitirSoloLetras(field);
            if (id === "cliNombres") {
                actualizarSugerenciaNombres();
            }
            actualizarEstadoGuardar();
        });
    });
    document.getElementById("cliRepresentanteNombres")?.addEventListener("input", () => {
        actualizarEstadoGuardar();
    });

    ["cliNacimientoDay", "cliNacimientoMonth", "cliNacimientoYear"].forEach(id => {
        const select = document.getElementById(id);
        select?.addEventListener("change", () => {
            if (select === document.getElementById("cliNacimientoDay")) {
                actualizarValorNacimiento();
            } else {
                actualizarDiasNacimiento();
                actualizarValorNacimiento();
            }
        });
    });

    document.getElementById("cliDepartamento")?.addEventListener("change", () => {
        const deptId = Number(document.getElementById("cliDepartamento")?.value);
        limpiarMensajeCampo("cliUbigeo");
        cargarProvinciasClientes(deptId, null).then(() => cargarDistritosClientes(null, null));
    });
    document.getElementById("cliProvincia")?.addEventListener("change", () => {
        const provId = Number(document.getElementById("cliProvincia")?.value);
        limpiarMensajeCampo("cliUbigeo");
        cargarDistritosClientes(provId, null);
    });

    camposObligatorios.forEach(id => {
        const element = document.getElementById(id);
        const eventName = element?.tagName === "SELECT" ? "change" : "input";
        element?.addEventListener(eventName, actualizarEstadoGuardar);
    });
});

function inicializarFiltros() {
    const inputTermino = document.getElementById("filtroCliente");
    const selectEstado = document.getElementById("filtroEstado");
    const selectTipoPersona = document.getElementById("filtroTipoPersona");
    const selectDepartamento = document.getElementById("filtroDepartamento");
    const selectProvincia = document.getElementById("filtroProvincia");
    const selectDistrito = document.getElementById("filtroDistrito");
    const btnNuevo = document.getElementById("btnNuevoCliente");
    const btnLimpiar = document.getElementById("btnLimpiarFiltros");
    const btnPdf = document.getElementById("btnPdfClientes");
    const btnExcelWin = document.getElementById("btnExcelClientesWin");

    inputTermino?.addEventListener("input", () => {
        filtros.termino = (inputTermino.value || "").trim().toLowerCase();
        resetClientesScroll();
        renderTabla();
    });
    selectEstado?.addEventListener("change", () => {
        filtros.estado = (selectEstado.value || "").trim().toLowerCase();
        resetClientesScroll();
        renderTabla();
    });
    selectTipoPersona?.addEventListener("change", () => {
        filtros.tipoPersonaId = selectTipoPersona.value || "";
        resetClientesScroll();
        renderTabla();
    });
    selectDepartamento?.addEventListener("change", () => {
        filtros.departamentoId = selectDepartamento.value || "";
        filtros.provinciaId = "";
        filtros.distritoId = "";
        cargarProvinciasFiltro(filtros.departamentoId);
        setSelectPlaceholder("filtroDistrito", "Distrito");
        habilitarSelect("filtroDistrito", false);
        resetClientesScroll();
        renderTabla();
    });
    selectProvincia?.addEventListener("change", () => {
        filtros.provinciaId = selectProvincia.value || "";
        filtros.distritoId = "";
        cargarDistritosFiltro(filtros.provinciaId);
        resetClientesScroll();
        renderTabla();
    });
    selectDistrito?.addEventListener("change", () => {
        filtros.distritoId = selectDistrito.value || "";
        resetClientesScroll();
        renderTabla();
    });
    btnNuevo?.addEventListener("click", () => openClienteModal());
    btnLimpiar?.addEventListener("click", () => {
        limpiarFiltros();
        inputTermino?.focus();
    });
    btnPdf?.addEventListener("click", exportarPDFClientes);
    btnExcelWin?.addEventListener("click", () => exportarExcelClientes("clientes_windows.xls"));

    cargarCatalogos();
    cargarDepartamentosFiltro();
}

function limpiarFiltros() {
    const inputTermino = document.getElementById("filtroCliente");
    const selectEstado = document.getElementById("filtroEstado");
    const selectTipoPersona = document.getElementById("filtroTipoPersona");
    const selectDepartamento = document.getElementById("filtroDepartamento");
    const selectProvincia = document.getElementById("filtroProvincia");
    const selectDistrito = document.getElementById("filtroDistrito");
    if (inputTermino) {
        inputTermino.value = "";
        filtros.termino = "";
    }
    if (selectEstado) {
        selectEstado.value = "";
        filtros.estado = "";
    }
    if (selectTipoPersona) {
        selectTipoPersona.value = "";
        filtros.tipoPersonaId = "";
    }
    if (selectDepartamento) {
        selectDepartamento.value = "";
        filtros.departamentoId = "";
    }
    if (selectProvincia) {
        selectProvincia.value = "";
        filtros.provinciaId = "";
    }
    if (selectDistrito) {
        selectDistrito.value = "";
        filtros.distritoId = "";
    }
    setSelectPlaceholder("filtroProvincia", "Provincia");
    habilitarSelect("filtroProvincia", false);
    setSelectPlaceholder("filtroDistrito", "Distrito");
    habilitarSelect("filtroDistrito", false);
    resetClientesScroll();
    renderTabla();
}

function cargarCatalogos(force = false) {
    if (!force && catalogosPromise) {
        return catalogosPromise;
    }
    catalogosPromise = http.get("/api/clientes/catalogos")
        .then(res => {
            catalogos = res?.data || {};
            poblarSelect("cliTipoCliente", catalogos.tiposCliente, "Selecciona tipo de cliente");
            poblarSelect("cliTipoPersona", catalogos.tiposPersona, "Selecciona tipo de persona");
            poblarSelect("cliTipoDocumento", catalogos.tiposDocumento, "Selecciona un documento");
            poblarSelect("filtroTipoPersona", catalogos.tiposPersona, "Todos");
            habilitarSelect("filtroTipoPersona", true);
            tipoDocumentoDniId = obtenerTipoDocumentoIdPorCodigo(catalogos.tiposDocumento, "DNI");
            tipoDocumentoRucId = obtenerTipoDocumentoIdPorCodigo(catalogos.tiposDocumento, "RUC");
            catalogos.tiposDocumentoOriginal = Array.isArray(catalogos.tiposDocumento)
                ? [...catalogos.tiposDocumento]
                : [];
            if (tipoDocumentoDniId) {
                document.getElementById("cliTipoDocumento").value = tipoDocumentoDniId;
                aplicarRestriccionesDocumento(tipoDocumentoDniId);
                forzarDocumentoRepresentante(tipoDocumentoDniId);
            }
            aplicarReglasTipoPersona();
            actualizarMensajeTipoCliente();
            return catalogos;
        })
        .catch(() => {
            catalogos = {};
            setSelectPlaceholder("cliTipoCliente", "Sin datos");
            setSelectPlaceholder("cliTipoPersona", "Sin datos");
            setSelectPlaceholder("cliTipoDocumento", "Sin datos");
            setSelectPlaceholder("filtroTipoPersona", "Sin datos");
            habilitarSelect("filtroTipoPersona", false);
            catalogosPromise = null;
        });
    return catalogosPromise;
}

function cargarClientes() {
    http.get("/api/clientes")
        .then(res => {
            clientes = res?.data || [];
            resetClientesScroll();
            renderTabla();
        })
        .catch(() => {
            renderError("No se pudieron cargar los clientes");
        });
}

function renderTabla(mantenerScroll = false) {
    const grid = document.getElementById("clientesCardGrid");
    const tbody = document.getElementById("clientesBody");
    if (!grid && !tbody) return;
    const lista = obtenerClientesFiltrados();
    const scrollTop = mantenerScroll && clientesScrollEl ? clientesScrollEl.scrollTop : 0;
    if (!lista.length) {
        clientesVisibleCount = PAGE_SIZE;
        if (grid) {
            grid.innerHTML = '<div class="clientes-item-card clientes-item-card--empty text-muted text-center">No hay clientes</div>';
        }
        if (tbody) {
            tbody.innerHTML = '<tr><td colspan="7" class="text-center text-muted">No hay clientes</td></tr>';
        }
        return;
    }
    const pagina = obtenerClientesVisibles(lista);
    if (!pagina.length) {
        if (grid) {
            grid.innerHTML = '<div class="clientes-item-card clientes-item-card--empty text-muted text-center">No hay clientes</div>';
        }
        if (tbody) {
            tbody.innerHTML = '<tr><td colspan="7" class="text-center text-muted">No hay clientes</td></tr>';
        }
        return;
    }
    if (grid) {
        grid.innerHTML = pagina.map(cliente => {
            const nombre = cliente.razonSocial || `${cliente.nombres || ""} ${cliente.apellidoPaterno || ""} ${cliente.apellidoMaterno || ""}`.trim();
            const esJuridica = esClienteJuridica(cliente);
            const estadoNormalizado = normalize(cliente.estado);
            const estadoClase = estadoNormalizado === "activo" ? "clientes-badge--active" : "clientes-badge--inactive";
            const docNumero = cliente.numeroDocumento ? esc(cliente.numeroDocumento) : "--";
            const docTipo = esc(cliente.tipoDocumentoNombre || "");
            const rucTexto = cliente.ruc ? esc(cliente.ruc) : "--";
            const sexoTexto = cliente.sexo ? esc(cliente.sexo) : "--";
            const nacimientoTexto = formatFecha(cliente.fechaNacimiento) || "-";
            const departamentoTexto = cliente.departamentoNombre ? esc(cliente.departamentoNombre) : "--";
            const provinciaTexto = cliente.provinciaNombre ? esc(cliente.provinciaNombre) : "--";
            const distritoTexto = cliente.distritoNombre ? esc(cliente.distritoNombre) : "--";
            const direccionTexto = cliente.direccion ? esc(cliente.direccion) : "--";
            const rucRow = esJuridica ? "" : `
                        <div class="clientes-meta-row">
                            <span class="clientes-meta-label">RUC</span>
                            <div class="clientes-meta-value">${rucTexto}</div>
                            <div class="clientes-meta-sub">Fiscal</div>
                        </div>
            `;
            const nacimientoRow = esJuridica ? "" : `
                        <div class="clientes-meta-row">
                            <span class="clientes-meta-label">Nacimiento</span>
                            <div class="clientes-meta-value">${nacimientoTexto}</div>
                            <div class="clientes-meta-sub">Fecha</div>
                        </div>
            `;
            return `
                <div class="clientes-item-card">
                    <div class="clientes-item-header">
                        <div>
                            <div class="clientes-item-name">${esc(nombre || "Sin nombre")}</div>
                            <div class="clientes-item-subtitle">Tipo cliente: ${esc(cliente.tipoClienteNombre || "Sin tipo")}</div>
                            <div class="clientes-item-subtitle">Tipo persona: ${esc(cliente.tipoPersonaNombre || "Sin tipo persona")}</div>
                        </div>
                        <span class="clientes-badge ${estadoClase}">${esc(cliente.estado || "Sin estado")}</span>
                    </div>
                    <div class="clientes-item-meta">
                        <div class="clientes-meta-row">
                            <span class="clientes-meta-label">Documento</span>
                            <div class="clientes-meta-value">${docNumero}</div>
                            <div class="clientes-meta-sub">${docTipo || "Sin tipo"}</div>
                        </div>
                        ${rucRow}
                        <div class="clientes-meta-row">
                            <span class="clientes-meta-label">Sexo</span>
                            <div class="clientes-meta-value">${sexoTexto}</div>
                            <div class="clientes-meta-sub">Registro</div>
                        </div>
                        ${nacimientoRow}
                        <div class="clientes-meta-row">
                            <span class="clientes-meta-label">Departamento</span>
                            <div class="clientes-meta-value">${departamentoTexto}</div>
                            <div class="clientes-meta-sub">Ubigeo</div>
                        </div>
                        <div class="clientes-meta-row">
                            <span class="clientes-meta-label">Provincia</span>
                            <div class="clientes-meta-value">${provinciaTexto}</div>
                            <div class="clientes-meta-sub">Ubigeo</div>
                        </div>
                        <div class="clientes-meta-row">
                            <span class="clientes-meta-label">Distrito</span>
                            <div class="clientes-meta-value">${distritoTexto}</div>
                            <div class="clientes-meta-sub">Ubigeo</div>
                        </div>
                        <div class="clientes-meta-row">
                            <span class="clientes-meta-label">Dirección</span>
                            <div class="clientes-meta-value">${direccionTexto}</div>
                            <div class="clientes-meta-sub">Ubicación</div>
                        </div>
                    </div>
                    <div class="clientes-item-actions">
                        <button class="btn btn-sm btn-outline-info clientes-action-btn" type="button" onclick="editarCliente(${cliente.id})">
                            Editar
                        </button>
                        <button class="btn btn-sm ${estadoNormalizado === "activo" ? "btn-outline-danger" : "btn-outline-success"} clientes-action-btn"
                                type="button"
                                onclick="toggleClienteEstado(${cliente.id}, '${escAttr(cliente.estado)}')">
                            ${estadoNormalizado === "activo" ? "Inactivar" : "Activar"}
                        </button>
                    </div>
                </div>
            `;
        }).join("");
    }
    if (tbody) {
        tbody.innerHTML = pagina.map(cliente => `
            <tr>
                <td data-label="Cliente">
                    <div class="fw-semibold">${esc(cliente.razonSocial || `${cliente.nombres || ""} ${cliente.apellidoPaterno || ""} ${cliente.apellidoMaterno || ""}`.trim())}</div>
                    <div class="small text-muted">Tipo cliente: ${esc(cliente.tipoClienteNombre || "Sin tipo")}</div>
                    <div class="small text-muted">Tipo persona: ${esc(cliente.tipoPersonaNombre || "Sin tipo persona")}</div>
                </td>
                <td data-label="Documento">
                    <div class="fw-semibold">${esc(cliente.numeroDocumento)}</div>
                    <div class="small text-muted">${esc(cliente.tipoDocumentoNombre || "")}</div>
                </td>
                <td data-label="RUC">${esc(cliente.ruc)}</td>
                <td data-label="Sexo">${esc(cliente.sexo)}</td>
                <td data-label="Nacimiento">${formatFecha(cliente.fechaNacimiento)}</td>
                <td data-label="Estado">
                    <span class="badge ${normalize(cliente.estado) === "activo" ? "badge-estado-activo" : "badge-estado-inactivo"}">
                        ${esc(cliente.estado)}
                    </span>
                </td>
                <td class="acciones-col d-flex gap-2" data-label="Acciones">
                    <button class="btn btn-sm btn-outline-info" type="button" onclick="editarCliente(${cliente.id})">
                        EDITAR
                    </button>
                    <button class="btn btn-sm ${normalize(cliente.estado) === "activo" ? "btn-outline-danger" : "btn-outline-success"}"
                            type="button"
                            onclick="toggleClienteEstado(${cliente.id}, '${escAttr(cliente.estado)}')">
                        ${normalize(cliente.estado) === "activo" ? "INACTIVAR" : "ACTIVAR"}
                    </button>
                </td>
            </tr>
        `).join("");
    }
    if (mantenerScroll && clientesScrollEl) {
        clientesScrollEl.scrollTop = scrollTop;
    }
}

function obtenerClientesFiltrados() {
    return clientes.filter(cliente => {
        if (filtros.estado && normalize(cliente.estado) !== filtros.estado) {
            return false;
        }
        if (filtros.tipoPersonaId && String(cliente.tipoPersonaId || "") !== filtros.tipoPersonaId) {
            return false;
        }
        if (filtros.departamentoId && String(cliente.departamentoId || "") !== filtros.departamentoId) {
            return false;
        }
        if (filtros.provinciaId && String(cliente.provinciaId || "") !== filtros.provinciaId) {
            return false;
        }
        if (filtros.distritoId && String(cliente.distritoId || "") !== filtros.distritoId) {
            return false;
        }
        if (!filtros.termino) {
            return true;
        }
        return [cliente.razonSocial, cliente.nombres, cliente.apellidoPaterno, cliente.apellidoMaterno, cliente.numeroDocumento, cliente.ruc]
            .some(valor => valor && valor.toLowerCase().includes(filtros.termino));
    });
}

function obtenerClientesVisibles(lista) {
    return lista.slice(0, clientesVisibleCount);
}

function resetClientesScroll() {
    clientesVisibleCount = PAGE_SIZE;
    if (clientesScrollEl) {
        clientesScrollEl.scrollTop = 0;
    }
}

function handleClientesScroll() {
    if (!clientesScrollEl) return;
    const offset = 140;
    const restante = clientesScrollEl.scrollHeight - clientesScrollEl.scrollTop - clientesScrollEl.clientHeight;
    if (restante > offset) return;
    const total = obtenerClientesFiltrados().length;
    if (clientesVisibleCount >= total) return;
    clientesVisibleCount = Math.min(clientesVisibleCount + PAGE_SIZE, total);
    renderTabla(true);
}

async function openClienteModal(cliente = null) {
    asegurarRecursosFormularioClientes().catch(() => {});
    const modalTitle = document.getElementById("clienteModalTitle");
    const clienteId = document.getElementById("clienteId");
    const form = document.getElementById("clienteForm");
    const modalError = document.getElementById("clienteModalError");
    modalError.textContent = "";
    cancelarErrores();
    ultimoTipoPersonaCodigo = "";
    const tab = new bootstrap.Tab(document.getElementById("tab-generales-tab"));
    tab.show();

    if (cliente) {
        modalTitle.innerHTML = '<i class="bi bi-pencil-square me-2"></i> EDITAR CLIENTE';
        modalTitle.parentElement?.classList.replace("bg-success", "bg-primary");
        clienteId.value = cliente.id;
        await llenarCamposCliente(cliente);
    } else {
        modalTitle.innerHTML = '<i class="bi bi-person-badge me-2"></i> CREAR CLIENTE';
        modalTitle.parentElement?.classList.replace("bg-primary", "bg-success");
        clienteId.value = "";
        form.reset();
        reiniciarSelectNacimiento();
        limpiarUbigeos();
        setDireccionBlockEnabled(true);
        aplicarReglasTipoPersona();
    }
    actualizarSugerenciaNombres();
    actualizarEstadoGuardar();
    clienteModal.show();
}

function editarCliente(id) {
    if (!id) {
        notificar("No se encontró el cliente seleccionado");
        return;
    }
    abrirEdicionCliente(id);
}

async function abrirEdicionCliente(id) {
    asegurarRecursosFormularioClientes().catch(() => {});
    const modalTitle = document.getElementById("clienteModalTitle");
    const clienteId = document.getElementById("clienteId");
    const form = document.getElementById("clienteForm");
    const modalError = document.getElementById("clienteModalError");
    modalError.textContent = "";
    cancelarErrores();
    ultimoTipoPersonaCodigo = "";
    const tab = new bootstrap.Tab(document.getElementById("tab-generales-tab"));
    tab.show();

    modalTitle.innerHTML = '<i class="bi bi-pencil-square me-2"></i> EDITAR CLIENTE';
    modalTitle.parentElement?.classList.replace("bg-success", "bg-primary");
    clienteId.value = id;
    form.reset();
    reiniciarSelectNacimiento();
    limpiarUbigeos();
    setDireccionBlockEnabled(false);
    clienteModal.show();

    const token = ++clienteCargaToken;
    setClienteModalLoading(true, "Cargando cliente...");
    try {
        const resp = await http.get(`/api/clientes/${id}`);
        if (token !== clienteCargaToken) return;
        const cliente = resp?.data;
        if (!cliente?.id) {
            throw new Error("Cliente no encontrado");
        }
        await llenarCamposCliente(cliente);
        actualizarSugerenciaNombres();
        actualizarMensajeTipoCliente();
        actualizarEstadoGuardar();
        setClienteModalLoading(false);
    } catch (e) {
        if (token !== clienteCargaToken) return;
        const msg = getErrorMessage(e) || "No se pudo cargar el cliente";
        modalError.textContent = msg;
        setClienteModalLoading(false);
        if (guardarClienteBtn) {
            guardarClienteBtn.disabled = true;
        }
    }
}

async function llenarCamposCliente(cliente) {
    document.getElementById("cliTipoCliente").value = cliente.tipoClienteId || "";
    document.getElementById("cliTipoPersona").value = cliente.tipoPersonaId || "";
    document.getElementById("cliTipoDocumento").value = cliente.tipoDocumentoId || "";
    document.getElementById("cliNumeroDocumento").value = cliente.numeroDocumento || "";
    const personaCodigo = (cliente.tipoPersonaCodigo || "").toUpperCase();
    const rucRepresentanteInput = document.getElementById("cliRuc");
    const rucNaturalInput = document.getElementById("cliRucNatural");
    if (personaCodigo === "JURIDICA") {
        if (rucRepresentanteInput) rucRepresentanteInput.value = cliente.ruc || "";
        if (rucNaturalInput) rucNaturalInput.value = "";
    } else {
        if (rucNaturalInput) rucNaturalInput.value = cliente.ruc || "";
        if (rucRepresentanteInput) rucRepresentanteInput.value = "";
    }
    document.getElementById("cliRepresentanteDni").value = cliente.representanteDni || "";
    document.getElementById("cliRepresentanteNombres").value = cliente.representanteNombres || "";
    document.getElementById("cliRazonSocial").value = cliente.razonSocial || "";
    document.getElementById("cliApellidoPaterno").value = cliente.apellidoPaterno || "";
    document.getElementById("cliApellidoMaterno").value = cliente.apellidoMaterno || "";
    document.getElementById("cliNombres").value = cliente.nombres || "";
    document.getElementById("cliSexo").value = cliente.sexo || "";
    document.getElementById("cliDireccion").value = cliente.direccion || "";
    document.getElementById("cliTelefono").value = cliente.telefono || "";
    document.getElementById("cliCelular").value = cliente.celular || "";
    document.getElementById("cliEmail").value = cliente.email || "";
    establecerFechaNacimientoEnSelects(cliente.fechaNacimiento);

    setDireccionBlockEnabled(false);
    if (clienteState.departamentosPromise) {
        await clienteState.departamentosPromise.catch(() => {});
    } else {
        await cargarDepartamentosClientes().catch(() => {});
    }
    await llenarUbigeosCliente(cliente.departamentoId, cliente.provinciaId, cliente.distritoId);
    setDireccionBlockEnabled(true);
    aplicarReglasTipoPersona();
    actualizarMensajeTipoCliente();
    cancelarErrores();
}

async function llenarUbigeosCliente(departamentoId, provinciaId, distritoId) {
    if (!departamentoId) {
        limpiarUbigeos();
        return;
    }
    document.getElementById("cliDepartamento").value = departamentoId;
    await cargarProvinciasClientes(departamentoId, provinciaId);
    if (provinciaId) {
        await cargarDistritosClientes(provinciaId, distritoId);
    }
}

function limpiarUbigeos() {
    document.getElementById("cliDepartamento").value = "";
    setSelectPlaceholder("cliProvincia", "Selecciona un departamento primero");
    setSelectPlaceholder("cliDistrito", "Selecciona una provincia primero");
    document.getElementById("cliDireccion").value = "";
    limpiarMensajeCampo("cliUbigeo");
}

function guardarCliente() {
    const modalError = document.getElementById("clienteModalError");
    if (!actualizarEstadoGuardar()) {
        if (modalError) {
            modalError.textContent = "Completa los campos obligatorios antes de continuar.";
        }
        return;
    }
    if (modalError) {
        modalError.textContent = "";
    }
    cancelarErrores();
    const payload = construirPayload();
    const clienteId = Number(document.getElementById("clienteId")?.value);
    const accion = clienteId ? http.put(`/api/clientes/${clienteId}`, payload) : http.post("/api/clientes", payload);
    const btn = guardarClienteBtn;
    if (btn) {
        btn.disabled = true;
        btn.innerHTML = '<i class="bi bi-arrow-repeat"></i> Guardando...';
    }
    accion
        .then(() => {
            clienteModal.hide();
            cargarClientes();
        })
        .catch(err => {
            const rendered = renderBackendErrors(err);
            if (modalError) {
                modalError.textContent = rendered ? "" : (getErrorMessage(err) || "No se pudo guardar el cliente");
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
    const personaCodigo = obtenerTipoPersonaCodigo();
    const razonSocialValor = (document.getElementById("cliRazonSocial")?.value || "").trim();
    const rucRepresentanteValor = (document.getElementById("cliRuc")?.value || "").trim();
    const rucNaturalValor = (document.getElementById("cliRucNatural")?.value || "").trim();
    const representanteDniValor = (document.getElementById("cliRepresentanteDni")?.value || "").trim();
    const representanteNombresValor = (document.getElementById("cliRepresentanteNombres")?.value || "").trim();
    const nombresValor = (document.getElementById("cliNombres")?.value || "").trim();
    const apellidoPaternoValor = (document.getElementById("cliApellidoPaterno")?.value || "").trim();
    const apellidoMaternoValor = (document.getElementById("cliApellidoMaterno")?.value || "").trim();
    const sexoValor = (document.getElementById("cliSexo")?.value || "").trim();
    const fechaNacimientoValor = document.getElementById("cliNacimiento")?.value || null;
    const payload = {
        tipoClienteId: Number(document.getElementById("cliTipoCliente")?.value) || null,
        tipoPersonaId: Number(document.getElementById("cliTipoPersona")?.value) || null,
        tipoDocumentoId: Number(document.getElementById("cliTipoDocumento")?.value) || null,
        numeroDocumento: (document.getElementById("cliNumeroDocumento")?.value || "").trim(),
        razonSocial: razonSocialValor || null,
        apellidoPaterno: personaCodigo === "JURIDICA" ? null : (apellidoPaternoValor || null),
        apellidoMaterno: personaCodigo === "JURIDICA" ? null : (apellidoMaternoValor || null),
        nombres: personaCodigo === "JURIDICA" ? null : (nombresValor || null),
        sexo: personaCodigo === "JURIDICA" ? "O" : (sexoValor || "O"),
        fechaNacimiento: personaCodigo === "JURIDICA" ? null : fechaNacimientoValor,
        departamentoId: Number(document.getElementById("cliDepartamento")?.value) || null,
        provinciaId: Number(document.getElementById("cliProvincia")?.value) || null,
        distritoId: Number(document.getElementById("cliDistrito")?.value) || null,
        direccion: (document.getElementById("cliDireccion")?.value || "").trim(),
        telefono: (document.getElementById("cliTelefono")?.value || "").trim(),
        celular: (document.getElementById("cliCelular")?.value || "").trim(),
        email: (document.getElementById("cliEmail")?.value || "").trim()
    };
    if (personaCodigo === "JURIDICA") {
        payload.ruc = rucRepresentanteValor || null;
        payload.representanteDni = representanteDniValor || null;
        payload.representanteNombres = representanteNombresValor || null;
    } else {
        payload.ruc = rucNaturalValor || null;
        payload.representanteDni = null;
        payload.representanteNombres = null;
    }
    return payload;
}

function aplicarRestriccionesDocumento(tipoId) {
    const input = document.getElementById("cliNumeroDocumento");
    if (!input) return;
    const label = document.getElementById("cliNumeroDocumentoLabel");
    const codigo = obtenerTipoDocumentoCodigo(tipoId);
    if (codigo === "DNI") {
        input.dataset.maxlength = DIGITOS_DNI;
        input.maxLength = DIGITOS_DNI;
        input.inputMode = "numeric";
        if (label) {
            label.textContent = "DNI *";
        }
        input.placeholder = "DNI (8 dígitos)";
    } else if (codigo === "RUC") {
        input.dataset.maxlength = DIGITOS_RUC;
        input.maxLength = DIGITOS_RUC;
        input.inputMode = "numeric";
        if (label) {
            label.textContent = "RUC *";
        }
        input.placeholder = "RUC (11 dígitos)";
    } else {
        input.dataset.maxlength = DOC_EXTRANJERO_MAX;
        input.maxLength = DOC_EXTRANJERO_MAX;
        input.inputMode = "text";
        if (label) {
            label.textContent = "N° documento *";
        }
        input.placeholder = "Documento";
    }
    normalizarNumeroDocumento();
}

function aplicarReglaPersonaPorDocumento(tipoId) {
    if (!catalogos.tiposDocumento || !catalogos.tiposPersona) return;
    const tipo = catalogos.tiposDocumento.find(item => String(item.id) === String(tipoId));
    if (!tipo) return;
    const personaActual = document.getElementById("cliTipoPersona")?.value;
    if (personaActual) return;
    const texto = `${tipo.codigo || ""} ${tipo.nombre || ""}`.toLowerCase();
    if (texto.includes("dni")) {
        setSelectByCodigo("cliTipoPersona", "NATURAL", catalogos.tiposPersona);
        return;
    }
    if (texto.includes("factura") || texto.includes("ruc")) {
        setSelectByCodigo("cliTipoPersona", "JURIDICA", catalogos.tiposPersona);
    }
}

function forzarDocumentoRepresentante(tipoId) {
    const select = document.getElementById("cliTipoDocumento");
    if (!select) return;
    const codigo = obtenerTipoDocumentoCodigo(tipoId);
    if (codigo === "RUC") {
        limpiarMensajeCampo("cliTipoDocumento");
    } else {
        limpiarMensajeCampo("cliTipoDocumento");
    }
}

function forzarTipoDocumentoSegunPersona(tipoId) {
    const personaCodigo = obtenerTipoPersonaCodigo();
    const select = document.getElementById("cliTipoDocumento");
    if (!select) return;
    const codigo = obtenerTipoDocumentoCodigo(tipoId);
    if (personaCodigo === "JURIDICA" && codigo !== "RUC") {
        if (tipoDocumentoRucId) {
            select.value = tipoDocumentoRucId;
        } else {
            select.value = "";
        }
        mostrarMensajeCampo("cliTipoDocumento", "Para persona jurídica el documento debe ser RUC");
    } else if (personaCodigo === "NATURAL" && codigo === "RUC") {
        if (tipoDocumentoDniId) {
            select.value = tipoDocumentoDniId;
        } else {
            select.value = "";
        }
        mostrarMensajeCampo("cliTipoDocumento", "El tipo de documento no puede ser RUC para persona natural");
    } else {
        limpiarMensajeCampo("cliTipoDocumento");
    }
}

function inicializarSelectNacimiento() {
    llenarMesesNacimiento();
    llenarAnioNacimiento();
    actualizarDiasNacimiento();
    reiniciarSelectNacimiento();
}

function llenarMesesNacimiento() {
    const monthSelect = document.getElementById("cliNacimientoMonth");
    if (!monthSelect) return;
    const options = [`<option value="">Mes</option>`];
    MESES_NACIMIENTO.forEach(mes => {
        options.push(`<option value="${mes.valor}">${mes.etiqueta}</option>`);
    });
    monthSelect.innerHTML = options.join("");
}

function llenarAnioNacimiento() {
    const yearSelect = document.getElementById("cliNacimientoYear");
    if (!yearSelect) return;
    const currentYear = new Date().getFullYear();
    const options = [`<option value="">Año</option>`];
    for (let year = currentYear; year >= currentYear - MESES_ANIO_ANTERIOR; year--) {
        options.push(`<option value="${year}">${year}</option>`);
    }
    yearSelect.innerHTML = options.join("");
}

function actualizarDiasNacimiento() {
    const daySelect = document.getElementById("cliNacimientoDay");
    const month = document.getElementById("cliNacimientoMonth")?.value;
    const year = document.getElementById("cliNacimientoYear")?.value;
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
    ["cliNacimientoDay", "cliNacimientoMonth", "cliNacimientoYear"].forEach(id => {
        const select = document.getElementById(id);
        if (select) {
            select.value = "";
        }
    });
    const hidden = document.getElementById("cliNacimiento");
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
    const monthSelect = document.getElementById("cliNacimientoMonth");
    const yearSelect = document.getElementById("cliNacimientoYear");
    const daySelect = document.getElementById("cliNacimientoDay");
    if (monthSelect) monthSelect.value = mes;
    if (yearSelect) yearSelect.value = anio;
    if (monthSelect && yearSelect) {
        actualizarDiasNacimiento();
    }
    if (daySelect) {
        daySelect.value = dia;
    }
    const hidden = document.getElementById("cliNacimiento");
    if (hidden) {
        hidden.value = limpio;
    }
}

function actualizarValorNacimiento() {
    const day = document.getElementById("cliNacimientoDay")?.value;
    const month = document.getElementById("cliNacimientoMonth")?.value;
    const year = document.getElementById("cliNacimientoYear")?.value;
    const hidden = document.getElementById("cliNacimiento");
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

function cargarDepartamentosClientes(force = false) {
    if (!force && clienteState.departamentosPromise) {
        return clienteState.departamentosPromise;
    }
    const promise = http.get("/api/ubicaciones/departamentos")
        .then(response => {
            departamentosCache = response?.data || [];
            poblarSelect("cliDepartamento", departamentosCache, "Selecciona un departamento");
            habilitarSelect("cliDepartamento", true);
            return departamentosCache;
        })
        .catch(() => {
            setSelectPlaceholder("cliDepartamento", "Sin datos");
            habilitarSelect("cliDepartamento", false);
            mostrarMensajeCampo("cliUbigeo", "No se pudieron cargar los departamentos");
            clienteState.departamentosPromise = null;
        });
    clienteState.departamentosPromise = promise;
    return promise;
}

function cargarProvinciasClientes(departamentoId, seleccionId) {
    if (!departamentoId) {
        setSelectPlaceholder("cliProvincia", "Selecciona un departamento primero");
        habilitarSelect("cliProvincia", false);
        return Promise.resolve();
    }
    if (cacheProvinciasPorDep.has(departamentoId)) {
        const lista = cacheProvinciasPorDep.get(departamentoId) || [];
        poblarSelect("cliProvincia", lista, "Selecciona una provincia");
        habilitarSelect("cliProvincia", true);
        if (seleccionId) {
            document.getElementById("cliProvincia").value = seleccionId;
        }
        return Promise.resolve(lista);
    }
    setSelectPlaceholder("cliProvincia", "Cargando...");
    habilitarSelect("cliProvincia", false);
    setSelectPlaceholder("cliDistrito", "Selecciona una provincia primero");
    habilitarSelect("cliDistrito", false);
    return http.get(`/api/ubicaciones/provincias?departamentoId=${departamentoId}`)
        .then(response => {
            const lista = response?.data || [];
            cacheProvinciasPorDep.set(departamentoId, lista);
            poblarSelect("cliProvincia", lista, "Selecciona una provincia");
            habilitarSelect("cliProvincia", true);
            if (seleccionId) {
                document.getElementById("cliProvincia").value = seleccionId;
            }
            return lista;
        })
        .catch(() => {
            setSelectPlaceholder("cliProvincia", "Sin datos");
            habilitarSelect("cliProvincia", false);
            mostrarMensajeCampo("cliUbigeo", "No se pudieron cargar las provincias");
        });
}

function cargarDistritosClientes(provinciaId, seleccionId) {
    if (!provinciaId) {
        setSelectPlaceholder("cliDistrito", "Selecciona una provincia primero");
        habilitarSelect("cliDistrito", false);
        return Promise.resolve();
    }
    if (cacheDistritosPorProv.has(provinciaId)) {
        const lista = cacheDistritosPorProv.get(provinciaId) || [];
        poblarSelect("cliDistrito", lista, "Selecciona un distrito");
        habilitarSelect("cliDistrito", true);
        if (seleccionId) {
            document.getElementById("cliDistrito").value = seleccionId;
        }
        return Promise.resolve(lista);
    }
    setSelectPlaceholder("cliDistrito", "Cargando...");
    habilitarSelect("cliDistrito", false);
    return http.get(`/api/ubicaciones/distritos?provinciaId=${provinciaId}`)
        .then(response => {
            const lista = response?.data || [];
            cacheDistritosPorProv.set(provinciaId, lista);
            poblarSelect("cliDistrito", lista, "Selecciona un distrito");
            habilitarSelect("cliDistrito", true);
            if (seleccionId) {
                document.getElementById("cliDistrito").value = seleccionId;
            }
            return lista;
        })
        .catch(() => {
            setSelectPlaceholder("cliDistrito", "Sin datos");
            habilitarSelect("cliDistrito", false);
            mostrarMensajeCampo("cliUbigeo", "No se pudieron cargar los distritos");
        });
}

function cargarDepartamentosFiltro(force = false) {
    if (!force && departamentosCache.length) {
        poblarSelect("filtroDepartamento", departamentosCache, "Departamento");
        habilitarSelect("filtroDepartamento", true);
        return Promise.resolve(departamentosCache);
    }
    return http.get("/api/ubicaciones/departamentos")
        .then(response => {
            departamentosCache = response?.data || [];
            poblarSelect("filtroDepartamento", departamentosCache, "Departamento");
            habilitarSelect("filtroDepartamento", true);
            return departamentosCache;
        })
        .catch(() => {
            setSelectPlaceholder("filtroDepartamento", "Sin datos");
            habilitarSelect("filtroDepartamento", false);
        });
}

function cargarProvinciasFiltro(departamentoId) {
    if (!departamentoId) {
        setSelectPlaceholder("filtroProvincia", "Provincia");
        habilitarSelect("filtroProvincia", false);
        return Promise.resolve();
    }
    const depId = Number(departamentoId);
    if (cacheProvinciasPorDep.has(depId)) {
        const lista = cacheProvinciasPorDep.get(depId) || [];
        poblarSelect("filtroProvincia", lista, "Provincia");
        habilitarSelect("filtroProvincia", true);
        return Promise.resolve(lista);
    }
    setSelectPlaceholder("filtroProvincia", "Cargando...");
    habilitarSelect("filtroProvincia", false);
    setSelectPlaceholder("filtroDistrito", "Distrito");
    habilitarSelect("filtroDistrito", false);
    return http.get(`/api/ubicaciones/provincias?departamentoId=${depId}`)
        .then(response => {
            const lista = response?.data || [];
            cacheProvinciasPorDep.set(depId, lista);
            poblarSelect("filtroProvincia", lista, "Provincia");
            habilitarSelect("filtroProvincia", true);
            return lista;
        })
        .catch(() => {
            setSelectPlaceholder("filtroProvincia", "Sin datos");
            habilitarSelect("filtroProvincia", false);
        });
}

function cargarDistritosFiltro(provinciaId) {
    if (!provinciaId) {
        setSelectPlaceholder("filtroDistrito", "Distrito");
        habilitarSelect("filtroDistrito", false);
        return Promise.resolve();
    }
    const provId = Number(provinciaId);
    if (cacheDistritosPorProv.has(provId)) {
        const lista = cacheDistritosPorProv.get(provId) || [];
        poblarSelect("filtroDistrito", lista, "Distrito");
        habilitarSelect("filtroDistrito", true);
        return Promise.resolve(lista);
    }
    setSelectPlaceholder("filtroDistrito", "Cargando...");
    habilitarSelect("filtroDistrito", false);
    return http.get(`/api/ubicaciones/distritos?provinciaId=${provId}`)
        .then(response => {
            const lista = response?.data || [];
            cacheDistritosPorProv.set(provId, lista);
            poblarSelect("filtroDistrito", lista, "Distrito");
            habilitarSelect("filtroDistrito", true);
            return lista;
        })
        .catch(() => {
            setSelectPlaceholder("filtroDistrito", "Sin datos");
            habilitarSelect("filtroDistrito", false);
        });
}

function validarFormulario() {
    let valido = validarCamposObligatorios();
    if (!validarDocumento()) {
        valido = false;
    }
    if (!validarRepresentante()) {
        valido = false;
    }
    if (!validarDireccion()) {
        valido = false;
    }
    if (!validarNacimiento()) {
        valido = false;
    }
    if (!validarMediosContacto()) {
        valido = false;
    }
    return valido;
}

function validarCamposObligatorios() {
    let valido = true;
    const personaCodigo = obtenerTipoPersonaCodigo();

    const requeridosBase = [
        "cliTipoCliente",
        "cliTipoPersona",
        "cliTipoDocumento",
        "cliNumeroDocumento",
        "cliDepartamento",
        "cliProvincia",
        "cliDistrito",
        "cliDireccion"
    ];
    if (personaCodigo === "JURIDICA") {
        requeridosBase.push("cliRazonSocial");
    } else if (personaCodigo === "NATURAL") {
        requeridosBase.push("cliApellidoPaterno", "cliApellidoMaterno", "cliNombres", "cliSexo");
    }
    requeridosBase.forEach(id => {
        const element = document.getElementById(id);
        const valor = (element?.value || "").trim();
        if (!element || !valor) {
            mostrarMensajeCampo(id, element?.tagName === "SELECT" ? "Selecciona una opción" : "Completa este campo");
            valido = false;
        } else {
            limpiarMensajeCampo(id);
        }
    });
    return valido;
}

function validarDocumento() {
    const input = document.getElementById("cliNumeroDocumento");
    if (!input) return true;
    const tipoId = document.getElementById("cliTipoDocumento")?.value;
    const codigo = obtenerTipoDocumentoCodigo(tipoId);
    const personaCodigo = obtenerTipoPersonaCodigo();
    const valor = (input.value || "").trim();
    if (!valor) {
        mostrarMensajeCampo("cliNumeroDocumento", "Completa este campo");
        return false;
    }
    if (personaCodigo === "JURIDICA") {
        if (codigo !== "RUC") {
            mostrarMensajeCampo("cliTipoDocumento", "El tipo de documento debe ser RUC para persona jurídica");
            return false;
        }
        if (!/^\d{11}$/.test(valor)) {
            mostrarMensajeCampo("cliNumeroDocumento", "El RUC debe tener 11 dígitos");
            return false;
        }
    } else if (codigo === "DNI") {
        if (!/^\d{8}$/.test(valor)) {
            mostrarMensajeCampo("cliNumeroDocumento", "El DNI debe tener 8 dígitos");
            return false;
        }
    } else if (codigo === "RUC" && personaCodigo === "NATURAL") {
        mostrarMensajeCampo("cliTipoDocumento", "El tipo de documento no puede ser RUC para persona natural");
        return false;
    } else {
        if (!/^[A-Za-z0-9]{6,20}$/.test(valor)) {
            mostrarMensajeCampo("cliNumeroDocumento", "El documento debe tener 6 a 20 caracteres");
            return false;
        }
    }
    limpiarMensajeCampo("cliNumeroDocumento");
    return true;
}

function validarRepresentante() {
    const personaCodigo = obtenerTipoPersonaCodigo();
    const rucInput = document.getElementById("cliRuc");
    const rucNaturalInput = document.getElementById("cliRucNatural");
    const dniInput = document.getElementById("cliRepresentanteDni");
    const nombresInput = document.getElementById("cliRepresentanteNombres");
    if (personaCodigo !== "JURIDICA") {
        limpiarMensajeCampo("cliRuc");
        limpiarMensajeCampo("cliRepresentanteDni");
        limpiarMensajeCampo("cliRepresentanteNombres");
        const rucNaturalValor = (rucNaturalInput?.value || "").trim();
        if (rucNaturalValor && !/^\d{11}$/.test(rucNaturalValor)) {
            mostrarMensajeCampo("cliRucNatural", "El RUC debe tener 11 dígitos");
            return false;
        }
        limpiarMensajeCampo("cliRucNatural");
        return true;
    }
    let valido = true;
    const rucValor = (rucInput?.value || "").trim();
    if (rucValor && !/^\d{11}$/.test(rucValor)) {
        mostrarMensajeCampo("cliRuc", "El RUC del representante debe tener 11 dígitos");
        valido = false;
    } else {
        limpiarMensajeCampo("cliRuc");
    }
    limpiarMensajeCampo("cliRucNatural");
    const dniValor = (dniInput?.value || "").trim();
    if (dniValor && !/^\d{8}$/.test(dniValor)) {
        mostrarMensajeCampo("cliRepresentanteDni", "El DNI del representante debe tener 8 dígitos");
        valido = false;
    } else {
        limpiarMensajeCampo("cliRepresentanteDni");
    }
    const nombresValor = (nombresInput?.value || "").trim();
    if (nombresValor.length > 120) {
        mostrarMensajeCampo("cliRepresentanteNombres", "Los nombres del representante deben tener máximo 120 caracteres");
        valido = false;
    } else {
        limpiarMensajeCampo("cliRepresentanteNombres");
    }
    return valido;
}

function validarDireccion() {
    const input = document.getElementById("cliDireccion");
    if (!input) return true;
    const valor = (input.value || "").trim();
    if (!valor) {
        mostrarMensajeCampo("cliDireccion", "Completa este campo");
        return false;
    }
    if (valor.length < 5) {
        mostrarMensajeCampo("cliDireccion", "La dirección debe tener al menos 5 caracteres");
        return false;
    }
    limpiarMensajeCampo("cliDireccion");
    return true;
}

function validarNacimiento() {
    const hidden = document.getElementById("cliNacimiento");
    if (!hidden) return true;
    const valor = (hidden.value || "").trim();
    const day = document.getElementById("cliNacimientoDay")?.value;
    const month = document.getElementById("cliNacimientoMonth")?.value;
    const year = document.getElementById("cliNacimientoYear")?.value;
    if (!valor && (day || month || year)) {
        mostrarMensajeCampo("cliNacimiento", "Completa la fecha de nacimiento");
        return false;
    }
    if (!valor) {
        limpiarMensajeCampo("cliNacimiento");
        return true;
    }
    const fecha = new Date(valor + "T00:00:00");
    if (Number.isNaN(fecha.getTime())) {
        mostrarMensajeCampo("cliNacimiento", "Fecha de nacimiento inválida");
        return false;
    }
    const hoy = new Date();
    hoy.setHours(0, 0, 0, 0);
    if (fecha > hoy) {
        mostrarMensajeCampo("cliNacimiento", "La fecha de nacimiento no puede ser futura");
        return false;
    }
    limpiarMensajeCampo("cliNacimiento");
    return true;
}

function validarMediosContacto() {
    let valido = true;
    const telefonoInput = document.getElementById("cliTelefono");
    const celularInput = document.getElementById("cliCelular");
    const emailInput = document.getElementById("cliEmail");
    if (telefonoInput) {
        const telefono = (telefonoInput.value || "").trim();
        if (telefono && !/^\d{7,}$/.test(telefono)) {
            mostrarMensajeCampo("cliTelefono", "Ingresa un teléfono fijo válido (mínimo 7 dígitos)");
            valido = false;
        } else {
            limpiarMensajeCampo("cliTelefono");
        }
    }
    if (celularInput) {
        const celular = (celularInput.value || "").trim();
        if (celular && !/^\d{9}$/.test(celular)) {
            mostrarMensajeCampo("cliCelular", "Ingresa un celular válido de 9 dígitos");
            valido = false;
        } else {
            limpiarMensajeCampo("cliCelular");
        }
    }
    if (emailInput) {
        const correo = (emailInput.value || "").trim();
        if (correo) {
            if (!emailPattern.test(correo)) {
                mostrarMensajeCampo("cliEmail", "Ingresa un correo electrónico válido");
                valido = false;
            } else {
                limpiarMensajeCampo("cliEmail");
            }
        } else {
            limpiarMensajeCampo("cliEmail");
        }
    }
    return valido;
}

function actualizarEstadoGuardar() {
    if (!guardarClienteBtn) return false;
    const formularioValido = validarFormulario();
    guardarClienteBtn.disabled = !formularioValido;
    return formularioValido;
}

function cancelarErrores() {
    camposObligatorios.forEach(id => limpiarMensajeCampo(id));
    limpiarMensajeCampo("cliNumeroDocumento");
    limpiarMensajeCampo("cliRuc");
    limpiarMensajeCampo("cliRucNatural");
    limpiarMensajeCampo("cliRepresentanteDni");
    limpiarMensajeCampo("cliRepresentanteNombres");
    limpiarMensajeCampo("cliRazonSocial");
    limpiarMensajeCampo("cliSexo");
    limpiarMensajeCampo("cliDireccion");
    limpiarMensajeCampo("cliTelefono");
    limpiarMensajeCampo("cliCelular");
    limpiarMensajeCampo("cliEmail");
    limpiarMensajeCampo("cliNacimiento");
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

function actualizarMensajeTipoCliente() {
    const select = document.getElementById("cliTipoCliente");
    const info = document.getElementById("cliTipoClienteInfo");
    if (!select || !info) return;
    const texto = (select.options[select.selectedIndex]?.textContent || "").trim().toUpperCase();
    if (!texto) {
        info.textContent = "";
        info.classList.remove("text-success", "text-muted");
        return;
    }
    if (texto.includes("ESPECIAL")) {
        info.textContent = "Puede acceder al precio oferta";
        info.classList.add("text-success");
        info.classList.remove("text-muted");
    } else {
        info.textContent = "No puede acceder al precio oferta";
        info.classList.add("text-muted");
        info.classList.remove("text-success");
    }
}

function actualizarSugerenciaNombres() {
    const input = document.getElementById("cliNombres");
    const hintEl = document.querySelector('[data-field-hint="cliNombres"]');
    if (!input || !hintEl) return;
    const valor = (input.value || "").trim();
    if (!valor) {
        hintEl.textContent = "";
        return;
    }
    const palabras = valor.split(/\s+/).filter(Boolean);
    if (palabras.length <= 1) {
        hintEl.textContent = "Sugerencia: ingresa el nombre completo (2 nombres) si el cliente los tiene.";
    } else {
        hintEl.textContent = "";
    }
}

function limpiarCamposPersonaNatural() {
    const apellidoPaterno = document.getElementById("cliApellidoPaterno");
    const apellidoMaterno = document.getElementById("cliApellidoMaterno");
    const nombres = document.getElementById("cliNombres");
    const sexo = document.getElementById("cliSexo");
    const nacimientoDay = document.getElementById("cliNacimientoDay");
    const nacimientoMonth = document.getElementById("cliNacimientoMonth");
    const nacimientoYear = document.getElementById("cliNacimientoYear");
    const nacimientoHidden = document.getElementById("cliNacimiento");

    if (apellidoPaterno) {
        apellidoPaterno.value = "";
        apellidoPaterno.disabled = true;
    }
    if (apellidoMaterno) {
        apellidoMaterno.value = "";
        apellidoMaterno.disabled = true;
    }
    if (nombres) {
        nombres.value = "";
        nombres.disabled = true;
    }
    if (sexo) {
        sexo.value = "";
        sexo.disabled = true;
    }
    if (nacimientoDay) {
        nacimientoDay.value = "";
        nacimientoDay.disabled = true;
    }
    if (nacimientoMonth) {
        nacimientoMonth.value = "";
        nacimientoMonth.disabled = true;
    }
    if (nacimientoYear) {
        nacimientoYear.value = "";
        nacimientoYear.disabled = true;
    }
    if (nacimientoHidden) nacimientoHidden.value = "";

    limpiarMensajeCampo("cliApellidoPaterno");
    limpiarMensajeCampo("cliApellidoMaterno");
    limpiarMensajeCampo("cliNombres");
    limpiarMensajeCampo("cliSexo");
    limpiarMensajeCampo("cliNacimiento");
    const hintEl = document.querySelector('[data-field-hint="cliNombres"]');
    if (hintEl) hintEl.textContent = "";
}

function habilitarCamposPersonaNatural() {
    ["cliApellidoPaterno", "cliApellidoMaterno", "cliNombres", "cliSexo"].forEach(id => {
        const field = document.getElementById(id);
        if (field) field.disabled = false;
    });
    ["cliNacimientoDay", "cliNacimientoMonth", "cliNacimientoYear"].forEach(id => {
        const field = document.getElementById(id);
        if (field) field.disabled = false;
    });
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

function setSelectPlaceholder(id, placeholder) {
    const select = document.getElementById(id);
    if (select) {
        select.innerHTML = `<option value="">${escapeHtml(placeholder)}</option>`;
    }
}

function habilitarSelect(id, enabled) {
    const select = document.getElementById(id);
    if (select) {
        select.disabled = !enabled;
    }
}

function setDireccionBlockEnabled(enabled) {
    habilitarSelect("cliDepartamento", enabled);
    habilitarSelect("cliProvincia", enabled);
    habilitarSelect("cliDistrito", enabled);
    const direccion = document.getElementById("cliDireccion");
    if (direccion) {
        direccion.disabled = !enabled;
    }
}

function setClienteModalLoading(loading, message) {
    const modalError = document.getElementById("clienteModalError");
    const fields = document.querySelectorAll("#clienteForm input, #clienteForm select, #clienteForm textarea");
    if (loading) {
        if (modalError) {
            modalError.textContent = message || "Cargando...";
        }
        fields.forEach(el => {
            if (el.disabled) return;
            el.dataset.loadingDisabled = "1";
            el.disabled = true;
        });
        if (guardarClienteBtn) {
            guardarClienteBtn.disabled = true;
        }
        return;
    }
    fields.forEach(el => {
        if (el.dataset.loadingDisabled === "1") {
            el.disabled = false;
            delete el.dataset.loadingDisabled;
        }
    });
    if (modalError && modalError.textContent === "Cargando cliente...") {
        modalError.textContent = "";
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

function obtenerTipoDocumentoIdPorCodigo(items, codigo) {
    if (!Array.isArray(items) || !codigo) return null;
    const objetivo = items.find(item => (item.codigo || "").toString().toUpperCase() === codigo.toUpperCase());
    return objetivo?.id || null;
}

function obtenerTipoDocumentoCodigo(tipoId) {
    const tipo = (catalogos.tiposDocumento || []).find(item => String(item.id) === String(tipoId));
    return (tipo?.codigo || "").toString().toUpperCase();
}

function obtenerTipoPersonaCodigo() {
    const tipoId = document.getElementById("cliTipoPersona")?.value;
    const tipo = (catalogos.tiposPersona || []).find(item => String(item.id) === String(tipoId));
    return (tipo?.codigo || "").toString().toUpperCase();
}

function aplicarReglasTipoPersona() {
    const personaCodigo = obtenerTipoPersonaCodigo();
    const tipoDocumentoSelect = document.getElementById("cliTipoDocumento");
    const rucInput = document.getElementById("cliRuc");
    const rucNaturalInput = document.getElementById("cliRucNatural");
    const representanteDniInput = document.getElementById("cliRepresentanteDni");
    const representanteNombresInput = document.getElementById("cliRepresentanteNombres");
    const razonLabel = document.getElementById("cliRazonSocialLabel");
    const bloqueEmpresa = document.getElementById("bloqueEmpresa");
    const bloquePersona = document.getElementById("bloquePersona");
    const bloqueRepresentante = document.getElementById("bloqueRepresentante");
    const bloqueRucNatural = document.getElementById("bloqueRucNatural");
    const razonInput = document.getElementById("cliRazonSocial");
    if (!tipoDocumentoSelect) return;

    if (personaCodigo === "JURIDICA") {
        if (bloqueEmpresa) bloqueEmpresa.classList.remove("d-none");
        if (bloquePersona) bloquePersona.classList.add("d-none");
        if (bloqueRepresentante) bloqueRepresentante.classList.remove("d-none");
        if (bloqueRucNatural) bloqueRucNatural.classList.add("d-none");
        if (tipoDocumentoRucId) {
            tipoDocumentoSelect.value = tipoDocumentoRucId;
        }
        filtrarTipoDocumentoSoloRuc();
        tipoDocumentoSelect.disabled = true;
        const numeroInput = document.getElementById("cliNumeroDocumento");
        if (ultimoTipoPersonaCodigo && ultimoTipoPersonaCodigo !== "JURIDICA") {
            if (numeroInput) {
                numeroInput.value = "";
            }
            if (rucNaturalInput) {
                rucNaturalInput.value = "";
            }
            if (razonInput) {
                razonInput.value = "";
            }
            limpiarMensajeCampo("cliRazonSocial");
        }
        if (rucInput) {
            rucInput.disabled = false;
        }
        if (rucNaturalInput) {
            rucNaturalInput.value = "";
            rucNaturalInput.disabled = true;
        }
        if (representanteDniInput) representanteDniInput.disabled = false;
        if (representanteNombresInput) representanteNombresInput.disabled = false;
        if (razonLabel) {
            razonLabel.textContent = "Razón social *";
        }
        if (razonInput) {
            razonInput.disabled = false;
        }
        limpiarCamposPersonaNatural();
        const sexo = document.getElementById("cliSexo");
        if (sexo) {
            sexo.value = "O";
        }
    } else if (personaCodigo === "NATURAL") {
        if (bloqueEmpresa) bloqueEmpresa.classList.add("d-none");
        if (bloquePersona) bloquePersona.classList.remove("d-none");
        if (bloqueRepresentante) bloqueRepresentante.classList.add("d-none");
        if (bloqueRucNatural) bloqueRucNatural.classList.remove("d-none");
        tipoDocumentoSelect.disabled = false;
        habilitarCamposPersonaNatural();
        if (ultimoTipoPersonaCodigo === "JURIDICA") {
            const numeroInput = document.getElementById("cliNumeroDocumento");
            if (razonInput) {
                razonInput.value = "";
            }
            if (numeroInput) {
                numeroInput.value = "";
            }
            limpiarMensajeCampo("cliRazonSocial");
        }
        filtrarTipoDocumentoSinRuc();
        if (tipoDocumentoSelect.value && obtenerTipoDocumentoCodigo(tipoDocumentoSelect.value) === "RUC") {
            if (tipoDocumentoDniId) {
                tipoDocumentoSelect.value = tipoDocumentoDniId;
            } else {
                tipoDocumentoSelect.value = "";
            }
            mostrarMensajeCampo("cliTipoDocumento", "El tipo de documento no puede ser RUC para persona natural");
        }
        if (rucInput) {
            rucInput.value = "";
            rucInput.disabled = true;
        }
        if (rucNaturalInput) {
            if (ultimoTipoPersonaCodigo === "JURIDICA") {
                rucNaturalInput.value = "";
            }
            rucNaturalInput.disabled = false;
        }
        if (representanteDniInput) {
            representanteDniInput.value = "";
            representanteDniInput.disabled = true;
        }
        if (representanteNombresInput) {
            representanteNombresInput.value = "";
            representanteNombresInput.disabled = true;
        }
        limpiarMensajeCampo("cliRuc");
        limpiarMensajeCampo("cliRepresentanteDni");
        limpiarMensajeCampo("cliRepresentanteNombres");
        limpiarMensajeCampo("cliRucNatural");
        if (razonLabel) {
            razonLabel.textContent = "Nombre completo";
        }
        if (razonInput) {
            razonInput.disabled = true;
        }
    } else {
        if (bloqueEmpresa) bloqueEmpresa.classList.add("d-none");
        if (bloquePersona) bloquePersona.classList.add("d-none");
        if (bloqueRepresentante) bloqueRepresentante.classList.add("d-none");
        if (bloqueRucNatural) bloqueRucNatural.classList.add("d-none");
        tipoDocumentoSelect.disabled = false;
        habilitarCamposPersonaNatural();
        restaurarTipoDocumentoCompleto();
        if (rucInput) {
            rucInput.value = "";
            rucInput.disabled = true;
        }
        if (rucNaturalInput) {
            rucNaturalInput.value = "";
            rucNaturalInput.disabled = true;
        }
        if (representanteDniInput) {
            representanteDniInput.value = "";
            representanteDniInput.disabled = true;
        }
        if (representanteNombresInput) {
            representanteNombresInput.value = "";
            representanteNombresInput.disabled = true;
        }
        limpiarMensajeCampo("cliRuc");
        limpiarMensajeCampo("cliRepresentanteDni");
        limpiarMensajeCampo("cliRepresentanteNombres");
        limpiarMensajeCampo("cliRucNatural");
        if (razonLabel) {
            razonLabel.textContent = "Razón social / nombre";
        }
        if (razonInput) {
            razonInput.disabled = false;
        }
    }
    aplicarRestriccionesDocumento(tipoDocumentoSelect.value);
    forzarDocumentoRepresentante(tipoDocumentoSelect.value);
    ultimoTipoPersonaCodigo = personaCodigo || "";
}

function normalizarNumeroDocumento() {
    const input = document.getElementById("cliNumeroDocumento");
    if (!input) return;
    const tipoId = document.getElementById("cliTipoDocumento")?.value;
    const codigo = obtenerTipoDocumentoCodigo(tipoId);
    let valor = input.value || "";
    if (codigo === "RUC") {
        valor = valor.replace(/\D/g, "").slice(0, DIGITOS_RUC);
    } else if (codigo === "DNI") {
        valor = valor.replace(/\D/g, "").slice(0, DIGITOS_DNI);
    } else {
        valor = valor.replace(/[^A-Za-z0-9]/g, "").slice(0, DOC_EXTRANJERO_MAX);
    }
    input.value = valor;
}

function filtrarTipoDocumentoSoloRuc() {
    if (!Array.isArray(catalogos.tiposDocumentoOriginal)) return;
    const select = document.getElementById("cliTipoDocumento");
    if (!select) return;
    const soloRuc = catalogos.tiposDocumentoOriginal.filter(item => (item.codigo || "").toUpperCase() === "RUC");
    poblarSelect("cliTipoDocumento", soloRuc, "Selecciona un documento");
    if (tipoDocumentoRucId) {
        select.value = tipoDocumentoRucId;
    }
}

function filtrarTipoDocumentoSinRuc() {
    if (!Array.isArray(catalogos.tiposDocumentoOriginal)) return;
    const select = document.getElementById("cliTipoDocumento");
    if (!select) return;
    const sinRuc = catalogos.tiposDocumentoOriginal.filter(item => (item.codigo || "").toUpperCase() !== "RUC");
    const actual = select.value;
    poblarSelect("cliTipoDocumento", sinRuc, "Selecciona un documento");
    if (actual) {
        const codigoActual = obtenerTipoDocumentoCodigo(actual);
        if (codigoActual && codigoActual !== "RUC") {
            select.value = actual;
        }
    }
}

function restaurarTipoDocumentoCompleto() {
    if (!Array.isArray(catalogos.tiposDocumentoOriginal)) return;
    const select = document.getElementById("cliTipoDocumento");
    if (!select) return;
    const actual = select.value;
    poblarSelect("cliTipoDocumento", catalogos.tiposDocumentoOriginal, "Selecciona un documento");
    if (actual) {
        select.value = actual;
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

function toggleClienteEstado(id, estadoActual) {
    const activar = normalize(estadoActual) === "inactivo";
    const mensaje = activar ? "¿Deseas activar este cliente?" : "¿Deseas inactivar este cliente?";
    mostrarConfirmacionCentro(mensaje, () => {
        http.post(`/api/clientes/${id}/toggle-estado`)
            .then(() => cargarClientes())
            .catch(() => notificar("No se pudo actualizar el estado"));
    });
}

function mostrarConfirmacionCentro(mensaje, onConfirm) {
    let modalEl = document.getElementById("confirmModalClientes");
    if (!modalEl) {
        const html = `
        <div class="modal fade" id="confirmModalClientes" tabindex="-1" aria-hidden="true">
          <div class="modal-dialog modal-dialog-centered">
            <div class="modal-content">
              <div class="modal-header bg-warning-subtle">
                <h6 class="modal-title fw-bold text-dark mb-0">Confirmar acción</h6>
                <button type="button" class="btn-close" data-bs-dismiss="modal" aria-label="Close"></button>
              </div>
              <div class="modal-body">
                <p id="confirmModalClientesMsg" class="mb-0"></p>
              </div>
              <div class="modal-footer">
                <button type="button" class="btn btn-secondary btn-sm" data-bs-dismiss="modal">Cancelar</button>
                <button type="button" class="btn btn-danger btn-sm" id="confirmModalClientesAceptar">Sí, continuar</button>
              </div>
            </div>
          </div>
        </div>`;
        document.body.insertAdjacentHTML("beforeend", html);
        modalEl = document.getElementById("confirmModalClientes");
    }
    const msgEl = document.getElementById("confirmModalClientesMsg");
    if (msgEl) msgEl.textContent = mensaje || "¿Confirmar acción?";
    const btnAceptar = document.getElementById("confirmModalClientesAceptar");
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

function exportarPDFClientes() {
    const data = obtenerClientesFiltrados();
    if (!data.length) {
        notificar("No hay datos para exportar");
        return;
    }
    const filas = data.map(cliente => `
        <tr>
            <td>${esc(cliente.numeroDocumento)}</td>
            <td>${esc(cliente.razonSocial || cliente.nombres)}</td>
            <td>${esc(cliente.tipoClienteNombre)}</td>
            <td>${esc(cliente.estado)}</td>
        </tr>
    `).join("");
    const html = `
        <html>
        <head>
            <title>Clientes</title>
            <style>
                body { font-family: Arial, sans-serif; margin: 20px; }
                table { width: 100%; border-collapse: collapse; }
                th, td { border: 1px solid #ccc; padding: 6px; font-size: 12px; }
                th { background: #f1f1f1; text-align: left; }
            </style>
        </head>
        <body>
            <h3>Clientes</h3>
            <table>
                <thead>
                    <tr>
                        <th>Documento</th><th>Cliente</th><th>Tipo</th><th>Estado</th>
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

function exportarExcelClientes(nombreArchivo) {
    const data = obtenerClientesFiltrados();
    if (!data.length) {
        notificar("No hay datos para exportar");
        return;
    }
    const filas = data.map(cliente => [
        cliente.id,
        cliente.razonSocial || `${cliente.nombres || ""} ${cliente.apellidoPaterno || ""}`.trim(),
        cliente.numeroDocumento,
        cliente.tipoClienteNombre,
        cliente.estado
    ]);
    const csvContent = [
        ["ID", "Cliente", "Documento", "Tipo Cliente", "Estado"],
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

function esClienteJuridica(cliente) {
    const personaCodigo = (cliente?.tipoPersonaCodigo || "").toString().toUpperCase();
    if (personaCodigo === "JURIDICA") {
        return true;
    }
    const personaNombre = (cliente?.tipoPersonaNombre || "")
        .toString()
        .normalize("NFD")
        .replace(/[\u0300-\u036f]/g, "")
        .toUpperCase();
    if (personaNombre.includes("JURIDICA")) {
        return true;
    }
    const tipoClienteNombre = (cliente?.tipoClienteNombre || "")
        .toString()
        .normalize("NFD")
        .replace(/[\u0300-\u036f]/g, "")
        .toUpperCase();
    return tipoClienteNombre.includes("JURIDICA");
}

function getErrorMessage(error) {
    return error?.response?.data?.message || error?.message || "";
}

function renderBackendErrors(error) {
    const data = error?.response?.data;
    const fieldErrors = data?.errors || data?.fieldErrors;
    if (!fieldErrors) return false;
    const personaCodigo = obtenerTipoPersonaCodigo();
    const mapping = {
        tipoClienteId: "cliTipoCliente",
        tipoPersonaId: "cliTipoPersona",
        tipoDocumentoId: "cliTipoDocumento",
        numeroDocumento: "cliNumeroDocumento",
        ruc: personaCodigo === "NATURAL" ? "cliRucNatural" : "cliRuc",
        representanteDni: "cliRepresentanteDni",
        representanteNombres: "cliRepresentanteNombres",
        razonSocial: "cliRazonSocial",
        apellidoPaterno: "cliApellidoPaterno",
        apellidoMaterno: "cliApellidoMaterno",
        nombres: "cliNombres",
        sexo: "cliSexo",
        departamentoId: "cliDepartamento",
        provinciaId: "cliProvincia",
        distritoId: "cliDistrito",
        direccion: "cliDireccion",
        fechaNacimiento: "cliNacimiento"
    };
    let applied = false;
    if (Array.isArray(fieldErrors)) {
        fieldErrors.forEach(item => {
            const id = mapping[item.field] || item.field;
            if (id) {
                mostrarMensajeCampo(id, item.message);
                applied = true;
            }
        });
        return applied;
    }
    if (typeof fieldErrors === "object") {
        Object.entries(fieldErrors).forEach(([field, message]) => {
            const id = mapping[field] || field;
            if (id) {
                mostrarMensajeCampo(id, message);
                applied = true;
            }
        });
    }
    return applied;
}

function renderError(msg) {
    const grid = document.getElementById("clientesCardGrid");
    if (grid) {
        grid.innerHTML = `<div class="clientes-item-card clientes-item-card--empty text-danger text-center">${msg || "Error al cargar"}</div>`;
        return;
    }
    const tbody = document.getElementById("clientesBody");
    if (tbody) {
        tbody.innerHTML = `<tr><td colspan="7" class="text-center text-danger">${msg || "Error al cargar"}</td></tr>`;
    }
}
