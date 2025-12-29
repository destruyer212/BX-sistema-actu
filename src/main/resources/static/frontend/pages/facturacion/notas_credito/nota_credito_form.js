const MOTIVOS_MODO_GLOBAL = new Set(["01", "02", "04", "06", "08"]);
const MOTIVOS_MODO_ITEM = new Set(["03", "05", "07", "09"]);
const MOTIVOS_ANULACION_TOTAL = new Set(["01", "02"]);
const MOTIVOS_STOCK_BASE = new Set(["01", "02", "06", "07"]);
const MOTIVO_CORRECCION_DESCRIPCION = "03";
const MOTIVO_DESCUENTO_GLOBAL = "04";
const MOTIVO_DESCUENTO_ITEM = "05";
const MOTIVO_DEVOLUCION_TOTAL = "06";
const MOTIVO_NOTIFICACION = "08";
const MOTIVO_DISMINUCION_VALOR = "09";
const MAX_NOTIFICACION_LEN = 250;
const MOTIVOS_SUGERIDOS = {
  "01": "Anulación de la operación",
  "02": "Anulación por error en el RUC",
  "03": "Corrección por error en la descripción",
  "04": "Descuento global",
  "05": "Descuento por ítem",
  "06": "Devolución total",
  "07": "Devolución por ítem",
  "08": "Notificacion",
  "09": "Disminución en el valor",
  "OTROS": ""
};
const PREFILL_DEBUG = new URLSearchParams(window.location.search).has("debugPrefill");
const MAX_COMPROBANTES = 20;
const IGV_RATE = 0.18;
const notaState = {
  notaId: null,
  modo: "GLOBAL",
  viewMode: false,
  prefillComprobanteId: null,
  comprobantes: [],
  comprobanteDetalles: new Map(),
  dropdownIndex: -1,
  dropdownItems: [],
  almacenes: [],
  comprobantesLoading: false,
  comprobantesLoaded: false
};

document.addEventListener("DOMContentLoaded", () => {
  inicializarFormulario();
  document.addEventListener("click", (e) => {
    const wrapper = document.querySelector(".nota-comprobante-wrapper");
    const dropdown = document.getElementById("notaComprobanteDropdown");
    if (!wrapper || !dropdown) return;
    if (!wrapper.contains(e.target)) {
      ocultarDropdown();
    }
  });
});

function inicializarFormulario() {
  const params = new URLSearchParams(window.location.search);
  notaState.notaId = params.get("id") ? Number(params.get("id")) : null;
  notaState.viewMode = params.get("mode") === "view";
  notaState.prefillComprobanteId = params.get("comprobanteId")
    ? Number(params.get("comprobanteId"))
    : null;

  document.getElementById("notaAgregarFila")?.addEventListener("click", () => agregarFilaGlobal());
  document.getElementById("notaCancelarBtn")?.addEventListener("click", () => {
    window.location.href = "/facturacion/notas-credito";
  });
  document.getElementById("notaGuardarBtn")?.addEventListener("click", () => guardarNota(false));
  document.getElementById("notaEmitirBtn")?.addEventListener("click", () => guardarNota(true));
  document.getElementById("notaComprobanteId")?.addEventListener("change", () => actualizarComprobanteInfo());
  document.getElementById("notaComprobanteFiltro")?.addEventListener("input", filtrarComprobantes);
  document.getElementById("notaComprobanteFiltro")?.addEventListener("keydown", manejarTeclasComprobante);
  document.getElementById("notaComprobanteFiltro")?.addEventListener("focus", () => {
    if (!notaState.comprobantes.length) return;
    const input = document.getElementById("notaComprobanteFiltro");
    const filtro = normalizarCorrelativoInput(input?.value || "");
    const resultados = filtrarComprobantesLocal(filtro);
    notaState.dropdownItems = resultados;
    notaState.dropdownIndex = -1;
    renderDropdown(resultados);
  });
  document.getElementById("notaComprobanteClear")?.addEventListener("click", limpiarComprobanteSeleccionado);
  document.getElementById("notaComprobanteRetry")?.addEventListener("click", () => cargarComprobantes(true));
  document.getElementById("notaMotivoCodigo")?.addEventListener("change", () => {
    actualizarMotivoDescripcion();
    renderDetalle();
  });
  document.getElementById("notaDescuentoGlobal")?.addEventListener("input", () => {
    const motivo = document.getElementById("notaMotivoCodigo")?.value;
    if (esMotivoDescuentoGlobal(motivo)) {
      renderDetalleDescuentoGlobal();
    }
  });

  Promise.all([cargarComprobantes(), cargarAlmacenes()])
    .then(() => {
      if (notaState.notaId) {
        cargarNota(notaState.notaId);
        return;
      }
      mostrarFormulario();
      if (notaState.prefillComprobanteId) {
        cargarComprobanteParaNotaCredito(notaState.prefillComprobanteId, "query");
        return;
      }
      renderDetalle();
    });
}

async function cargarComprobantes(force) {
  const status = document.getElementById("notaComprobanteStatus");
  const retryBtn = document.getElementById("notaComprobanteRetry");
  const dropdown = document.getElementById("notaComprobanteDropdown");
  if (notaState.comprobantesLoading) return;
  if (notaState.comprobantesLoaded && !force) {
    if (notaState.comprobantes.length) {
      notaState.dropdownItems = filtrarComprobantesLocal("");
      notaState.dropdownIndex = -1;
      renderDropdown(notaState.dropdownItems);
    }
    return;
  }
  notaState.comprobantesLoading = true;
  if (status) status.textContent = "Cargando comprobantes...";
  if (retryBtn) retryBtn.classList.add("d-none");
  if (dropdown) {
    dropdown.classList.add("d-none");
    dropdown.innerHTML = "";
  }
  try {
    const resp = await window.http.get("/api/comprobantes?estado=EMITIDA&tipo=FACTURA&sunatEstado=ACEPTADA");
    const lista = Array.isArray(resp.data) ? resp.data : [];
    notaState.comprobantes = lista;
    renderComprobantes(notaState.comprobantes);
    notaState.comprobantesLoaded = true;
    notaState.dropdownItems = filtrarComprobantesLocal("");
    notaState.dropdownIndex = -1;
    renderDropdown(notaState.dropdownItems);
    actualizarEstadoComprobantes(notaState.dropdownItems.length);
  } catch (e) {
    console.error("Error cargando comprobantes", e?.response || e);
    mostrarError("No se pudieron cargar los comprobantes");
    notaState.comprobantesLoaded = false;
    actualizarEstadoComprobantes(0, "No se pudieron cargar comprobantes.");
    if (retryBtn) retryBtn.classList.remove("d-none");
    ocultarDropdown();
  } finally {
    notaState.comprobantesLoading = false;
  }
}

function resolverFechaReferencia(data) {
  if (!data) return null;
  const sunatOk = String(data.sunatEstado || "").toUpperCase() === "ACEPTADA";
  if (sunatOk && data.fechaRespuestaSunat) return data.fechaRespuestaSunat;
  if (data.fechaEmisionReal) return data.fechaEmisionReal;
  return data.fechaEmision || null;
}

function logPrefill(label, payload) {
  if (!PREFILL_DEBUG) return;
  console.log(`[NOTA_CREDITO_PREFILL] ${label}`, payload);
}

async function cargarComprobanteParaNotaCredito(id, source) {
  try {
    logPrefill("request", { id, source, url: `/api/notas-credito/preload?comprobanteId=${id}` });
    const resp = await window.http.get(`/api/notas-credito/preload?comprobanteId=${id}`);
    const data = resp.data || {};
    logPrefill("response_keys", Object.keys(data || {}));
    const select = document.getElementById("notaComprobanteId");
    const input = document.getElementById("notaComprobanteFiltro");
    if (select && !Array.from(select.options).some(opt => String(opt.value) === String(id))) {
      const numero = data.comprobanteNumero || formatearNumero(data.comprobanteSerie, data.comprobanteCorrelativo);
      const label = buildComprobanteLabel(numero, data.clienteNombre);
      const option = document.createElement("option");
      option.value = String(id);
      option.textContent = label;
      select.appendChild(option);
    }
    if (select) {
      select.value = String(id);
    }
    if (input) {
      const correlativo = data.comprobanteCorrelativo != null ? String(data.comprobanteCorrelativo) : "";
      input.value = correlativo;
    }
    const fecha = resolverFechaReferencia(data);
    document.getElementById("notaCliente").value = data.clienteDocumento
      ? `${data.clienteDocumento} / ${data.clienteNombre || ""}`.trim()
      : (data.clienteNombre || "");
    document.getElementById("notaFechaFactura").value = fecha ? formatearFecha(fecha) : "";
    document.getElementById("notaTotalFactura").value = formatearMonto(data.total);
    const detalles = Array.isArray(data.detalles) ? data.detalles : [];
    notaState.comprobanteDetalles.set(String(id), detalles);
    logPrefill("detalles_count", detalles.length);
    renderDetalle(detalles.map(det => ({
      productoId: det.productoId,
      productoNombre: det.productoNombre,
      descripcion: det.descripcion || det.productoNombre || "",
      cantidad: det.cantidad,
      precioUnitario: det.precioUnitario,
      igvPorcentaje: det.igvPorcentaje,
      precioIncluyeIgv: det.precioIncluyeIgv
    })));
    actualizarMotivoDescripcion();
    const motivoActual = document.getElementById("notaMotivoCodigo")?.value;
    if (esMotivoDescuentoGlobal(motivoActual)) {
      actualizarTotalesDescuentoGlobal(obtenerMontoDescuentoGlobal());
    } else if (esMotivoDescuentoItem(motivoActual)) {
      actualizarTotalesDescuentoItem();
    } else if (esMotivoCorreccionDescripcion(motivoActual)) {
      actualizarTotalesCorreccionDescripcion();
    } else if (esMotivoDevolucionItem()) {
      recalcularTotalesDevolucionItem();
    } else {
      actualizarTotalesDesdeNota(data);
    }
    setClearButtonVisible(true);
  } catch (e) {
    console.error("Error precargando comprobante", e?.response || e);
    logPrefill("error", { id, source, status: e?.response?.status, data: e?.response?.data });
    toastError(e?.response?.data?.message || "No se pudo precargar el comprobante");
  }
}

function actualizarMotivoDescripcion() {
  const select = document.getElementById("notaMotivoCodigo");
  const input = document.getElementById("notaMotivoDescripcion");
  if (!select || !input) return;
  const codigo = select.value;
  if (!codigo) return;
  if (codigo === "OTROS") {
    input.value = "";
    input.placeholder = "Describe el motivo";
    input.removeAttribute("readonly");
    return;
  }
  if (codigo === MOTIVO_NOTIFICACION) {
    input.value = "";
    input.placeholder = "Mensaje de notificacion";
    input.removeAttribute("readonly");
    input.maxLength = String(MAX_NOTIFICACION_LEN);
    return;
  }
  const sugerido = MOTIVOS_SUGERIDOS[codigo] || "";
  input.value = sugerido;
  input.removeAttribute("readonly");
}

async function cargarAlmacenes() {
  try {
    const resp = await window.http.get("/api/almacenes/activos");
    notaState.almacenes = Array.isArray(resp.data) ? resp.data : [];
    renderAlmacenes();
  } catch (e) {
    console.error("Error cargando almacenes", e?.response || e);
  }
}

function renderAlmacenes() {
  const select = document.getElementById("notaAlmacenId");
  if (!select) return;
  if (!notaState.almacenes.length) {
    select.innerHTML = '<option value="">Sin almacenes</option>';
    return;
  }
  select.innerHTML = '<option value="">Seleccione almacén</option>' + notaState.almacenes.map(item => {
    return `<option value="${item.id}">${esc(item.nombre || "Almacén")}</option>`;
  }).join("");
}

function renderComprobantes(lista) {
  const select = document.getElementById("notaComprobanteId");
  if (!select) return;
  const facturas = (lista || []).filter(item => String(item?.tipo || "").toUpperCase() === "FACTURA");
  if (!facturas.length) {
    select.innerHTML = '<option value="">Sin comprobantes emitidos</option>';
    return;
  }
  select.innerHTML = '<option value="">Seleccione comprobante</option>' + facturas.map(comp => {
    const numero = comp.numero || formatearNumero(comp.serie, comp.correlativo);
    const label = buildComprobanteLabel(numero, comp.clienteNombre);
    return `<option value="${comp.id}">${esc(label)}</option>`;
  }).join("");
}

function setClearButtonVisible(show) {
  const btn = document.getElementById("notaComprobanteClear");
  if (!btn) return;
  btn.classList.toggle("d-none", !show);
}

function limpiarComprobanteSeleccionado(options = {}) {
  const keepInput = !!options.keepInput;
  const input = document.getElementById("notaComprobanteFiltro");
  const select = document.getElementById("notaComprobanteId");
  const cliente = document.getElementById("notaCliente");
  const fecha = document.getElementById("notaFechaFactura");
  const totalFactura = document.getElementById("notaTotalFactura");
  if (input && !keepInput) input.value = "";
  if (select) select.value = "";
  if (cliente) cliente.value = "";
  if (fecha) fecha.value = "";
  if (totalFactura) totalFactura.value = "";
  document.getElementById("notaSubtotal").textContent = "S/ 0.00";
  document.getElementById("notaIgv").textContent = "S/ 0.00";
  document.getElementById("notaTotal").textContent = "S/ 0.00";
  renderDetalle();
  setClearButtonVisible(false);
  notaState.dropdownItems = filtrarComprobantesLocal("");
  notaState.dropdownIndex = -1;
  renderDropdown(notaState.dropdownItems);
  actualizarEstadoComprobantes(notaState.dropdownItems.length);
  input?.focus();
}

function actualizarEstadoComprobantes(mostrados, errorMsg) {
  const status = document.getElementById("notaComprobanteStatus");
  if (!status) return;
  if (errorMsg) {
    status.textContent = errorMsg;
    return;
  }
  const total = notaState.comprobantes.length;
  if (!total) {
    status.textContent = "No hay comprobantes aceptados.";
    return;
  }
  status.textContent = `Mostrando ${mostrados} de ${total} resultados. Escribe un correlativo para filtrar.`;
}

function filtrarComprobantes() {
  const input = document.getElementById("notaComprobanteFiltro");
  const dropdown = document.getElementById("notaComprobanteDropdown");
  if (!input || !dropdown) return;
  const select = document.getElementById("notaComprobanteId");
  const selectedId = select?.value;
  const raw = input.value || "";
  const digits = normalizarCorrelativoRaw(raw);
  if (raw !== digits) {
    input.value = digits;
  }
  const filtro = normalizarCorrelativoInput(digits);
  if (selectedId) {
    const selected = obtenerComprobanteSeleccionado(selectedId);
    const selectedCorrelativo = normalizarCorrelativoInput(selected?.correlativo);
    if (!filtro || filtro !== selectedCorrelativo) {
      limpiarComprobanteSeleccionado({ keepInput: true });
    }
  }
  const resultados = filtrarComprobantesLocal(filtro);
  notaState.dropdownItems = resultados;
  notaState.dropdownIndex = -1;
  renderDropdown(resultados);
  actualizarEstadoComprobantes(resultados.length);
}

function normalizarCorrelativoRaw(valor) {
  return String(valor || "").replace(/\D/g, "");
}

function normalizarCorrelativoInput(valor) {
  const digits = normalizarCorrelativoRaw(valor);
  if (!digits) return "";
  const parsed = parseInt(digits, 10);
  return Number.isNaN(parsed) ? "" : String(parsed);
}

function filtrarComprobantesLocal(filtro) {
  if (!filtro) return notaState.comprobantes.slice(0, MAX_COMPROBANTES);
  const filtroNum = parseInt(filtro, 10);
  if (Number.isNaN(filtroNum)) return notaState.comprobantes.slice(0, MAX_COMPROBANTES);
  return notaState.comprobantes.filter(comp => Number(comp.correlativo) === filtroNum)
    .slice(0, MAX_COMPROBANTES);
}

function renderDropdown(lista) {
  const dropdown = document.getElementById("notaComprobanteDropdown");
  if (!dropdown) return;
  const facturas = (lista || []).filter(item => String(item?.tipo || "").toUpperCase() === "FACTURA");
  if (!facturas.length) {
    dropdown.innerHTML = '<div class="nota-comprobante-empty">Sin resultados</div>';
    dropdown.classList.remove("d-none");
    return;
  }
  dropdown.innerHTML = facturas.map((item, idx) => {
    const numero = item.numero || formatearNumero(item.serie, item.correlativo);
    const cliente = `${item.clienteDocumento || "-"} / ${item.clienteNombre || "-"}`.trim();
    const active = idx === notaState.dropdownIndex ? " active" : "";
    return `
      <div class="nota-comprobante-item${active}" data-index="${idx}">
        <div>${esc(numero || "-")}</div>
        <small>${esc(cliente)}</small>
      </div>
    `;
  }).join("");
  dropdown.classList.remove("d-none");
  dropdown.querySelectorAll(".nota-comprobante-item").forEach(item => {
    item.addEventListener("click", () => {
      const index = Number(item.dataset.index);
      const selected = facturas[index];
      if (selected) seleccionarComprobante(selected);
    });
  });
}

function ocultarDropdown() {
  const dropdown = document.getElementById("notaComprobanteDropdown");
  if (!dropdown) return;
  dropdown.classList.add("d-none");
  dropdown.innerHTML = "";
  notaState.dropdownIndex = -1;
}

function manejarTeclasComprobante(e) {
  const dropdown = document.getElementById("notaComprobanteDropdown");
  if (!dropdown || dropdown.classList.contains("d-none")) return;
  if (!notaState.dropdownItems.length) return;
  if (e.key === "ArrowDown") {
    e.preventDefault();
    notaState.dropdownIndex = Math.min(notaState.dropdownIndex + 1, notaState.dropdownItems.length - 1);
    renderDropdown(notaState.dropdownItems);
  } else if (e.key === "ArrowUp") {
    e.preventDefault();
    notaState.dropdownIndex = Math.max(notaState.dropdownIndex - 1, 0);
    renderDropdown(notaState.dropdownItems);
  } else if (e.key === "Enter") {
    e.preventDefault();
    const selected = notaState.dropdownItems[notaState.dropdownIndex];
    if (selected) seleccionarComprobante(selected);
  } else if (e.key === "Escape") {
    ocultarDropdown();
  }
}

function seleccionarComprobante(comp) {
  if (String(comp?.tipo || "").toUpperCase() !== "FACTURA") {
    return;
  }
  const input = document.getElementById("notaComprobanteFiltro");
  const select = document.getElementById("notaComprobanteId");
  const correlativo = comp?.correlativo != null ? String(comp.correlativo) : "";
  const numero = comp.numero || formatearNumero(comp.serie, comp.correlativo);
  const label = buildComprobanteLabel(numero, comp.clienteNombre);
  if (input) input.value = correlativo;
  if (select) {
    if (!Array.from(select.options).some(opt => String(opt.value) === String(comp.id))) {
      const option = document.createElement("option");
      option.value = String(comp.id);
      option.textContent = label;
      select.appendChild(option);
    }
    select.value = String(comp.id);
  }
  ocultarDropdown();
  cargarComprobanteParaNotaCredito(comp.id, "typeahead");
}

function buildComprobanteLabel(numero, clienteNombre) {
  const num = numero || "-";
  const cliente = (clienteNombre || "").trim();
  return cliente ? `${num} - ${cliente}` : num;
}

async function actualizarComprobanteInfo(skipRender) {
  const select = document.getElementById("notaComprobanteId");
  const id = select?.value;
  if (!id) {
    setClearButtonVisible(false);
    document.getElementById("notaCliente").value = "";
    document.getElementById("notaFechaFactura").value = "";
    document.getElementById("notaTotalFactura").value = "";
    if (!skipRender) renderDetalle();
    return;
  }
  await cargarComprobanteParaNotaCredito(id, "select");
  setClearButtonVisible(true);
  if (!skipRender) {
    renderDetalle();
  }
}

function obtenerComprobanteSeleccionado(id) {
  if (!id) return null;
  return notaState.comprobantes.find(comp => String(comp.id) === String(id)) || null;
}

async function cargarNota(id) {
  try {
    const resp = await window.http.get(`/api/notas-credito/${id}`);
    renderNota(resp.data || {});
    mostrarFormulario();
  } catch (e) {
    console.error("Error cargando nota", e?.response || e);
    mostrarError(e?.response?.data?.message || "No se pudo cargar la nota");
  }
}

function renderNota(nota) {
  if (!nota) return;
  notaState.modo = nota.modo || resolverModoDerivado(nota.motivoCodigo, nota.detalles || []);
  document.getElementById("notaComprobanteId").value = nota.comprobanteId || "";
  document.getElementById("notaMotivoCodigo").value = nota.motivoCodigo || "";
  document.getElementById("notaMotivoDescripcion").value = nota.motivoDescripcion || "";
  const afectaStock = typeof nota.afectaStock === "boolean"
    ? nota.afectaStock
    : resolverAfectaStockDerivado(nota.motivoCodigo, notaState.modo, nota.detalles || []);
  if (nota.almacenId) {
    document.getElementById("notaAlmacenId").value = nota.almacenId;
  }

  actualizarIndicadores(notaState.modo, afectaStock);
  actualizarAlmacenVisible(nota.motivoCodigo, notaState.modo, afectaStock);
  actualizarDescuentoGlobalVisible(nota.motivoCodigo);
  actualizarComprobanteInfo(true);
  if (esMotivoDescuentoGlobal(nota.motivoCodigo)) {
    const input = document.getElementById("notaDescuentoGlobal");
    const valor = nota.total ?? (nota.detalles && nota.detalles[0]?.precioUnitario) ?? 0;
    if (input) {
      input.value = String(valor ?? "");
    }
  }
  renderDetalle(nota.detalles || []);
  actualizarTotalesDesdeNota(nota);
  if (esMotivoDescuentoGlobal(nota.motivoCodigo)) {
    actualizarTotalesDescuentoGlobal(obtenerMontoDescuentoGlobal(nota.detalles || []));
  } else if (esMotivoDescuentoItem(nota.motivoCodigo)) {
    if (!notaState.viewMode) {
      actualizarTotalesDescuentoItem();
    }
  } else if (esMotivoCorreccionDescripcion(nota.motivoCodigo)) {
    actualizarTotalesCorreccionDescripcion();
  } else if (esMotivoDevolucionItem()) {
    recalcularTotalesDevolucionItem();
    validarDevolucionItem();
  }
  mostrarEstado(nota.estado);

  if (notaState.viewMode || nota.estado !== "BORRADOR") {
    setSoloLectura();
  }
}

function mostrarEstado(estado) {
  const badge = document.getElementById("notaCreditoEstado");
  if (!badge) return;
  if (!estado) {
    badge.classList.add("d-none");
    return;
  }
  badge.textContent = estado;
  badge.classList.remove("d-none");
}

function esMotivoAnulacionCodigo(motivoCodigo) {
  return MOTIVOS_ANULACION_TOTAL.has(String(motivoCodigo || "").trim());
}

function esMotivoCorreccionDescripcion(motivoCodigo) {
  return String(motivoCodigo || "").trim() === MOTIVO_CORRECCION_DESCRIPCION;
}

function esMotivoDescuentoGlobal(motivoCodigo) {
  return String(motivoCodigo || "").trim() === MOTIVO_DESCUENTO_GLOBAL;
}

function esMotivoDescuentoItem(motivoCodigo) {
  const codigo = String(motivoCodigo || "").trim();
  return codigo === MOTIVO_DESCUENTO_ITEM || codigo === MOTIVO_DISMINUCION_VALOR;
}

function esMotivoDevolucionTotal(motivoCodigo) {
  return String(motivoCodigo || "").trim() === MOTIVO_DEVOLUCION_TOTAL;
}

function esMotivoNotificacion(motivoCodigo) {
  return String(motivoCodigo || "").trim() === MOTIVO_NOTIFICACION;
}

function esMotivoDisminucionValor(motivoCodigo) {
  return String(motivoCodigo || "").trim() === MOTIVO_DISMINUCION_VALOR;
}

function actualizarAnulacionAlert(motivoCodigo) {
  const alert = document.getElementById("notaMotivo01Alert");
  if (!alert) return;
  const codigo = String(motivoCodigo || "").trim();
  if (esMotivoAnulacionCodigo(codigo)) {
    if (codigo === "02") {
      alert.textContent = "Motivo 02: Anulación total por error en RUC. No editable. El stock se revertirá al aceptar SUNAT.";
    } else {
      alert.textContent = "Motivo 01: Anulación total. No editable. El stock se revertirá al aceptar SUNAT.";
    }
    alert.classList.remove("d-none");
    return;
  }
  if (esMotivoDevolucionTotal(codigo)) {
    alert.textContent = "Motivo 06: Devolución total. No editable. El stock se revertirá al aceptar SUNAT.";
    alert.classList.remove("d-none");
    return;
  }
  alert.classList.add("d-none");
}

function applyNcAnulacionReadOnly(isAnulacion) {
  const form = document.getElementById("notaCreditoForm");
  if (!form) return;
  const allowIds = new Set([
    "notaComprobanteFiltro",
    "notaComprobanteClear",
    "notaComprobanteRetry",
    "notaComprobanteId",
    "notaMotivoCodigo",
    "notaMotivoDescripcion",
    "notaGuardarBtn",
    "notaEmitirBtn",
    "notaCancelarBtn"
  ]);
  form.querySelectorAll("input, select, textarea, button").forEach(el => {
    if (allowIds.has(el.id)) {
      return;
    }
    if (isAnulacion) {
      if (el.dataset.nc01PrevDisabled == null) {
        el.dataset.nc01PrevDisabled = el.disabled ? "true" : "false";
      }
      el.disabled = true;
      if ("readOnly" in el) {
        if (el.dataset.nc01PrevReadonly == null) {
          el.dataset.nc01PrevReadonly = el.readOnly ? "true" : "false";
        }
        el.readOnly = true;
      }
      return;
    }
    if (el.dataset.nc01PrevDisabled != null) {
      if (el.dataset.nc01PrevDisabled === "false") {
        el.disabled = false;
      }
      delete el.dataset.nc01PrevDisabled;
    }
    if ("readOnly" in el && el.dataset.nc01PrevReadonly != null) {
      el.readOnly = el.dataset.nc01PrevReadonly === "true";
      delete el.dataset.nc01PrevReadonly;
    }
  });
}

function obtenerDetallesDesdeComprobante() {
  const compId = document.getElementById("notaComprobanteId")?.value;
  if (!compId) return [];
  const items = notaState.comprobanteDetalles.get(String(compId)) || [];
  return items.map(item => ({
    productoId: item.productoId ?? null,
    descripcion: (item.descripcion || item.productoNombre || "").trim(),
    cantidad: Number(item.cantidad || 0),
    precioUnitario: Number(item.precioUnitario || 0)
  })).filter(det => det.cantidad > 0);
}

function resolverModoDerivado(motivoCodigo, detalles = []) {
  const codigo = String(motivoCodigo || "").trim();
  if (MOTIVOS_MODO_GLOBAL.has(codigo)) return "GLOBAL";
  if (MOTIVOS_MODO_ITEM.has(codigo)) return "ITEM";
  const tieneProducto = detalles.some(det => det && det.productoId != null);
  return tieneProducto ? "ITEM" : "GLOBAL";
}

function resolverAfectaStockDerivado(motivoCodigo, modo, detalles = []) {
  const codigo = String(motivoCodigo || "").trim();
  if (MOTIVOS_STOCK_BASE.has(codigo)) {
    return true;
  }
  if (codigo === "10" || codigo.toUpperCase() === "OTROS") {
    if (modo === "ITEM" && detalles.some(det => Number(det?.cantidad || 0) > 0)) {
      return true;
    }
  }
  return false;
}

function obtenerModoDerivado(detalles = []) {
  const motivo = document.getElementById("notaMotivoCodigo")?.value;
  return resolverModoDerivado(motivo, detalles);
}

function esMotivoDevolucionItem(detalles = []) {
  const motivo = document.getElementById("notaMotivoCodigo")?.value;
  return motivo === "07" && obtenerModoDerivado(detalles) === "ITEM";
}

function aplicarReglasMotivo(detalles = []) {
  const motivo = document.getElementById("notaMotivoCodigo")?.value;
  const modo = resolverModoDerivado(motivo, detalles);
  const afectaStock = resolverAfectaStockDerivado(motivo, modo, detalles);
  notaState.modo = modo;
  actualizarIndicadores(modo, afectaStock);
  actualizarAlmacenVisible(motivo, modo, afectaStock);
}

function actualizarIndicadores(modo, afectaStock) {
  const modoEl = document.getElementById("notaAplicacionInfo");
  const stockEl = document.getElementById("notaStockInfo");
  if (modoEl) {
    modoEl.textContent = modo === "ITEM" ? "Por ítem" : "Global";
  }
  if (stockEl) {
    stockEl.textContent = afectaStock ? "Sí" : "No";
  }
}

function actualizarAlmacenVisible(motivo, modo, afectaStock) {
  const wrapper = document.getElementById("notaAlmacenWrapper");
  const select = document.getElementById("notaAlmacenId");
  if (!wrapper) return;
  if (!afectaStock) {
    wrapper.classList.add("d-none");
    if (select) select.value = "";
    return;
  }
  if (motivo === "07" && modo === "ITEM") {
    wrapper.classList.add("d-none");
    if (select) select.value = "";
    return;
  }
  if (esMotivoDevolucionTotal(motivo)) {
    wrapper.classList.add("d-none");
    if (select) select.value = "";
    return;
  }
  if (MOTIVOS_ANULACION_TOTAL.has(String(motivo || "").trim())) {
    wrapper.classList.add("d-none");
    if (select) select.value = "";
    return;
  }
  wrapper.classList.remove("d-none");
}

function actualizarDescuentoGlobalVisible(motivo) {
  const wrapper = document.getElementById("notaDescuentoGlobalWrapper");
  const input = document.getElementById("notaDescuentoGlobal");
  if (!wrapper || !input) return;
  const visible = esMotivoDescuentoGlobal(motivo);
  wrapper.classList.toggle("d-none", !visible);
  if (!visible) {
    input.value = "";
  }
}

function renderDetalleAnulacion(detalles = []) {
  const tbody = document.getElementById("notaDetalleBody");
  if (!tbody) return;
  actualizarAnulacionAlert(document.getElementById("notaMotivoCodigo")?.value);
  aplicarReglasMotivo(detalles);
  actualizarHeaderDetalle(false, false);
  const addBtn = document.getElementById("notaAgregarFila");
  if (addBtn) addBtn.disabled = true;

  tbody.innerHTML = "";
  const colCount = 6;
  const source = detalles.length ? detalles : obtenerDetallesDesdeComprobante();
  if (!source.length) {
    tbody.innerHTML = `<tr><td colspan="${colCount}" class="text-center text-muted py-3">Selecciona un comprobante para cargar el detalle.</td></tr>`;
    return;
  }
  source.forEach(det => agregarFilaItem({
    productoId: det.productoId,
    productoNombre: det.productoNombre,
    descripcion: det.descripcion || det.productoNombre || "",
    cantidad: det.cantidad,
    precioUnitario: det.precioUnitario
  }, true, false, true));
}

function renderDetalleDescuentoGlobal(detalles = []) {
  const tbody = document.getElementById("notaDetalleBody");
  if (!tbody) return;
  renderDetalleProductosReferencia(detalles);
  const monto = obtenerMontoDescuentoGlobal(detalles);
  actualizarTotalesDescuentoGlobal(monto);
}

function renderDetalleProductosReferencia(detalles = []) {
  const tbody = document.getElementById("notaDetalleBody");
  if (!tbody) return;
  aplicarReglasMotivo(detalles);
  actualizarHeaderDetalle(false, false);
  const addBtn = document.getElementById("notaAgregarFila");
  if (addBtn) addBtn.disabled = true;
  tbody.innerHTML = "";

  const compId = document.getElementById("notaComprobanteId").value;
  const items = notaState.comprobanteDetalles.get(compId) || [];
  if (!items.length) {
    tbody.innerHTML = `<tr><td colspan="6" class="text-center text-muted py-3">Selecciona un comprobante para cargar el detalle.</td></tr>`;
    return;
  }
  items.forEach(item => agregarFilaReferencia({
    descripcion: item.descripcion || item.productoNombre || "",
    cantidad: Number(item.cantidad || 0),
    precioUnitario: Number(item.precioUnitario || 0),
    total: Number(item.total || 0)
  }));
}

function agregarFilaReferencia(data = {}) {
  const tbody = document.getElementById("notaDetalleBody");
  if (!tbody) return;
  const tr = document.createElement("tr");
  const descripcion = escAttr(data.descripcion || "");
  const cantidad = Number(data.cantidad || 0);
  const precioUnitario = Number(data.precioUnitario || 0);
  const total = Number.isFinite(data.total) ? data.total : calcularImporte(cantidad, precioUnitario);
  tr.innerHTML = `
    <td>
      <input type="text" class="form-control form-control-sm nota-desc-input" value="${descripcion}" readonly disabled>
    </td>
    <td><input type="number" class="form-control form-control-sm nota-row-input" value="${cantidad}" readonly disabled></td>
    <td><input type="number" class="form-control form-control-sm nota-row-input" value="${precioUnitario}" readonly disabled></td>
    <td class="nota-descuento-col d-none"></td>
    <td><input type="text" class="form-control form-control-sm nota-row-input" value="${formatearMonto(total)}" readonly disabled></td>
    <td class="text-center">
      <button type="button" class="btn btn-sm btn-outline-danger" disabled>X</button>
    </td>
  `;
  tbody.appendChild(tr);
}

function renderDetalleDescuentoItem(detalles = []) {
  const tbody = document.getElementById("notaDetalleBody");
  if (!tbody) return;
  const viewMode = notaState.viewMode;
  aplicarReglasMotivo(detalles);
  actualizarHeaderDetalle(false, true);
  const addBtn = document.getElementById("notaAgregarFila");
  if (addBtn) addBtn.disabled = true;

  const compId = document.getElementById("notaComprobanteId").value;
  const items = notaState.comprobanteDetalles.get(compId) || [];
  const colCount = 6;
  if (!items.length) {
    tbody.innerHTML = `<tr><td colspan="${colCount}" class="text-center text-muted py-3">Selecciona un comprobante para cargar el detalle.</td></tr>`;
    actualizarTotalesDescuentoItem();
    return;
  }
  const notasPorProducto = new Map();
  detalles.forEach(det => {
    if (det?.productoId == null) return;
    const key = String(det.productoId);
    const lista = notasPorProducto.get(key) || [];
    lista.push(det);
    notasPorProducto.set(key, lista);
  });
  const indexPorProducto = new Map();
  tbody.innerHTML = "";
  items.forEach(item => {
    const productoId = item.productoId ?? null;
    const cantidadOriginal = Number(item.cantidad || 0);
    const precioUnitarioOriginal = Number(item.precioUnitario || 0);
    const totalOriginal = Number(item.total != null ? item.total : (calcularImporte(cantidadOriginal, precioUnitarioOriginal) || 0));
    let descuentoInicial = 0;
    if (productoId != null) {
      const key = String(productoId);
      const lista = notasPorProducto.get(key) || [];
      const idx = indexPorProducto.get(key) || 0;
      const detNota = lista[idx];
      if (detNota) {
        indexPorProducto.set(key, idx + 1);
        if (viewMode) {
          const totalPersistido = Number(detNota.totalItem ?? detNota.total ?? 0);
          if (Number.isFinite(totalPersistido) && totalPersistido > 0) {
            descuentoInicial = Number(totalPersistido.toFixed(2));
          } else {
            descuentoInicial = 0;
          }
        } else {
          const totalNota = Number(detNota.total || 0);
          if (Number.isFinite(totalNota) && totalNota > 0) {
            descuentoInicial = Number(totalNota.toFixed(2));
          } else {
            const subtotalNota = Number(detNota.precioUnitario || 0) * Number(detNota.cantidad || 0);
            descuentoInicial = Math.max(0, Number((subtotalNota * (1 + IGV_RATE)).toFixed(2)));
          }
        }
      }
    }
    const tr = document.createElement("tr");
    tr.dataset.productoId = productoId != null ? String(productoId) : "";
    tr.dataset.totalOriginal = String(totalOriginal);
    tr.dataset.cantidadOriginal = String(cantidadOriginal);
    tr.innerHTML = `
      <td>
        <input type="text" class="form-control form-control-sm nota-desc-input" value="${escAttr(item.descripcion || item.productoNombre || "")}" readonly>
      </td>
      <td><input type="number" class="form-control form-control-sm nota-row-input" value="${cantidadOriginal}" readonly></td>
      <td><input type="number" class="form-control form-control-sm nota-row-input" value="${precioUnitarioOriginal}" readonly></td>
      <td class="nota-descuento-col">
        <input type="number" class="form-control form-control-sm nota-descuento-input" min="0" step="0.01" value="${descuentoInicial}">
        <div class="nota-row-error text-danger small mt-1 d-none"></div>
      </td>
      <td>
        <input type="text" class="form-control form-control-sm nota-row-input nota-total-input" readonly>
        <div class="text-muted small mt-1">Original: ${formatearMonto(totalOriginal)}</div>
      </td>
      <td class="text-center">
        <button type="button" class="btn btn-sm btn-outline-danger" disabled>X</button>
      </td>
    `;
    const descuentoInput = tr.querySelector(".nota-descuento-input");
    if (viewMode) {
      if (descuentoInput) {
        descuentoInput.value = Number.isFinite(descuentoInicial) ? descuentoInicial.toFixed(2) : "0.00";
      }
      const totalInput = tr.querySelector(".nota-total-input");
      if (totalInput) {
        totalInput.value = formatearMonto(descuentoInicial);
      }
    } else if (descuentoInput) {
      descuentoInput.addEventListener("input", () => {
        actualizarTotalesDescuentoItem();
      });
    }
    tbody.appendChild(tr);
  });
  if (!viewMode) {
    actualizarTotalesDescuentoItem();
  }
}

function renderDetalleNotificacion(detalles = []) {
  renderDetalleProductosReferencia(detalles);
  actualizarTotalesCorreccionDescripcion();
}

function resolveDescripcionNotificacion(detalles = []) {
  if (Array.isArray(detalles) && detalles.length) {
    const descripcion = String(detalles[0]?.descripcion || "").trim();
    if (descripcion) {
      return descripcion;
    }
  }
  const motivoDescripcion = String(document.getElementById("notaMotivoDescripcion")?.value || "").trim();
  if (motivoDescripcion) {
    return motivoDescripcion;
  }
  return "NOTIFICACION";
}

function agregarFilaNotificacion(descripcion) {
  const tbody = document.getElementById("notaDetalleBody");
  if (!tbody) return;
  const tr = document.createElement("tr");
  tr.innerHTML = `
    <td>
      <input type="text" class="form-control form-control-sm nota-desc-input" value="${escAttr(descripcion)}" readonly>
    </td>
    <td><input type="number" class="form-control form-control-sm nota-row-input" value="1" readonly></td>
    <td><input type="number" class="form-control form-control-sm nota-row-input" value="0" readonly></td>
    <td class="nota-descuento-col d-none"></td>
    <td><input type="text" class="form-control form-control-sm nota-row-input" value="${formatearMonto(0)}" readonly></td>
    <td class="text-center"><button type="button" class="btn btn-sm btn-outline-danger" disabled>X</button></td>
  `;
  tbody.appendChild(tr);
}

function renderDetalle(detalles = []) {
  const tbody = document.getElementById("notaDetalleBody");
  if (!tbody) return;
  tbody.innerHTML = "";

  const motivo = document.getElementById("notaMotivoCodigo")?.value;
  const esCorreccionDescripcion = esMotivoCorreccionDescripcion(motivo);
  const esDescuentoGlobal = esMotivoDescuentoGlobal(motivo);
  const esDescuentoItem = esMotivoDescuentoItem(motivo);
  actualizarDescuentoGlobalVisible(motivo);
  if (esMotivoAnulacionCodigo(motivo)) {
    renderDetalleAnulacion(detalles);
    applyNcAnulacionReadOnly(true);
    return;
  }
  if (esMotivoDevolucionTotal(motivo)) {
    renderDetalleAnulacion(detalles);
    applyNcAnulacionReadOnly(true);
    return;
  }
  if (esMotivoNotificacion(motivo)) {
    actualizarAnulacionAlert(motivo);
    applyNcAnulacionReadOnly(false);
    renderDetalleNotificacion(detalles);
    return;
  }
  actualizarAnulacionAlert(motivo);
  applyNcAnulacionReadOnly(false);
  if (esDescuentoGlobal) {
    renderDetalleDescuentoGlobal(detalles);
    return;
  }
  if (esDescuentoItem) {
    renderDetalleDescuentoItem(detalles);
    return;
  }
  aplicarReglasMotivo(detalles);
  const modo = notaState.modo;
  const esDevolucionItem = esMotivoDevolucionItem(detalles);
  actualizarHeaderDetalle(esDevolucionItem, false);

  const addBtn = document.getElementById("notaAgregarFila");
  if (addBtn) addBtn.disabled = modo === "ITEM";
  const colCount = esDevolucionItem ? 8 : 6;

  if (modo === "GLOBAL") {
    tbody.innerHTML = `<tr><td colspan="${colCount}" class="text-center text-muted py-3">Modo global: no se edita por ítem.</td></tr>`;
    if (!detalles.length) {
      agregarFilaGlobal();
    } else {
      detalles.forEach(det => agregarFilaGlobal(det));
    }
    return;
  }

  const compId = document.getElementById("notaComprobanteId").value;
  const items = notaState.comprobanteDetalles.get(compId) || [];
  if (!items.length && !detalles.length) {
    if (esCorreccionDescripcion) {
      tbody.innerHTML = `<tr><td colspan="${colCount}" class="text-center text-muted py-3">Selecciona un comprobante para cargar el detalle.</td></tr>`;
      actualizarTotalesCorreccionDescripcion();
      return;
    }
    if (esDevolucionItem) {
      tbody.innerHTML = `<tr><td colspan="${colCount}" class="text-center text-muted py-3">Selecciona un comprobante para cargar el detalle.</td></tr>`;
      recalcularTotalesDevolucionItem();
      validarDevolucionItem();
      return;
    }
    agregarFilaGlobal();
    return;
  }
  const originalByProducto = new Map();
  const precioByProducto = new Map();
  const descripcionByProducto = new Map();
  const igvPorcentajeByProducto = new Map();
  const precioIncluyeIgvByProducto = new Map();
  items.forEach(item => {
    if (item.productoId != null) {
      originalByProducto.set(String(item.productoId), item.cantidad);
      if (item.precioUnitario != null) {
        precioByProducto.set(String(item.productoId), item.precioUnitario);
      }
      if (item.igvPorcentaje != null) {
        igvPorcentajeByProducto.set(String(item.productoId), item.igvPorcentaje);
      }
      if (item.precioIncluyeIgv != null) {
        precioIncluyeIgvByProducto.set(String(item.productoId), item.precioIncluyeIgv);
      }
      descripcionByProducto.set(String(item.productoId), item.productoNombre || "");
    }
  });
  let source;
  if (esCorreccionDescripcion) {
    if (!items.length) {
      source = detalles.map(det => ({
        productoId: det.productoId,
        productoNombre: det.productoNombre,
        descripcion: det.descripcion || det.productoNombre || "",
        descripcionOriginal: det.productoNombre || "",
        cantidadOriginal: det.cantidad,
        stockReducir: 0,
        cantidad: det.cantidad,
        precioUnitario: det.precioUnitario ?? 0
      }));
    } else {
      const cambiosPorProducto = new Map();
      detalles.forEach(det => {
        if (det?.productoId != null && det.descripcion != null) {
          cambiosPorProducto.set(String(det.productoId), det.descripcion);
        }
      });
      source = items.map(item => ({
        productoId: item.productoId,
        productoNombre: item.productoNombre,
        descripcion: cambiosPorProducto.get(String(item.productoId)) ?? item.productoNombre ?? "",
        descripcionOriginal: item.productoNombre || "",
        cantidadOriginal: item.cantidad,
        stockReducir: 0,
        cantidad: item.cantidad,
        precioUnitario: item.precioUnitario
      }));
    }
  } else {
    source = detalles.length
      ? detalles.map(det => ({
        productoId: det.productoId,
        productoNombre: det.productoNombre,
        descripcion: det.descripcion || det.productoNombre || "",
        descripcionOriginal: descripcionByProducto.get(String(det.productoId)) ?? det.productoNombre ?? "",
        cantidadOriginal: originalByProducto.get(String(det.productoId)) ?? det.cantidad,
        stockReducir: det.cantidad,
        cantidad: det.cantidad,
        precioUnitario: det.precioUnitario ?? precioByProducto.get(String(det.productoId)) ?? 0,
        igvPorcentaje: det.igvPorcentaje ?? igvPorcentajeByProducto.get(String(det.productoId)),
        precioIncluyeIgv: det.precioIncluyeIgv ?? precioIncluyeIgvByProducto.get(String(det.productoId))
      }))
      : items.map(item => ({
        productoId: item.productoId,
        productoNombre: item.productoNombre,
        descripcion: item.productoNombre || "",
        descripcionOriginal: item.productoNombre || "",
        cantidadOriginal: item.cantidad,
        stockReducir: 0,
        cantidad: item.cantidad,
        precioUnitario: item.precioUnitario,
        igvPorcentaje: item.igvPorcentaje,
        precioIncluyeIgv: item.precioIncluyeIgv
      }));
  }
  source.forEach(det => agregarFilaItem(det, modo === "ITEM", esDevolucionItem, false, esCorreccionDescripcion));
  if (esDevolucionItem) {
    recalcularTotalesDevolucionItem();
  }
  validarDevolucionItem();
  if (esCorreccionDescripcion) {
    actualizarTotalesCorreccionDescripcion();
  }
}

function agregarFilaItem(data = {}, disableRemove, esDevolucionItem, readOnly, soloDescripcion) {
  const tbody = document.getElementById("notaDetalleBody");
  if (!tbody) return;
  const tr = document.createElement("tr");
  tr.dataset.productoId = data.productoId || "";
  const descripcion = escAttr(data.descripcion || data.productoNombre || "");
  const descripcionOriginal = String(data.descripcionOriginal || data.productoNombre || data.descripcion || "").trim();
  const cantidadOriginal = Number(data.cantidadOriginal ?? data.cantidad ?? 0);
  const stockReducir = Number(data.stockReducir ?? 0);
  const precioUnitario = Number(data.precioUnitario ?? 0);
  const igvPorcentaje = Number(data.igvPorcentaje);
  const precioIncluyeIgv = data.precioIncluyeIgv === true || data.precioIncluyeIgv === "true";
  const readOnlyAttr = readOnly ? "readonly disabled" : "";
  const numericReadOnlyAttr = (readOnly || soloDescripcion) ? "readonly disabled" : "";
  const removeDisabled = disableRemove || readOnly;
  tr.dataset.originalQty = String(cantidadOriginal);
  tr.dataset.precioUnitario = String(precioUnitario);
  tr.dataset.originalDescripcion = descripcionOriginal;
  tr.dataset.igvPorcentaje = Number.isFinite(igvPorcentaje) ? String(igvPorcentaje) : "";
  tr.dataset.precioIncluyeIgv = precioIncluyeIgv ? "true" : "false";

  if (esDevolucionItem) {
    tr.innerHTML = `
      <td>
        <input type="text" class="form-control form-control-sm nota-desc-input" value="${descripcion}" readonly>
      </td>
      <td><input type="number" class="form-control form-control-sm nota-row-input" min="0" value="${cantidadOriginal}" readonly></td>
      <td class="nota-stock-reducir-col">
        <input type="number" class="form-control form-control-sm nota-stock-reducir-input" min="0" max="${cantidadOriginal}" step="1" value="${stockReducir}" ${readOnlyAttr}>
        <div class="nota-row-error text-danger small mt-1 d-none"></div>
      </td>
      <td class="nota-resultado-col">
        <input type="number" class="form-control form-control-sm nota-result-qty-input" readonly>
      </td>
      <td><input type="number" class="form-control form-control-sm nota-row-input" value="${precioUnitario}" readonly></td>
      <td class="nota-descuento-col d-none"></td>
      <td>
        <input type="text" class="form-control form-control-sm nota-row-input nota-total-input" readonly>
        <div class="nota-igv-hint text-muted small mt-1"></div>
      </td>
      <td class="text-center">
        <button type="button" class="btn btn-sm btn-outline-danger" disabled>X</button>
      </td>
    `;
    const stockInput = tr.querySelector(".nota-stock-reducir-input");
    const totalInput = tr.querySelector(".nota-total-input");
    const resultInput = tr.querySelector(".nota-result-qty-input");
    const igvHint = tr.querySelector(".nota-igv-hint");
    const onChange = () => {
      const cantidadDevuelta = parseInt(stockInput.value || "0", 10);
      if (resultInput) {
        resultInput.value = String(cantidadOriginal - (Number.isFinite(cantidadDevuelta) ? cantidadDevuelta : 0));
      }
      const linea = calcularLineaDevolucionItem(
        cantidadDevuelta,
        precioUnitario,
        resolverIgvPorcentaje(tr),
        resolverPrecioIncluyeIgv(tr)
      );
      totalInput.value = formatearMonto(linea.totalMostrar);
      if (igvHint) {
        igvHint.textContent = linea.igvPorcentaje > 0 && linea.incluyeIgv ? "Con IGV" : "Sin IGV";
      }
      validarDevolucionItem();
      recalcularTotalesDevolucionItem();
    };
    stockInput.addEventListener("input", onChange);
    tbody.appendChild(tr);
    onChange();
    return;
  }

  tr.innerHTML = `
    <td>
      <input type="text" class="form-control form-control-sm nota-desc-input" value="${descripcion}" placeholder="Descripción" ${readOnlyAttr}>
    </td>
    <td><input type="number" class="form-control form-control-sm nota-row-input" min="1" value="${data.cantidad || 1}" ${numericReadOnlyAttr}></td>
    <td><input type="number" class="form-control form-control-sm nota-row-input" value="${precioUnitario}" ${numericReadOnlyAttr}></td>
    <td class="nota-descuento-col d-none"></td>
    <td><input type="text" class="form-control form-control-sm nota-row-input" readonly></td>
    <td class="text-center">
      <button type="button" class="btn btn-sm btn-outline-danger" ${removeDisabled ? "disabled" : ""}>X</button>
    </td>
  `;
  const [descInput, cantidadInput, precioInput, totalInput] = tr.querySelectorAll("input");
  const removeBtn = tr.querySelector("button");
  const onChange = () => {
    if (soloDescripcion) {
      totalInput.value = formatearMonto(0);
      return;
    }
    totalInput.value = formatearMonto(calcularImporte(cantidadInput.value, precioInput.value));
  };
  descInput.addEventListener("input", onChange);
  if (!soloDescripcion) {
    cantidadInput.addEventListener("input", onChange);
    precioInput.addEventListener("input", onChange);
  }
  if (!removeDisabled) {
    removeBtn.addEventListener("click", () => {
      tr.remove();
    });
  }
  tbody.appendChild(tr);
  onChange();
}

function agregarFilaGlobal(data = {}) {
  const tbody = document.getElementById("notaDetalleBody");
  if (!tbody) return;
  const tr = document.createElement("tr");
  tr.dataset.productoId = data.productoId || "";
  tr.innerHTML = `
    <td>
      <input type="text" class="form-control form-control-sm nota-desc-input" value="${escAttr(data.descripcion || "")}" placeholder="Descripción">
    </td>
    <td><input type="number" class="form-control form-control-sm nota-row-input" min="1" value="${data.cantidad || 1}"></td>
    <td><input type="number" class="form-control form-control-sm nota-row-input" value="${data.precioUnitario || 0}"></td>
    <td class="nota-descuento-col d-none"></td>
    <td><input type="text" class="form-control form-control-sm nota-row-input" readonly></td>
    <td class="text-center"><button type="button" class="btn btn-sm btn-outline-danger">X</button></td>
  `;
  const [descInput, cantidadInput, precioInput, totalInput] = tr.querySelectorAll("input");
  const removeBtn = tr.querySelector("button");
  const onChange = () => {
    totalInput.value = formatearMonto(calcularImporte(cantidadInput.value, precioInput.value));
  };
  descInput.addEventListener("input", onChange);
  cantidadInput.addEventListener("input", onChange);
  precioInput.addEventListener("input", onChange);
  removeBtn.addEventListener("click", () => {
    tr.remove();
  });
  tbody.appendChild(tr);
  onChange();
}


function actualizarTotalesDesdeNota(nota) {
  if (!nota) return;
  document.getElementById("notaSubtotal").textContent = formatearMonto(nota.subtotal);
  document.getElementById("notaIgv").textContent = formatearMonto(nota.igv);
  document.getElementById("notaTotal").textContent = formatearMonto(nota.total);
}

function actualizarTotalesCorreccionDescripcion() {
  document.getElementById("notaSubtotal").textContent = formatearMonto(0);
  document.getElementById("notaIgv").textContent = formatearMonto(0);
  document.getElementById("notaTotal").textContent = formatearMonto(0);
}

function obtenerMontoDescuentoGlobal(detalles = []) {
  const input = document.getElementById("notaDescuentoGlobal");
  const valorInput = input ? Number(input.value || 0) : 0;
  if (Number.isFinite(valorInput) && valorInput > 0) {
    return valorInput;
  }
  if (detalles && detalles.length) {
    const detalle = detalles[0] || {};
    const fallback = Number(detalle.precioUnitario ?? detalle.total ?? 0);
    if (Number.isFinite(fallback) && fallback > 0) {
      if (input) input.value = String(fallback);
      return fallback;
    }
  }
  return 0;
}

function actualizarTotalesDescuentoGlobal(monto) {
  const total = Number(monto || 0);
  if (!Number.isFinite(total) || total <= 0) {
    actualizarTotalesCorreccionDescripcion();
    return;
  }
  const subtotal = total / (1 + IGV_RATE);
  const subtotalRound = Number(subtotal.toFixed(2));
  const igv = total - subtotalRound;
  const igvRound = Number(igv.toFixed(2));
  document.getElementById("notaSubtotal").textContent = formatearMonto(subtotalRound);
  document.getElementById("notaIgv").textContent = formatearMonto(igvRound);
  document.getElementById("notaTotal").textContent = formatearMonto(total);
}

function actualizarTotalesDescuentoItem() {
  const motivo = document.getElementById("notaMotivoCodigo")?.value;
  const etiqueta = esMotivoDisminucionValor(motivo) ? "Disminucion" : "Descuento";
  let subtotal = 0;
  let igv = 0;
  let total = 0;
  let valido = true;
  let tieneDescuento = false;
  Array.from(document.querySelectorAll("#notaDetalleBody tr")).forEach(row => {
    const totalOriginal = Number(row.dataset.totalOriginal || 0);
    const descuentoInput = row.querySelector(".nota-descuento-input");
    const totalInput = row.querySelector(".nota-total-input");
    const error = row.querySelector(".nota-row-error");
    let descuento = Number(descuentoInput?.value || 0);
    let errorMsg = "";
    if (!Number.isFinite(descuento) || descuento < 0) {
      errorMsg = `${etiqueta} invalida`;
      descuento = 0;
      valido = false;
    } else if (Number.isFinite(totalOriginal) && descuento - totalOriginal > 0.01) {
      errorMsg = `${etiqueta} supera el total`;
      valido = false;
      descuento = 0;
    }
    if (descuento > 0) {
      tieneDescuento = true;
    }
    const totalDescuento = Math.max(0, descuento);
    const subtotalLinea = totalDescuento / (1 + IGV_RATE);
    const subtotalRound = Number(subtotalLinea.toFixed(2));
    const igvLinea = Number((totalDescuento - subtotalRound).toFixed(2));
    subtotal += subtotalRound;
    igv += igvLinea;
    total += totalDescuento;
    if (totalInput) {
      totalInput.value = formatearMonto(totalDescuento);
    }
    if (error) {
      if (errorMsg) {
        error.textContent = errorMsg;
        error.classList.remove("d-none");
      } else {
        error.textContent = "";
        error.classList.add("d-none");
      }
    }
    if (descuentoInput) {
      descuentoInput.classList.toggle("is-invalid", Boolean(errorMsg));
    }
  });
  document.getElementById("notaSubtotal").textContent = formatearMonto(subtotal);
  document.getElementById("notaIgv").textContent = formatearMonto(igv);
  document.getElementById("notaTotal").textContent = formatearMonto(total);
  const emitirBtn = document.getElementById("notaEmitirBtn");
  if (emitirBtn) {
    emitirBtn.disabled = !valido || !tieneDescuento;
  }
  return { valido, tieneDescuento };
}

function actualizarHeaderDetalle(esDevolucionItem, esDescuentoItem = false) {
  document.querySelectorAll(".nota-stock-reducir-col").forEach(col => {
    col.classList.toggle("d-none", !esDevolucionItem);
  });
  document.querySelectorAll(".nota-resultado-col").forEach(col => {
    col.classList.toggle("d-none", !esDevolucionItem);
  });
  document.querySelectorAll(".nota-descuento-col").forEach(col => {
    col.classList.toggle("d-none", !esDescuentoItem);
  });
  const cantidadHeader = document.getElementById("notaCantidadHeader");
  if (cantidadHeader) {
    cantidadHeader.textContent = esDevolucionItem ? "Cantidad original" : "Cantidad";
  }
  const stockHeader = document.getElementById("notaStockReducirHeader");
  if (stockHeader) {
    stockHeader.textContent = esDevolucionItem ? "Cantidad devuelta" : "Stock a reducir";
  }
  const descuentoHeader = document.getElementById("notaDescuentoHeader");
  if (descuentoHeader) {
    const motivo = document.getElementById("notaMotivoCodigo")?.value;
    const etiqueta = esMotivoDisminucionValor(motivo) ? "Disminucion" : "Descuento";
    descuentoHeader.textContent = `${etiqueta} (con IGV)`;
  }
  const totalHeader = document.getElementById("notaTotalHeader");
  if (totalHeader) {
    const motivo = document.getElementById("notaMotivoCodigo")?.value;
    const etiqueta = esMotivoDisminucionValor(motivo) ? "Total disminucion" : "Total descontado";
    totalHeader.textContent = esDevolucionItem ? "Importe devuelto" : (esDescuentoItem ? etiqueta : "Total");
  }
}

function resolverPrecioIncluyeIgv(row) {
  if (!row) return false;
  const raw = row.dataset.precioIncluyeIgv;
  return raw === "true";
}

function resolverIgvPorcentaje(row) {
  if (!row) return IGV_RATE * 100;
  const raw = Number(row.dataset.igvPorcentaje);
  if (Number.isFinite(raw)) return raw;
  return IGV_RATE * 100;
}

function calcularLineaDevolucionItem(cantidad, precioUnitario, igvPorcentaje, incluyeIgv) {
  const qty = Number(cantidad || 0);
  const precio = Number(precioUnitario || 0);
  if (!Number.isFinite(qty) || qty <= 0 || !Number.isFinite(precio)) {
    return { subtotal: 0, igv: 0, total: 0, totalMostrar: 0, incluyeIgv, igvPorcentaje: 0 };
  }
  const pct = Number.isFinite(igvPorcentaje) ? igvPorcentaje : (IGV_RATE * 100);
  const base = qty * precio;
  let subtotal;
  let igv;
  let total;
  if (incluyeIgv && pct > 0) {
    const factor = 1 + (pct / 100);
    subtotal = Number((base / factor).toFixed(2));
    igv = Number((base - subtotal).toFixed(2));
    total = Number(base.toFixed(2));
  } else {
    subtotal = Number(base.toFixed(2));
    igv = pct > 0 ? Number(((subtotal * pct) / 100).toFixed(2)) : 0;
    total = Number((subtotal + igv).toFixed(2));
  }
  const totalMostrar = incluyeIgv ? total : subtotal;
  return { subtotal, igv, total, totalMostrar, incluyeIgv, igvPorcentaje: pct };
}

function recalcularTotalesDevolucionItem() {
  if (!esMotivoDevolucionItem()) return;
  let subtotal = 0;
  let igv = 0;
  let total = 0;
  Array.from(document.querySelectorAll("#notaDetalleBody tr")).forEach(row => {
    const stockInput = row.querySelector(".nota-stock-reducir-input");
    if (!stockInput) return;
    const cantidad = parseInt(stockInput.value || "0", 10);
    const precioUnitario = parseFloat(row.dataset.precioUnitario || "0");
    if (!Number.isFinite(cantidad) || cantidad <= 0) return;
    if (!Number.isFinite(precioUnitario)) return;
    const linea = calcularLineaDevolucionItem(
      cantidad,
      precioUnitario,
      resolverIgvPorcentaje(row),
      resolverPrecioIncluyeIgv(row)
    );
    subtotal += linea.subtotal;
    igv += linea.igv;
    total += linea.total;
  });
  document.getElementById("notaSubtotal").textContent = formatearMonto(subtotal);
  document.getElementById("notaIgv").textContent = formatearMonto(igv);
  document.getElementById("notaTotal").textContent = formatearMonto(total);
}

function validarDevolucionItem() {
  const emitirBtn = document.getElementById("notaEmitirBtn");
  if (!emitirBtn) return;
  if (!esMotivoDevolucionItem()) {
    emitirBtn.disabled = false;
    document.querySelectorAll(".nota-stock-reducir-input").forEach(input => {
      input.classList.remove("is-invalid");
      const error = input.closest("td")?.querySelector(".nota-row-error");
      if (error) {
        error.textContent = "";
        error.classList.add("d-none");
      }
    });
    return;
  }

  let valido = true;
  let tieneCantidad = false;
  Array.from(document.querySelectorAll("#notaDetalleBody tr")).forEach(row => {
    const stockInput = row.querySelector(".nota-stock-reducir-input");
    if (!stockInput) return;
    const original = parseInt(row.dataset.originalQty || "0", 10);
    const valorRaw = stockInput.value === "" ? "0" : stockInput.value;
    const cantidad = Number(valorRaw);
    let errorMsg = "";
    if (!Number.isFinite(cantidad) || cantidad < 0) {
      errorMsg = "Debe ser un entero mayor o igual a 0.";
    } else if (!Number.isInteger(cantidad)) {
      errorMsg = "Debe ser un entero.";
    } else if (cantidad > original) {
      errorMsg = `Máximo ${original}.`;
    }
    if (cantidad > 0) {
      tieneCantidad = true;
    }
    stockInput.classList.toggle("is-invalid", Boolean(errorMsg));
    const error = stockInput.closest("td")?.querySelector(".nota-row-error");
    if (error) {
      if (errorMsg) {
        error.textContent = errorMsg;
        error.classList.remove("d-none");
      } else {
        error.textContent = "";
        error.classList.add("d-none");
      }
    }
    if (errorMsg) {
      valido = false;
    }
  });
  emitirBtn.disabled = !valido || !tieneCantidad;
}

function obtenerDetallesDesdeTabla() {
  const esDevolucionItem = esMotivoDevolucionItem();
  const esCorreccionDescripcion = esMotivoCorreccionDescripcion(document.getElementById("notaMotivoCodigo")?.value);
  const esDescuentoItem = esMotivoDescuentoItem(document.getElementById("notaMotivoCodigo")?.value);
  return Array.from(document.querySelectorAll("#notaDetalleBody tr")).map(row => {
    if (esDevolucionItem) {
      const descripcion = row.querySelector(".nota-desc-input")?.value || "";
      const stockInput = row.querySelector(".nota-stock-reducir-input");
      const cantidad = parseInt(stockInput?.value || "0", 10);
      const precioUnitario = parseFloat(row.dataset.precioUnitario || "0");
      const productoId = row.dataset.productoId ? Number(row.dataset.productoId) : null;
      const importe = calcularImporte(cantidad, precioUnitario);
      return { productoId, descripcion, cantidad, precioUnitario, importe };
    }
    if (esDescuentoItem) {
      const descripcion = row.querySelector(".nota-desc-input")?.value || "";
      const descuentoInput = row.querySelector(".nota-descuento-input");
      const descuento = parseFloat(descuentoInput?.value || "0");
      const productoId = row.dataset.productoId ? Number(row.dataset.productoId) : null;
      const cantidad = parseInt(row.dataset.cantidadOriginal || "0", 10);
      return { productoId, descripcion, cantidad, precioUnitario: descuento };
    }
    const inputs = row.querySelectorAll("input");
    const descripcion = inputs[0].value || "";
    const cantidad = parseInt(inputs[1].value || "0", 10);
    const precioUnitario = parseFloat(inputs[2].value || "0");
    const productoId = row.dataset.productoId ? Number(row.dataset.productoId) : null;
    const descripcionOriginal = String(row.dataset.originalDescripcion || "");
    const importe = calcularImporte(cantidad, precioUnitario);
    return { productoId, descripcion, cantidad, precioUnitario, importe, descripcionOriginal };
  }).filter(det => {
    if (esCorreccionDescripcion) {
      const nueva = String(det.descripcion || "").trim();
      const original = String(det.descripcionOriginal || "").trim();
      if (!nueva) return false;
      return nueva.toLowerCase() !== original.toLowerCase();
    }
    if (esDescuentoItem) {
      return Number(det.precioUnitario || 0) > 0;
    }
    return det.cantidad > 0;
  });
}

function calcularImporte(cantidad, precioUnitario) {
  const qty = Number(cantidad || 0);
  const precio = Number(precioUnitario || 0);
  if (!qty || !precio) return 0;
  return qty * precio;
}

async function guardarNota(emitir) {
  const comprobanteId = Number(document.getElementById("notaComprobanteId").value || 0);
  if (!comprobanteId) {
    toastError("Selecciona un comprobante afectado");
    return;
  }
  const motivoCodigo = document.getElementById("notaMotivoCodigo").value;
  if (!motivoCodigo) {
    toastError("Selecciona el motivo SUNAT");
    return;
  }
  const esCorreccionDescripcion = esMotivoCorreccionDescripcion(motivoCodigo);
  const esDescuentoGlobal = esMotivoDescuentoGlobal(motivoCodigo);
  const esDescuentoItem = esMotivoDescuentoItem(motivoCodigo);
  const esDevolucionTotal = esMotivoDevolucionTotal(motivoCodigo);
  const esNotificacion = esMotivoNotificacion(motivoCodigo);
  const motivoDescripcion = document.getElementById("notaMotivoDescripcion").value.trim();
  if (!motivoDescripcion) {
    toastError("Ingresa la descripción del motivo");
    return;
  }
  if (esNotificacion && motivoDescripcion.length > MAX_NOTIFICACION_LEN) {
    toastError(`El mensaje de notificacion supera ${MAX_NOTIFICACION_LEN} caracteres`);
    return;
  }
  if (emitir && esMotivoDevolucionItem()) {
    validarDevolucionItem();
    if (document.getElementById("notaEmitirBtn")?.disabled) {
      toastError("Revisa las cantidades a devolver antes de emitir la nota");
      return;
    }
  }
  if (esDescuentoItem) {
    const resumen = actualizarTotalesDescuentoItem();
    if (!resumen.valido) {
      const etiqueta = esMotivoDisminucionValor(motivoCodigo) ? "disminuciones" : "descuentos";
      toastError(`Revisa los ${etiqueta} por item antes de guardar la nota`);
      return;
    }
    if (!resumen.tieneDescuento) {
      const etiqueta = esMotivoDisminucionValor(motivoCodigo) ? "disminucion de valor" : "descuento";
      toastError(`Debe ingresar al menos una ${etiqueta} por item.`);
      return;
    }
  }
  const esAnulacion = esMotivoAnulacionCodigo(motivoCodigo);
  let detalles;
  if (esNotificacion) {
    detalles = [{
      productoId: null,
      descripcion: motivoDescripcion,
      cantidad: 1,
      precioUnitario: 0
    }];
  } else if (esDescuentoGlobal) {
    const monto = obtenerMontoDescuentoGlobal();
    if (!Number.isFinite(monto) || monto <= 0) {
      toastError("Ingresa un monto de descuento válido.");
      return;
    }
    const totalFactura = parseMonto(document.getElementById("notaTotalFactura")?.value || "");
    if (Number.isFinite(totalFactura) && monto - totalFactura > 0.01) {
      toastError("El descuento no puede superar el total del comprobante.");
      return;
    }
    detalles = [{
      productoId: null,
      descripcion: "DESCUENTO GLOBAL",
      cantidad: 1,
      precioUnitario: monto
    }];
  } else {
    detalles = (esAnulacion || esDevolucionTotal)
      ? obtenerDetallesDesdeComprobante()
      : obtenerDetallesDesdeTabla();
  }
  if (!detalles.length) {
    if (esAnulacion) {
      toastError("Selecciona un comprobante con detalle para la anulación total");
    } else if (esDevolucionTotal) {
      toastError("Selecciona un comprobante con detalle para la devolución total");
    } else if (esCorreccionDescripcion) {
      toastError("Debe modificar al menos una descripción.");
    } else if (esDescuentoItem) {
      toastError("Debe ingresar al menos un descuento por ítem.");
    } else if (esNotificacion) {
      toastError("Debe ingresar el mensaje de notificacion.");
    } else {
      toastError("Agrega al menos un detalle válido");
    }
    return;
  }

  const almacenWrapper = document.getElementById("notaAlmacenWrapper");
  const almacenId = almacenWrapper && !almacenWrapper.classList.contains("d-none")
    ? Number(document.getElementById("notaAlmacenId").value || 0) || null
    : null;
  const payload = {
    id: notaState.notaId,
    comprobanteId,
    motivoCodigo,
    motivoDescripcion,
    almacenId,
    detalles: detalles.map(det => ({
      productoId: det.productoId,
      descripcion: det.descripcion.trim(),
      cantidad: det.cantidad,
      precioUnitario: det.precioUnitario
    }))
  };

  const url = emitir ? "/api/notas-credito/emitir" : "/api/notas-credito/borrador";

  try {
    const resp = await window.http.post(url, payload);
    toastSuccess(emitir ? "Nota emitida (pendiente de envío a SUNAT)" : "Borrador guardado");
    notaState.notaId = resp.data?.id || notaState.notaId;
    if (resp.data) {
      const modoResp = resp.data.modo || resolverModoDerivado(resp.data.motivoCodigo, resp.data.detalles || []);
      const afectaResp = typeof resp.data.afectaStock === "boolean"
        ? resp.data.afectaStock
        : resolverAfectaStockDerivado(resp.data.motivoCodigo, modoResp, resp.data.detalles || []);
      actualizarIndicadores(modoResp, afectaResp);
      actualizarAlmacenVisible(resp.data.motivoCodigo, modoResp, afectaResp);
    }
    actualizarTotalesDesdeNota(resp.data);
    mostrarEstado(resp.data?.estado);
    if (emitir) {
      window.location.href = "/facturacion/notas-credito";
      return;
    }
  } catch (e) {
    console.error("Error guardando nota", e?.response || e);
    toastError(e?.response?.data?.message || "No se pudo guardar la nota");
  }
}

function setSoloLectura() {
  document.getElementById("notaCreditoForm")?.classList.add("nota-disabled");
  document.getElementById("notaGuardarBtn")?.classList.add("d-none");
  document.getElementById("notaEmitirBtn")?.classList.add("d-none");
}

function mostrarFormulario() {
  document.getElementById("notaCreditoLoader")?.classList.add("d-none");
  document.getElementById("notaCreditoForm")?.classList.remove("d-none");
  document.getElementById("notaComprobanteFiltro")?.focus();
}

function mostrarError(msg) {
  const loader = document.getElementById("notaCreditoLoader");
  if (loader) loader.textContent = msg;
}

function formatearNumero(serie, correlativo) {
  if (!serie || !correlativo) return "";
  return `${serie}-${String(correlativo).padStart(8, "0")}`;
}

function formatearFecha(valor) {
  if (window.DateUtils?.formatDateTime) {
    return window.DateUtils.formatDateTime(valor);
  }
  if (!valor) return "";
  return String(valor).replace("T", " ").substring(0, 16);
}

function formatearMonto(valor) {
  const num = Number(valor || 0);
  return `S/ ${num.toFixed(2)}`;
}

function parseMonto(valor) {
  if (valor == null) return NaN;
  const cleaned = String(valor).replace(/[^\d.-]/g, "");
  return Number(cleaned);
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

function escAttr(texto) {
  return esc(texto).replace(/"/g, "&quot;");
}

function toastSuccess(msg) {
  if (window.UIFeedback?.toastSuccess) {
    window.UIFeedback.toastSuccess(msg);
  } else {
    alert(msg);
  }
}

function toastError(msg) {
  if (window.UIFeedback?.toastError) {
    window.UIFeedback.toastError(msg);
  } else {
    alert(msg);
  }
}
