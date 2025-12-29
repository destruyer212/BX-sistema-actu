let deudasState = {
  clientes: [],
  clienteSeleccionado: null,
  comprobantes: [],
  comprobanteSeleccionado: null,
  cuotas: [],
  pagos: [],
  seleccionCuotas: new Map(),
  evidencias: [],
  deudaResumen: null,
  guardandoPago: false,
  cuotaCodigoBanco: null,
  guardandoCodigoBanco: false,
  origenConfirmTimer: null,
  origenConfirmSeconds: 0,
  origenConfirmReal: null,
  origenConfirmDeuda: null,
  origenConfirmCallback: null,
  deudaOrigenReal: null,
  deudaOrigenConocido: false,
  deudaOrigenMismatch: false,
  deudaOrigenSeleccionado: null,
  deudaOrigenTimer: null,
  deudaOrigenSeconds: 0
};

const POR_VENCER_DIAS = 7;
const MAX_EVIDENCIAS = 5;
const MAX_EVIDENCIA_BYTES = 5 * 1024 * 1024;
const EVIDENCIA_UPLOAD_ENDPOINT = "/api/upload/evidencia";
const EVIDENCIA_UPLOAD_FOLDER = "deudas/evidencias";
const EVIDENCIA_PRESIGN_ENDPOINT = "/api/deudas/pagos";
const EVIDENCIA_MIME_PERMITIDO = ["image/jpeg", "image/jpg", "image/png", "image/webp"];
let evidenciaSeq = 0;

document.addEventListener("DOMContentLoaded", () => {
  const searchInput = document.getElementById("clienteSearch");
  const filterSelect = document.getElementById("clienteFilter");
  const abrirPagoBtn = document.getElementById("abrirPagoBtn");
  const abrirDeudaBtn = document.getElementById("abrirDeudaBtn");
  const evidenciaInput = document.getElementById("evidenciaFiles");
  const evidenciaUploadBtn = document.getElementById("evidenciaUploadBtn");
  const guardarPagoBtn = document.getElementById("guardarPagoBtn");
  const guardarDeudaBtn = document.getElementById("guardarDeudaBtn");
  const guardarCodigoBancoBtn = document.getElementById("guardarCodigoBancoBtn");
  const origenConfirmBtn = document.getElementById("origenConfirmBtn");
  const origenConfirmModalEl = document.getElementById("origenConfirmModal");
  const bancoSelect = document.getElementById("pagoBanco");
  const pagoModalEl = document.getElementById("pagoModal");
  const deudaModalEl = document.getElementById("deudaModal");
  const codigoBancoModalEl = document.getElementById("codigoBancoModal");
  const deudaTipo = document.getElementById("deudaTipo");
  const deudaCuotas = document.getElementById("deudaCuotas");
  const deudaFrecuencia = document.getElementById("deudaFrecuencia");
  const deudaFecha = document.getElementById("deudaFechaPrimerVencimiento");

  searchInput?.addEventListener("input", renderClientes);
  filterSelect?.addEventListener("change", renderClientes);
  abrirPagoBtn?.addEventListener("click", abrirModalPago);
  abrirDeudaBtn?.addEventListener("click", abrirModalDeuda);
  evidenciaUploadBtn?.addEventListener("click", () => evidenciaInput?.click());
  evidenciaInput?.addEventListener("change", manejarEvidenciasSeleccionadas);
  guardarPagoBtn?.addEventListener("click", registrarPago);
  guardarDeudaBtn?.addEventListener("click", registrarDeuda);
  guardarCodigoBancoBtn?.addEventListener("click", guardarCodigoBanco);
  origenConfirmBtn?.addEventListener("click", confirmarCambioOrigenDeuda);
  bancoSelect?.addEventListener("change", toggleBancoOtro);
  pagoModalEl?.addEventListener("hidden.bs.modal", limpiarEvidenciasPreview);
  deudaModalEl?.addEventListener("hidden.bs.modal", limpiarFormularioDeuda);
  codigoBancoModalEl?.addEventListener("hidden.bs.modal", limpiarModalCodigoBanco);
  origenConfirmModalEl?.addEventListener("hidden.bs.modal", limpiarConfirmacionOrigenModal);
  deudaTipo?.addEventListener("change", () => {
    renderPreviewDeuda();
    actualizarOrigenRegistro();
  });
  deudaCuotas?.addEventListener("input", renderPreviewDeuda);
  deudaFrecuencia?.addEventListener("input", renderPreviewDeuda);
  deudaFecha?.addEventListener("change", renderPreviewDeuda);
  document.addEventListener("click", manejarClickEvidencia);

  cargarClientes();
});

async function getHttp() {
  if (window.httpReady) {
    return window.httpReady;
  }
  return null;
}

async function cargarClientes() {
  const list = document.getElementById("clientesList");
  if (list) {
    list.innerHTML = '<div class="deudas-empty">Cargando clientes...</div>';
  }
  try {
    const http = await getHttp();
    const response = http ? await http.get("/api/deudas/clientes") : await fetchJson("/api/deudas/clientes");
    deudasState.clientes = response?.data || response || [];
    renderClientes();
  } catch (error) {
    showError(error, "No se pudieron cargar los clientes");
    if (list) {
      list.innerHTML = '<div class="deudas-empty">Error al cargar clientes</div>';
    }
  }
}

function renderClientes() {
  const list = document.getElementById("clientesList");
  const count = document.getElementById("clientesCount");
  if (!list || !count) return;

  const term = (document.getElementById("clienteSearch")?.value || "").toLowerCase();
  const filtro = document.getElementById("clienteFilter")?.value || "todos";
  let clientes = deudasState.clientes || [];

  clientes = clientes.filter((cliente) => {
    const hayVencidas = (cliente.cantCuotasVencidas || 0) > 0;
    const hayPendientes = (cliente.cantCuotasPendientes || 0) > 0;
    if (filtro === "vencidos" && !hayVencidas) return false;
    if (filtro === "pendientes" && !hayPendientes) return false;
    if (!term) return true;
    const doc = (cliente.documento || "").toLowerCase();
    const nombre = (cliente.nombre || "").toLowerCase();
    return doc.includes(term) || nombre.includes(term);
  });

  count.textContent = clientes.length;
  if (!clientes.length) {
    list.innerHTML = '<div class="deudas-empty">Sin clientes con deuda</div>';
    return;
  }

  list.innerHTML = "";
  clientes.forEach((cliente) => {
    const card = document.createElement("div");
    card.className = "deudas-card";
    if (deudasState.clienteSeleccionado?.clienteId === cliente.clienteId) {
      card.classList.add("active");
    }
    card.innerHTML = `
      <h6>${escapeHtml(cliente.nombre || "")}</h6>
      <small>${escapeHtml(cliente.documento || "")}</small>
      <div class="deudas-meta mt-2">
        <span>Deuda: ${formatMoney(cliente.totalDeudaPendiente)}</span>
        <span>Abonos vencidos: ${cliente.cantCuotasVencidas || 0}</span>
      </div>
      <div class="deudas-meta mt-1">
        <span>Abonos pendientes: ${cliente.cantCuotasPendientes || 0}</span>
        <span>Ult. venc.: ${formatDate(cliente.ultimoVencimiento)}</span>
      </div>
      <div class="deudas-meta mt-1">
        <span>Prox. venc.: ${formatDate(cliente.proximoVencimiento)}</span>
      </div>
    `;
    card.addEventListener("click", () => seleccionarCliente(cliente));
    list.appendChild(card);
  });
}

async function seleccionarCliente(cliente) {
  deudasState.clienteSeleccionado = cliente;
  deudasState.comprobanteSeleccionado = null;
  deudasState.cuotas = [];
  deudasState.pagos = [];
  deudasState.seleccionCuotas.clear();
  renderClientes();
  renderComprobantes();
  renderCuotas();
  renderPagos();
  await cargarComprobantes(cliente.clienteId);
}

async function cargarComprobantes(clienteId) {
  const list = document.getElementById("comprobantesList");
  if (list) {
    list.innerHTML = '<div class="deudas-empty">Cargando comprobantes...</div>';
  }
  try {
    const http = await getHttp();
    const response = http ? await http.get(`/api/deudas/clientes/${clienteId}/comprobantes`)
      : await fetchJson(`/api/deudas/clientes/${clienteId}/comprobantes`);
    deudasState.comprobantes = response?.data || response || [];
    renderComprobantes();
  } catch (error) {
    showError(error, "No se pudieron cargar los comprobantes");
    if (list) {
      list.innerHTML = '<div class="deudas-empty">Error al cargar comprobantes</div>';
    }
  }
}

function renderComprobantes() {
  const list = document.getElementById("comprobantesList");
  const count = document.getElementById("comprobantesCount");
  const label = document.getElementById("clienteSeleccionadoLabel");
  if (!list || !count || !label) return;

  const cliente = deudasState.clienteSeleccionado;
  if (!cliente) {
    label.textContent = "Selecciona un cliente";
    list.innerHTML = '<div class="deudas-empty">Sin cliente seleccionado</div>';
    count.textContent = "0";
    return;
  }

  label.textContent = cliente.nombre || "Cliente seleccionado";
  const comprobantes = deudasState.comprobantes || [];
  count.textContent = comprobantes.length;

  if (!comprobantes.length) {
    list.innerHTML = '<div class="deudas-empty">Sin comprobantes de credito</div>';
    return;
  }

  list.innerHTML = "";
  comprobantes.forEach((comp) => {
    const card = document.createElement("div");
    card.className = "deudas-card";
    if (deudasState.comprobanteSeleccionado?.comprobanteId === comp.comprobanteId) {
      card.classList.add("active");
    }
    card.innerHTML = `
      <h6>${escapeHtml(comp.numero || "")}</h6>
      <small>Emision: ${formatDateTime(comp.fechaEmisionReal)}</small>
      <div class="deudas-meta mt-2">
        <span>Total: ${formatMoney(comp.total)}</span>
        <span>Pagado: ${formatMoney(comp.totalPagado)}</span>
      </div>
      <div class="deudas-meta mt-1">
        <span>Saldo: ${formatMoney(comp.saldo)}</span>
        <span>${renderEstado(comp.estado)}</span>
      </div>
      <div class="deudas-meta mt-1">
        <span>Origen: <strong class="origen-deuda-tag">${renderOrigenDeudaBadge(comp.origenDeuda, comp.origenOverride)}</strong></span>
      </div>
    `;
    card.addEventListener("click", () => seleccionarComprobante(comp));
    list.appendChild(card);
  });
}

async function seleccionarComprobante(comprobante) {
  deudasState.comprobanteSeleccionado = comprobante;
  deudasState.deudaResumen = null;
  deudasState.seleccionCuotas.clear();
  renderComprobantes();
  renderCuotas();
  renderPagos();
  await Promise.all([
    cargarCuotas(comprobante.comprobanteId),
    cargarPagos(comprobante.comprobanteId)
  ]);
}

async function cargarCuotas(comprobanteId) {
  const tbody = document.getElementById("cuotasTable");
  if (tbody) {
    tbody.innerHTML = '<tr><td colspan="11" class="text-center text-muted">Cargando abonos...</td></tr>';
  }
  try {
    const http = await getHttp();
    const response = http ? await http.get(`/api/deudas/comprobantes/${comprobanteId}/cuotas`)
      : await fetchJson(`/api/deudas/comprobantes/${comprobanteId}/cuotas`);
    const data = response?.data || response || {};
    deudasState.cuotas = data.cuotas || [];
    deudasState.resumen = data.resumen || null;
    renderCuotas();
  } catch (error) {
    showError(error, "No se pudieron cargar los abonos");
    if (tbody) {
      tbody.innerHTML = '<tr><td colspan="11" class="text-center text-muted">Error al cargar abonos</td></tr>';
    }
  }
}

async function cargarResumenDeuda(comprobanteId) {
  const http = await getHttp();
  const url = `/api/cuotasv3/comprobantes/${comprobanteId}/resumen`;
  const response = http ? await http.get(url) : await fetchJson(url);
  const data = response?.data || response || null;
  deudasState.deudaResumen = data;
  actualizarResumenDeuda(data);
  return data;
}

function renderCuotas() {
  const tbody = document.getElementById("cuotasTable");
  const label = document.getElementById("comprobanteSeleccionadoLabel");
  const resumenTotal = document.getElementById("resumenTotal");
  const resumenPagado = document.getElementById("resumenPagado");
  const resumenSaldo = document.getElementById("resumenSaldo");
  const abrirPagoBtn = document.getElementById("abrirPagoBtn");
  const abrirDeudaBtn = document.getElementById("abrirDeudaBtn");
  const secuenciaInfo = document.getElementById("cuotaSecuencialInfo");

  if (!tbody || !label) return;

  const comprobante = deudasState.comprobanteSeleccionado;
  if (!comprobante) {
    label.textContent = "Selecciona un comprobante";
    tbody.innerHTML = '<tr><td colspan="11" class="text-center text-muted">Sin comprobante seleccionado</td></tr>';
    if (abrirPagoBtn) abrirPagoBtn.disabled = true;
    if (abrirDeudaBtn) abrirDeudaBtn.disabled = true;
    actualizarResumen(null);
    return;
  }

  label.textContent = comprobante.numero || "Comprobante seleccionado";
  const cuotas = deudasState.cuotas || [];
  const primeraPendiente = obtenerPrimeraPendiente(cuotas);

  actualizarResumen(deudasState.resumen);

  if (!cuotas.length) {
    const mensajeVacio = comprobante.estado === "PENDIENTE_DEUDA"
      ? "Sin deuda generada"
      : "Sin abonos registrados";
    tbody.innerHTML = `<tr><td colspan="11" class="text-center text-muted">${mensajeVacio}</td></tr>`;
    if (abrirPagoBtn) abrirPagoBtn.disabled = true;
    if (abrirDeudaBtn) {
      const puedeGenerar = comprobante.estado === "PENDIENTE_DEUDA";
      abrirDeudaBtn.disabled = !puedeGenerar;
    }
    if (secuenciaInfo) {
      secuenciaInfo.textContent = "";
      secuenciaInfo.classList.add("d-none");
    }
    return;
  }

  tbody.innerHTML = "";
  cuotas.forEach((cuota) => {
    const tr = document.createElement("tr");
    const saldo = Number(cuota.saldo || 0);
    const estaSeleccionada = deudasState.seleccionCuotas.has(cuota.cuotaId);
    const nroCuota = Number(cuota.nroCuota || 0);
    const bloqueada = primeraPendiente != null && nroCuota > primeraPendiente;
    const codigoBanco = cuota.codigoPagoBanco ? escapeHtml(cuota.codigoPagoBanco) : "-";
    const fuenteBadge = renderCodigoPagoBancoFuenteBadge(cuota.codigoPagoBancoFuente);
    const fechaCodigo = cuota.codigoPagoBancoFecha ? formatDateTime(cuota.codigoPagoBancoFecha) : "-";
    const puedeEditarCodigo = true;
    if (bloqueada && estaSeleccionada) {
      deudasState.seleccionCuotas.delete(cuota.cuotaId);
    }
    if (estaSeleccionada) {
      tr.classList.add("is-selected");
    }
    const puedeSeleccionar = saldo > 0 && cuota.estado !== "ANULADA" && !bloqueada;
    const diasPorVencer = obtenerDiasPorVencer(cuota);
    const alertaHtml = diasPorVencer != null
      ? `<span class="cuota-alert" title="Abono por vencer en ${diasPorVencer} días">⚠️</span>`
      : "";
    tr.innerHTML = `
      <td>
        <input type="checkbox" class="form-check-input" ${estaSeleccionada ? "checked" : ""} ${puedeSeleccionar ? "" : "disabled"} ${bloqueada ? `title="Debes registrar primero el abono ${primeraPendiente}"` : ""}>
      </td>
      <td>${cuota.nroCuota}</td>
      <td>${formatDate(cuota.fechaVencimiento)} ${alertaHtml}</td>
      <td>${formatMoney(cuota.monto)}</td>
      <td>${formatMoney(cuota.montoPagado)}</td>
      <td>${formatMoney(cuota.saldo)}</td>
      <td>${estadoPill(cuota.estado)}</td>
      <td class="codigo-banco-cell">${codigoBanco}</td>
      <td>${fuenteBadge}</td>
      <td class="text-nowrap">${fechaCodigo}</td>
      <td>
        <button type="button" class="btn btn-outline-secondary btn-sm btn-edit-codigo" ${puedeEditarCodigo ? "" : "disabled"}>Editar</button>
      </td>
    `;
    const checkbox = tr.querySelector("input");
    if (checkbox) {
      checkbox.addEventListener("change", (event) => {
        if (event.target.checked) {
          deudasState.seleccionCuotas.set(cuota.cuotaId, cuota);
        } else {
          deudasState.seleccionCuotas.delete(cuota.cuotaId);
        }
        renderCuotas();
      });
    }
    const editarBtn = tr.querySelector(".btn-edit-codigo");
    if (editarBtn) {
      editarBtn.addEventListener("click", () => abrirModalCodigoBanco(cuota));
    }
    tbody.appendChild(tr);
  });

  if (abrirPagoBtn) {
    abrirPagoBtn.disabled = deudasState.seleccionCuotas.size === 0;
  }
  if (abrirDeudaBtn) {
    abrirDeudaBtn.disabled = true;
  }

  if (secuenciaInfo) {
    if (primeraPendiente != null) {
      secuenciaInfo.textContent = `Debes registrar primero el abono ${primeraPendiente} antes de registrar abonos posteriores.`;
      secuenciaInfo.classList.remove("d-none");
    } else {
      secuenciaInfo.textContent = "";
      secuenciaInfo.classList.add("d-none");
    }
  }
}

function renderCodigoPagoBancoFuenteBadge(fuente) {
  const label = resolveCodigoPagoBancoFuenteLabel(fuente);
  let clase = "codigo-banco-legacy";
  if (fuente === "MANUAL_CUOTA") {
    clase = "codigo-banco-manual";
  } else if (fuente === "AUTOCOMPLETADO_PAGO") {
    clase = "codigo-banco-auto";
  }
  return `<span class="codigo-banco-badge ${clase}">${label}</span>`;
}

function resolveCodigoPagoBancoFuenteLabel(fuente) {
  if (fuente === "MANUAL_CUOTA") {
    return "Manual cuota";
  }
  if (fuente === "AUTOCOMPLETADO_PAGO") {
    return "Auto pago";
  }
  return "Sin fuente";
}

async function abrirModalCodigoBanco(cuota) {
  const modalEl = document.getElementById("codigoBancoModal");
  if (!modalEl || !window.bootstrap?.Modal) return;
  if (!cuota?.cuotaId) return;

  limpiarModalCodigoBanco();
  const modal = bootstrap.Modal.getOrCreateInstance(modalEl);
  modal.show();
  setCodigoBancoLoadingState(true, "Cargando...");

  try {
    const http = await getHttp();
    const url = `/api/cuotas/${cuota.cuotaId}/detalle`;
    const response = http ? await http.get(url) : await fetchJson(url);
    const data = response?.data || response || null;
    if (!data) {
      showToastLocal("No se encontro el detalle de la cuota", "warning");
      return;
    }
    deudasState.cuotaCodigoBanco = data;
    renderDetalleCodigoBanco(data);
    setCodigoBancoLoadingState(false);
  } catch (error) {
    showError(error, "No se pudo cargar el detalle de la cuota");
    setCodigoBancoLoadingState(false);
  }
}

function renderDetalleCodigoBanco(detalle) {
  if (!detalle) return;
  const label = document.getElementById("codigoBancoModalLabel");
  if (label) {
    label.textContent = `Abono ${detalle.nroCuota || "-"}`;
  }
  const comprobante = document.getElementById("codigoBancoComprobante");
  if (comprobante) {
    const tipo = detalle.comprobanteTipo ? detalle.comprobanteTipo.replace("_", " ") : "-";
    const numero = detalle.comprobanteNumero || "-";
    comprobante.textContent = `${tipo} ${numero}`;
  }
  const cliente = document.getElementById("codigoBancoCliente");
  if (cliente) {
    const partes = [detalle.clienteNombre, detalle.clienteDocumento].filter(Boolean);
    cliente.textContent = partes.length ? partes.join(" | ") : "-";
  }
  const nroCuota = document.getElementById("codigoBancoNroCuota");
  if (nroCuota) {
    nroCuota.value = detalle.nroCuota != null ? String(detalle.nroCuota) : "-";
  }
  const estadoBadge = document.getElementById("codigoBancoEstadoBadge");
  if (estadoBadge) {
    estadoBadge.innerHTML = estadoPill(detalle.estado);
  }
  const fechaVenc = document.getElementById("codigoBancoFechaVencimiento");
  if (fechaVenc) {
    fechaVenc.value = formatDate(detalle.fechaVencimiento);
  }
  const monto = document.getElementById("codigoBancoMonto");
  if (monto) {
    monto.value = formatMoney(detalle.monto);
  }
  const fechaPago = document.getElementById("codigoBancoFechaPago");
  if (fechaPago) {
    fechaPago.value = formatDate(detalle.fechaPago);
  }
  const observacion = document.getElementById("codigoBancoObservacion");
  if (observacion) {
    observacion.value = detalle.observacion || "-";
  }
  const input = document.getElementById("codigoBancoInput");
  if (input) {
    input.value = detalle.codigoPagoBanco || "";
  }
  const fuenteEl = document.getElementById("codigoBancoFuenteActual");
  if (fuenteEl) {
    fuenteEl.textContent = resolveCodigoPagoBancoFuenteLabel(detalle.codigoPagoBancoFuente);
  }
  const fechaEl = document.getElementById("codigoBancoFechaActual");
  if (fechaEl) {
    fechaEl.textContent = detalle.codigoPagoBancoFecha ? formatDateTime(detalle.codigoPagoBancoFecha) : "-";
  }
  const usuarioEl = document.getElementById("codigoBancoUsuarioActual");
  if (usuarioEl) {
    const nombre = detalle.codigoPagoBancoUsuarioNombre;
    const id = detalle.codigoPagoBancoUsuarioId;
    usuarioEl.textContent = nombre && id ? `${nombre} (ID ${id})` : (nombre || (id ? `ID ${id}` : "-"));
  }

  const origenActualEl = document.getElementById("codigoBancoOrigenActual");
  if (origenActualEl) {
    origenActualEl.textContent = detalle.origenDeuda || "-";
  }
  const origenRealEl = document.getElementById("codigoBancoOrigenReal");
  if (origenRealEl) {
    origenRealEl.textContent = detalle.origenReal || "-";
  }
  const origenSelect = document.getElementById("codigoBancoOrigenSelect");
  if (origenSelect) {
    origenSelect.value = detalle.origenDeuda || "LETRAS";
  }

  const estadoUpper = String(detalle.estado || "").toUpperCase();
  const esAnulada = estadoUpper === "ANULADA";
  toggleCodigoBancoEdicion(!esAnulada);
  toggleOrigenDeudaEdicion(!esAnulada);
  limpiarConfirmacionOrigenModal();
  if (!esAnulada) {
    input?.focus();
  }
}

function mostrarConfirmacionOrigen(origenReal, origenDeuda, onConfirm) {
  const modalEl = document.getElementById("origenConfirmModal");
  if (!modalEl || !window.bootstrap?.Modal) {
    onConfirm?.();
    return;
  }
  limpiarConfirmacionOrigenModal();
  deudasState.origenConfirmReal = origenReal;
  deudasState.origenConfirmDeuda = origenDeuda;
  deudasState.origenConfirmCallback = onConfirm;
  deudasState.origenConfirmSeconds = 5;
  actualizarModalConfirmacionOrigen();

  const modal = bootstrap.Modal.getOrCreateInstance(modalEl);
  modal.show();

  deudasState.origenConfirmTimer = window.setInterval(() => {
    deudasState.origenConfirmSeconds -= 1;
    if (deudasState.origenConfirmSeconds <= 0) {
      deudasState.origenConfirmSeconds = 0;
      window.clearInterval(deudasState.origenConfirmTimer);
      deudasState.origenConfirmTimer = null;
    }
    actualizarModalConfirmacionOrigen();
  }, 1000);
}

function actualizarModalConfirmacionOrigen() {
  const mensaje = document.getElementById("origenConfirmMensaje");
  const btn = document.getElementById("origenConfirmBtn");
  if (!mensaje || !btn) return;
  const origenReal = deudasState.origenConfirmReal || "-";
  const origenDeuda = deudasState.origenConfirmDeuda || "-";
  mensaje.textContent = `Esta deuda nacio como ${origenReal} segun el comprobante original. ` +
    `Estas intentando registrarla como ${origenDeuda}. ¿Deseas continuar?`;
  if (deudasState.origenConfirmSeconds > 0) {
    btn.disabled = true;
    btn.textContent = `Confirmar (${deudasState.origenConfirmSeconds})`;
  } else {
    btn.disabled = false;
    btn.textContent = "Confirmar";
  }
}

function confirmarCambioOrigenDeuda() {
  if (deudasState.origenConfirmSeconds > 0) {
    return;
  }
  const callback = deudasState.origenConfirmCallback;
  limpiarConfirmacionOrigenModal();
  if (typeof callback === "function") {
    callback();
  }
  const modalEl = document.getElementById("origenConfirmModal");
  if (modalEl && window.bootstrap?.Modal) {
    bootstrap.Modal.getOrCreateInstance(modalEl).hide();
  }
}

function limpiarConfirmacionOrigenModal() {
  if (deudasState.origenConfirmTimer) {
    window.clearInterval(deudasState.origenConfirmTimer);
  }
  deudasState.origenConfirmTimer = null;
  deudasState.origenConfirmSeconds = 0;
  deudasState.origenConfirmReal = null;
  deudasState.origenConfirmDeuda = null;
  deudasState.origenConfirmCallback = null;
  const mensaje = document.getElementById("origenConfirmMensaje");
  if (mensaje) {
    mensaje.textContent = "";
  }
  const btn = document.getElementById("origenConfirmBtn");
  if (btn) {
    btn.disabled = true;
    btn.textContent = "Confirmar (5)";
  }
}

function toggleOrigenDeudaEdicion(enabled) {
  const select = document.getElementById("codigoBancoOrigenSelect");
  const noEditable = document.getElementById("codigoBancoOrigenNoEditable");
  if (select) {
    select.disabled = !enabled;
  }
  if (noEditable) {
    noEditable.classList.toggle("d-none", enabled);
  }
}

function toggleCodigoBancoEdicion(enabled) {
  const input = document.getElementById("codigoBancoInput");
  if (input) {
    input.readOnly = !enabled;
  }
  actualizarEstadoGuardarCodigoBanco();
}

function limpiarModalCodigoBanco() {
  deudasState.cuotaCodigoBanco = null;
  const fields = [
    "codigoBancoComprobante",
    "codigoBancoCliente"
  ];
  fields.forEach((id) => {
    const el = document.getElementById(id);
    if (el) el.textContent = "-";
  });
  const label = document.getElementById("codigoBancoModalLabel");
  if (label) {
    label.textContent = "Abono -";
  }
  const inputFields = [
    "codigoBancoNroCuota",
    "codigoBancoFechaVencimiento",
    "codigoBancoMonto",
    "codigoBancoFechaPago"
  ];
  inputFields.forEach((id) => {
    const el = document.getElementById(id);
    if (el) el.value = "-";
  });
  const observacion = document.getElementById("codigoBancoObservacion");
  if (observacion) {
    observacion.value = "-";
  }
  const estadoBadge = document.getElementById("codigoBancoEstadoBadge");
  if (estadoBadge) {
    estadoBadge.innerHTML = "-";
  }
  const input = document.getElementById("codigoBancoInput");
  if (input) {
    input.value = "";
    input.readOnly = true;
  }
  const fuenteEl = document.getElementById("codigoBancoFuenteActual");
  if (fuenteEl) {
    fuenteEl.textContent = "-";
  }
  const fechaEl = document.getElementById("codigoBancoFechaActual");
  if (fechaEl) {
    fechaEl.textContent = "-";
  }
  const usuarioEl = document.getElementById("codigoBancoUsuarioActual");
  if (usuarioEl) {
    usuarioEl.textContent = "-";
  }
  const origenActual = document.getElementById("codigoBancoOrigenActual");
  if (origenActual) {
    origenActual.textContent = "-";
  }
  const origenReal = document.getElementById("codigoBancoOrigenReal");
  if (origenReal) {
    origenReal.textContent = "-";
  }
  const origenSelect = document.getElementById("codigoBancoOrigenSelect");
  if (origenSelect) {
    origenSelect.value = "LETRAS";
    origenSelect.disabled = true;
  }
  const noEditable = document.getElementById("codigoBancoOrigenNoEditable");
  if (noEditable) {
    noEditable.classList.add("d-none");
  }
  limpiarConfirmacionOrigenModal();
  setCodigoBancoLoadingState(false);
}

async function guardarCodigoBanco() {
  if (deudasState.guardandoCodigoBanco) return;
  const cuota = deudasState.cuotaCodigoBanco;
  if (!cuota || !cuota.cuotaId) return;
  if (String(cuota.estado || "").toUpperCase() === "ANULADA") return;

  const input = document.getElementById("codigoBancoInput");
  const codigo = input?.value?.trim() || "";
  const codigoActual = (cuota.codigoPagoBanco || "").trim();
  const cambioCodigo = codigo !== codigoActual;

  const origenSelect = document.getElementById("codigoBancoOrigenSelect");
  const origenNuevo = origenSelect?.value || "";
  const origenActual = cuota.origenDeuda || "";
  const cambioOrigen = origenNuevo && origenActual && origenNuevo !== origenActual;

  if (!cambioCodigo && !cambioOrigen) {
    showToastLocal("No hay cambios para guardar", "info");
    return;
  }

  const origenReal = cuota.origenReal || "";
  const requiereConfirmacion = cambioOrigen && origenReal && origenNuevo !== origenReal;

  const ejecutar = () => ejecutarGuardarCambiosCuota({
    cuotaId: cuota.cuotaId,
    codigo,
    cambioCodigo,
    origenNuevo,
    cambioOrigen
  });

  if (requiereConfirmacion) {
    mostrarConfirmacionOrigen(origenReal, origenNuevo, ejecutar);
    return;
  }
  ejecutar();
}

async function ejecutarGuardarCambiosCuota(payload) {
  setCodigoBancoLoadingState(true, "Guardando...");
  try {
    const http = await getHttp();
    let detalleActualizado = deudasState.cuotaCodigoBanco;
    if (payload.cambioOrigen) {
      const urlOrigen = `/api/cuotas/${payload.cuotaId}/origen-deuda`;
      const payloadOrigen = { origenDeuda: payload.origenNuevo };
      const respOrigen = http ? await http.put(urlOrigen, payloadOrigen)
        : await fetchJson(urlOrigen, "PUT", payloadOrigen);
      detalleActualizado = respOrigen?.data || respOrigen || detalleActualizado;
      deudasState.cuotaCodigoBanco = detalleActualizado;
      if (deudasState.clienteSeleccionado?.clienteId) {
        await cargarComprobantes(deudasState.clienteSeleccionado.clienteId);
      }
    }
    if (payload.cambioCodigo) {
      const urlCodigo = `/api/cuotas/${payload.cuotaId}/codigo-banco`;
      const payloadCodigo = { codigoPagoBanco: payload.codigo || null };
      const respCodigo = http ? await http.put(urlCodigo, payloadCodigo)
        : await fetchJson(urlCodigo, "PUT", payloadCodigo);
      detalleActualizado = respCodigo?.data || respCodigo || detalleActualizado;
      deudasState.cuotaCodigoBanco = detalleActualizado;
    }

    actualizarCuotaEstado(detalleActualizado);
    renderCuotas();
    renderDetalleCodigoBanco(detalleActualizado);
    showToastLocal("Cambios guardados", "success");
  } catch (error) {
    showError(error, "No se pudo guardar los cambios");
  } finally {
    setCodigoBancoLoadingState(false);
  }
}

function actualizarCuotaEstado(cuotaActualizada) {
  if (!cuotaActualizada || !cuotaActualizada.cuotaId) return;
  const idx = (deudasState.cuotas || []).findIndex((c) => c.cuotaId === cuotaActualizada.cuotaId);
  if (idx >= 0) {
    deudasState.cuotas[idx] = { ...deudasState.cuotas[idx], ...cuotaActualizada };
  }
  if (deudasState.seleccionCuotas.has(cuotaActualizada.cuotaId)) {
    const actual = deudasState.seleccionCuotas.get(cuotaActualizada.cuotaId) || {};
    deudasState.seleccionCuotas.set(cuotaActualizada.cuotaId, { ...actual, ...cuotaActualizada });
  }
}

function setCodigoBancoLoadingState(isLoading, label) {
  deudasState.guardandoCodigoBanco = isLoading;
  const btn = document.getElementById("guardarCodigoBancoBtn");
  if (!btn) return;
  if (isLoading) {
    if (!btn.dataset.originalLabel) {
      btn.dataset.originalLabel = btn.innerHTML;
    }
    btn.disabled = true;
    btn.innerHTML = `<span class="spinner-border spinner-border-sm me-1"></span>${label || "Guardando..."}`;
    return;
  }
  actualizarEstadoGuardarCodigoBanco();
  if (btn.dataset.originalLabel) {
    btn.innerHTML = btn.dataset.originalLabel;
    delete btn.dataset.originalLabel;
  }
}

function actualizarEstadoGuardarCodigoBanco() {
  const btn = document.getElementById("guardarCodigoBancoBtn");
  if (!btn || deudasState.guardandoCodigoBanco) return;
  const detalle = deudasState.cuotaCodigoBanco;
  const esAnulada = String(detalle?.estado || "").toUpperCase() === "ANULADA";
  const tieneDetalle = Boolean(detalle?.cuotaId);
  btn.disabled = esAnulada || !tieneDetalle;
}

function actualizarResumen(resumen) {
  const resumenTotal = document.getElementById("resumenTotal");
  const resumenPagado = document.getElementById("resumenPagado");
  const resumenSaldo = document.getElementById("resumenSaldo");
  if (!resumenTotal || !resumenPagado || !resumenSaldo) return;

  if (!resumen) {
    resumenTotal.textContent = "-";
    resumenPagado.textContent = "-";
    resumenSaldo.textContent = "-";
    return;
  }
  resumenTotal.textContent = formatMoney(resumen.total);
  resumenPagado.textContent = formatMoney(resumen.totalPagado);
  resumenSaldo.textContent = formatMoney(resumen.totalSaldo);
}

function actualizarResumenDeuda(resumen) {
  const numero = document.getElementById("deudaResumenNumero");
  const fecha = document.getElementById("deudaResumenFecha");
  const subtotal = document.getElementById("deudaResumenSubtotal");
  const igv = document.getElementById("deudaResumenIgv");
  const total = document.getElementById("deudaResumenTotal");
  const saldo = document.getElementById("deudaResumenSaldo");
  const alerta = document.getElementById("deudaResumenAlerta");
  const guardarBtn = document.getElementById("guardarDeudaBtn");
  const modalLabel = document.getElementById("deudaModalComprobante");
  if (!numero || !fecha || !subtotal || !igv || !total || !saldo || !alerta || !guardarBtn) return;

  if (!resumen) {
    numero.textContent = "-";
    fecha.textContent = "-";
    subtotal.textContent = "S/ 0.00";
    igv.textContent = "S/ 0.00";
    total.textContent = "S/ 0.00";
    saldo.textContent = "S/ 0.00";
    alerta.classList.add("d-none");
    guardarBtn.disabled = true;
    toggleInputsDeuda(true);
    deudasState.deudaOrigenReal = null;
    actualizarOrigenRegistro();
    return;
  }

  numero.textContent = resumen.numero || "-";
  if (modalLabel) {
    modalLabel.textContent = resumen.numero || "-";
  }
  fecha.textContent = resumen.fechaEmision ? formatDateTime(resumen.fechaEmision) : "-";
  subtotal.textContent = formatMoney(resumen.subtotal);
  igv.textContent = formatMoney(resumen.igv);
  total.textContent = formatMoney(resumen.total);
  saldo.textContent = formatMoney(resumen.saldo != null ? resumen.saldo : resumen.total);

  if (resumen.tieneDeudaGenerada) {
    alerta.textContent = "Este comprobante ya tiene deuda generada.";
    alerta.classList.remove("d-none");
    guardarBtn.disabled = true;
    toggleInputsDeuda(true);
  } else {
    alerta.classList.add("d-none");
    guardarBtn.disabled = false;
    toggleInputsDeuda(false);
  }
  deudasState.deudaOrigenReal = resumen.origenReal || "DESCONOCIDO";
  actualizarOrigenRegistro();
}

function toggleInputsDeuda(disabled) {
  const tipo = document.getElementById("deudaTipo");
  const cuotas = document.getElementById("deudaCuotas");
  const dias = document.getElementById("deudaFrecuencia");
  const fecha = document.getElementById("deudaFechaPrimerVencimiento");
  if (tipo) tipo.disabled = disabled;
  if (cuotas) cuotas.disabled = disabled;
  if (dias) dias.disabled = disabled;
  if (fecha) fecha.disabled = disabled;
  actualizarBotonGuardarDeuda();
}

function actualizarOrigenRegistro() {
  const origenRealEl = document.getElementById("deudaOrigenReal");
  const origenInfoEl = document.getElementById("deudaOrigenInfo");
  const origenSelect = document.getElementById("deudaTipo");

  const origenReal = deudasState.deudaOrigenReal || "DESCONOCIDO";
  const conocido = origenReal !== "DESCONOCIDO";
  deudasState.deudaOrigenConocido = conocido;

  if (origenRealEl) {
    origenRealEl.textContent = origenReal;
  }
  if (origenInfoEl) {
    if (!conocido) {
      origenInfoEl.textContent = "El comprobante no tiene tipo de pago definido.";
      origenInfoEl.classList.remove("d-none");
    } else {
      origenInfoEl.textContent = "";
      origenInfoEl.classList.add("d-none");
    }
  }

  const origenSeleccionado = (origenSelect?.value || "LETRAS").trim().toUpperCase();
  const mismatch = conocido && origenSeleccionado && origenSeleccionado !== origenReal;

  actualizarAdvertenciaOrigenRegistro(mismatch, origenReal, origenSeleccionado);
  if (mismatch) {
    if (!deudasState.deudaOrigenMismatch || deudasState.deudaOrigenSeleccionado !== origenSeleccionado) {
      iniciarConfirmacionOrigenRegistro();
    }
  } else {
    limpiarConfirmacionOrigenRegistro();
  }
  deudasState.deudaOrigenMismatch = mismatch;
  deudasState.deudaOrigenSeleccionado = origenSeleccionado;
  actualizarBotonGuardarDeuda();
}

function actualizarAdvertenciaOrigenRegistro(mismatch, origenReal, origenSeleccionado) {
  const alerta = document.getElementById("deudaOrigenWarning");
  if (!alerta) return;
  if (!mismatch) {
    alerta.textContent = "";
    alerta.classList.add("d-none");
    return;
  }
  alerta.textContent = `⚠️ El comprobante indica origen ${origenReal}. ` +
    `Vas a registrar la deuda como ${origenSeleccionado}.`;
  alerta.classList.remove("d-none");
}

function iniciarConfirmacionOrigenRegistro() {
  if (deudasState.deudaOrigenTimer) {
    window.clearInterval(deudasState.deudaOrigenTimer);
  }
  deudasState.deudaOrigenSeconds = 5;
  actualizarBotonGuardarDeuda();
  deudasState.deudaOrigenTimer = window.setInterval(() => {
    deudasState.deudaOrigenSeconds -= 1;
    if (deudasState.deudaOrigenSeconds <= 0) {
      deudasState.deudaOrigenSeconds = 0;
      window.clearInterval(deudasState.deudaOrigenTimer);
      deudasState.deudaOrigenTimer = null;
    }
    actualizarBotonGuardarDeuda();
  }, 1000);
}

function limpiarConfirmacionOrigenRegistro() {
  if (deudasState.deudaOrigenTimer) {
    window.clearInterval(deudasState.deudaOrigenTimer);
  }
  deudasState.deudaOrigenTimer = null;
  deudasState.deudaOrigenSeconds = 0;
  actualizarBotonGuardarDeuda();
}

function actualizarBotonGuardarDeuda() {
  const btn = document.getElementById("guardarDeudaBtn");
  if (!btn) return;
  const bloqueado = !deudasState.deudaResumen || deudasState.deudaResumen.tieneDeudaGenerada;
  if (bloqueado) {
    btn.disabled = true;
    btn.textContent = "Guardar";
    return;
  }
  if (deudasState.deudaOrigenMismatch) {
    if (deudasState.deudaOrigenSeconds > 0) {
      btn.disabled = true;
      btn.textContent = `Confirmar (${deudasState.deudaOrigenSeconds})`;
    } else {
      btn.disabled = false;
      btn.textContent = "Confirmar y registrar";
    }
    return;
  }
  btn.disabled = false;
  btn.textContent = "Guardar";
}

async function cargarPagos(comprobanteId) {
  const list = document.getElementById("pagosList");
  if (list) {
    list.innerHTML = '<div class="deudas-empty">Cargando abonos...</div>';
  }
  try {
    const http = await getHttp();
    const response = http ? await http.get(`/api/deudas/comprobantes/${comprobanteId}/pagos`)
      : await fetchJson(`/api/deudas/comprobantes/${comprobanteId}/pagos`);
    deudasState.pagos = response?.data || response || [];
    renderPagos();
  } catch (error) {
    showError(error, "No se pudieron cargar los abonos");
    if (list) {
      list.innerHTML = '<div class="deudas-empty">Error al cargar abonos</div>';
    }
  }
}

function renderPagos() {
  const list = document.getElementById("pagosList");
  if (!list) return;

  const comprobante = deudasState.comprobanteSeleccionado;
  if (!comprobante) {
    list.innerHTML = '<div class="deudas-empty">Selecciona un comprobante</div>';
    return;
  }

  const pagos = deudasState.pagos || [];
  if (!pagos.length) {
    list.innerHTML = '<div class="deudas-empty">Sin abonos registrados</div>';
    return;
  }

  list.innerHTML = "";
  pagos.forEach((pago) => {
    const card = document.createElement("div");
    card.className = "pago-card";
    const evidenciasHtml = renderEvidencias(pago.evidencias || [], pago.pagoId);
    const detalleHtml = (pago.detalle || []).map((det) => {
      return `<li>Abono ${det.nroCuota}: ${formatMoney(det.montoAplicado)}</li>`;
    }).join("");

    card.innerHTML = `
      <div class="d-flex justify-content-between align-items-start">
        <div>
          <h6 class="mb-1">${formatDateTime(pago.fechaPago)}</h6>
          <small class="text-muted">${escapeHtml(pago.banco || "-")} - Ref: ${escapeHtml(pago.referenciaBanco || "-")}</small>
        </div>
        <strong>${formatMoney(pago.montoTotal)}</strong>
      </div>
      <div class="mt-2">
        <small class="text-muted">Usuario: ${escapeHtml(pago.usuarioNombre || "-")}</small>
      </div>
      ${pago.observacion ? `<div class="mt-1"><small class="text-muted">Obs: ${escapeHtml(pago.observacion)}</small></div>` : ""}
      <div class="mt-2">
        <div class="pago-evidencias">${evidenciasHtml || '<span class="text-muted">Sin evidencias</span>'}</div>
      </div>
      <div class="mt-2">
        <ul class="mb-0">${detalleHtml}</ul>
      </div>
    `;
    list.appendChild(card);
  });
}

function abrirModalPago() {
  const modalEl = document.getElementById("pagoModal");
  if (!modalEl || !window.bootstrap?.Modal) return;

  const comprobante = deudasState.comprobanteSeleccionado;
  if (!comprobante) return;

  const detalle = document.getElementById("pagoDetalle");
  detalle.innerHTML = "";
  const secuenciaMsg = document.getElementById("cuotaSecuencialModalMsg");
  const primeraPendiente = obtenerPrimeraPendiente(deudasState.cuotas || []);

  deudasState.seleccionCuotas.forEach((cuota) => {
    const tr = document.createElement("tr");
    tr.dataset.cuotaId = cuota.cuotaId;
    const nroCuota = Number(cuota.nroCuota || 0);
    const bloqueada = primeraPendiente != null && nroCuota > primeraPendiente;
    tr.innerHTML = `
      <td>${cuota.nroCuota}</td>
      <td>${formatMoney(cuota.saldo)}</td>
      <td>
        <input type="number" class="form-control form-control-sm" min="0" step="0.01" value="${formatNumber(cuota.saldo)}" ${bloqueada ? "disabled" : ""}>
      </td>
    `;
    const input = tr.querySelector("input");
    if (!bloqueada) {
      input.addEventListener("input", actualizarMontoTotal);
    }
    detalle.appendChild(tr);
  });

  document.getElementById("pagoModalComprobante").textContent = comprobante.numero || "";
  document.getElementById("pagoFecha").value = toDatetimeLocal(new Date());
  document.getElementById("pagoBanco").value = "";
  document.getElementById("pagoBancoOtro").value = "";
  toggleBancoOtro();
  document.getElementById("pagoReferencia").value = "";
  document.getElementById("pagoObservacion").value = "";

  const evidenciasList = document.getElementById("evidenciasList");
  if (evidenciasList) {
    evidenciasList.innerHTML = "";
  }
  deudasState.evidencias = [];
  evidenciaSeq = 0;
  const evidenciaInput = document.getElementById("evidenciaFiles");
  if (evidenciaInput) evidenciaInput.value = "";
  renderEvidenciasPreview();

  actualizarMontoTotal();
  if (secuenciaMsg) {
    if (primeraPendiente != null) {
      secuenciaMsg.textContent = `Debes registrar primero el abono ${primeraPendiente} antes de registrar abonos posteriores.`;
      secuenciaMsg.classList.remove("d-none");
    } else {
      secuenciaMsg.textContent = "";
      secuenciaMsg.classList.add("d-none");
    }
  }
  const modal = bootstrap.Modal.getOrCreateInstance(modalEl);
  modal.show();
}

function abrirModalDeuda() {
  const comprobante = deudasState.comprobanteSeleccionado;
  if (!comprobante) {
    showToastLocal("Selecciona un comprobante", "warning");
    return;
  }

  const modalEl = document.getElementById("deudaModal");
  if (!modalEl || !window.bootstrap?.Modal) return;

  cargarResumenDeuda(comprobante.comprobanteId)
    .then(() => {
      const fechaDefault = resolverFechaBaseResumen(deudasState.deudaResumen);
      document.getElementById("deudaTipo").value = "LETRAS";
      document.getElementById("deudaCuotas").value = "";
      document.getElementById("deudaFrecuencia").value = "";
      document.getElementById("deudaFechaPrimerVencimiento").value = fechaDefault || "";
      renderPreviewDeuda();
      actualizarOrigenRegistro();

      const modal = bootstrap.Modal.getOrCreateInstance(modalEl);
      modal.show();
    })
    .catch((error) => {
      showError(error, "No se pudo cargar el resumen del comprobante");
    });
}

function manejarEvidenciasSeleccionadas(event) {
  const files = Array.from(event.target.files || []);
  event.target.value = "";
  if (!files.length) return;
  for (const file of files) {
    if (deudasState.evidencias.length >= MAX_EVIDENCIAS) {
      showToastLocal(`Maximo ${MAX_EVIDENCIAS} evidencias`, "warning");
      break;
    }
    if (!file.type || !EVIDENCIA_MIME_PERMITIDO.includes(file.type)) {
      showToastLocal("Solo se permiten imagenes jpg/png/webp", "warning");
      continue;
    }
    if (file.size > MAX_EVIDENCIA_BYTES) {
      showToastLocal("Cada imagen debe pesar maximo 5MB", "warning");
      continue;
    }
    const previewUrl = URL.createObjectURL(file);
    deudasState.evidencias.push({
      id: ++evidenciaSeq,
      file,
      nombre: file.name,
      mime: file.type,
      fecha: new Date(),
      previewUrl
    });
  }
  renderEvidenciasPreview();
}

function renderEvidenciasPreview() {
  const container = document.getElementById("evidenciasList");
  const uploadBtn = document.getElementById("evidenciaUploadBtn");
  if (!container) return;
  if (uploadBtn) {
    uploadBtn.disabled = deudasState.evidencias.length >= MAX_EVIDENCIAS;
  }
  if (!deudasState.evidencias.length) {
    container.innerHTML = '<div class="text-muted small">Sin evidencias cargadas</div>';
    return;
  }
  container.innerHTML = "";
  deudasState.evidencias.forEach((ev) => {
    const item = document.createElement("div");
    item.className = "evidencia-item";
    item.dataset.id = String(ev.id);
    item.innerHTML = `
      <img class="evidencia-thumb" src="${escapeAttr(ev.previewUrl)}" alt="Evidencia">
      <div class="evidencia-info">
        <div class="evidencia-nombre">${escapeHtml(ev.nombre || "")}</div>
        <div class="evidencia-meta">${formatDateTimeLocal(ev.fecha)}</div>
        <div class="evidencia-actions">
          <button type="button" class="btn btn-link btn-sm p-0 me-2" data-action="ver">Ver</button>
          <button type="button" class="btn btn-link btn-sm p-0 text-danger" data-action="eliminar">Eliminar</button>
        </div>
      </div>
    `;
    item.querySelector("[data-action='ver']").addEventListener("click", () => {
      abrirEvidenciaPreview(ev.previewUrl, ev.nombre);
    });
    item.querySelector("[data-action='eliminar']").addEventListener("click", () => {
      eliminarEvidencia(ev.id);
    });
    container.appendChild(item);
  });
}

function abrirEvidenciaPreview(url, nombre) {
  const modalEl = document.getElementById("evidenciaPreviewModal");
  const img = document.getElementById("evidenciaPreviewImg");
  const label = document.getElementById("evidenciaPreviewNombre");
  if (!modalEl || !img || !window.bootstrap?.Modal) return;
  img.src = url;
  if (label) label.textContent = nombre || "Evidencia";
  const modal = bootstrap.Modal.getOrCreateInstance(modalEl);
  modal.show();
}

function eliminarEvidencia(id) {
  const idx = deudasState.evidencias.findIndex(ev => ev.id === id);
  if (idx >= 0) {
    const ev = deudasState.evidencias[idx];
    if (ev?.previewUrl) {
      URL.revokeObjectURL(ev.previewUrl);
    }
    deudasState.evidencias.splice(idx, 1);
    renderEvidenciasPreview();
  }
}

function toggleBancoOtro() {
  const bancoSelect = document.getElementById("pagoBanco");
  const bancoOtro = document.getElementById("pagoBancoOtro");
  if (!bancoSelect || !bancoOtro) return;
  const esOtro = bancoSelect.value === "OTRO";
  bancoOtro.classList.toggle("d-none", !esOtro);
  bancoOtro.disabled = !esOtro;
  if (!esOtro) {
    bancoOtro.value = "";
  }
}

function actualizarMontoTotal() {
  const rows = document.querySelectorAll("#pagoDetalle tr");
  let total = 0;
  rows.forEach((row) => {
    const input = row.querySelector("input");
    const value = parseFloat(input?.value || "0");
    if (!Number.isNaN(value)) {
      total += value;
    }
  });
  document.getElementById("pagoMonto").value = formatNumber(total);
}

async function registrarDeuda() {
  const comprobante = deudasState.comprobanteSeleccionado;
  if (!comprobante) {
    showToastLocal("Selecciona un comprobante", "warning");
    return;
  }
  if (deudasState.deudaResumen?.tieneDeudaGenerada || (deudasState.cuotas || []).length) {
    showToastLocal("Ya existe deuda generada para este comprobante", "warning");
    return;
  }

  const origenDeuda = (document.getElementById("deudaTipo").value || "LETRAS").trim().toUpperCase();
  const cuotas = parseInt(document.getElementById("deudaCuotas").value || "0", 10);
  const dias = parseInt(document.getElementById("deudaFrecuencia").value || "0", 10);
  if (!cuotas || cuotas < 1) {
    showToastLocal("Cantidad de cuotas requerida", "warning");
    return;
  }
  if (!dias || dias < 1) {
    showToastLocal("Días entre cuotas requerido", "warning");
    return;
  }

  const origenReal = deudasState.deudaOrigenReal || "DESCONOCIDO";
  const origenRealConocido = origenReal !== "DESCONOCIDO";
  const mismatch = origenRealConocido && origenDeuda && origenDeuda !== origenReal;
  if (mismatch && deudasState.deudaOrigenSeconds > 0) {
    showToastLocal("Confirma el origen antes de registrar la deuda", "warning");
    return;
  }
  const confirmOverride = mismatch && deudasState.deudaOrigenSeconds === 0;

  let fechaPrimerVencimiento = document.getElementById("deudaFechaPrimerVencimiento").value;
  if (!fechaPrimerVencimiento) {
    fechaPrimerVencimiento = resolverFechaBaseResumen(deudasState.deudaResumen);
  }

  const payload = {
    origenDeuda,
    confirmOverride,
    cuotas,
    diasEntreCuotas: dias,
    fechaPrimerVencimiento: fechaPrimerVencimiento || null
  };

  try {
    const http = await getHttp();
    const url = `/api/cuotasv3/comprobantes/${comprobante.comprobanteId}/generar-deuda`;
    const response = http ? await http.post(url, payload) : await fetchJson(url, "POST", payload);
    const data = response?.data || response || {};
    deudasState.cuotas = data.cuotas || [];
    deudasState.resumen = data.resumen || null;
    if (deudasState.comprobanteSeleccionado) {
      deudasState.comprobanteSeleccionado.estado = "AL_DIA";
    }
    if (deudasState.deudaResumen) {
      deudasState.deudaResumen.tieneDeudaGenerada = true;
    }
    renderCuotas();
    renderComprobantes();

    const modalEl = document.getElementById("deudaModal");
    if (modalEl && window.bootstrap?.Modal) {
      bootstrap.Modal.getOrCreateInstance(modalEl).hide();
    }

    await cargarClientes();
    if (deudasState.clienteSeleccionado) {
      await cargarComprobantes(deudasState.clienteSeleccionado.clienteId);
    }
    if (comprobante) {
      await Promise.all([
        cargarCuotas(comprobante.comprobanteId),
        cargarPagos(comprobante.comprobanteId)
      ]);
    }
    showToastLocal("Deuda generada correctamente", "success");
  } catch (error) {
    showError(error, "No se pudo generar la deuda");
  }
}

async function subirEvidencias() {
  if (!deudasState.evidencias.length) {
    return [];
  }
  if (deudasState.evidencias.length > MAX_EVIDENCIAS) {
    throw new Error(`Maximo ${MAX_EVIDENCIAS} evidencias`);
  }
  const uploads = deudasState.evidencias.map((ev) => uploadEvidencia(ev.file, ev.nombre, ev.mime));
  return Promise.all(uploads);
}

async function uploadEvidencia(file, nombre, mime) {
  if (!file) {
    throw new Error("No se encontro la evidencia a subir");
  }
  const formData = new FormData();
  formData.append("file", file);
  formData.append("folder", EVIDENCIA_UPLOAD_FOLDER);
  const resp = await authFetch(EVIDENCIA_UPLOAD_ENDPOINT, {
    method: "POST",
    body: formData,
    credentials: "include",
    headers: { "X-Requested-With": "XMLHttpRequest" }
  });
  if (!resp.ok) {
    const detail = await resp.json().catch(() => ({}));
    const msg = detail?.message || "No se pudo subir la evidencia";
    throw new Error(msg);
  }
  const data = await resp.json();
  const url = data?.url;
  if (!url) {
    throw new Error("El servicio de subida no devolvio URL");
  }
  return {
    url,
    nombre: nombre || file.name || "",
    mime: mime || file.type || ""
  };
}

async function registrarPago() {
  if (deudasState.guardandoPago) return;
  const comprobante = deudasState.comprobanteSeleccionado;
  if (!comprobante) return;

  const detalleRows = Array.from(document.querySelectorAll("#pagoDetalle tr"));
  const detalle = detalleRows.map((row) => {
    const cuotaId = Number(row.dataset.cuotaId);
    const input = row.querySelector("input");
    const montoAplicado = parseFloat(input?.value || "0");
    return { cuotaId, montoAplicado };
  }).filter((item) => item.montoAplicado > 0);

  if (!detalle.length) {
    showToastLocal("Selecciona al menos un abono con monto valido", "warning");
    return;
  }

  const bancoSelect = document.getElementById("pagoBanco");
  const bancoOtro = document.getElementById("pagoBancoOtro");
  const bancoSeleccionado = bancoSelect?.value?.trim() || "";
  const bancoFinal = bancoSeleccionado === "OTRO"
    ? (bancoOtro?.value?.trim() || "")
    : bancoSeleccionado;
  if (bancoSeleccionado === "OTRO" && !bancoFinal) {
    showToastLocal("Ingresa el banco", "warning");
    bancoOtro?.focus();
    return;
  }
  const referenciaBanco = document.getElementById("pagoReferencia").value.trim();
  if (!referenciaBanco) {
    showToastLocal("Referencia bancaria requerida", "warning");
    return;
  }

  setPagoLoadingState(true, "Guardando...");
  let evidencias = [];
  try {
    evidencias = await subirEvidencias();
  } catch (error) {
    const msg = error?.message || "No se pudieron subir las evidencias";
    showToastLocal(msg, "danger");
    setPagoLoadingState(false);
    return;
  }

  const payload = {
    comprobanteId: comprobante.comprobanteId,
    fechaPago: document.getElementById("pagoFecha").value || null,
    moneda: document.getElementById("pagoMoneda").value,
    montoTotal: parseFloat(document.getElementById("pagoMonto").value || "0"),
    banco: bancoFinal,
    referenciaBanco,
    observacion: document.getElementById("pagoObservacion").value.trim(),
    evidencias,
    detalle
  };

  try {
    const http = await getHttp();
    const response = http ? await http.post("/api/deudas/pagos", payload)
      : await fetchJson("/api/deudas/pagos", "POST", payload);
    const data = response?.data || response || {};
    const cuotasAplicadas = data.cuotas || [];
    const totalAplicado = payload.montoTotal || 0;
    const mensaje = `Se registro S/ ${formatNumber(totalAplicado)} aplicado a ${detalle.length} abonos`;
    showToastLocal(mensaje, "success");
    limpiarEvidenciasPreview();

    const modalEl = document.getElementById("pagoModal");
    if (modalEl && window.bootstrap?.Modal) {
      bootstrap.Modal.getOrCreateInstance(modalEl).hide();
    }

    deudasState.seleccionCuotas.clear();
    await cargarClientes();
    if (deudasState.clienteSeleccionado) {
      await cargarComprobantes(deudasState.clienteSeleccionado.clienteId);
    }
    if (comprobante) {
      await Promise.all([
        cargarCuotas(comprobante.comprobanteId),
        cargarPagos(comprobante.comprobanteId)
      ]);
    }
  } catch (error) {
    showError(error, "No se pudo registrar el abono");
  } finally {
    setPagoLoadingState(false);
  }
}

function setPagoLoadingState(isLoading, label) {
  deudasState.guardandoPago = isLoading;
  const btn = document.getElementById("guardarPagoBtn");
  if (!btn) return;
  if (isLoading) {
    if (!btn.dataset.originalLabel) {
      btn.dataset.originalLabel = btn.innerHTML;
    }
    btn.disabled = true;
    btn.innerHTML = `<span class="spinner-border spinner-border-sm me-1"></span>${label || "Guardando..."}`;
    return;
  }
  btn.disabled = false;
  if (btn.dataset.originalLabel) {
    btn.innerHTML = btn.dataset.originalLabel;
    delete btn.dataset.originalLabel;
  }
}

function limpiarEvidenciasPreview() {
  deudasState.evidencias.forEach((ev) => {
    if (ev?.previewUrl) {
      URL.revokeObjectURL(ev.previewUrl);
    }
  });
  deudasState.evidencias = [];
  evidenciaSeq = 0;
  renderEvidenciasPreview();
}

function renderEvidencias(evidencias, pagoId) {
  if (!evidencias || evidencias.length === 0) {
    return "";
  }
  return evidencias.map((ev) => {
    const label = ev.nombre || ev.url || "Evidencia";
    const indice = ev.indice != null ? ev.indice : "";
    const url = ev.url || "";
    const meta = [ev.mime, formatDateTime(ev.fecha)].filter(Boolean).join(" | ");
    const metaHtml = meta ? `<small class="text-muted ms-1">${escapeHtml(meta)}</small>` : "";
    const safePagoId = pagoId != null ? String(pagoId) : "";
    const indiceAttr = indice !== "" ? String(indice) : "";
    const dataAttrs = `data-pago-id="${escapeAttr(safePagoId)}" data-evidencia-index="${escapeAttr(indiceAttr)}" data-evidencia-url="${escapeAttr(url)}"`;
    return `<a href="#" class="pago-evidencia-link" ${dataAttrs}>` +
      `<i class="bi bi-paperclip"></i>${escapeHtml(label)}</a>${metaHtml}`;
  }).join(" ");
}

async function manejarClickEvidencia(event) {
  const link = event.target.closest(".pago-evidencia-link");
  if (!link) return;
  event.preventDefault();
  event.stopPropagation();
  const pagoId = link.dataset.pagoId;
  const indice = link.dataset.evidenciaIndex;
  const rawUrl = link.dataset.evidenciaUrl;
  if (!pagoId || indice === "" || indice == null) {
    if (rawUrl) {
      const win = window.open(rawUrl, "_blank");
      if (win) win.opener = null;
    }
    return;
  }
  try {
    const presigned = await fetchEvidenciaPresign(pagoId, indice);
    console.log("PRESIGNED:", presigned);
    const win = window.open(presigned, "_blank");
    if (win) win.opener = null;
  } catch (error) {
    showToastLocal(error?.message || "No se pudo abrir la evidencia", "danger");
  }
}

async function fetchEvidenciaPresign(pagoId, indice) {
  const resp = await authFetch(`${EVIDENCIA_PRESIGN_ENDPOINT}/${pagoId}/evidencias/${indice}/presign`, {
    headers: { "X-Requested-With": "XMLHttpRequest" },
    credentials: "include"
  });
  if (!resp.ok) {
    const detail = await resp.json().catch(() => ({}));
    const msg = detail?.message || "No se pudo obtener la evidencia";
    throw new Error(msg);
  }
  const data = await resp.json().catch(() => ({}));
  if (!data?.url) {
    throw new Error("No se pudo obtener la evidencia");
  }
  return data.url;
}

function estadoPill(estado) {
  const clase = {
    PAGADA: "estado-pagada",
    PENDIENTE: "estado-pendiente",
    VENCIDA: "estado-vencida",
    ANULADA: "estado-anulada"
  }[estado] || "estado-anulada";
  return `<span class="estado-pill ${clase}">${estado || "-"}</span>`;
}

function renderEstado(estado) {
  if (!estado) return "-";
  return estado.replace("_", " ");
}

function renderOrigenDeuda(origen) {
  if (!origen) return "-";
  return origen === "MIXTO" ? "MIXTO" : origen;
}

function renderOrigenDeudaBadge(origen, override) {
  const label = renderOrigenDeuda(origen);
  if (!label || label === "-") return "-";
  const icon = override
    ? ' <span class="origen-deuda-alert" title="origen modificado manualmente">⚠️</span>'
    : "";
  return `${label}${icon}`;
}

function limpiarFormularioDeuda() {
  const tipo = document.getElementById("deudaTipo");
  const cuotas = document.getElementById("deudaCuotas");
  const dias = document.getElementById("deudaFrecuencia");
  const fecha = document.getElementById("deudaFechaPrimerVencimiento");
  const previewBody = document.getElementById("deudaPreviewBody");
  const alerta = document.getElementById("deudaResumenAlerta");
  if (tipo) tipo.value = "LETRAS";
  if (cuotas) cuotas.value = "";
  if (dias) dias.value = "";
  if (fecha) fecha.value = "";
  toggleInputsDeuda(false);
  if (alerta) alerta.classList.add("d-none");
  if (previewBody) {
    previewBody.innerHTML = '<tr><td colspan="3" class="text-center text-muted" id="deudaPreviewEmpty">Complete los datos</td></tr>';
  }
  deudasState.deudaOrigenReal = null;
  deudasState.deudaOrigenConocido = false;
  deudasState.deudaOrigenMismatch = false;
  deudasState.deudaOrigenSeleccionado = null;
  limpiarConfirmacionOrigenRegistro();
  actualizarOrigenRegistro();
}

function resolverFechaBaseResumen(resumen) {
  const fecha = resumen?.fechaEmision || null;
  if (fecha && typeof fecha === "string" && fecha.length >= 10) {
    return fecha.substring(0, 10);
  }
  const hoy = new Date();
  return hoy.toISOString().substring(0, 10);
}

function formatMoney(value) {
  const num = Number(value || 0);
  return `S/ ${num.toFixed(2)}`;
}

function formatNumber(value) {
  const num = Number(value || 0);
  return num.toFixed(2);
}

function formatDate(value) {
  if (!value) return "-";
  return value;
}

function formatDateTime(value) {
  if (!value) return "-";
  return value.replace("T", " ").substring(0, 16);
}

function renderPreviewDeuda() {
  const tbody = document.getElementById("deudaPreviewBody");
  if (!tbody) return;

  const resumen = deudasState.deudaResumen;
  const cuotas = parseInt(document.getElementById("deudaCuotas").value || "0", 10);
  const dias = parseInt(document.getElementById("deudaFrecuencia").value || "0", 10);
  const fechaBase = document.getElementById("deudaFechaPrimerVencimiento").value
    || resolverFechaBaseResumen(resumen);
  const total = Number(resumen?.total || 0);

  if (!resumen || !cuotas || cuotas < 1 || !dias || dias < 1 || !fechaBase || Number.isNaN(total) || total <= 0) {
    tbody.innerHTML = '<tr><td colspan="3" class="text-center text-muted" id="deudaPreviewEmpty">Complete los datos</td></tr>';
    return;
  }

  const totalCentimos = Math.round(total * 100);
  const base = Math.floor(totalCentimos / cuotas);
  let acumulado = 0;
  const baseDate = parseFechaLocalISO(fechaBase);
  if (!baseDate) {
    tbody.innerHTML = '<tr><td colspan="3" class="text-center text-muted" id="deudaPreviewEmpty">Fecha inválida</td></tr>';
    return;
  }

  tbody.innerHTML = "";
  for (let i = 1; i <= cuotas; i += 1) {
    const montoCentimos = (i === cuotas) ? (totalCentimos - acumulado) : base;
    acumulado += montoCentimos;
    const monto = (montoCentimos / 100).toFixed(2);
    const fecha = sumarDias(baseDate, (i - 1) * dias);
    const fechaTexto = formatDate(fecha.toISOString().substring(0, 10));

    const tr = document.createElement("tr");
    tr.innerHTML = `
      <td>${i}</td>
      <td>${fechaTexto}</td>
      <td class="text-end">S/ ${monto}</td>
    `;
    tbody.appendChild(tr);
  }
}

function formatDateTimeLocal(value) {
  if (!value) return "-";
  const date = value instanceof Date ? value : new Date(value);
  if (Number.isNaN(date.getTime())) return "-";
  const pad = (n) => String(n).padStart(2, "0");
  return `${pad(date.getDate())}/${pad(date.getMonth() + 1)}/${date.getFullYear()} ${pad(date.getHours())}:${pad(date.getMinutes())}`;
}

function toDatetimeLocal(date) {
  const pad = (n) => String(n).padStart(2, "0");
  return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())}T${pad(date.getHours())}:${pad(date.getMinutes())}`;
}

function obtenerPrimeraPendiente(cuotas) {
  if (!Array.isArray(cuotas) || !cuotas.length) {
    return null;
  }
  for (const cuota of cuotas) {
    const saldo = Number(cuota.saldo || 0);
    const estado = String(cuota.estado || "").toUpperCase();
    if (estado !== "ANULADA" && saldo > 0) {
      return Number(cuota.nroCuota || 0);
    }
  }
  return null;
}

function obtenerDiasPorVencer(cuota) {
  if (!cuota || String(cuota.estado || "").toUpperCase() !== "PENDIENTE") {
    return null;
  }
  const fecha = parseFechaLocal(cuota.fechaVencimiento);
  if (!fecha) return null;
  const hoy = inicioDia(new Date());
  const vencimiento = inicioDia(fecha);
  const diffMs = vencimiento.getTime() - hoy.getTime();
  const diffDias = Math.round(diffMs / 86400000);
  if (diffDias < 0 || diffDias > POR_VENCER_DIAS) {
    return null;
  }
  return diffDias;
}

function inicioDia(date) {
  return new Date(date.getFullYear(), date.getMonth(), date.getDate());
}

function parseFechaLocal(value) {
  if (!value) return null;
  if (value instanceof Date) return value;
  if (typeof value !== "string") return null;
  if (value.includes("T")) {
    const d = new Date(value);
    return Number.isNaN(d.getTime()) ? null : d;
  }
  const parts = value.split("-");
  if (parts.length === 3) {
    const year = Number(parts[0]);
    const month = Number(parts[1]) - 1;
    const day = Number(parts[2]);
    if (Number.isNaN(year) || Number.isNaN(month) || Number.isNaN(day)) {
      return null;
    }
    return new Date(year, month, day);
  }
  const fallback = new Date(value);
  return Number.isNaN(fallback.getTime()) ? null : fallback;
}

function parseFechaLocalISO(value) {
  if (!value || typeof value !== "string") return null;
  const parts = value.split("-");
  if (parts.length !== 3) return null;
  const year = Number(parts[0]);
  const month = Number(parts[1]);
  const day = Number(parts[2]);
  if (Number.isNaN(year) || Number.isNaN(month) || Number.isNaN(day)) {
    return null;
  }
  return new Date(year, month - 1, day);
}

function sumarDias(date, dias) {
  const nueva = new Date(date.getFullYear(), date.getMonth(), date.getDate());
  nueva.setDate(nueva.getDate() + dias);
  return nueva;
}

async function fetchJson(url, method = "GET", body = null) {
  const options = {
    method,
    headers: { "Content-Type": "application/json", "X-Requested-With": "XMLHttpRequest" },
    credentials: "include"
  };
  if (body) {
    options.body = JSON.stringify(body);
  }
  const res = await authFetch(url, options);
  if (!res.ok) {
    const err = await res.json().catch(() => ({}));
    throw { response: { data: err, status: res.status } };
  }
  return res.json();
}

function showError(error, fallback) {
  const message = error?.response?.data?.message || error?.response?.data?.detail || fallback;
  showToastLocal(message || fallback, "danger");
}

function showToastLocal(message, type) {
  const toastFn = window.showToast;
  if (typeof toastFn === "function" && toastFn !== showToastLocal) {
    toastFn(message, 4000, type || "info");
    return;
  }
  alert(message);
}

function escapeHtml(value) {
  return String(value || "").replace(/[&<>"']/g, (m) => ({
    "&": "&amp;",
    "<": "&lt;",
    ">": "&gt;",
    '"': "&quot;",
    "'": "&#39;",
  }[m]));
}

function escapeAttr(value) {
  return escapeHtml(value).replace(/"/g, "&quot;");
}
