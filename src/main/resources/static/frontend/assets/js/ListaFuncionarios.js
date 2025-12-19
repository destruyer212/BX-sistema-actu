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
const DOMINIOS_EMAIL = ["gmail.com", "hotmail.com", "outlook.com", "yahoo.com", "live.com", "icloud.com", "protonmail.com"];

const funcionarioState = {
    http: null,
    funcionarios: [],
    tiposFuncionario: [],
    catalogos: {
        tiposDocumento: [],
        tiposPersona: []
    },
    departamentosPromise: null
};
const camposValidables = [
    "funcCargo",
    "funcTipoDoc",
    "funcNumDoc",
    "funcTipoPersona",
    "funcPaterno",
    "funcMaterno",
    "funcNombres",
    "funcSexo",
    "funcNacimiento"
];

document.addEventListener("DOMContentLoaded", () => {
    const ready = window.httpReady instanceof Promise ? window.httpReady : Promise.resolve();
    ready.then(() => {
        funcionarioState.http = window.http;
        if (!funcionarioState.http) {
            console.error("No HTTP client disponible para funcionarios");
            return;
        }
        iniciarModulo();
    }).catch(err => console.error("Error iniciando cliente HTTP", err));
});

function iniciarModulo() {
    const modalEl = document.getElementById("funcionarioModal");
    const form = document.getElementById("formFuncionario");
    const modalError = document.getElementById("funcionarioModalError");
    const btnGuardar = document.getElementById("btnGuardarFuncionario");
    const departamentoSelect = document.getElementById("funcDepartamento");
    const provinciaSelect = document.getElementById("funcProvincia");
    const distritoSelect = document.getElementById("funcDistrito");
    const tipoDocSelect = document.getElementById("funcTipoDoc");
    const campoRuc = document.getElementById("funcRuc");
    const rucWrapper = document.getElementById("funcRucWrapper");
    const telefonoInput = document.getElementById("funcTelefono");
    const celularInput = document.getElementById("funcCelular");
    const correoInput = document.getElementById("funcCorreo");
    const nacimientoDay = document.getElementById("funcNacimientoDay");
    const nacimientoMonth = document.getElementById("funcNacimientoMonth");
    const nacimientoYear = document.getElementById("funcNacimientoYear");
    const numDocInput = document.getElementById("funcNumDoc");

    if (modalEl) {
        modalEl.addEventListener("show.bs.modal", (event) => {
            const button = event.relatedTarget;
            const modo = button?.getAttribute("data-modo") || "nuevo";
            prepararFormulario(modo, button);
        });
    }

    btnGuardar?.addEventListener("click", () => guardarFuncionario(modalEl, modalError));
    const cuerpo = document.getElementById("funcionariosTableBody");
    cuerpo?.addEventListener("click", event => {
        const button = event.target.closest("button[data-action='toggle-estado']");
        if (!button) {
            return;
        }
        const id = Number(button.dataset.id);
        if (!id) {
            return;
        }
        toggleEstadoFuncionario(id, button);
    });

    departamentoSelect?.addEventListener("change", () => {
        const valor = obtenerValorNumerico(departamentoSelect);
        cargarProvincias(valor, null).then(() => cargarDistritos(null, null));
    });

    provinciaSelect?.addEventListener("change", () => {
        const valor = obtenerValorNumerico(provinciaSelect);
        cargarDistritos(valor, null);
    });
    tipoDocSelect?.addEventListener("change", () => {
        const option = tipoDocSelect.selectedOptions?.[0];
        const codigo = option?.dataset?.codigo || option?.textContent || option?.value || "";
        aplicarTipoPersonaPorDocumento(codigo);
        actualizarEstadoGuardar();
    });
    numDocInput?.addEventListener("input", () => {
        const maxLength = obtenerMaximoNumeroDocumento();
        restringirSoloNumeros(numDocInput, maxLength);
        actualizarEstadoGuardar();
    });
    telefonoInput?.addEventListener("input", () => restringirSoloNumeros(telefonoInput, 7));
    celularInput?.addEventListener("input", () => restringirSoloNumeros(celularInput, 9));
    campoRuc?.addEventListener("input", () => {
        restringirSoloNumeros(campoRuc, DIGITOS_RUC);
    });
    ["funcPaterno", "funcMaterno", "funcNombres"].forEach(id => {
        const field = document.getElementById(id);
        field?.addEventListener("input", () => {
            permitirSoloLetras(field);
            actualizarEstadoGuardar();
        });
    });
    const selectsNacimiento = [nacimientoDay, nacimientoMonth, nacimientoYear];
    selectsNacimiento.forEach(select => {
        select?.addEventListener("change", () => {
            if (select === nacimientoDay) {
                actualizarValorNacimiento();
            } else {
                actualizarDiasNacimiento();
                actualizarValorNacimiento();
            }
        });
    });
    camposValidables.forEach(id => {
        const field = document.getElementById(id);
        field?.addEventListener("input", actualizarEstadoGuardar);
    });
    actualizarEstadoGuardar();

    inicializarSelectNacimiento();
    if (rucWrapper) {
        aplicarTipoPersonaPorDocumento(tipoDocSelect?.selectedOptions?.[0]?.dataset?.codigo || "");
    }

    cargarTiposFuncionario();
    cargarCatalogos();
    cargarDepartamentos();
    cargarFuncionarios();
}

function prepararFormulario(modo, button) {
    const modalTitle = document.getElementById("funcionarioModalLabel");
    const hiddenId = document.getElementById("funcionarioId");
    const campos = {
        tipoFuncionario: document.getElementById("funcCargo"),
        tipoDocumento: document.getElementById("funcTipoDoc"),
        tipoPersona: document.getElementById("funcTipoPersona"),
        numeroDocumento: document.getElementById("funcNumDoc"),
        apellidoPaterno: document.getElementById("funcPaterno"),
        apellidoMaterno: document.getElementById("funcMaterno"),
        nombres: document.getElementById("funcNombres"),
        sexo: document.getElementById("funcSexo"),
        ruc: document.getElementById("funcRuc"),
        fechaNacimiento: document.getElementById("funcNacimiento"),
        departamento: document.getElementById("funcDepartamento"),
        provincia: document.getElementById("funcProvincia"),
        distrito: document.getElementById("funcDistrito"),
        direccion: document.getElementById("funcDireccion"),
        telefono: document.getElementById("funcTelefono"),
        celular: document.getElementById("funcCelular"),
        correo: document.getElementById("funcCorreo")
    };

    cancelarErrores();

    if (modo === "editar" && button) {
        const id = Number(button.getAttribute("data-id"));
        if (!id) {
            return;
        }
        modalTitle.innerHTML = '<i class="bi bi-pencil-square me-2"></i> EDITAR FUNCIONARIO';
        modalTitle.parentElement?.classList.replace("bg-success", "bg-primary");
        hiddenId.value = id;
        const funcionario = funcionarioState.funcionarios.find(f => f.id === id);
        if (funcionario) {
            llenarCamposFuncionario(funcionario, campos);
        }
        const departamentoPromise = funcionarioState.departamentosPromise || cargarDepartamentos();
        if (departamentoPromise) {
            departamentoPromise.then(() => {
                const deptId = funcionario?.departamentoId;
                const provId = funcionario?.provinciaId;
                const distId = funcionario?.distritoId;
                llenarUbigeos(deptId, provId, distId);
            });
        } else if (funcionario) {
            llenarUbigeos(funcionario.departamentoId, funcionario.provinciaId, funcionario.distritoId);
        }
        cargarDetalleFuncionario(id)
            .then(({ data }) => {
                const fetched = data;
                llenarCamposFuncionario(fetched, campos);
                const deptPromise = funcionarioState.departamentosPromise || cargarDepartamentos();
                if (deptPromise) {
                    deptPromise.then(() => llenarUbigeos(fetched.departamentoId, fetched.provinciaId, fetched.distritoId));
                } else {
                    llenarUbigeos(fetched.departamentoId, fetched.provinciaId, fetched.distritoId);
                }
            })
            .catch(error => {
                console.error("Error al cargar funcionario", error);
            });
    } else {
        modalTitle.innerHTML = '<i class="bi bi-person-plus-fill me-2"></i> REGISTRAR FUNCIONARIO';
        modalTitle.parentElement?.classList.replace("bg-primary", "bg-success");
        document.getElementById("formFuncionario")?.reset();
        ["funcTelefono","funcCelular","funcCorreo"].forEach(id => {
            const field = document.getElementById(id);
            if (field) {
                field.value = "";
            }
        });
        reiniciarSelectNacimiento();
        hiddenId.value = "";
        cargarProvincias(null, null);
        cargarDistritos(null, null);
    }
}

function llenarCamposFuncionario(funcionario, campos) {
    campos.tipoFuncionario.value = funcionario.tipoFuncionarioId || "";
    campos.tipoDocumento.value = funcionario.tipoDocumentoId || "";
    campos.tipoPersona.value = funcionario.tipoPersonaId || "";
    campos.numeroDocumento.value = funcionario.numeroDocumento || "";
    campos.apellidoPaterno.value = funcionario.apellidoPaterno || "";
    campos.apellidoMaterno.value = funcionario.apellidoMaterno || "";
    campos.nombres.value = funcionario.nombres || "";
    campos.sexo.value = funcionario.sexo || "";
    const fechaNacimiento = normalizarFechaString(funcionario.fechaNacimiento);
    campos.fechaNacimiento.value = fechaNacimiento || "";
    campos.ruc.value = funcionario.ruc || "";
    campos.direccion.value = funcionario.direccion || "";
    campos.telefono.value = funcionario.telefono || "";
    campos.celular.value = funcionario.celular || "";
    campos.correo.value = funcionario.correo || "";
    const tipoDocCodigo = campos.tipoDocumento.selectedOptions?.[0]?.dataset?.codigo || campos.tipoDocumento.value;
    aplicarTipoPersonaPorDocumento(tipoDocCodigo);
    establecerFechaNacimientoEnSelects(fechaNacimiento);
}

function cargarDetalleFuncionario(id) {
    const http = funcionarioState.http;
    if (!http) {
        return Promise.reject(new Error("Cliente HTTP no disponible"));
    }
    return http.get(`/api/funcionarios/${id}`);
}

function cancelarErrores() {
    limpiarMensajes();
}

function obtenerValorNumerico(select) {
    const valor = select?.value;
    if (!valor) {
        return null;
    }
    const numero = Number(valor);
    return Number.isNaN(numero) ? null : numero;
}

function cargarCatalogos() {
    const http = funcionarioState.http;
    return http.get("/api/funcionarios/catalogos")
        .then(response => {
            const data = response?.data || {};
            funcionarioState.catalogos.tiposDocumento = data.tiposDocumento || [];
            funcionarioState.catalogos.tiposPersona = data.tiposPersona || [];
            poblarSelect("funcTipoDoc", funcionarioState.catalogos.tiposDocumento, "Selecciona un documento");
            poblarSelect("funcTipoPersona", funcionarioState.catalogos.tiposPersona, "Selecciona tipo de persona");
            const tipoDocSelect = document.getElementById("funcTipoDoc");
            const codigoActual = tipoDocSelect?.selectedOptions?.[0]?.dataset?.codigo || tipoDocSelect?.value;
            aplicarTipoPersonaPorDocumento(codigoActual);
        })
        .catch(() => {
            poblarSelect("funcTipoDoc", [], "Sin datos");
            poblarSelect("funcTipoPersona", [], "Sin datos");
        });
}

function cargarTiposFuncionario() {
    const http = funcionarioState.http;
    return http.get("/api/tipos-funcionario")
        .then(response => {
            funcionarioState.tiposFuncionario = response?.data || [];
            poblarSelect("funcCargo", funcionarioState.tiposFuncionario, "Selecciona un cargo", { etiqueta: item => `${item.codigo} · ${item.nombre}` });
        })
        .catch(() => {
            poblarSelect("funcCargo", [], "Sin datos");
        });
}

function cargarDepartamentos() {
    const http = funcionarioState.http;
    const promise = http.get("/api/ubicaciones/departamentos")
        .then(response => {
            poblardSelectDepartamentos(response?.data || []);
        })
        .catch(() => {
            poblarSelect("funcDepartamento", [], "Sin datos");
        });
    funcionarioState.departamentosPromise = promise;
    return promise;
}

function poblardSelectDepartamentos(items) {
    poblarSelect("funcDepartamento", items, "Selecciona un departamento");
}

function cargarProvincias(departamentoId, seleccionId) {
    const http = funcionarioState.http;
    if (!departamentoId) {
        poblarSelect("funcProvincia", [], "Selecciona un departamento primero");
        return Promise.resolve();
    }
    return http.get(`/api/ubicaciones/provincias?departamentoId=${departamentoId}`)
        .then(response => {
            poblarSelect("funcProvincia", response?.data || [], "Selecciona una provincia");
            if (seleccionId) {
                document.getElementById("funcProvincia").value = seleccionId;
            }
            return seleccionId;
        })
        .catch(() => {
            poblarSelect("funcProvincia", [], "Sin datos");
        });
}

function cargarDistritos(provinciaId, seleccionId) {
    const http = funcionarioState.http;
    if (!provinciaId) {
        poblarSelect("funcDistrito", [], "Selecciona una provincia primero");
        return Promise.resolve();
    }
    return http.get(`/api/ubicaciones/distritos?provinciaId=${provinciaId}`)
        .then(response => {
            poblarSelect("funcDistrito", response?.data || [], "Selecciona un distrito");
            if (seleccionId) {
                const select = document.getElementById("funcDistrito");
                if (select) {
                    select.value = seleccionId;
                }
            }
        })
        .catch(() => {
            poblarSelect("funcDistrito", [], "Sin datos");
        });
}

function llenarUbigeos(departamentoId, provinciaId, distritoId) {
    if (!departamentoId) {
        cargarProvincias(null, null);
        cargarDistritos(null, null);
        return;
    }
    document.getElementById("funcDepartamento").value = departamentoId;
    cargarProvincias(departamentoId, provinciaId)
        .then(() => {
            if (provinciaId) {
                return cargarDistritos(provinciaId, distritoId);
            }
        });
}


function cargarFuncionarios() {
    const http = funcionarioState.http;
    const cuerpo = document.getElementById("funcionariosTableBody");
    return http.get("/api/funcionarios")
        .then(response => {
            funcionarioState.funcionarios = response?.data || [];
            renderizarTabla(cuerpo);
        })
        .catch(() => {
            if (cuerpo) {
                cuerpo.innerHTML = '<tr><td colspan="9" class="text-center text-muted py-3">No se pudieron cargar los funcionarios</td></tr>';
            }
        });
}

function toggleEstadoFuncionario(id, button) {
    const http = funcionarioState.http;
    if (!http || !button) return;
    const estadoActual = (button.dataset.estado || "").toLowerCase();
    const activar = estadoActual === "inactivo";
    const mensaje = activar ? "¿Deseas activar este funcionario?" : "¿Deseas inactivar este funcionario?";
    mostrarConfirmacionCentroFuncionarios(mensaje, () => {
        const originalText = button.textContent;
        button.setAttribute("disabled", "true");
        button.innerHTML = '<span class="spinner-border spinner-border-sm me-1"></span>Procesando';
        http.post(`/api/funcionarios/${id}/toggle-estado`)
            .then(() => cargarFuncionarios())
            .catch(error => {
                button.removeAttribute("disabled");
                button.textContent = originalText;
                const mensaje = error?.response?.data?.message || "No se pudo cambiar el estado del funcionario";
                alert(mensaje);
            });
    });
}

function renderizarTabla(cuerpo) {
    if (!cuerpo) return;
    if (!funcionarioState.funcionarios.length) {
        cuerpo.innerHTML = '<tr><td colspan="9" class="text-center text-muted py-3">No hay funcionarios registrados</td></tr>';
        return;
    }
    cuerpo.innerHTML = funcionarioState.funcionarios.map(funcionario => {
        const nombreCompleto = `${funcionario.apellidoPaterno || ""} ${funcionario.apellidoMaterno || ""} ${funcionario.nombres || ""}`.trim();
        const cargo = (funcionario.tipoFuncionarioCodigo || funcionario.tipoFuncionarioNombre || funcionario.tipoFuncionarioId) || "-";
        const estado = funcionario.estado || "";
        const activo = String(estado).toLowerCase() === "activo";
        const sexoValor = funcionario.sexo ? String(funcionario.sexo).toUpperCase() : "-";
        const fechaNacimientoText = formatFecha(funcionario.fechaNacimiento);
        return `
            <tr>
                <td data-label="Persona">${escapeHtml(nombreCompleto)}</td>
                <td data-label="Nro. Documento">
                    <div>${escapeHtml(funcionario.numeroDocumento || "-")}</div>
                    <small class="text-muted">${escapeHtml(funcionario.tipoDocumentoNombre || "-")}</small>
                </td>
                <td data-label="RUC">${escapeHtml(funcionario.ruc || "-")}</td>
                <td data-label="Sexo">${escapeHtml(sexoValor)}</td>
                <td data-label="Fecha Nacimiento">${escapeHtml(fechaNacimientoText)}</td>
                <td data-label="Cargo">${escapeHtml(cargo)}</td>
                <td data-label="Departamento">${escapeHtml(funcionario.departamentoNombre || "-")}</td>
                <td data-label="Provincia">${escapeHtml(funcionario.provinciaNombre || "-")}</td>
                <td data-label="Acciones" class="acciones-col">
                    <div class="acciones-botonera">
                        <button class="btn btn-sm btn-outline-info"
                                data-bs-toggle="modal"
                                data-bs-target="#funcionarioModal"
                                data-modo="editar"
                                data-id="${funcionario.id}">
                            EDITAR
                        </button>
                        <button class="btn btn-sm btn-toggle-estado ${activo ? "btn-danger" : "btn-success"}"
                                data-action="toggle-estado"
                                data-id="${funcionario.id}"
                                data-estado="${escapeHtml(estado)}">
                            ${activo ? "INACTIVAR" : "ACTIVAR"}
                        </button>
                    </div>
                </td>
            </tr>
        `;
    }).join("");
}

function guardarFuncionario(modalEl, modalError) {
    const http = funcionarioState.http;
    const id = document.getElementById("funcionarioId").value;
    const payload = {
        tipoFuncionarioId: obtenerValorNumerico(document.getElementById("funcCargo")),
        tipoPersonaId: obtenerValorNumerico(document.getElementById("funcTipoPersona")),
        tipoDocumentoId: obtenerValorNumerico(document.getElementById("funcTipoDoc")),
        numeroDocumento: document.getElementById("funcNumDoc")?.value.trim(),
        apellidoPaterno: document.getElementById("funcPaterno")?.value.trim(),
        apellidoMaterno: document.getElementById("funcMaterno")?.value.trim(),
        nombres: document.getElementById("funcNombres")?.value.trim(),
        sexo: document.getElementById("funcSexo")?.value,
        fechaNacimiento: document.getElementById("funcNacimiento")?.value || null,
        departamentoId: obtenerValorNumerico(document.getElementById("funcDepartamento")),
        provinciaId: obtenerValorNumerico(document.getElementById("funcProvincia")),
        distritoId: obtenerValorNumerico(document.getElementById("funcDistrito")),
        direccion: document.getElementById("funcDireccion")?.value.trim(),
        ruc: obtenerRucValor()
    };
    const mediosContacto = {
        telefono: document.getElementById("funcTelefono")?.value.trim(),
        celular: document.getElementById("funcCelular")?.value.trim(),
        correo: document.getElementById("funcCorreo")?.value.trim()
    };
    const esActualizacion = Boolean(id);
    const url = esActualizacion ? `/api/funcionarios/${id}` : "/api/funcionarios";
    const metodo = esActualizacion ? "put" : "post";

    document.getElementById("btnGuardarFuncionario").disabled = true;
    document.getElementById("btnGuardarFuncionario").innerHTML = '<span class="spinner-border spinner-border-sm me-1"></span>Guardando...';
    cancelarErrores();

    const error = validarFormularioFuncionario(payload, mediosContacto);
    if (error) {
        mostrarErrorModal(error);
        resetBotonGuardar();
        return;
    }

    http[metodo](url, payload)
        .then(() => {
            document.getElementById("btnGuardarFuncionario").disabled = false;
            document.getElementById("btnGuardarFuncionario").innerHTML = '<i class="bi bi-save me-1"></i> Guardar';
            cargarFuncionarios();
            if (modalEl) {
                const modalInstance = bootstrap.Modal.getInstance(modalEl);
                modalInstance?.hide();
            }
        })
        .catch((error) => {
            document.getElementById("btnGuardarFuncionario").disabled = false;
            document.getElementById("btnGuardarFuncionario").innerHTML = '<i class="bi bi-save me-1"></i> Guardar';
            if (modalError) {
                modalError.textContent = error?.response?.data?.message || "Error guardando el funcionario";
            }
        });
}

function validarFormularioFuncionario(payload, mediosContacto) {
    limpiarMensajes();
    const requiredText = [
        { value: payload.tipoFuncionarioId, message: "Selecciona un cargo", field: "funcCargo" },
        { value: payload.tipoPersonaId, message: "Selecciona tipo de persona", field: "funcTipoPersona" },
        { value: payload.tipoDocumentoId, message: "Selecciona tipo de documento", field: "funcTipoDoc" },
        { value: payload.numeroDocumento, message: "Ingresa el número de documento", field: "funcNumDoc" },
        { value: payload.apellidoPaterno, message: "Ingresa apellido paterno", field: "funcPaterno" },
        { value: payload.apellidoMaterno, message: "Ingresa apellido materno", field: "funcMaterno" },
        { value: payload.nombres, message: "Ingresa nombres", field: "funcNombres" },
        { value: payload.sexo, message: "Selecciona el sexo", field: "funcSexo" },
        { value: payload.fechaNacimiento, message: "Selecciona la fecha de nacimiento", field: "funcNacimiento" }
    ];
    for (const campo of requiredText) {
        if (!campo.value || (typeof campo.value === "string" && !campo.value.trim())) {
            mostrarMensajeCampo(campo.field, campo.message);
            return campo.message;
        }
    }
    const tipoDoc = funcionarioState.catalogos.tiposDocumento.find(item => String(item.id) === String(payload.tipoDocumentoId));
    const codigoTipoDoc = tipoDoc ? (tipoDoc.codigo || tipoDoc.nombre || "").toUpperCase() : "";
    const esDni = codigoTipoDoc.includes("DNI");
    const esRuc = codigoTipoDoc.includes("RUC");
    if (!esDni && !esRuc) {
        mostrarMensajeCampo("funcTipoDoc", "Selecciona DNI o RUC");
        return "Solo se permite seleccionar DNI o RUC como tipo de documento";
    }
    const doc = payload.numeroDocumento || "";
    const maxDigits = esRuc ? DIGITOS_RUC : DIGITOS_DNI;
    const msg = esRuc ? "El documento debe tener 11 dígitos" : "El documento debe tener 8 dígitos";
    if (!new RegExp(`^\\d{${maxDigits}}$`).test(doc)) {
        mostrarMensajeCampo("funcNumDoc", msg);
        return `El número de documento debe tener ${maxDigits} dígitos`;
    }
    const errorMedios = validarMediosContacto(mediosContacto);
    if (errorMedios) {
        return errorMedios;
    }
    return null;
}

function mostrarErrorModal(mensaje) {
    const modalError = document.getElementById("funcionarioModalError");
    if (modalError) {
        modalError.textContent = mensaje;
    }
}

function resetBotonGuardar() {
    const btn = document.getElementById("btnGuardarFuncionario");
    if (btn) {
        btn.disabled = false;
        btn.innerHTML = '<i class="bi bi-save me-1"></i> Guardar';
    }
}

function limpiarMensajes() {
    camposValidables.forEach(limpiarMensajeCampo);
    ["funcTelefono","funcCelular","funcCorreo"].forEach(limpiarMensajeCampo);
    const modalError = document.getElementById("funcionarioModalError");
    if (modalError) {
        modalError.textContent = "";
    }
}

function mostrarMensajeCampo(fieldId, mensaje) {
    const field = document.getElementById(fieldId);
    field?.classList.add("is-invalid");
    const error = document.getElementById(`${fieldId}Error`);
    if (error) {
        error.textContent = mensaje;
    }
}

function limpiarMensajeCampo(fieldId) {
    const field = document.getElementById(fieldId);
    field?.classList.remove("is-invalid");
    const error = document.getElementById(`${fieldId}Error`);
    if (error) {
        error.textContent = "";
    }
}

function aplicarTipoPersonaPorDocumento(codigoDoc) {
    const select = document.getElementById("funcTipoPersona");
    if (!select) {
        return;
    }
    const upper = (codigoDoc || "").toString().toUpperCase();
    let target = null;
    if (upper.includes("DNI")) {
        target = buscarTipoPersonaPorPattern("NAT");
    } else if (upper.includes("RUC")) {
        target = buscarTipoPersonaPorPattern("JUR");
    }
    if (target) {
        select.value = target.id;
    }
    const rucWrapper = document.getElementById("funcRucWrapper");
    const rucField = document.getElementById("funcRuc");
    const esRuc = upper.includes("RUC");
    if (rucWrapper) {
        rucWrapper.classList.toggle("d-none", esRuc);
    }
    if (esRuc && rucField) {
        rucField.value = "";
        limpiarMensajeCampo("funcRuc");
    }
    const maxDigits = esRuc ? DIGITOS_RUC : DIGITOS_DNI;
    ajustarLongitudNumeroDocumento(maxDigits);
}

function buscarTipoPersonaPorPattern(patron) {
    return funcionarioState.catalogos.tiposPersona.find(item => {
        const codigo = (item.codigo || "").toUpperCase();
        const nombre = (item.nombre || "").toUpperCase();
        return codigo.includes(patron) || nombre.includes(patron);
    });
}

function obtenerRucValor() {
    const wrapper = document.getElementById("funcRucWrapper");
    if (wrapper && wrapper.classList.contains("d-none")) {
        return null;
    }
    const input = document.getElementById("funcRuc");
    if (!input) return null;
    const valor = (input.value || "").trim();
    return valor || null;
}

function actualizarEstadoGuardar() {
    const btn = document.getElementById("btnGuardarFuncionario");
    if (!btn) return;
    btn.disabled = !camposRequeridosLlenos();
}

function camposRequeridosLlenos() {
    const tipoCargo = document.getElementById("funcCargo")?.value;
    const tipoPersona = document.getElementById("funcTipoPersona")?.value;
    const tipoDoc = document.getElementById("funcTipoDoc")?.value;
    const numDoc = (document.getElementById("funcNumDoc")?.value || "").trim();
    const paterno = (document.getElementById("funcPaterno")?.value || "").trim();
    const materno = (document.getElementById("funcMaterno")?.value || "").trim();
    const nombres = (document.getElementById("funcNombres")?.value || "").trim();
    const sexo = document.getElementById("funcSexo")?.value;
    const fecha = document.getElementById("funcNacimiento")?.value;
    const tipoDocObj = funcionarioState.catalogos.tiposDocumento.find(item => String(item.id) === String(tipoDoc));
    const codigoTipoDoc = tipoDocObj ? (tipoDocObj.codigo || tipoDocObj.nombre || "").toUpperCase() : "";
    const esDni = codigoTipoDoc.includes("DNI");
    const esRuc = codigoTipoDoc.includes("RUC");
    const maxDigits = esRuc ? DIGITOS_RUC : DIGITOS_DNI;
    const docValido = new RegExp(`^\\d{${maxDigits}}$`).test(numDoc);
    return Boolean(tipoCargo && tipoPersona && tipoDoc && docValido && paterno && materno && nombres && sexo && fecha && (esDni || esRuc));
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

function validarMediosContacto(mediosContacto) {
    const telefono = (mediosContacto?.telefono || "").trim();
    if (telefono && !/^\d{7}$/.test(telefono)) {
        mostrarMensajeCampo("funcTelefono", "Ingresa un teléfono fijo válido de 7 dígitos");
        return "Teléfono fijo inválido";
    }
    const celular = (mediosContacto?.celular || "").trim();
    if (celular && !/^\d{9}$/.test(celular)) {
        mostrarMensajeCampo("funcCelular", "Ingresa un celular válido de 9 dígitos");
        return "Celular inválido";
    }
    const correo = (mediosContacto?.correo || "").trim();
    if (correo) {
        const emailPattern = /^[^\s@]+@[^\s@]+\.[^\s@]{2,}$/;
        if (!emailPattern.test(correo)) {
            mostrarMensajeCampo("funcCorreo", "Ingresa un correo electrónico válido");
            return "Correo inválido";
        }
        const dominio = correo.split("@")[1]?.toLowerCase() || "";
        if (!DOMINIOS_EMAIL.includes(dominio)) {
            mostrarMensajeCampo("funcCorreo", "Usa un dominio reconocido (gmail.com, hotmail.com, outlook.com, yahoo.com, live.com, icloud.com, protonmail.com)");
            return "Correo con dominio no permitido";
        }
    }
    return null;
}

function obtenerDiasMes(mes, anio) {
    return new Date(anio, mes, 0).getDate();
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

function mostrarConfirmacionCentroFuncionarios(mensaje, onConfirm) {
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

function obtenerMaximoNumeroDocumento() {
    const tipoDocSelect = document.getElementById("funcTipoDoc");
    const codigo = tipoDocSelect?.selectedOptions?.[0]?.dataset?.codigo || tipoDocSelect?.value || "";
    const upper = (codigo || "").toString().toUpperCase();
    return upper.includes("RUC") ? DIGITOS_RUC : DIGITOS_DNI;
}

function restringirSoloNumeros(input, maxLength) {
    if (!input) return;
    const valor = (input.value || "").replace(/\D/g, "");
    input.value = typeof maxLength === "number" ? valor.slice(0, maxLength) : valor;
}

function permitirSoloLetras(input) {
    if (!input) return;
    const valor = (input.value || "").replace(/[^A-Za-zÁÉÍÓÚáéíóúÑñ\s]/g, "");
    if (valor !== input.value) {
        input.value = valor;
    }
}

function ajustarLongitudNumeroDocumento(maxLength) {
    const numDoc = document.getElementById("funcNumDoc");
    if (!numDoc) return;
    numDoc.maxLength = maxLength;
    if ((numDoc.value || "").length > maxLength) {
        numDoc.value = numDoc.value.slice(0, maxLength);
    }
}

function poblarSelect(id, items = [], placeholder = "Selecciona una opción", options = {}) {
    const select = document.getElementById(id);
    if (!select) return;
    const { etiqueta } = options;
    const defaultOption = `<option value="">${escapeHtml(placeholder)}</option>`;
    const content = [defaultOption];
    items.forEach(item => {
        const label = etiqueta ? etiqueta(item) : (item.nombre || item.codigo || "");
        content.push(`<option value="${escapeHtml(item.id)}" data-codigo="${escapeHtml(item.codigo)}">${escapeHtml(label)}</option>`);
    });
    select.innerHTML = content.join("");
}

function escapeHtml(value) {
    if (value === null || value === undefined) {
        return "";
    }
    return String(value)
        .replace(/&/g, "&amp;")
        .replace(/</g, "&lt;")
        .replace(/>/g, "&gt;")
        .replace(/"/g, "&quot;")
        .replace(/'/g, "&#39;");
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
