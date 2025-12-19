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

    if (modalEl) {
        modalEl.addEventListener("show.bs.modal", (event) => {
            const button = event.relatedTarget;
            const modo = button?.getAttribute("data-modo") || "nuevo";
            prepararFormulario(modo, button);
        });
    }

    btnGuardar?.addEventListener("click", () => guardarFuncionario(modalEl, modalError));

    departamentoSelect?.addEventListener("change", () => {
        const valor = obtenerValorNumerico(departamentoSelect);
        cargarProvincias(valor, null).then(() => cargarDistritos(null, null));
    });

    provinciaSelect?.addEventListener("change", () => {
        const valor = obtenerValorNumerico(provinciaSelect);
        cargarDistritos(valor, null);
    });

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
        fechaNacimiento: document.getElementById("funcNacimiento"),
        ruc: document.getElementById("funcRuc"),
        departamento: document.getElementById("funcDepartamento"),
        provincia: document.getElementById("funcProvincia"),
        distrito: document.getElementById("funcDistrito"),
        direccion: document.getElementById("funcDireccion")
    };

    cancelarErrores();

    if (modo === "editar" && button) {
        const id = Number(button.getAttribute("data-id"));
        const funcionario = funcionarioState.funcionarios.find(f => f.id === id);
        if (!funcionario) {
            return;
        }
        modalTitle.innerHTML = '<i class="bi bi-pencil-square me-2"></i> EDITAR FUNCIONARIO';
        modalTitle.parentElement?.classList.replace("bg-success", "bg-primary");
        hiddenId.value = id;
        campos.tipoFuncionario.value = funcionario.tipoFuncionarioId || "";
        campos.tipoDocumento.value = funcionario.tipoDocumentoId || "";
        campos.tipoPersona.value = funcionario.tipoPersonaId || "";
        campos.numeroDocumento.value = funcionario.numeroDocumento || "";
        campos.apellidoPaterno.value = funcionario.apellidoPaterno || "";
        campos.apellidoMaterno.value = funcionario.apellidoMaterno || "";
        campos.nombres.value = funcionario.nombres || "";
        campos.sexo.value = funcionario.sexo || "";
        campos.fechaNacimiento.value = funcionario.fechaNacimiento || "";
        campos.ruc.value = funcionario.ruc || "";
        campos.direccion.value = funcionario.direccion || "";
        const departamentoPromise = funcionarioState.departamentosPromise || cargarDepartamentos();
        if (departamentoPromise) {
            departamentoPromise.then(() => llenarUbigeos(funcionario.departamentoId, funcionario.provinciaId, funcionario.distritoId));
        } else {
            llenarUbigeos(funcionario.departamentoId, funcionario.provinciaId, funcionario.distritoId);
        }
    } else {
        modalTitle.innerHTML = '<i class="bi bi-person-plus-fill me-2"></i> REGISTRAR FUNCIONARIO';
        modalTitle.parentElement?.classList.replace("bg-primary", "bg-success");
        document.getElementById("formFuncionario")?.reset();
        hiddenId.value = "";
        cargarProvincias(null, null);
        cargarDistritos(null, null);
    }
}

function cancelarErrores() {
    const modalError = document.getElementById("funcionarioModalError");
    if (modalError) {
        modalError.textContent = "";
    }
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
                cuerpo.innerHTML = '<tr><td colspan="7" class="text-center text-muted py-3">No se pudieron cargar los funcionarios</td></tr>';
            }
        });
}

function renderizarTabla(cuerpo) {
    if (!cuerpo) return;
    if (!funcionarioState.funcionarios.length) {
        cuerpo.innerHTML = '<tr><td colspan="7" class="text-center text-muted py-3">No hay funcionarios registrados</td></tr>';
        return;
    }
    cuerpo.innerHTML = funcionarioState.funcionarios.map(funcionario => {
        const nombreCompleto = `${funcionario.apellidoPaterno || ""} ${funcionario.apellidoMaterno || ""} ${funcionario.nombres || ""}`.trim();
        const cargo = funcionario.tipoFuncionarioCodigo || funcionario.tipoFuncionarioNombre || funcionario.tipoFuncionarioId;
        const fechaCreacion = funcionario.fechaCreacion ? funcionario.fechaCreacion.split("T")[0] : "";
        const fechaEdicion = funcionario.fechaEdicion ? funcionario.fechaEdicion.split("T")[0] : "";
        const estado = funcionario.estado || "";
        return `
            <tr>
                <td>${escapeHtml(funcionario.id)}</td>
                <td>${escapeHtml(nombreCompleto)}</td>
                <td>${escapeHtml(cargo)}</td>
                <td><span class="badge ${estado.toLowerCase() === "activo" ? "bg-success" : "bg-secondary"}">${escapeHtml(estado)}</span></td>
                <td>${escapeHtml(fechaCreacion)}</td>
                <td>${escapeHtml(fechaEdicion)}</td>
                <td>
                    <button class="btn btn-sm btn-outline-info"
                            data-bs-toggle="modal"
                            data-bs-target="#funcionarioModal"
                            data-modo="editar"
                            data-id="${funcionario.id}">
                        EDITAR
                    </button>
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
        ruc: document.getElementById("funcRuc")?.value.trim(),
        departamentoId: obtenerValorNumerico(document.getElementById("funcDepartamento")),
        provinciaId: obtenerValorNumerico(document.getElementById("funcProvincia")),
        distritoId: obtenerValorNumerico(document.getElementById("funcDistrito")),
        direccion: document.getElementById("funcDireccion")?.value.trim()
    };
    const esActualizacion = Boolean(id);
    const url = esActualizacion ? `/api/funcionarios/${id}` : "/api/funcionarios";
    const metodo = esActualizacion ? "put" : "post";

    document.getElementById("btnGuardarFuncionario").disabled = true;
    document.getElementById("btnGuardarFuncionario").innerHTML = '<span class="spinner-border spinner-border-sm me-1"></span>Guardando...';
    cancelarErrores();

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

function poblarSelect(id, items = [], placeholder = "Selecciona una opción", options = {}) {
    const select = document.getElementById(id);
    if (!select) return;
    const { etiqueta } = options;
    const defaultOption = `<option value="">${escapeHtml(placeholder)}</option>`;
    const content = [defaultOption];
    items.forEach(item => {
        const label = etiqueta ? etiqueta(item) : (item.nombre || item.codigo || "");
        content.push(`<option value="${escapeHtml(item.id)}">${escapeHtml(label)}</option>`);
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
