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

let clientes = [];
let catalogos = {};
let filtros = { termino: "", estado: "" };
let paginaActual = 1;
const PAGE_SIZE = 8;
let clienteModal;
let guardarClienteBtn;
let catalogosPromise;
let recursosFormularioPromise = null;
const camposObligatorios = [
    "cliTipoCliente",
    "cliTipoDocumento",
    "cliTipoPersona",
    "cliNumeroDocumento",
    "cliApellidoPaterno",
    "cliApellidoMaterno",
    "cliNombres"
];
const emailPattern = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;
const clienteState = {
    departamentosPromise: null
};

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
    const paginationEl = document.getElementById("clientesPagination");
    paginationEl?.addEventListener("click", handlePaginationClick);

    document.getElementById("cliTipoDocumento")?.addEventListener("change", () => {
        const tipoId = document.getElementById("cliTipoDocumento")?.value;
        aplicarReglaPersonaPorDocumento(tipoId);
        aplicarRestriccionesDocumento(tipoId);
        actualizarEstadoGuardar();
    });
    const numeroDocumentoInput = document.getElementById("cliNumeroDocumento");
    aplicarSoloNumeros(numeroDocumentoInput);
    numeroDocumentoInput?.addEventListener("input", actualizarEstadoGuardar);
    aplicarSoloNumeros(document.getElementById("cliRuc"));
    aplicarSoloNumeros(document.getElementById("cliTelefono"), 7);
    aplicarSoloNumeros(document.getElementById("cliCelular"), 9);

    ["cliApellidoPaterno", "cliApellidoMaterno", "cliNombres"].forEach(id => {
        const field = document.getElementById(id);
        field?.addEventListener("input", () => {
            permitirSoloLetras(field);
            actualizarEstadoGuardar();
        });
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
        cargarProvinciasClientes(deptId, null).then(() => cargarDistritosClientes(null, null));
    });
    document.getElementById("cliProvincia")?.addEventListener("change", () => {
        const provId = Number(document.getElementById("cliProvincia")?.value);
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
    const btnNuevo = document.getElementById("btnNuevoCliente");
    const btnLimpiar = document.getElementById("btnLimpiarFiltros");
    const btnPdf = document.getElementById("btnPdfClientes");
    const btnExcelWin = document.getElementById("btnExcelClientesWin");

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
    btnNuevo?.addEventListener("click", () => openClienteModal());
    btnLimpiar?.addEventListener("click", () => {
        limpiarFiltros();
        inputTermino?.focus();
    });
    btnPdf?.addEventListener("click", exportarPDFClientes);
    btnExcelWin?.addEventListener("click", () => exportarExcelClientes("clientes_windows.xls"));
}

function limpiarFiltros() {
    const inputTermino = document.getElementById("filtroCliente");
    const selectEstado = document.getElementById("filtroEstado");
    if (inputTermino) {
        inputTermino.value = "";
        filtros.termino = "";
    }
    if (selectEstado) {
        selectEstado.value = "";
        filtros.estado = "";
    }
    paginaActual = 1;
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
            return catalogos;
        })
        .catch(() => {
            catalogos = {};
            setSelectPlaceholder("cliTipoCliente", "Sin datos");
            setSelectPlaceholder("cliTipoPersona", "Sin datos");
            setSelectPlaceholder("cliTipoDocumento", "Sin datos");
            catalogosPromise = null;
        });
    return catalogosPromise;
}

function cargarClientes() {
    http.get("/api/clientes")
        .then(res => {
            clientes = res?.data || [];
            paginaActual = 1;
            renderTabla();
        })
        .catch(() => {
            renderError("No se pudieron cargar los clientes");
        });
}

function renderTabla() {
    const tbody = document.getElementById("clientesBody");
    if (!tbody) return;
    const lista = obtenerClientesFiltrados();
    if (!lista.length) {
        paginaActual = 1;
        renderPagination(0, 0);
        tbody.innerHTML = '<tr><td colspan="7" class="text-center text-muted">No hay clientes</td></tr>';
        return;
    }
    const pagina = aplicarPaginacion(lista);
    if (!pagina.length) {
        tbody.innerHTML = '<tr><td colspan="7" class="text-center text-muted">No hay clientes</td></tr>';
        return;
    }
    tbody.innerHTML = pagina.map(cliente => `
        <tr>
            <td data-label="Cliente">
                <div class="fw-semibold">${esc(cliente.razonSocial || `${cliente.nombres || ""} ${cliente.apellidoPaterno || ""} ${cliente.apellidoMaterno || ""}`.trim())}</div>
                <div class="small text-muted">${esc(cliente.tipoClienteNombre || "")}</div>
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
    renderPagination(lista.length, PAGE_SIZE);
}

function obtenerClientesFiltrados() {
    return clientes.filter(cliente => {
        if (filtros.estado && normalize(cliente.estado) !== filtros.estado) {
            return false;
        }
        if (!filtros.termino) {
            return true;
        }
        return [cliente.razonSocial, cliente.nombres, cliente.apellidoPaterno, cliente.apellidoMaterno, cliente.numeroDocumento]
            .some(valor => valor && valor.toLowerCase().includes(filtros.termino));
    });
}

function aplicarPaginacion(lista) {
    const inicio = (paginaActual - 1) * PAGE_SIZE;
    return lista.slice(inicio, inicio + PAGE_SIZE);
}

function renderPagination(totalItems, pageSize) {
    const pagination = document.getElementById("clientesPagination");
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

function openClienteModal(cliente = null) {
    asegurarRecursosFormularioClientes().catch(() => {});
    const modalTitle = document.getElementById("clienteModalTitle");
    const clienteId = document.getElementById("clienteId");
    const form = document.getElementById("clienteForm");
    const modalError = document.getElementById("clienteModalError");
    modalError.textContent = "";
    cancelarErrores();
    const tab = new bootstrap.Tab(document.getElementById("tab-generales-tab"));
    tab.show();

    if (cliente) {
        modalTitle.innerHTML = '<i class="bi bi-pencil-square me-2"></i> EDITAR CLIENTE';
        modalTitle.parentElement?.classList.replace("bg-success", "bg-primary");
        clienteId.value = cliente.id;
        llenarCamposCliente(cliente);
    } else {
        modalTitle.innerHTML = '<i class="bi bi-person-badge me-2"></i> CREAR CLIENTE';
        modalTitle.parentElement?.classList.replace("bg-primary", "bg-success");
        clienteId.value = "";
        form.reset();
        reiniciarSelectNacimiento();
        limpiarUbigeos();
    }
    clienteModal.show();
}

function editarCliente(id) {
    const cliente = clientes.find(item => item.id === id);
    if (!cliente) {
        notificar("No se encontró el cliente seleccionado");
        return;
    }
    openClienteModal(cliente);
}

function llenarCamposCliente(cliente) {
    document.getElementById("cliTipoCliente").value = cliente.tipoClienteId || "";
    document.getElementById("cliTipoPersona").value = cliente.tipoPersonaId || "";
    document.getElementById("cliTipoDocumento").value = cliente.tipoDocumentoId || "";
    document.getElementById("cliNumeroDocumento").value = cliente.numeroDocumento || "";
    document.getElementById("cliRuc").value = cliente.ruc || "";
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

    if (clienteState.departamentosPromise) {
        clienteState.departamentosPromise.then(() => {
            llenarUbigeosCliente(cliente.departamentoId, cliente.provinciaId, cliente.distritoId);
        });
    } else {
        llenarUbigeosCliente(cliente.departamentoId, cliente.provinciaId, cliente.distritoId);
    }
    cancelarErrores();
}

function llenarUbigeosCliente(departamentoId, provinciaId, distritoId) {
    if (!departamentoId) {
        limpiarUbigeos();
        return;
    }
    document.getElementById("cliDepartamento").value = departamentoId;
    cargarProvinciasClientes(departamentoId, provinciaId)
        .then(() => {
            if (provinciaId) {
                return cargarDistritosClientes(provinciaId, distritoId);
            }
        });
}

function limpiarUbigeos() {
    document.getElementById("cliDepartamento").value = "";
    setSelectPlaceholder("cliProvincia", "Selecciona un departamento primero");
    setSelectPlaceholder("cliDistrito", "Selecciona una provincia primero");
    document.getElementById("cliDireccion").value = "";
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
            if (modalError) {
                modalError.textContent = getErrorMessage(err) || "No se pudo guardar el cliente";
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
    return {
        tipoClienteId: Number(document.getElementById("cliTipoCliente")?.value) || null,
        tipoPersonaId: Number(document.getElementById("cliTipoPersona")?.value) || null,
        tipoDocumentoId: Number(document.getElementById("cliTipoDocumento")?.value) || null,
        numeroDocumento: (document.getElementById("cliNumeroDocumento")?.value || "").trim(),
        ruc: (document.getElementById("cliRuc")?.value || "").trim(),
        razonSocial: (document.getElementById("cliRazonSocial")?.value || "").trim(),
        apellidoPaterno: (document.getElementById("cliApellidoPaterno")?.value || "").trim(),
        apellidoMaterno: (document.getElementById("cliApellidoMaterno")?.value || "").trim(),
        nombres: (document.getElementById("cliNombres")?.value || "").trim(),
        sexo: (document.getElementById("cliSexo")?.value || "").trim(),
        fechaNacimiento: document.getElementById("cliNacimiento")?.value || null,
        departamentoId: Number(document.getElementById("cliDepartamento")?.value) || null,
        provinciaId: Number(document.getElementById("cliProvincia")?.value) || null,
        distritoId: Number(document.getElementById("cliDistrito")?.value) || null,
        direccion: (document.getElementById("cliDireccion")?.value || "").trim(),
        telefono: (document.getElementById("cliTelefono")?.value || "").trim(),
        celular: (document.getElementById("cliCelular")?.value || "").trim(),
        email: (document.getElementById("cliEmail")?.value || "").trim()
    };
}

function aplicarRestriccionesDocumento(tipoId) {
    const input = document.getElementById("cliNumeroDocumento");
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
    if (!catalogos.tiposDocumento || !catalogos.tiposPersona) return;
    const tipo = catalogos.tiposDocumento.find(item => String(item.id) === String(tipoId));
    if (!tipo) return;
    const texto = `${tipo.codigo || ""} ${tipo.nombre || ""}`.toLowerCase();
    if (texto.includes("dni")) {
        setSelectByCodigo("cliTipoPersona", "NATURAL", catalogos.tiposPersona);
        return;
    }
    if (texto.includes("factura") || texto.includes("ruc")) {
        setSelectByCodigo("cliTipoPersona", "JURIDICA", catalogos.tiposPersona);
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
            poblarSelect("cliDepartamento", response?.data || [], "Selecciona un departamento");
            return response?.data || [];
        })
        .catch(() => {
            setSelectPlaceholder("cliDepartamento", "Sin datos");
            clienteState.departamentosPromise = null;
        });
    clienteState.departamentosPromise = promise;
    return promise;
}

function cargarProvinciasClientes(departamentoId, seleccionId) {
    if (!departamentoId) {
        setSelectPlaceholder("cliProvincia", "Selecciona un departamento primero");
        return Promise.resolve();
    }
    return http.get(`/api/ubicaciones/provincias?departamentoId=${departamentoId}`)
        .then(response => {
            poblarSelect("cliProvincia", response?.data || [], "Selecciona una provincia");
            if (seleccionId) {
                document.getElementById("cliProvincia").value = seleccionId;
            }
            return response?.data || [];
        })
        .catch(() => {
            setSelectPlaceholder("cliProvincia", "Sin datos");
        });
}

function cargarDistritosClientes(provinciaId, seleccionId) {
    if (!provinciaId) {
        setSelectPlaceholder("cliDistrito", "Selecciona una provincia primero");
        return Promise.resolve();
    }
    return http.get(`/api/ubicaciones/distritos?provinciaId=${provinciaId}`)
        .then(response => {
            poblarSelect("cliDistrito", response?.data || [], "Selecciona un distrito");
            if (seleccionId) {
                document.getElementById("cliDistrito").value = seleccionId;
            }
        })
        .catch(() => {
            setSelectPlaceholder("cliDistrito", "Sin datos");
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
    const input = document.getElementById("cliNumeroDocumento");
    if (!input) return true;
    const valor = (input.value || "").trim();
    if (!valor) {
        mostrarMensajeCampo("cliNumeroDocumento", "Completa este campo");
        return false;
    }
    const maxAttr = Number(input.dataset.maxlength);
    if (!Number.isNaN(maxAttr) && maxAttr > 0 && valor.length !== maxAttr) {
        mostrarMensajeCampo("cliNumeroDocumento", `El documento debe tener ${maxAttr} dígitos`);
        return false;
    }
    limpiarMensajeCampo("cliNumeroDocumento");
    return true;
}

function validarMediosContacto() {
    let valido = true;
    const telefonoInput = document.getElementById("cliTelefono");
    const celularInput = document.getElementById("cliCelular");
    const emailInput = document.getElementById("cliEmail");
    if (telefonoInput) {
        const telefono = (telefonoInput.value || "").trim();
        if (telefono && !/^\d{7}$/.test(telefono)) {
            mostrarMensajeCampo("cliTelefono", "Ingresa un teléfono fijo válido de 7 dígitos");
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
                const dominio = correo.split("@")[1]?.toLowerCase() || "";
                if (!DOMINIOS_EMAIL.includes(dominio)) {
                    mostrarMensajeCampo("cliEmail", "Solo se aceptan correos @gmail.com válidos");
                    valido = false;
                } else {
                    limpiarMensajeCampo("cliEmail");
                }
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

function getErrorMessage(error) {
    return error?.response?.data?.message || error?.message || "";
}

function renderError(msg) {
    const tbody = document.getElementById("clientesBody");
    if (tbody) {
        tbody.innerHTML = `<tr><td colspan="7" class="text-center text-danger">${msg || "Error al cargar"}</td></tr>`;
    }
}
