let conductoresCache = [];
let modalInstance;
let isSubmitting = false;
let tipoDocumentoOpciones = [];
const DOCUMENTOS_CONDUCTOR = new Set(["DNI", "PASAPORTE", "CARNET_DE_EXTRANJERIA"]);
let filtros = {
  termino: "",
  estado: "",
  tipoPersonaId: "",
  categoriaLicencia: ""
};

const formState = {
  mode: "create",
  currentId: null
};

document.addEventListener("DOMContentLoaded", async () => {
  if (window.httpReady) {
    await window.httpReady;
  }
  modalInstance = new bootstrap.Modal(document.getElementById("conductorModal"));
  document.querySelectorAll(".field-error").forEach(el => el.classList.add("invalid-feedback"));
  document.getElementById("btnNuevoConductor")?.addEventListener("click", () => abrirModal());
  document.getElementById("btnGuardarConductor")?.addEventListener("click", guardarConductor);
  bindValidation();
  inicializarFiltros();
  await cargarCatalogos();
  await cargarConductores();
});

async function cargarCatalogos() {
  try {
    const [tipoPersonaResp, tipoDocumentoResp] = await Promise.all([
      window.http.get("/api/catalogos/tipo-persona"),
      window.http.get("/api/catalogos/tipo-documento")
    ]);
    renderSelect("condTipoPersona", tipoPersonaResp.data);
    renderSelect("condTipoDocumento", tipoDocumentoResp.data);
    renderFiltroSelect("filtroTipoPersona", tipoPersonaResp.data, "Todos");
    cachearOpcionesTipoDocumento();
  } catch (e) {
    console.error("Error cargando catalogos", e);
    toastError(e?.response?.data?.message || "No se pudieron cargar los catálogos");
  }
}

function renderSelect(id, items) {
  const select = document.getElementById(id);
  if (!select) return;
  select.innerHTML = "";
  const soloConductorDocs = id === "condTipoDocumento" ? DOCUMENTOS_CONDUCTOR : null;
  select.append(new Option("Seleccione", ""));
  (items || [])
    .filter(it => it && it.id != null)
    .filter(it => {
      const nombre = String(it.nombre || it.codigo || "").trim();
      return it.id !== "" && nombre.toLowerCase() !== "seleccione";
    })
    .filter(it => {
      if (!soloConductorDocs) return true;
      const codigo = normalizarCodigo(it.codigo || "");
      const nombre = normalizarCodigo(it.nombre || it.codigo || "");
      return soloConductorDocs.has(codigo) || soloConductorDocs.has(nombre);
    })
    .forEach(it => {
      const option = new Option(it.nombre || it.codigo || "", String(it.id));
      const codigo = normalizarCodigo(it.codigo || "");
      const nombre = normalizarCodigo(it.nombre || it.codigo || "");
      option.dataset.code = codigo || nombre;
      option.dataset.name = String(it.nombre || "");
      select.append(option);
    });
}

function renderFiltroSelect(id, items, placeholder) {
  const select = document.getElementById(id);
  if (!select) return;
  select.innerHTML = "";
  const safePlaceholder = placeholder || "Todos";
  select.append(new Option(safePlaceholder, ""));
  const data = Array.isArray(items) ? items : [];
  data
    .filter(it => it && it.id != null)
    .filter(it => {
      const nombre = String(it.nombre || it.codigo || "").trim();
      return it.id !== "" && nombre.toLowerCase() !== "seleccione";
    })
    .forEach(it => {
      const option = new Option(it.nombre || it.codigo || "", String(it.id));
      const codigo = normalizarCodigo(it.codigo || "");
      const nombre = normalizarCodigo(it.nombre || it.codigo || "");
      option.dataset.code = codigo || nombre;
      option.dataset.name = String(it.nombre || "");
      select.append(option);
    });
  select.disabled = data.length === 0;
}

function inicializarFiltros() {
  const inputTermino = document.getElementById("filtroConductor");
  const selectEstado = document.getElementById("filtroEstado");
  const selectTipoPersona = document.getElementById("filtroTipoPersona");
  const selectCategoria = document.getElementById("filtroCategoriaLicencia");
  const btnLimpiar = document.getElementById("btnLimpiarFiltrosConductor");

  inputTermino?.addEventListener("input", () => {
    filtros.termino = normalizarTexto(inputTermino.value || "");
    aplicarFiltros();
  });
  selectEstado?.addEventListener("change", () => {
    filtros.estado = normalizarCodigo(selectEstado.value || "");
    aplicarFiltros();
  });
  selectTipoPersona?.addEventListener("change", () => {
    filtros.tipoPersonaId = selectTipoPersona.value || "";
    aplicarFiltros();
  });
  selectCategoria?.addEventListener("change", () => {
    filtros.categoriaLicencia = normalizarCodigo(selectCategoria.value || "");
    aplicarFiltros();
  });
  btnLimpiar?.addEventListener("click", () => {
    filtros = {
      termino: "",
      estado: "",
      tipoPersonaId: "",
      categoriaLicencia: ""
    };
    if (inputTermino) inputTermino.value = "";
    if (selectEstado) selectEstado.value = "";
    if (selectTipoPersona) selectTipoPersona.value = "";
    if (selectCategoria) selectCategoria.value = "";
    aplicarFiltros();
  });
}

async function cargarConductores() {
  const estado = document.getElementById("conductoresEstado");
  const grid = document.getElementById("conductoresCardGrid");
  const tbody = document.getElementById("conductoresBody");
  if (!grid && !tbody) return;
  estado.textContent = "Cargando...";
  try {
    const resp = await window.http.get("/api/conductores");
    conductoresCache = Array.isArray(resp.data) ? resp.data : [];
    aplicarFiltros();
  } catch (e) {
    console.error("Error cargando conductores", e);
    estado.textContent = "No se pudieron cargar los conductores";
    if (grid) {
      grid.innerHTML = '<div class="conductores-item-card conductores-item-card--empty text-danger text-center">Error al cargar</div>';
    }
    if (tbody) {
      tbody.innerHTML = '<tr><td colspan="6" class="text-center text-danger py-3">Error al cargar</td></tr>';
    }
  }
}

function aplicarFiltros() {
  const filtrados = obtenerConductoresFiltrados();
  renderTabla(filtrados);
  actualizarEstadoResultados(filtrados.length, conductoresCache.length);
}

function obtenerConductoresFiltrados() {
  const termino = filtros.termino;
  const estado = filtros.estado;
  const tipoPersonaId = filtros.tipoPersonaId;
  const categoriaLicencia = filtros.categoriaLicencia;
  return conductoresCache.filter(c => {
    if (estado && normalizarCodigo(c.estado || "") !== estado) {
      return false;
    }
    if (tipoPersonaId && String(c.tipoPersonaId || "") !== String(tipoPersonaId)) {
      return false;
    }
    if (categoriaLicencia && normalizarCodigo(c.categoriaLicencia || "") !== categoriaLicencia) {
      return false;
    }
    if (termino) {
      const nombreCompleto = `${c.nombres || ""} ${c.apellidos || ""}`.trim();
      const documento = `${c.numeroDocumento || ""} ${c.ruc || ""}`.trim();
      const texto = normalizarTexto(`${nombreCompleto} ${documento}`);
      if (!texto.includes(termino)) {
        return false;
      }
    }
    return true;
  });
}

function actualizarEstadoResultados(cantidadFiltrada, cantidadTotal) {
  const estado = document.getElementById("conductoresEstado");
  if (!estado) return;
  if (!cantidadTotal) {
    estado.textContent = "Sin conductores";
    return;
  }
  if (cantidadFiltrada === cantidadTotal) {
    estado.textContent = `Mostrando ${cantidadTotal} ${cantidadTotal === 1 ? "conductor" : "conductores"}`;
    return;
  }
  estado.textContent = `Mostrando ${cantidadFiltrada} de ${cantidadTotal} conductores`;
}

function renderTabla(lista) {
  const grid = document.getElementById("conductoresCardGrid");
  const tbody = document.getElementById("conductoresBody");
  if (!grid && !tbody) return;
  if (!lista.length) {
    if (grid) {
      grid.innerHTML = '<div class="conductores-item-card conductores-item-card--empty text-muted text-center">Sin conductores</div>';
    }
    if (tbody) {
      tbody.innerHTML = '<tr><td colspan="6" class="text-center text-muted py-3">Sin conductores</td></tr>';
    }
    return;
  }
  if (grid) {
    grid.innerHTML = lista.map(c => {
      const estado = (c.estado || "").toUpperCase();
      const badgeClass = estado === "INACTIVO" ? "conductores-badge--inactive" : "conductores-badge--active";
      const nombre = `${c.nombres || ""} ${c.apellidos || ""}`.trim() || "-";
      const docTipo = c.tipoDocumentoNombre || "-";
      const docNumero = c.numeroDocumento || "-";
      const licenciaNumero = c.numeroLicencia || "-";
      const licenciaCategoria = c.categoriaLicencia || "-";
      const celular = c.celular || "-";
      const email = c.email || "-";
      const direccion = c.direccion || "-";
      const fechaEmision = c.fechaEmisionLicencia || "-";
      const fechaVenc = c.fechaVencimientoLicencia || "-";
      return `
        <div class="conductores-item-card">
          <div class="conductores-item-header">
            <div>
              <div class="conductores-item-name">${esc(nombre)}</div>
              <div class="conductores-item-subtitle">${esc(docTipo)} · ${esc(docNumero)}</div>
            </div>
            <span class="conductores-badge ${badgeClass}">${esc(estado || "-")}</span>
          </div>
          <div class="conductores-item-meta">
            <div class="conductores-meta-row">
              <span class="conductores-meta-label">Licencia</span>
              <div class="conductores-meta-value">${esc(licenciaNumero)}</div>
              <div class="conductores-meta-sub">Cat. ${esc(licenciaCategoria)}</div>
            </div>
            <div class="conductores-meta-row">
              <span class="conductores-meta-label">Contacto</span>
              <div class="conductores-meta-value">${esc(celular)}</div>
              <div class="conductores-meta-sub">${esc(email)}</div>
            </div>
            <div class="conductores-meta-row">
              <span class="conductores-meta-label">Emisión</span>
              <div class="conductores-meta-value">${esc(fechaEmision)}</div>
              <div class="conductores-meta-sub">Licencia</div>
            </div>
            <div class="conductores-meta-row">
              <span class="conductores-meta-label">Vencimiento</span>
              <div class="conductores-meta-value">${esc(fechaVenc)}</div>
              <div class="conductores-meta-sub">Licencia</div>
            </div>
            <div class="conductores-meta-row conductores-meta-row--full">
              <span class="conductores-meta-label">Dirección</span>
              <div class="conductores-meta-value">${esc(direccion)}</div>
            </div>
          </div>
          <div class="conductores-item-actions">
            <button class="btn btn-sm btn-outline-primary conductores-action-btn" onclick="editarConductor(${c.id})">
              Editar
            </button>
            ${estado === "INACTIVO"
              ? `<button class="btn btn-sm btn-outline-success conductores-action-btn" onclick="activarConductor(${c.id})">Activar</button>`
              : `<button class="btn btn-sm btn-outline-danger conductores-action-btn" onclick="inactivarConductor(${c.id})">Inactivar</button>`
            }
          </div>
        </div>
      `;
    }).join("");
  }
  if (tbody) {
    tbody.innerHTML = lista.map(c => {
      const estado = (c.estado || "").toUpperCase();
      const badgeClass = estado === "INACTIVO" ? "text-bg-secondary" : "text-bg-success";
      return `
        <tr>
          <td>${esc(c.tipoDocumentoNombre || "-")} ${esc(c.numeroDocumento || "-")}</td>
          <td>${esc(`${c.nombres || ""} ${c.apellidos || ""}`.trim())}</td>
          <td>${esc(c.numeroLicencia || "-")}</td>
          <td>${esc(c.celular || "-")}${c.email ? `<div class="text-muted small">${esc(c.email)}</div>` : ""}</td>
          <td><span class="badge ${badgeClass}">${esc(estado || "-")}</span></td>
          <td class="text-center">
            <button class="btn btn-sm btn-outline-primary me-1" onclick="editarConductor(${c.id})"><i class="bi bi-pencil"></i></button>
            ${estado === "INACTIVO"
              ? `<button class="btn btn-sm btn-outline-success" onclick="activarConductor(${c.id})">Activar</button>`
              : `<button class="btn btn-sm btn-outline-danger" onclick="inactivarConductor(${c.id})">Inactivar</button>`
            }
          </td>
        </tr>
      `;
    }).join("");
  }
}

function abrirModal(conductor) {
  formState.mode = conductor ? "edit" : "create";
  formState.currentId = conductor?.id || null;
  document.getElementById("conductorModalTitle").textContent = conductor ? "Editar Conductor" : "Nuevo Conductor";
  document.getElementById("conductorId").value = conductor?.id || "";
  setValue("condTipoPersona", conductor?.tipoPersonaId);
  setValue("condTipoDocumento", conductor?.tipoDocumentoId);
  setValue("condNumeroDocumento", conductor?.numeroDocumento);
  setValue("condNombres", conductor?.nombres);
  setValue("condApellidos", conductor?.apellidos);
  setValue("condTelefono", conductor?.telefono);
  setValue("condCelular", conductor?.celular);
  setValue("condEmail", conductor?.email);
  setValue("condDireccion", conductor?.direccion);
  setValue("condNumeroLicencia", conductor?.numeroLicencia);
  setValue("condCategoriaLicencia", conductor?.categoriaLicencia);
  setValue("condFechaEmision", conductor?.fechaEmisionLicencia);
  setValue("condFechaVencimiento", conductor?.fechaVencimientoLicencia);
  const estadoWrap = document.getElementById("condEstadoWrap");
  const estadoInput = document.getElementById("condEstado");
  if (conductor) {
    estadoWrap?.classList.remove("d-none");
    if (estadoInput) estadoInput.value = conductor.estado || "";
  } else {
    estadoWrap?.classList.add("d-none");
    if (estadoInput) estadoInput.value = "";
  }
  if (!conductor) {
    setDefaultTipoPersona();
  }
  const tipoPersonaSelect = document.getElementById("condTipoPersona");
  if (tipoPersonaSelect) {
    tipoPersonaSelect.disabled = true;
  }
  aplicarReglasTipoPersona({ preserveDocumento: Boolean(conductor) });
  limpiarErrores();
  validarFormulario();
  modalInstance.show();
}

function setValue(id, value) {
  const el = document.getElementById(id);
  if (!el) return;
  el.value = value == null ? "" : value;
}

function bindValidation() {
  [
    "condTipoPersona",
    "condTipoDocumento",
    "condNumeroDocumento",
    "condRuc",
    "condNombres",
    "condApellidos",
    "condTelefono",
    "condCelular",
    "condEmail",
    "condNumeroLicencia",
    "condCategoriaLicencia",
    "condFechaEmision",
    "condFechaVencimiento"
  ].forEach(id => {
    document.getElementById(id)?.addEventListener("input", validarFormulario);
    document.getElementById(id)?.addEventListener("change", validarFormulario);
  });
  document.getElementById("condTipoPersona")?.addEventListener("change", () => {
    aplicarReglasTipoPersona({ preserveDocumento: false });
    validarFormulario();
  });
}

function validarFormulario() {
  const errors = {};
  const tipoPersona = getValue("condTipoPersona");
  const tipoDocumento = getValue("condTipoDocumento");
  const numeroDocumento = getValue("condNumeroDocumento");
  const ruc = getValue("condRuc");
  const nombres = getValue("condNombres");
  const apellidos = getValue("condApellidos");
  const telefono = getValue("condTelefono");
  const celular = getValue("condCelular");
  const email = getValue("condEmail");
  const numeroLicencia = getValue("condNumeroLicencia");
  const categoriaLicencia = getValue("condCategoriaLicencia");
  const fechaEmision = getValue("condFechaEmision");
  const fechaVenc = getValue("condFechaVencimiento");

  if (!tipoPersona) errors.condTipoPersona = "Campo obligatorio";
  if (!tipoDocumento) errors.condTipoDocumento = "Campo obligatorio";
  const personaCode = getSelectedCode("condTipoPersona");
  const esJuridica = personaCode.includes("JURIDIC");
  if (!esJuridica) {
    if (!nombres || nombres.length < 2) errors.condNombres = "Mínimo 2 caracteres";
    if (!apellidos || apellidos.length < 2) errors.condApellidos = "Mínimo 2 caracteres";
  }
  if (!numeroLicencia) {
    errors.condNumeroLicencia = "Campo obligatorio";
  } else if (!/^[A-Za-z0-9]{5,15}$/.test(numeroLicencia)) {
    errors.condNumeroLicencia = "Debe tener 5 a 15 caracteres alfanuméricos";
  }
  if (!categoriaLicencia) errors.condCategoriaLicencia = "Campo obligatorio";
  if (!fechaEmision) errors.condFechaEmision = "Campo obligatorio";
  if (!fechaVenc) errors.condFechaVencimiento = "Campo obligatorio";

  if (email && !/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email)) {
    errors.condEmail = "Email inválido";
  }
  if (telefono && !/^\d+$/.test(telefono)) {
    errors.condTelefono = "Solo dígitos";
  } else if (telefono && telefono.length < 7) {
    errors.condTelefono = "Mínimo 7 dígitos";
  }
  if (celular && !/^\d+$/.test(celular)) {
    errors.condCelular = "Solo dígitos";
  } else if (celular && celular.length !== 9) {
    errors.condCelular = "Debe tener 9 dígitos";
  } else if (!celular) {
    errors.condCelular = "Celular es obligatorio";
  }
  if (fechaEmision && fechaVenc) {
    const fe = new Date(fechaEmision);
    const fv = new Date(fechaVenc);
    if (fv < fe) {
      errors.condFechaVencimiento = "Debe ser mayor o igual a la fecha de emisión";
    }
    const hoy = new Date();
    hoy.setHours(0, 0, 0, 0);
    if (fv < hoy && !errors.condFechaVencimiento) {
      errors.condFechaVencimiento = "Debe ser hoy o posterior";
    }
  } else if (fechaVenc) {
    const hoy = new Date();
    hoy.setHours(0, 0, 0, 0);
    const fv = new Date(fechaVenc);
    if (fv < hoy) {
      errors.condFechaVencimiento = "Debe ser hoy o posterior";
    }
  }
  validarDocumentoPorPersona(tipoPersona, tipoDocumento, numeroDocumento, ruc, errors);

  aplicarErrores(errors);
  const valido = Object.keys(errors).length === 0;
  document.getElementById("btnGuardarConductor").disabled = !valido || isSubmitting;
  return valido;
}

function aplicarErrores(errors) {
  document.querySelectorAll(".field-error").forEach(el => {
    const field = el.dataset.field;
    el.textContent = errors[field] || "";
  });
  [
    "condTipoPersona",
    "condTipoDocumento",
    "condNumeroDocumento",
    "condRuc",
    "condNombres",
    "condApellidos",
    "condTelefono",
    "condCelular",
    "condEmail",
    "condNumeroLicencia",
    "condCategoriaLicencia",
    "condFechaEmision",
    "condFechaVencimiento"
  ].forEach(id => {
    const el = document.getElementById(id);
    if (!el) return;
    const hasError = errors[id];
    el.classList.toggle("is-invalid", Boolean(hasError));
    el.classList.toggle("is-valid", !hasError && el.value);
  });
}

function limpiarErrores() {
  aplicarErrores({});
}

async function guardarConductor() {
  if (!validarFormulario()) {
    if (!getValue("condCategoriaLicencia")) {
      document.getElementById("condCategoriaLicencia")?.focus();
    }
    return;
  }
  const payload = construirPayload();
  const isEdit = formState.mode === "edit" && formState.currentId;
  let hadBackendErrors = false;
  isSubmitting = true;
  document.getElementById("btnGuardarConductor").disabled = true;
  try {
    if (isEdit) {
      await window.http.put(`/api/conductores/${formState.currentId}`, payload);
    } else {
      await window.http.post("/api/conductores", payload);
    }
    toastSuccess("Guardado correctamente");
    modalInstance.hide();
    await cargarConductores();
  } catch (e) {
    const status = e?.response?.status;
    const errors = e?.response?.data?.errors;
    if (status === 400 && errors && typeof errors === "object") {
      hadBackendErrors = true;
      renderBackendErrors(errors);
      return;
    }
    console.error("Error guardando conductor", e);
    toastError(e?.response?.data?.message || "No se pudo guardar el conductor");
  } finally {
    isSubmitting = false;
    if (!hadBackendErrors) {
      validarFormulario();
    }
  }
}

function construirPayload() {
  return {
    tipoPersonaId: toNumber(getValue("condTipoPersona")),
    tipoDocumentoId: toNumber(getValue("condTipoDocumento")),
    numeroDocumento: getValue("condNumeroDocumento"),
    ruc: getValue("condRuc") || null,
    nombres: getValue("condNombres"),
    apellidos: getValue("condApellidos"),
    telefono: getValue("condTelefono") || null,
    celular: getValue("condCelular") || null,
    email: getValue("condEmail") || null,
    direccion: getValue("condDireccion") || null,
    numeroLicencia: getValue("condNumeroLicencia"),
    categoriaLicencia: getValue("condCategoriaLicencia") || null,
    fechaEmisionLicencia: getValue("condFechaEmision") || null,
    fechaVencimientoLicencia: getValue("condFechaVencimiento") || null
  };
}

async function editarConductor(id) {
  const conductor = conductoresCache.find(c => c.id === id);
  if (conductor) {
    abrirModal(conductor);
    return;
  }
  try {
    const resp = await window.http.get(`/api/conductores/${id}`);
    abrirModal(resp.data);
  } catch (e) {
    console.error("Error obteniendo conductor", e);
    toastError(e?.response?.data?.message || "No se pudo obtener el conductor");
  }
}

async function inactivarConductor(id) {
  const ok = await uiConfirm({
    title: "Inactivar conductor",
    message: "¿Deseas inactivar este conductor?",
    confirmText: "Inactivar",
    cancelText: "Cancelar",
    variant: "warning"
  });
  if (!ok) return;
  try {
    await window.http.post(`/api/conductores/${id}/inactivar`);
    toastSuccess("Conductor inactivado");
    await cargarConductores();
  } catch (e) {
    console.error("Error inactivando conductor", e);
    toastError(e?.response?.data?.message || "No se pudo inactivar el conductor");
  }
}

async function activarConductor(id) {
  const ok = await uiConfirm({
    title: "Activar conductor",
    message: "¿Deseas activar este conductor?",
    confirmText: "Activar",
    cancelText: "Cancelar",
    variant: "info"
  });
  if (!ok) return;
  try {
    await window.http.post(`/api/conductores/${id}/activar`);
    toastSuccess("Conductor activado");
    await cargarConductores();
  } catch (e) {
    console.error("Error activando conductor", e);
    toastError(e?.response?.data?.message || "No se pudo activar el conductor");
  }
}

function getValue(id) {
  const el = document.getElementById(id);
  return el ? String(el.value || "").trim() : "";
}

function getSelectedCode(id) {
  const el = document.getElementById(id);
  if (!el) return "";
  const option = el.options[el.selectedIndex];
  const code = option?.dataset?.code || option?.dataset?.name || option?.textContent || "";
  return normalizarCodigo(code);
}

function validarDocumentoPorPersona(tipoPersonaId, tipoDocumentoId, numeroDocumento, ruc, errors) {
  const personaCode = getSelectedCode("condTipoPersona");
  const documentoCode = getSelectedCode("condTipoDocumento");
  const esJuridica = personaCode.includes("JURIDIC");
  const esNatural = personaCode.includes("NATURAL");

  if (!numeroDocumento) {
    errors.condNumeroDocumento = "Campo obligatorio";
  }

  if (esJuridica) {
    if (documentoCode !== "RUC") {
      errors.condTipoDocumento = "Debe ser RUC";
    }
    if (numeroDocumento && !/^\d{11}$/.test(numeroDocumento)) {
      errors.condNumeroDocumento = "RUC inválido";
    }
  } else if (esNatural) {
    if (documentoCode === "RUC") {
      errors.condTipoDocumento = "RUC no aplica a persona natural";
    } else if (documentoCode === "DNI" && !/^\d{8}$/.test(numeroDocumento || "")) {
      errors.condNumeroDocumento = "DNI inválido";
    } else if (documentoCode && !/^[A-Za-z0-9]{6,20}$/.test(numeroDocumento || "")) {
      errors.condNumeroDocumento = "Documento inválido";
    }
    if (ruc && !/^\d{11}$/.test(ruc)) {
      errors.condRuc = "RUC inválido";
    }
  }
}

function renderBackendErrors(errorsObj) {
  const map = {
    tipo_persona_id: "condTipoPersona",
    tipo_documento_id: "condTipoDocumento",
    numero_documento: "condNumeroDocumento",
    ruc: "condRuc",
    nombres: "condNombres",
    apellidos: "condApellidos",
    telefono: "condTelefono",
    celular: "condCelular",
    email: "condEmail",
    direccion: "condDireccion",
    numero_licencia: "condNumeroLicencia",
    categoria_licencia: "condCategoriaLicencia",
    fecha_emision_licencia: "condFechaEmision",
    fecha_vencimiento_licencia: "condFechaVencimiento",
    estado: "condEstado"
  };
  const mapped = {};
  Object.keys(errorsObj || {}).forEach(key => {
    const id = map[key] || key;
    mapped[id] = errorsObj[key];
  });
  aplicarErrores(mapped);
  const firstField = Object.keys(mapped)[0];
  if (firstField) {
    document.getElementById(firstField)?.focus();
  }
}

function toNumber(valor) {
  const n = Number(valor);
  return Number.isNaN(n) ? null : n;
}

function esc(texto) {
  if (texto == null) return "";
  return String(texto)
    .replace(/&/g, "&amp;")
    .replace(/</g, "&lt;")
    .replace(/>/g, "&gt;")
    .replace(/"/g, "&quot;")
    .replace(/'/g, "&#039;");
}

function escAttr(valor) {
  if (valor == null) return "";
  return String(valor)
    .replace(/&/g, "&amp;")
    .replace(/"/g, "&quot;")
    .replace(/</g, "&lt;")
    .replace(/>/g, "&gt;");
}

function cachearOpcionesTipoDocumento() {
  const select = document.getElementById("condTipoDocumento");
  if (!select) return;
  tipoDocumentoOpciones = Array.from(select.options)
    .filter(opt => opt.value !== "")
    .map(opt => {
      const label = String(opt.textContent || "");
      const code = normalizarCodigo(opt.dataset.code || label);
      return {
        value: opt.value,
        label,
        code,
        labelCode: normalizarCodigo(label)
      };
    });
}

function aplicarReglasTipoPersona({ preserveDocumento }) {
  const personaCode = getSelectedCode("condTipoPersona");
  const esJuridica = personaCode.includes("JURIDIC");
  const tipoDocumentoSelect = document.getElementById("condTipoDocumento");
  const rucInput = document.getElementById("condRuc");
  if (!tipoDocumentoSelect) return;
  const tipoPersonaSelect = document.getElementById("condTipoPersona");
  if (tipoPersonaSelect) {
    tipoPersonaSelect.disabled = true;
  }
  if (esJuridica) {
    renderOpcionesTipoDocumento(Array.from(DOCUMENTOS_CONDUCTOR));
    tipoDocumentoSelect.disabled = true;
    setValue("condTipoDocumento", "");
    setValue("condNombres", "");
    setValue("condApellidos", "");
    if (rucInput) {
      rucInput.value = "";
      rucInput.disabled = true;
    }
  } else {
    renderOpcionesTipoDocumento(Array.from(DOCUMENTOS_CONDUCTOR));
    tipoDocumentoSelect.disabled = false;
    if (!preserveDocumento) {
      const selectedOption = tipoDocumentoSelect.options[tipoDocumentoSelect.selectedIndex];
      const codigo = normalizarCodigo(selectedOption?.dataset?.code || "");
      const nombre = normalizarCodigo(selectedOption?.dataset?.name || selectedOption?.textContent || "");
      if (!codigo && !nombre) {
        setValue("condTipoDocumento", "");
      } else if (!DOCUMENTOS_CONDUCTOR.has(codigo) && !DOCUMENTOS_CONDUCTOR.has(nombre)) {
        setValue("condTipoDocumento", "");
      }
    }
    if (rucInput) {
      rucInput.disabled = false;
    }
  }
}

function renderOpcionesTipoDocumento(codigosPermitidos) {
  const select = document.getElementById("condTipoDocumento");
  if (!select) return;
  const permitidos = new Set((codigosPermitidos || []).map(code => normalizarCodigo(code)));
  const opciones = tipoDocumentoOpciones
    .filter(opt => (opt.code && permitidos.has(opt.code)) || (opt.labelCode && permitidos.has(opt.labelCode)))
    .map(opt => `<option value="${escAttr(opt.value)}" data-code="${escAttr(opt.code)}">${esc(opt.label)}</option>`);
  select.innerHTML = ["<option value=\"\">Seleccione</option>"].concat(opciones).join("");
}

function obtenerValorDocumentoPorCodigo(codigo) {
  const target = normalizarCodigo(codigo);
  const match = tipoDocumentoOpciones.find(opt => opt.code === target);
  return match ? match.value : "";
}

function setDefaultTipoPersona() {
  const select = document.getElementById("condTipoPersona");
  if (!select) return;
  const natural = Array.from(select.options).find(opt => {
    const code = normalizarCodigo(opt.dataset.code || "");
    const name = normalizarCodigo(opt.dataset.name || opt.textContent || "");
    return code.includes("NATURAL") || name.includes("NATURAL");
  });
  if (natural) {
    select.value = natural.value;
  }
}

function normalizarCodigo(valor) {
  const texto = String(valor || "").trim();
  if (!texto) return "";
  return texto
    .normalize("NFD")
    .replace(/[\u0300-\u036f]/g, "")
    .replace(/[\s-]+/g, "_")
    .replace(/_+/g, "_")
    .toUpperCase();
}

function normalizarTexto(valor) {
  return String(valor || "")
    .normalize("NFD")
    .replace(/[\u0300-\u036f]/g, "")
    .toLowerCase()
    .trim();
}

function uiConfirm(options) {
  if (window.UIFeedback?.confirm) {
    return window.UIFeedback.confirm(options);
  }
  return Promise.resolve(window.confirm(options?.message || "Confirmar accion?"));
}

function toastSuccess(msg) {
  if (window.UIFeedback?.toastSuccess) {
    window.UIFeedback.toastSuccess(msg);
    return;
  }
  if (typeof window.showToast === "function") {
    window.showToast(msg, 3500, "success");
  }
}

function toastError(msg) {
  if (window.UIFeedback?.toastError) {
    window.UIFeedback.toastError(msg);
    return;
  }
  if (typeof window.showToast === "function") {
    window.showToast(msg, 5500, "danger");
  }
}
