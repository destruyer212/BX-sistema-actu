const notaState = {
  notaId: null,
  modo: "ITEM",
  viewMode: false,
  comprobantes: [],
  comprobanteDetalles: new Map(),
  moraResumen: null,
  dropdownIndex: -1,
  dropdownItems: [],
  comprobantesLoading: false,
  comprobantesLoaded: false
};

const MOTIVO_MORA = "01";
const MOTIVO_AUMENTO_VALOR = "02";
const IGV_PORCENTAJE = 0.18;
const MAX_COMPROBANTES = 20;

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

  document.getElementById("notaAgregarFila")?.addEventListener("click", () => agregarFilaGlobal());
  document.getElementById("notaCancelarBtn")?.addEventListener("click", () => {
    window.location.href = "/facturacion/notas-debito";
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
    actualizarMotivo();
  });
  document.getElementById("notaMotivoDescripcion")?.addEventListener("input", () => {
    if (esMotivoAumento()) {
      renderDetalle();
    }
  });
  document.getElementById("ndMoraMonto")?.addEventListener("input", () => {
    if (esMotivoMora()) {
      renderDetalle();
    }
  });
  document.getElementById("ndAumentoMonto")?.addEventListener("input", () => {
    if (esMotivoAumento()) {
      renderDetalle();
    }
  });

  cargarComprobantes().then(() => {
    if (notaState.notaId) {
      cargarNota(notaState.notaId);
    } else {
      mostrarFormulario();
      notaState.modo = obtenerModoSeleccionado();
      renderDetalle();
    }
  });
}

async function cargarComprobantes(force) {
  const status = document.getElementById("notaComprobanteStatus");
  const retryBtn = document.getElementById("notaComprobanteRetry");
  const dropdown = document.getElementById("notaComprobanteDropdown");
  if (notaState.comprobantesLoading) return;
  if (notaState.comprobantesLoaded && !force) {
    const filtro = normalizarCorrelativoInput(document.getElementById("notaComprobanteFiltro")?.value || "");
    notaState.dropdownItems = filtrarComprobantesLocal(filtro);
    notaState.dropdownIndex = -1;
    renderDropdown(notaState.dropdownItems);
    actualizarEstadoComprobantes(notaState.dropdownItems.length);
    return;
  }
  notaState.comprobantesLoading = true;
  notaState.comprobantesLoaded = false;
  if (status) status.textContent = "Cargando comprobantes...";
  if (retryBtn) retryBtn.classList.add("d-none");
  if (dropdown) {
    dropdown.classList.add("d-none");
    dropdown.innerHTML = "";
  }
  const usarFiltroMora = esMotivoMora() && !notaState.viewMode && !notaState.notaId;
  const url = usarFiltroMora
    ? "/api/comprobantes/nd01-elegibles"
    : "/api/comprobantes?estado=EMITIDA&tipo=FACTURA&sunatEstado=ACEPTADA";
  try {
    const resp = await window.http.get(url);
    const lista = Array.isArray(resp.data) ? resp.data : [];
    notaState.comprobantes = lista;
    renderComprobantes(notaState.comprobantes);
    const select = document.getElementById("notaComprobanteId");
    const selectedId = select?.value;
    if (!notaState.viewMode && !notaState.notaId && selectedId) {
      const existe = notaState.comprobantes.some(comp => String(comp.id) === String(selectedId));
      if (!existe) {
        limpiarComprobanteSeleccionado();
      }
    }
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

function renderComprobantes(lista) {
  const select = document.getElementById("notaComprobanteId");
  if (!select) return;
  if (!lista.length) {
    select.innerHTML = '<option value="">Sin comprobantes emitidos</option>';
    return;
  }
  select.innerHTML = '<option value="">Seleccione comprobante</option>' + lista.map(comp => {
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
      const selected = lista[index];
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
  setClearButtonVisible(true);
  actualizarComprobanteInfo();
}

function buildComprobanteLabel(numero, clienteNombre) {
  const num = numero || "-";
  const cliente = (clienteNombre || "").trim();
  return cliente ? `${num} - ${cliente}` : num;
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

function esMotivoMora() {
  return document.getElementById("notaMotivoCodigo")?.value === MOTIVO_MORA;
}

function esMotivoAumento() {
  return document.getElementById("notaMotivoCodigo")?.value === MOTIVO_AUMENTO_VALOR;
}

function ensureMotivoLegacyOption(codigo) {
  if (codigo !== "03") return;
  const select = document.getElementById("notaMotivoCodigo");
  if (!select) return;
  if (Array.from(select.options).some(opt => opt.value === codigo)) return;
  const option = document.createElement("option");
  option.value = codigo;
  option.textContent = "03 - Penalidades / otros conceptos";
  option.disabled = true;
  select.appendChild(option);
}

function resolverModoDerivado(motivoCodigo) {
  const codigo = String(motivoCodigo || "");
  return codigo === MOTIVO_MORA || codigo === MOTIVO_AUMENTO_VALOR ? "GLOBAL" : "ITEM";
}

function aplicarMotivoUI(mora, aumento) {
  if (mora || aumento) {
    notaState.modo = "GLOBAL";
  }
  toggleSeccionMora(mora);
  toggleSeccionAumento(aumento);
}

function actualizarMotivo() {
  const mora = esMotivoMora();
  const aumento = esMotivoAumento();
  notaState.modo = resolverModoDerivado(document.getElementById("notaMotivoCodigo")?.value);
  aplicarMotivoUI(mora, aumento);
  cargarComprobantes(true).then(() => {
    renderDetalle();
  });
}

function toggleSeccionMora(mostrar) {
  const section = document.getElementById("ndMoraSection");
  if (!section) return;
  if (mostrar) {
    section.classList.remove("d-none");
  } else {
    section.classList.add("d-none");
    notaState.moraResumen = null;
    const inputMonto = document.getElementById("ndMoraMonto");
    const inputCuotas = document.getElementById("ndMoraCuotas");
    const inputSaldo = document.getElementById("ndMoraSaldo");
    if (inputMonto) inputMonto.value = "";
    if (inputCuotas) inputCuotas.value = "";
    if (inputSaldo) inputSaldo.value = "";
  }
}

function toggleSeccionAumento(mostrar) {
  const section = document.getElementById("ndAumentoSection");
  if (!section) return;
  if (mostrar) {
    section.classList.remove("d-none");
  } else {
    section.classList.add("d-none");
    const inputMonto = document.getElementById("ndAumentoMonto");
    if (inputMonto) inputMonto.value = "";
  }
}

async function actualizarComprobanteInfo(skipRender) {
  const select = document.getElementById("notaComprobanteId");
  const id = select?.value;
  const input = document.getElementById("notaComprobanteFiltro");
  if (!id) {
    setClearButtonVisible(false);
    document.getElementById("notaCliente").value = "";
    document.getElementById("notaFechaFactura").value = "";
    document.getElementById("notaTotalFactura").value = "";
    if (!skipRender) {
      renderDetalle();
    }
    return;
  }
  const info = obtenerComprobanteSeleccionado(id);
  document.getElementById("notaCliente").value = info ? `${info.clienteDocumento || "-"} / ${info.clienteNombre || "-"}` : "";
  document.getElementById("notaFechaFactura").value = info ? formatearFecha(info.fechaEmisionReal || info.fechaEmision) : "";
  document.getElementById("notaTotalFactura").value = info ? formatearMonto(info.total) : "";
  if (input && info?.correlativo != null) {
    input.value = String(info.correlativo);
  }

  if (id && !notaState.comprobanteDetalles.has(id)) {
    try {
      const resp = await window.http.get(`/api/comprobantes/${id}`);
      notaState.comprobanteDetalles.set(id, resp.data?.detalles || []);
      if (input && resp.data?.correlativo != null) {
        input.value = String(resp.data.correlativo);
      }
    } catch (e) {
      console.error("Error obteniendo comprobante", e?.response || e);
    }
  }
  if (esMotivoMora()) {
    await cargarResumenMora(id);
  }
  if (!skipRender) {
    renderDetalle();
  }
  setClearButtonVisible(true);
}

function obtenerComprobanteSeleccionado(id) {
  if (!id) return null;
  return notaState.comprobantes.find(comp => String(comp.id) === String(id)) || null;
}

async function cargarResumenMora(comprobanteId) {
  const inputCuotas = document.getElementById("ndMoraCuotas");
  const inputSaldo = document.getElementById("ndMoraSaldo");
  if (!comprobanteId) {
    notaState.moraResumen = null;
    if (inputCuotas) inputCuotas.value = "";
    if (inputSaldo) inputSaldo.value = "";
    return;
  }
  try {
    const resp = await window.http.get(`/api/comprobantes/${comprobanteId}/nd01-resumen`);
    const data = resp.data || {};
    notaState.moraResumen = data;
    if (inputCuotas) {
      const cant = Number(data.cuotasVencidas || 0);
      inputCuotas.value = `${cant} vencidas`;
    }
    if (inputSaldo) {
      inputSaldo.value = formatearMonto(data.saldoVencidoTotal);
    }
  } catch (e) {
    notaState.moraResumen = null;
    if (inputCuotas) inputCuotas.value = "";
    if (inputSaldo) inputSaldo.value = "";
    console.error("Error cargando resumen de mora", e?.response || e);
  }
}

async function cargarNota(id) {
  try {
    const resp = await window.http.get(`/api/notas-debito/${id}`);
    renderNota(resp.data || {});
    mostrarFormulario();
  } catch (e) {
    console.error("Error cargando nota", e?.response || e);
    mostrarError(e?.response?.data?.message || "No se pudo cargar la nota");
  }
}

function renderNota(nota) {
  if (!nota) return;
  notaState.modo = nota.modo || resolverModoDerivado(nota.motivoCodigo);
  document.getElementById("notaComprobanteId").value = nota.comprobanteId || "";
  ensureMotivoLegacyOption(nota.motivoCodigo);
  document.getElementById("notaMotivoCodigo").value = nota.motivoCodigo || "";
  document.getElementById("notaMotivoDescripcion").value = nota.motivoDescripcion || "";

  const mora = esMotivoMora();
  const aumento = esMotivoAumento();
  aplicarMotivoUI(mora, aumento);
  if (mora) {
    const inputMora = document.getElementById("ndMoraMonto");
    if (inputMora) {
      const total = Number(nota.total || 0);
      inputMora.value = total.toFixed(2);
    }
  }
  if (aumento) {
    const inputAumento = document.getElementById("ndAumentoMonto");
    if (inputAumento) {
      const total = Number(nota.total || 0);
      inputAumento.value = total.toFixed(2);
    }
  }
  actualizarComprobanteInfo(true);
  renderDetalle(nota.detalles || []);
  actualizarTotalesDesdeNota(nota);
  mostrarEstado(nota.estado);

  if (notaState.viewMode || nota.estado !== "BORRADOR") {
    setSoloLectura();
  }
}

function mostrarEstado(estado) {
  const badge = document.getElementById("notaDebitoEstado");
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
  return notaState.modo || resolverModoDerivado(motivo);
}

function renderDetalle(detalles = []) {
  const tbody = document.getElementById("notaDetalleBody");
  if (!tbody) return;
  tbody.innerHTML = "";

  if (esMotivoMora()) {
    renderDetalleMora(detalles);
    return;
  }
  if (esMotivoAumento()) {
    renderDetalleAumento(detalles);
    return;
  }

  const modo = obtenerModoSeleccionado();
  notaState.modo = modo;
  document.getElementById("notaAgregarFila").disabled = modo === "ITEM";

  if (modo === "GLOBAL") {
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
    agregarFilaGlobal();
    return;
  }
  const source = detalles.length ? detalles : items.map(item => ({
    productoId: item.productoId,
    productoNombre: item.productoNombre,
    descripcion: item.productoNombre || "",
    cantidad: item.cantidad,
    precioUnitario: item.precioUnitario
  }));
  source.forEach(det => agregarFilaItem(det, modo === "ITEM"));
}

function renderDetalleMora(detalles = []) {
  const tbody = document.getElementById("notaDetalleBody");
  const btnAgregar = document.getElementById("notaAgregarFila");
  if (!tbody) return;
  if (btnAgregar) btnAgregar.disabled = true;
  notaState.modo = "GLOBAL";

  const montoTotal = obtenerMontoMoraTotal();
  const base = calcularBaseDesdeTotal(montoTotal);
  const detalle = detalles.length ? detalles[0] : {};
  const descripcion = detalle.descripcion || buildDescripcionMoraUi();
  const cantidad = detalle.cantidad || 1;
  const precioUnitario = detalle.precioUnitario != null ? Number(detalle.precioUnitario) : base;
  const precioUnitarioRed = redondear2(precioUnitario);
  const totalLinea = calcularImporte(cantidad, precioUnitarioRed);

  const tr = document.createElement("tr");
  tr.dataset.productoId = "";
  tr.innerHTML = `
    <td>
      <input type="text" class="form-control form-control-sm nota-desc-input" value="${escAttr(descripcion)}" readonly>
    </td>
    <td><input type="number" class="form-control form-control-sm nota-row-input" value="${cantidad}" readonly></td>
    <td><input type="number" class="form-control form-control-sm nota-row-input" value="${precioUnitarioRed}" readonly></td>
    <td><input type="text" class="form-control form-control-sm nota-row-input" readonly></td>
    <td class="text-center"><button type="button" class="btn btn-sm btn-outline-primary" disabled>X</button></td>
  `;
  const totalInput = tr.querySelectorAll("input")[3];
  totalInput.value = formatearMonto(totalLinea);
  tbody.appendChild(tr);

  actualizarTotalesMora(base);
}

function renderDetalleAumento(detalles = []) {
  const tbody = document.getElementById("notaDetalleBody");
  const btnAgregar = document.getElementById("notaAgregarFila");
  if (!tbody) return;
  if (btnAgregar) btnAgregar.disabled = true;
  notaState.modo = "GLOBAL";

  const montoTotal = obtenerMontoAumentoTotal();
  const detalle = detalles.length ? detalles[0] : {};
  const descripcion = detalle.descripcion || buildDescripcionAumentoUi();
  const cantidad = detalle.cantidad || 1;
  const precioUnitario = detalle.precioUnitario != null ? Number(detalle.precioUnitario) : redondear2(montoTotal);
  const precioUnitarioRed = redondear2(precioUnitario);
  const totalLinea = calcularImporte(cantidad, precioUnitarioRed);

  const tr = document.createElement("tr");
  tr.dataset.productoId = "";
  tr.innerHTML = `
    <td>
      <input type="text" class="form-control form-control-sm nota-desc-input" value="${escAttr(descripcion)}" readonly>
    </td>
    <td><input type="number" class="form-control form-control-sm nota-row-input" value="${cantidad}" readonly></td>
    <td><input type="number" class="form-control form-control-sm nota-row-input" value="${precioUnitarioRed}" readonly></td>
    <td><input type="text" class="form-control form-control-sm nota-row-input" readonly></td>
    <td class="text-center"><button type="button" class="btn btn-sm btn-outline-primary" disabled>X</button></td>
  `;
  const totalInput = tr.querySelectorAll("input")[3];
  totalInput.value = formatearMonto(totalLinea);
  tbody.appendChild(tr);

  actualizarTotalesAumento(montoTotal);
}

function agregarFilaItem(data = {}, disableRemove) {
  const tbody = document.getElementById("notaDetalleBody");
  if (!tbody) return;
  const tr = document.createElement("tr");
  tr.dataset.productoId = data.productoId || "";
  tr.innerHTML = `
    <td>
      <input type="text" class="form-control form-control-sm nota-desc-input" value="${escAttr(data.descripcion || data.productoNombre || "")}" placeholder="Descripción">
    </td>
    <td><input type="number" class="form-control form-control-sm nota-row-input" min="1" value="${data.cantidad || 1}"></td>
    <td><input type="number" class="form-control form-control-sm nota-row-input" value="${data.precioUnitario || 0}"></td>
    <td><input type="text" class="form-control form-control-sm nota-row-input" readonly></td>
    <td class="text-center">
      <button type="button" class="btn btn-sm btn-outline-primary" ${disableRemove ? "disabled" : ""}>X</button>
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
    <td><input type="number" class="form-control form-control-sm nota-row-input" value="${data.precioUnitario || 0}"></td>
    <td><input type="text" class="form-control form-control-sm nota-row-input" readonly></td>
    <td class="text-center"><button type="button" class="btn btn-sm btn-outline-primary">X</button></td>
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

function obtenerMontoMoraTotal() {
  const input = document.getElementById("ndMoraMonto");
  if (!input) return 0;
  const valor = Number(input.value || 0);
  return Number.isFinite(valor) ? valor : 0;
}

function obtenerMontoAumentoTotal() {
  const input = document.getElementById("ndAumentoMonto");
  if (!input) return 0;
  const valor = Number(input.value || 0);
  return Number.isFinite(valor) ? valor : 0;
}

function calcularBaseDesdeTotal(total) {
  const monto = Number(total || 0);
  if (monto <= 0) return 0;
  const base = monto / (1 + IGV_PORCENTAJE);
  return redondear2(base);
}

function actualizarTotalesMora(base) {
  const subtotal = redondear2(base);
  const igv = redondear2(subtotal * IGV_PORCENTAJE);
  const total = redondear2(subtotal + igv);
  document.getElementById("notaSubtotal").textContent = formatearMonto(subtotal);
  document.getElementById("notaIgv").textContent = formatearMonto(igv);
  document.getElementById("notaTotal").textContent = formatearMonto(total);
}

function actualizarTotalesAumento(total) {
  const totalRed = redondear2(total);
  const subtotal = calcularBaseDesdeTotal(totalRed);
  const igv = redondear2(totalRed - subtotal);
  document.getElementById("notaSubtotal").textContent = formatearMonto(subtotal);
  document.getElementById("notaIgv").textContent = formatearMonto(igv);
  document.getElementById("notaTotal").textContent = formatearMonto(totalRed);
}

function buildDescripcionMoraUi() {
  const cant = Number(notaState.moraResumen?.cuotasVencidas || 0);
  if (cant > 0) {
    return `INTERESES POR MORA (cuotas vencidas: ${cant})`;
  }
  return "INTERESES POR MORA";
}

function buildDescripcionAumentoUi() {
  const motivo = document.getElementById("notaMotivoDescripcion")?.value || "";
  const texto = motivo.trim();
  if (!texto) {
    return "AUMENTO EN EL VALOR";
  }
  return `AUMENTO EN EL VALOR - ${texto}`;
}

function redondear2(valor) {
  const num = Number(valor || 0);
  return Math.round((num + Number.EPSILON) * 100) / 100;
}

function obtenerDetallesDesdeTabla() {
  return Array.from(document.querySelectorAll("#notaDetalleBody tr")).map(row => {
    const inputs = row.querySelectorAll("input");
    const descripcion = inputs[0].value || "";
    const cantidad = parseInt(inputs[1].value || "0", 10);
    const precioUnitario = parseFloat(inputs[2].value || "0");
    const productoId = row.dataset.productoId ? Number(row.dataset.productoId) : null;
    const importe = calcularImporte(cantidad, precioUnitario);
    return { productoId, descripcion, cantidad, precioUnitario, importe };
  }).filter(det => det.cantidad > 0);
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
  const esMora = motivoCodigo === MOTIVO_MORA;
  const esAumento = motivoCodigo === MOTIVO_AUMENTO_VALOR;
  let detalles = [];
  if (esMora) {
    const montoTotal = obtenerMontoMoraTotal();
    if (montoTotal <= 0) {
      toastError("Ingresa un monto de mora válido");
      return;
    }
    const saldo = Number(notaState.moraResumen?.saldoVencidoTotal || 0);
    if (saldo > 0 && montoTotal - saldo > 0.01) {
      toastError("El monto de mora excede el saldo vencido total");
      return;
    }
    detalles = [{
      productoId: null,
      descripcion: buildDescripcionMoraUi(),
      cantidad: 1,
      precioUnitario: montoTotal
    }];
  } else if (esAumento) {
    const montoTotal = obtenerMontoAumentoTotal();
    if (montoTotal <= 0) {
      toastError("Ingresa un monto de aumento válido");
      return;
    }
    detalles = [{
      productoId: null,
      descripcion: buildDescripcionAumentoUi(),
      cantidad: 1,
      precioUnitario: montoTotal
    }];
  } else {
    detalles = obtenerDetallesDesdeTabla();
    if (!detalles.length) {
      toastError("Agrega al menos un detalle válido");
      return;
    }
  }

  const payload = {
    id: notaState.notaId,
    comprobanteId,
    motivoCodigo,
    motivoDescripcion,
    modo: esMora || esAumento ? "GLOBAL" : obtenerModoSeleccionado(),
    afectaStock: false,
    detalles: detalles.map(det => ({
      productoId: det.productoId,
      descripcion: det.descripcion.trim(),
      cantidad: det.cantidad,
      precioUnitario: det.precioUnitario
    }))
  };

  const url = emitir ? "/api/notas-debito/emitir" : "/api/notas-debito/borrador";

  try {
    const resp = await window.http.post(url, payload);
    toastSuccess(emitir ? "Nota emitida (pendiente de envío a SUNAT)" : "Borrador guardado");
    notaState.notaId = resp.data?.id || notaState.notaId;
    actualizarTotalesDesdeNota(resp.data);
    mostrarEstado(resp.data?.estado);
    if (emitir) {
      window.location.href = "/facturacion/notas-debito";
      return;
    }
  } catch (e) {
    console.error("Error guardando nota", e?.response || e);
    toastError(e?.response?.data?.message || "No se pudo guardar la nota");
  }
}

function setSoloLectura() {
  document.getElementById("notaDebitoForm")?.classList.add("nota-disabled");
  document.getElementById("notaGuardarBtn")?.classList.add("d-none");
  document.getElementById("notaEmitirBtn")?.classList.add("d-none");
}

function mostrarFormulario() {
  document.getElementById("notaDebitoLoader")?.classList.add("d-none");
  document.getElementById("notaDebitoForm")?.classList.remove("d-none");
}

function mostrarError(msg) {
  const loader = document.getElementById("notaDebitoLoader");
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
