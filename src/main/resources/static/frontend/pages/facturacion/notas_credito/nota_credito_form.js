const MOTIVOS_STOCK = new Set(["01", "06", "07"]);
const MOTIVOS_SUGERIDOS = {
  "01": "Anulación de la operación",
  "02": "Anulación por error en el RUC",
  "03": "Corrección por error en la descripción",
  "04": "Descuento global",
  "05": "Descuento por ítem",
  "06": "Devolución total",
  "07": "Devolución por ítem",
  "08": "Bonificación",
  "09": "Disminución en el valor",
  "10": "Otros conceptos",
  "OTROS": ""
};
const PREFILL_DEBUG = new URLSearchParams(window.location.search).has("debugPrefill");
const MAX_COMPROBANTES = 20;
const IGV_RATE = 0.18;
const notaState = {
  notaId: null,
  modo: "ITEM",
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
    const filtro = normalizarTexto(input?.value || "");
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
  document.getElementById("notaAfectaStock")?.addEventListener("change", actualizarAlmacenVisible);
  document.querySelectorAll("input[name='notaModo']")?.forEach(radio => {
    radio.addEventListener("change", () => {
      if (document.getElementById("notaMotivoCodigo")?.value === "07") return;
      notaState.modo = obtenerModoSeleccionado();
      renderDetalle();
    });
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
      notaState.modo = obtenerModoSeleccionado();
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
    const resp = await window.http.get("/api/comprobantes?estado=EMITIDA");
    const lista = Array.isArray(resp.data) ? resp.data : [];
    notaState.comprobantes = lista.filter(item =>
      (item.tipo === "FACTURA" || item.tipo === "BOLETA")
      && String(item.sunatEstado || "").toUpperCase() === "ACEPTADA"
    );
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
    if (select && !Array.from(select.options).some(opt => String(opt.value) === String(id))) {
      const numero = data.comprobanteNumero || formatearNumero(data.comprobanteSerie, data.comprobanteCorrelativo);
      const label = `${numero || "-"} - ${data.clienteNombre || ""}`.trim();
      const option = document.createElement("option");
      option.value = String(id);
      option.textContent = label;
      select.appendChild(option);
    }
    if (select) {
      select.value = String(id);
    }
    const fecha = resolverFechaReferencia(data);
    document.getElementById("notaCliente").value = data.clienteDocumento
      ? `${data.clienteDocumento} / ${data.clienteNombre || ""}`.trim()
      : (data.clienteNombre || "");
    document.getElementById("notaFechaFactura").value = fecha ? formatearFecha(fecha) : "";
    document.getElementById("notaTotalFactura").value = formatearMonto(data.total);
    const detalles = Array.isArray(data.detalles) ? data.detalles : [];
    notaState.comprobanteDetalles.set(String(id), detalles);
    document.getElementById("notaModoItem").checked = true;
    document.getElementById("notaModoGlobal").checked = false;
    notaState.modo = "ITEM";
    logPrefill("detalles_count", detalles.length);
    renderDetalle(detalles.map(det => ({
      productoId: det.productoId,
      productoNombre: det.productoNombre,
      descripcion: det.descripcion || det.productoNombre || "",
      cantidad: det.cantidad,
      precioUnitario: det.precioUnitario
    })));
    actualizarMotivoDescripcion();
    if (esMotivoDevolucionItem()) {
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
  if (!lista.length) {
    select.innerHTML = '<option value="">Sin comprobantes emitidos</option>';
    return;
  }
  select.innerHTML = '<option value="">Seleccione comprobante</option>' + lista.map(comp => {
    const numero = comp.numero || formatearNumero(comp.serie, comp.correlativo);
    const label = `${numero} - ${comp.clienteNombre || ""}`.trim();
    return `<option value="${comp.id}">${esc(label)}</option>`;
  }).join("");
}

function setClearButtonVisible(show) {
  const btn = document.getElementById("notaComprobanteClear");
  if (!btn) return;
  btn.classList.toggle("d-none", !show);
}

function limpiarComprobanteSeleccionado() {
  const input = document.getElementById("notaComprobanteFiltro");
  const select = document.getElementById("notaComprobanteId");
  const cliente = document.getElementById("notaCliente");
  const fecha = document.getElementById("notaFechaFactura");
  const totalFactura = document.getElementById("notaTotalFactura");
  if (input) input.value = "";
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
  status.textContent = `Mostrando ${mostrados} de ${total} resultados. Escribe para filtrar.`;
}

function filtrarComprobantes() {
  const input = document.getElementById("notaComprobanteFiltro");
  const dropdown = document.getElementById("notaComprobanteDropdown");
  if (!input || !dropdown) return;
  const filtro = normalizarTexto(input.value || "");
  const resultados = filtrarComprobantesLocal(filtro);
  notaState.dropdownItems = resultados;
  notaState.dropdownIndex = -1;
  renderDropdown(resultados);
  actualizarEstadoComprobantes(resultados.length);
}

function normalizarTexto(texto) {
  return String(texto || "")
    .toLowerCase()
    .normalize("NFD")
    .replace(/[\u0300-\u036f]/g, "")
    .trim();
}

function filtrarComprobantesLocal(filtro) {
  if (!filtro) return notaState.comprobantes.slice(0, MAX_COMPROBANTES);
  return notaState.comprobantes.filter(comp => {
    const numero = normalizarTexto(comp.numero || formatearNumero(comp.serie, comp.correlativo));
    const cliente = normalizarTexto(comp.clienteNombre || "");
    const doc = normalizarTexto(comp.clienteDocumento || "");
    return numero.includes(filtro) || cliente.includes(filtro) || doc.includes(filtro);
  }).slice(0, MAX_COMPROBANTES);
}

function renderDropdown(lista) {
  const dropdown = document.getElementById("notaComprobanteDropdown");
  if (!dropdown) return;
  if (!lista.length) {
    dropdown.innerHTML = '<div class="nota-comprobante-empty">Sin resultados</div>';
    dropdown.classList.remove("d-none");
    return;
  }
  dropdown.innerHTML = lista.map((item, idx) => {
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
      const selected = notaState.dropdownItems[index];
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
  const input = document.getElementById("notaComprobanteFiltro");
  const select = document.getElementById("notaComprobanteId");
  const numero = comp.numero || formatearNumero(comp.serie, comp.correlativo);
  const label = `${numero || "-"} - ${comp.clienteNombre || ""}`.trim();
  if (input) input.value = label;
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
  notaState.modo = nota.modo || "ITEM";
  document.getElementById("notaComprobanteId").value = nota.comprobanteId || "";
  document.getElementById("notaMotivoCodigo").value = nota.motivoCodigo || "";
  document.getElementById("notaMotivoDescripcion").value = nota.motivoDescripcion || "";
  document.getElementById("notaAfectaStock").checked = Boolean(nota.afectaStock);
  if (nota.almacenId) {
    document.getElementById("notaAlmacenId").value = nota.almacenId;
  }

  document.getElementById("notaModoItem").checked = notaState.modo === "ITEM";
  document.getElementById("notaModoGlobal").checked = notaState.modo === "GLOBAL";
  actualizarAfectaStock();
  actualizarComprobanteInfo(true);
  renderDetalle(nota.detalles || []);
  actualizarTotalesDesdeNota(nota);
  if (esMotivoDevolucionItem()) {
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

function obtenerModoSeleccionado() {
  const motivo = document.getElementById("notaMotivoCodigo")?.value;
  if (motivo === "07") {
    return "ITEM";
  }
  return document.getElementById("notaModoGlobal")?.checked ? "GLOBAL" : "ITEM";
}

function esMotivoDevolucionItem() {
  const motivo = document.getElementById("notaMotivoCodigo")?.value;
  return motivo === "07" && obtenerModoSeleccionado() === "ITEM";
}

function aplicarReglasMotivo() {
  const esDevolucionItem = esMotivoDevolucionItem();
  const modoWrapper = document.getElementById("notaModoWrapper");
  const afectaWrapper = document.getElementById("notaAfectaStockWrapper");
  const afectaCheckbox = document.getElementById("notaAfectaStock");
  const almacenWrapper = document.getElementById("notaAlmacenWrapper");
  const almacenSelect = document.getElementById("notaAlmacenId");
  const modoItem = document.getElementById("notaModoItem");
  const modoGlobal = document.getElementById("notaModoGlobal");

  if (esDevolucionItem) {
    if (modoItem) {
      modoItem.checked = true;
      modoItem.disabled = true;
    }
    if (modoGlobal) {
      modoGlobal.checked = false;
      modoGlobal.disabled = true;
    }
    if (modoWrapper) modoWrapper.classList.add("d-none");
    if (afectaWrapper) afectaWrapper.classList.add("d-none");
    if (almacenWrapper) almacenWrapper.classList.add("d-none");
    if (afectaCheckbox) {
      afectaCheckbox.checked = true;
      afectaCheckbox.disabled = true;
    }
    if (almacenSelect) {
      almacenSelect.value = "";
    }
    notaState.modo = "ITEM";
    return;
  }

  if (modoWrapper) modoWrapper.classList.remove("d-none");
  if (afectaWrapper) afectaWrapper.classList.remove("d-none");
  if (modoItem) modoItem.disabled = false;
  if (modoGlobal) modoGlobal.disabled = false;
  if (afectaCheckbox) {
    afectaCheckbox.disabled = false;
  }
  actualizarAfectaStock();
  notaState.modo = obtenerModoSeleccionado();
}

function renderDetalle(detalles = []) {
  const tbody = document.getElementById("notaDetalleBody");
  if (!tbody) return;
  tbody.innerHTML = "";

  aplicarReglasMotivo();
  const esDevolucionItem = esMotivoDevolucionItem();
  actualizarHeaderDetalle(esDevolucionItem);

  const modo = obtenerModoSeleccionado();
  notaState.modo = modo;
  document.getElementById("notaAgregarFila").disabled = modo === "ITEM";
  const colCount = esDevolucionItem ? 7 : 5;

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
  items.forEach(item => {
    if (item.productoId != null) {
      originalByProducto.set(String(item.productoId), item.cantidad);
      if (item.precioUnitario != null) {
        precioByProducto.set(String(item.productoId), item.precioUnitario);
      }
    }
  });
  const source = detalles.length
    ? detalles.map(det => ({
      productoId: det.productoId,
      productoNombre: det.productoNombre,
      descripcion: det.descripcion || det.productoNombre || "",
      cantidadOriginal: originalByProducto.get(String(det.productoId)) ?? det.cantidad,
      stockReducir: det.cantidad,
      cantidad: det.cantidad,
      precioUnitario: det.precioUnitario ?? precioByProducto.get(String(det.productoId)) ?? 0
    }))
    : items.map(item => ({
      productoId: item.productoId,
      productoNombre: item.productoNombre,
      descripcion: item.productoNombre || "",
      cantidadOriginal: item.cantidad,
      stockReducir: 0,
      cantidad: item.cantidad,
      precioUnitario: item.precioUnitario
    }));
  source.forEach(det => agregarFilaItem(det, modo === "ITEM", esDevolucionItem));
  if (esDevolucionItem) {
    recalcularTotalesDevolucionItem();
  }
  validarDevolucionItem();
}

function agregarFilaItem(data = {}, disableRemove, esDevolucionItem) {
  const tbody = document.getElementById("notaDetalleBody");
  if (!tbody) return;
  const tr = document.createElement("tr");
  tr.dataset.productoId = data.productoId || "";
  const descripcion = escAttr(data.descripcion || data.productoNombre || "");
  const cantidadOriginal = Number(data.cantidadOriginal ?? data.cantidad ?? 0);
  const stockReducir = Number(data.stockReducir ?? 0);
  const precioUnitario = Number(data.precioUnitario ?? 0);
  tr.dataset.originalQty = String(cantidadOriginal);
  tr.dataset.precioUnitario = String(precioUnitario);

  if (esDevolucionItem) {
    tr.innerHTML = `
      <td>
        <input type="text" class="form-control form-control-sm nota-desc-input" value="${descripcion}" readonly>
      </td>
      <td><input type="number" class="form-control form-control-sm nota-row-input" min="0" value="${cantidadOriginal}" readonly></td>
      <td class="nota-stock-reducir-col">
        <input type="number" class="form-control form-control-sm nota-stock-reducir-input" min="0" max="${cantidadOriginal}" step="1" value="${stockReducir}">
        <div class="nota-row-error text-danger small mt-1 d-none"></div>
      </td>
      <td class="nota-resultado-col">
        <input type="number" class="form-control form-control-sm nota-result-qty-input" readonly>
      </td>
      <td><input type="number" class="form-control form-control-sm nota-row-input" min="0" step="0.01" value="${precioUnitario}" readonly></td>
      <td><input type="text" class="form-control form-control-sm nota-row-input nota-total-input" readonly></td>
      <td class="text-center">
        <button type="button" class="btn btn-sm btn-outline-danger" disabled>X</button>
      </td>
    `;
    const stockInput = tr.querySelector(".nota-stock-reducir-input");
    const totalInput = tr.querySelector(".nota-total-input");
    const resultInput = tr.querySelector(".nota-result-qty-input");
    const onChange = () => {
      const cantidadDevuelta = parseInt(stockInput.value || "0", 10);
      if (resultInput) {
        resultInput.value = String(cantidadOriginal - (Number.isFinite(cantidadDevuelta) ? cantidadDevuelta : 0));
      }
      totalInput.value = formatearMonto(calcularImporte(stockInput.value, precioUnitario));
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
      <input type="text" class="form-control form-control-sm nota-desc-input" value="${descripcion}" placeholder="Descripción">
    </td>
    <td><input type="number" class="form-control form-control-sm nota-row-input" min="1" value="${data.cantidad || 1}"></td>
    <td><input type="number" class="form-control form-control-sm nota-row-input" min="0" step="0.01" value="${precioUnitario}"></td>
    <td><input type="text" class="form-control form-control-sm nota-row-input" readonly></td>
    <td class="text-center">
      <button type="button" class="btn btn-sm btn-outline-danger" ${disableRemove ? "disabled" : ""}>X</button>
    </td>
  `;
  const [descInput, cantidadInput, precioInput, totalInput] = tr.querySelectorAll("input");
  const removeBtn = tr.querySelector("button");
  const onChange = () => {
    totalInput.value = formatearMonto(calcularImporte(cantidadInput.value, precioInput.value));
  };
  descInput.addEventListener("input", onChange);
  cantidadInput.addEventListener("input", onChange);
  precioInput.addEventListener("input", onChange);
  if (!disableRemove) {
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
    <td><input type="number" class="form-control form-control-sm nota-row-input" min="0" step="0.01" value="${data.precioUnitario || 0}"></td>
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

function actualizarAfectaStock() {
  const motivo = document.getElementById("notaMotivoCodigo").value;
  const checkbox = document.getElementById("notaAfectaStock");
  if (!checkbox) return;
  if (esMotivoDevolucionItem()) {
    checkbox.checked = true;
    checkbox.disabled = true;
    actualizarAlmacenVisible();
    return;
  }
  const permitido = MOTIVOS_STOCK.has(motivo);
  checkbox.disabled = !permitido;
  if (!permitido) {
    checkbox.checked = false;
  }
  actualizarAlmacenVisible();
}

function actualizarAlmacenVisible() {
  const wrapper = document.getElementById("notaAlmacenWrapper");
  const checkbox = document.getElementById("notaAfectaStock");
  if (!wrapper || !checkbox) return;
  if (esMotivoDevolucionItem()) {
    wrapper.classList.add("d-none");
    return;
  }
  wrapper.classList.toggle("d-none", !checkbox.checked);
}

function actualizarTotalesDesdeNota(nota) {
  if (!nota) return;
  document.getElementById("notaSubtotal").textContent = formatearMonto(nota.subtotal);
  document.getElementById("notaIgv").textContent = formatearMonto(nota.igv);
  document.getElementById("notaTotal").textContent = formatearMonto(nota.total);
}

function actualizarHeaderDetalle(esDevolucionItem) {
  document.querySelectorAll(".nota-stock-reducir-col").forEach(col => {
    col.classList.toggle("d-none", !esDevolucionItem);
  });
  document.querySelectorAll(".nota-resultado-col").forEach(col => {
    col.classList.toggle("d-none", !esDevolucionItem);
  });
  const cantidadHeader = document.getElementById("notaCantidadHeader");
  if (cantidadHeader) {
    cantidadHeader.textContent = esDevolucionItem ? "Cantidad original" : "Cantidad";
  }
  const stockHeader = document.getElementById("notaStockReducirHeader");
  if (stockHeader) {
    stockHeader.textContent = esDevolucionItem ? "Cantidad devuelta" : "Stock a reducir";
  }
  const totalHeader = document.getElementById("notaTotalHeader");
  if (totalHeader) {
    totalHeader.textContent = esDevolucionItem ? "Importe devuelto" : "Total";
  }
}

function recalcularTotalesDevolucionItem() {
  if (!esMotivoDevolucionItem()) return;
  let subtotal = 0;
  Array.from(document.querySelectorAll("#notaDetalleBody tr")).forEach(row => {
    const stockInput = row.querySelector(".nota-stock-reducir-input");
    if (!stockInput) return;
    const cantidad = parseInt(stockInput.value || "0", 10);
    const precioUnitario = parseFloat(row.dataset.precioUnitario || "0");
    if (!Number.isFinite(cantidad) || cantidad <= 0) return;
    if (!Number.isFinite(precioUnitario) || precioUnitario <= 0) return;
    subtotal += cantidad * precioUnitario;
  });
  const igv = subtotal * IGV_RATE;
  const total = subtotal + igv;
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
    const inputs = row.querySelectorAll("input");
    const descripcion = inputs[0].value || "";
    const cantidad = parseInt(inputs[1].value || "0", 10);
    const precioUnitario = parseFloat(inputs[2].value || "0");
    const productoId = row.dataset.productoId ? Number(row.dataset.productoId) : null;
    const importe = calcularImporte(cantidad, precioUnitario);
    return { productoId, descripcion, cantidad, precioUnitario, importe };
  }).filter(det => {
    if (esDevolucionItem) return det.cantidad > 0;
    return det.cantidad > 0 && det.precioUnitario > 0;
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
  const motivoDescripcion = document.getElementById("notaMotivoDescripcion").value.trim();
  if (!motivoDescripcion) {
    toastError("Ingresa la descripción del motivo");
    return;
  }
  if (emitir && esMotivoDevolucionItem()) {
    validarDevolucionItem();
    if (document.getElementById("notaEmitirBtn")?.disabled) {
      toastError("Revisa las cantidades a devolver antes de emitir la nota");
      return;
    }
  }
  const detalles = obtenerDetallesDesdeTabla();
  if (!detalles.length) {
    toastError("Agrega al menos un detalle válido");
    return;
  }

  const payload = {
    id: notaState.notaId,
    comprobanteId,
    motivoCodigo,
    motivoDescripcion,
    modo: obtenerModoSeleccionado(),
    afectaStock: document.getElementById("notaAfectaStock").checked,
    almacenId: Number(document.getElementById("notaAlmacenId").value || 0) || null,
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
