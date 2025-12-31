let deudasState = {
  vendedores: [],
  vendedorSeleccionado: null,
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
  pagoModalTipo: null,
  cuotaCodigoBanco: null,
  codigoBancoTipo: null,
  guardandoCodigoBanco: false,
  pagoEdit: null,
  pagoEditTipo: null,
  pagoEditEvidencias: [],
  guardandoPagoEdit: false,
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
let pagoEditEvidenciaSeq = 0;
const CUENTAS_ABONO = {
  BCP: "191-2604454-0-15",
  BBVA: "191-2604454-0-14",
  INTERBANK: "191-2604454-0-13"
};
const PAGO_MODAL_CONFIG = {
  LETRAS: {
    tipo: "LETRAS",
    modalId: "pagoModal",
    modalComprobanteId: "pagoModalComprobante",
    fechaId: "pagoFecha",
    bancoId: "pagoBanco",
    bancoOtroId: "pagoBancoOtro",
    referenciaId: "pagoReferencia",
    monedaId: "pagoMoneda",
    montoId: "pagoMonto",
    observacionId: "pagoObservacion",
    detalleId: "pagoDetalle",
    secuenciaMsgId: "cuotaSecuencialModalMsg",
    evidenciaListId: "evidenciasList",
    evidenciaInputId: "evidenciaFiles",
    evidenciaUploadBtnId: "evidenciaUploadBtn",
    guardarBtnId: "guardarPagoBtn"
  },
  ABONOS: {
    tipo: "ABONOS",
    modalId: "pagoAbonoModal",
    modalComprobanteId: "pagoAbonoModalComprobante",
    fechaId: "pagoAbonoFecha",
    bancoId: "pagoAbonoBanco",
    cuentaId: "pagoAbonoCuenta",
    cuentaCopyBtnId: "pagoAbonoCuentaCopyBtn",
    monedaId: "pagoAbonoMoneda",
    montoId: "pagoAbonoMonto",
    observacionId: "pagoAbonoObservacion",
    detalleId: "pagoAbonoDetalle",
    secuenciaMsgId: "cuotaSecuencialAbonoMsg",
    evidenciaListId: "evidenciasAbonoList",
    evidenciaInputId: "evidenciasAbonoInput",
    evidenciaUploadBtnId: "evidenciasAbonoUploadBtn",
    guardarBtnId: "guardarAbonoBtn"
  }
};
const PAGO_EDIT_CONFIG = {
  LETRAS: {
    tipo: "LETRAS",
    modalId: "pagoEditarModal",
    modalComprobanteId: "pagoEditComprobante",
    fechaId: "pagoEditFecha",
    montoId: "pagoEditMonto",
    usuarioId: "pagoEditUsuario",
    detalleId: "pagoEditDetalle",
    bancoId: "pagoEditBanco",
    bancoOtroId: "pagoEditBancoOtro",
    referenciaId: "pagoEditReferencia",
    observacionId: "pagoEditObservacion",
    evidenciaListId: "pagoEditEvidenciasList",
    evidenciaInputId: "pagoEditEvidenciasInput",
    evidenciaAddBtnId: "pagoEditAgregarEvidenciaBtn",
    guardarBtnId: "pagoEditGuardarBtn"
  },
  ABONOS: {
    tipo: "ABONOS",
    modalId: "pagoEditarAbonoModal",
    modalComprobanteId: "pagoEditAbonoComprobante",
    fechaId: "pagoEditAbonoFecha",
    montoId: "pagoEditAbonoMonto",
    usuarioId: "pagoEditAbonoUsuario",
    detalleId: "pagoEditAbonoDetalle",
    bancoId: "pagoEditAbonoBanco",
    cuentaId: "pagoEditAbonoCuenta",
    cuentaCopyBtnId: "pagoEditAbonoCuentaCopyBtn",
    observacionId: "pagoEditAbonoObservacion",
    evidenciaListId: "pagoEditAbonoEvidenciasList",
    evidenciaInputId: "pagoEditAbonoEvidenciasInput",
    evidenciaAddBtnId: "pagoEditAbonoAgregarEvidenciaBtn",
    guardarBtnId: "pagoEditAbonoGuardarBtn",
    warningId: "pagoEditAbonoCuentaWarning"
  }
};

document.addEventListener("DOMContentLoaded", () => {
  const vendedorSearch = document.getElementById("vendedorSearch");
  const vendedorFilter = document.getElementById("vendedorFilter");
  const clienteSearch = document.getElementById("clienteSearch");
  const clienteFilter = document.getElementById("clienteFilter");
  const comprobanteSearch = document.getElementById("comprobanteSearch");
  const cuotaSearch = document.getElementById("cuotaSearch");
  const pagoSearch = document.getElementById("pagoSearch");
  const abrirPagoBtn = document.getElementById("abrirPagoBtn");
  const abrirDeudaBtn = document.getElementById("abrirDeudaBtn");
  const verAbonosBtn = document.getElementById("verAbonosBtn");
  const eliminarDeudaBtn = document.getElementById("eliminarDeudaBtn");
  const evidenciaInput = document.getElementById("evidenciaFiles");
  const evidenciaUploadBtn = document.getElementById("evidenciaUploadBtn");
  const evidenciaAbonoInput = document.getElementById("evidenciasAbonoInput");
  const evidenciaAbonoUploadBtn = document.getElementById("evidenciasAbonoUploadBtn");
  const guardarPagoBtn = document.getElementById("guardarPagoBtn");
  const guardarAbonoBtn = document.getElementById("guardarAbonoBtn");
  const guardarDeudaBtn = document.getElementById("guardarDeudaBtn");
  const guardarCodigoBancoBtn = document.getElementById("guardarCodigoBancoBtn");
  const bancoSelect = document.getElementById("pagoBanco");
  const bancoAbonoSelect = document.getElementById("pagoAbonoBanco");
  const cuentaAbonoCopyBtn = document.getElementById("pagoAbonoCuentaCopyBtn");
  const pagoReferencia = document.getElementById("pagoReferencia");
  const pagoEditGuardarBtn = document.getElementById("pagoEditGuardarBtn");
  const pagoEditAgregarEvidenciaBtn = document.getElementById("pagoEditAgregarEvidenciaBtn");
  const pagoEditEvidenciasInput = document.getElementById("pagoEditEvidenciasInput");
  const pagoEditBancoSelect = document.getElementById("pagoEditBanco");
  const pagoEditAbonoGuardarBtn = document.getElementById("pagoEditAbonoGuardarBtn");
  const pagoEditAbonoAgregarEvidenciaBtn = document.getElementById("pagoEditAbonoAgregarEvidenciaBtn");
  const pagoEditAbonoEvidenciasInput = document.getElementById("pagoEditAbonoEvidenciasInput");
  const pagoEditAbonoBancoSelect = document.getElementById("pagoEditAbonoBanco");
  const pagoEditAbonoCuentaCopyBtn = document.getElementById("pagoEditAbonoCuentaCopyBtn");
  const codigoBancoAbonoSelect = document.getElementById("codigoBancoAbonoBanco");
  const codigoBancoAbonoCuentaCopyBtn = document.getElementById("codigoBancoAbonoCuentaCopyBtn");
  const pagoModalEl = document.getElementById("pagoModal");
  const pagoAbonoModalEl = document.getElementById("pagoAbonoModal");
  const pagoEditModalEl = document.getElementById("pagoEditarModal");
  const pagoEditAbonoModalEl = document.getElementById("pagoEditarAbonoModal");
  const deudaModalEl = document.getElementById("deudaModal");
  const codigoBancoModalEl = document.getElementById("codigoBancoModal");
  const deudaTipo = document.getElementById("deudaTipo");
  const deudaCuotas = document.getElementById("deudaCuotas");
  const deudaFrecuencia = document.getElementById("deudaFrecuencia");
  const deudaFecha = document.getElementById("deudaFechaPrimerVencimiento");

  vendedorSearch?.addEventListener("input", renderVendedores);
  vendedorFilter?.addEventListener("change", renderVendedores);
  clienteSearch?.addEventListener("input", renderClientes);
  clienteFilter?.addEventListener("change", renderClientes);
  comprobanteSearch?.addEventListener("input", renderComprobantes);
  cuotaSearch?.addEventListener("input", renderCuotas);
  pagoSearch?.addEventListener("input", renderPagos);
  abrirPagoBtn?.addEventListener("click", abrirModalPago);
  abrirDeudaBtn?.addEventListener("click", abrirModalDeuda);
  verAbonosBtn?.addEventListener("click", abrirAbonosRegistrados);
  eliminarDeudaBtn?.addEventListener("click", eliminarDeuda);
  evidenciaUploadBtn?.addEventListener("click", () => evidenciaInput?.click());
  evidenciaInput?.addEventListener("change", manejarEvidenciasSeleccionadas);
  evidenciaAbonoUploadBtn?.addEventListener("click", () => evidenciaAbonoInput?.click());
  evidenciaAbonoInput?.addEventListener("change", manejarEvidenciasSeleccionadas);
  guardarPagoBtn?.addEventListener("click", registrarPago);
  guardarAbonoBtn?.addEventListener("click", registrarPago);
  guardarDeudaBtn?.addEventListener("click", registrarDeuda);
  guardarCodigoBancoBtn?.addEventListener("click", guardarCodigoBanco);
  bancoSelect?.addEventListener("change", toggleBancoOtro);
  bancoAbonoSelect?.addEventListener("change", actualizarCuentaAbono);
  cuentaAbonoCopyBtn?.addEventListener("click", copiarCuentaAbono);
  pagoReferencia?.addEventListener("input", actualizarAdvertenciaReferenciaPago);
  pagoEditGuardarBtn?.addEventListener("click", guardarPagoEditado);
  pagoEditAgregarEvidenciaBtn?.addEventListener("click", () => pagoEditEvidenciasInput?.click());
  pagoEditEvidenciasInput?.addEventListener("change", manejarEvidenciasEditSeleccionadas);
  pagoEditBancoSelect?.addEventListener("change", toggleBancoOtroEditar);
  pagoEditAbonoGuardarBtn?.addEventListener("click", guardarPagoEditado);
  pagoEditAbonoAgregarEvidenciaBtn?.addEventListener("click", () => pagoEditAbonoEvidenciasInput?.click());
  pagoEditAbonoEvidenciasInput?.addEventListener("change", manejarEvidenciasEditSeleccionadas);
  pagoEditAbonoBancoSelect?.addEventListener("change", actualizarCuentaAbonoEdit);
  pagoEditAbonoCuentaCopyBtn?.addEventListener("click", copiarCuentaAbonoEdit);
  codigoBancoAbonoSelect?.addEventListener("change", actualizarCuentaAbonoCodigoBanco);
  codigoBancoAbonoCuentaCopyBtn?.addEventListener("click", copiarCuentaAbonoCodigoBanco);
  pagoModalEl?.addEventListener("hidden.bs.modal", () => limpiarEvidenciasPreview("LETRAS"));
  pagoAbonoModalEl?.addEventListener("hidden.bs.modal", () => limpiarEvidenciasPreview("ABONOS"));
  pagoEditModalEl?.addEventListener("hidden.bs.modal", limpiarPagoEdicion);
  pagoEditAbonoModalEl?.addEventListener("hidden.bs.modal", limpiarPagoEdicion);
  deudaModalEl?.addEventListener("hidden.bs.modal", limpiarFormularioDeuda);
  codigoBancoModalEl?.addEventListener("hidden.bs.modal", limpiarModalCodigoBanco);
  deudaTipo?.addEventListener("change", () => {
    renderPreviewDeuda();
    actualizarOrigenRegistro();
  });
  deudaCuotas?.addEventListener("input", renderPreviewDeuda);
  deudaFrecuencia?.addEventListener("input", renderPreviewDeuda);
  deudaFecha?.addEventListener("change", renderPreviewDeuda);
  document.addEventListener("click", manejarClickEvidencia);

  cargarVendedores();
  cargarClientes();
  renderComprobantes();
  renderCuotas();
  renderPagos();
});

async function getHttp() {
  if (window.httpReady) {
    return window.httpReady;
  }
  return null;
}

function getSearchValue(id) {
  return (document.getElementById(id)?.value || "").trim().toLowerCase();
}

function renderEmptyState(icon, text) {
  const safeText = escapeHtml(text || "");
  return `
    <div class="deudas-empty">
      <i class="bi ${icon}"></i>
      <span>${safeText}</span>
    </div>
  `;
}

function actualizarChipSeleccion(element, text, activo) {
  if (!element) return;
  element.textContent = text;
  element.classList.add("deudas-chip");
  element.classList.remove(
    "bg-slate-100",
    "text-slate-500",
    "bg-sky-50",
    "text-sky-700",
    "ring-1",
    "ring-sky-200",
    "deudas-chip--selected",
    "deudas-chip--muted"
  );
  element.classList.add(activo ? "deudas-chip--selected" : "deudas-chip--muted");
}

function esVendedorActivo(vendedor) {
  if (!vendedor) return true;
  if (typeof vendedor.activo === "boolean") return vendedor.activo;
  const estado = String(vendedor.estado || vendedor.estadoRegistro || "").toLowerCase();
  if (!estado) return true;
  return estado !== "inactivo" && estado !== "inactiva";
}

function resolveTipoComprobante(numero) {
  const value = String(numero || "").trim().toUpperCase();
  if (value.startsWith("F")) return "Factura";
  if (value.startsWith("B")) return "Boleta";
  if (value.startsWith("N")) return "Nota";
  return "";
}

function buildComprobanteSearchText(comprobante, cliente) {
  const numero = comprobante?.numero || "";
  const tipo = resolveTipoComprobante(numero);
  const clienteNombre = cliente?.nombre || "";
  const estado = comprobante?.estado || "";
  const origen = comprobante?.origenDeuda || "";
  const origenLocal = comprobante?.origenLocal || "";
  return `${numero} ${tipo} ${clienteNombre} ${estado} ${origen} ${origenLocal}`.toLowerCase();
}

function buildCuotaSearchText(cuota) {
  const parts = [
    cuota?.nroCuota,
    cuota?.codigoPagoBanco,
    cuota?.referenciaPago,
    cuota?.estado,
    formatDate(cuota?.fechaVencimiento),
    formatDate(cuota?.fechaPago),
    formatDateTime(cuota?.codigoPagoBancoFecha)
  ];
  return parts
    .map((value) => String(value || ""))
    .filter((value) => value && value !== "-")
    .join(" ")
    .toLowerCase();
}

function buildPagoSearchText(pago) {
  const parts = [
    pago?.banco,
    pago?.referenciaBanco,
    formatDateTime(pago?.fechaPago),
    pago?.usuarioNombre,
    pago?.observacion
  ];
  return parts
    .map((value) => String(value || ""))
    .filter((value) => value && value !== "-")
    .join(" ")
    .toLowerCase();
}

function actualizarHintAcciones(comprobante) {
  const hint = document.getElementById("abonosActionHint");
  if (!hint) return;
  if (!comprobante) {
    hint.textContent = "Seleccione un comprobante";
    hint.classList.remove("hidden");
    return;
  }
  hint.textContent = "";
  hint.classList.add("hidden");
}

function abrirAbonosRegistrados() {
  const comprobante = deudasState.comprobanteSeleccionado;
  if (!comprobante?.comprobanteId) return;
  const params = new URLSearchParams();
  params.set("comprobanteId", comprobante.comprobanteId);
  if (comprobante.numero) {
    params.set("numero", comprobante.numero);
  }
  if (comprobante.origenLocal) {
    params.set("origen", comprobante.origenLocal);
  }
  const url = `/facturacion/cuotasv3/abonos-registrados?${params.toString()}`;
  const win = window.open(url, "_blank");
  if (win) {
    win.opener = null;
  } else {
    window.location.href = url;
  }
}

function obtenerPagoContexto(tipo) {
  const resolved = tipo || deudasState.pagoModalTipo || (esOrigenLocalLetras() ? "LETRAS" : "ABONOS");
  return PAGO_MODAL_CONFIG[resolved] || PAGO_MODAL_CONFIG.ABONOS;
}

function obtenerPagoEditContexto(tipo) {
  const resolved = tipo || deudasState.pagoEditTipo || (esOrigenLocalLetras() ? "LETRAS" : "ABONOS");
  return PAGO_EDIT_CONFIG[resolved] || PAGO_EDIT_CONFIG.LETRAS;
}

async function cargarVendedores() {
  const list = document.getElementById("vendedoresList");
  if (list) {
    list.innerHTML = renderEmptyState("bi-hourglass-split", "Cargando vendedores...");
  }
  try {
    const http = await getHttp();
    const response = http
      ? await http.get("/api/funcionarios/vendedores")
      : await fetchJson("/api/funcionarios/vendedores");
    deudasState.vendedores = response?.data || response || [];
    renderVendedores();
  } catch (error) {
    showError(error, "No se pudieron cargar los vendedores");
    if (list) {
      list.innerHTML = renderEmptyState("bi-exclamation-triangle", "Error al cargar vendedores");
    }
  }
}

function renderVendedores() {
  const list = document.getElementById("vendedoresList");
  const count = document.getElementById("vendedoresCount");
  if (!list) return;

  const term = getSearchValue("vendedorSearch");
  const filtro = document.getElementById("vendedorFilter")?.value || "todos";
  let vendedores = deudasState.vendedores || [];

  vendedores = vendedores.filter((vendedor) => {
    if (filtro === "activos" && !esVendedorActivo(vendedor)) return false;
    if (filtro === "inactivos" && esVendedorActivo(vendedor)) return false;
    if (!term) return true;
    const nombre = String(vendedor.nombreCompleto || vendedor.nombre || "").toLowerCase();
    return nombre.includes(term);
  });

  if (count) {
    count.textContent = vendedores.length;
  }
  if (!vendedores.length) {
    const mensaje = term || filtro !== "todos" ? "Sin resultados" : "Sin vendedores";
    list.innerHTML = renderEmptyState("bi-person-x", mensaje);
    return;
  }

  list.innerHTML = "";
  vendedores.forEach((vendedor) => {
    const card = document.createElement("div");
    card.className = "deudas-card";
    const seleccionado = deudasState.vendedorSeleccionado?.id === vendedor.id;
    if (seleccionado) {
      card.classList.add("active");
    }
    card.innerHTML = `
      <div class="deudas-card-title-row">
        <h6 class="deudas-card-title">${escapeHtml(vendedor.nombreCompleto || vendedor.nombre || "")}</h6>
      </div>
    `;
    card.addEventListener("click", () => seleccionarVendedor(vendedor));
    list.appendChild(card);
  });
}

async function seleccionarVendedor(vendedor) {
  deudasState.vendedorSeleccionado = vendedor;
  deudasState.clientes = [];
  deudasState.clienteSeleccionado = null;
  deudasState.comprobanteSeleccionado = null;
  deudasState.comprobantes = [];
  deudasState.cuotas = [];
  deudasState.pagos = [];
  deudasState.seleccionCuotas.clear();
  renderVendedores();
  renderClientes();
  renderComprobantes();
  renderCuotas();
  renderPagos();
  await cargarClientes();
}

async function cargarClientes() {
  const vendedorId = deudasState.vendedorSeleccionado?.id;
  if (!vendedorId) {
    deudasState.clientes = [];
    renderClientes();
    return;
  }
  const list = document.getElementById("clientesList");
  if (list) {
    list.innerHTML = renderEmptyState("bi-hourglass-split", "Cargando clientes...");
  }
  try {
    const http = await getHttp();
    const url = `/api/deudas/vendedores/${vendedorId}/clientes`;
    const response = http ? await http.get(url) : await fetchJson(url);
    deudasState.clientes = response?.data || response || [];
    renderClientes();
  } catch (error) {
    showError(error, "No se pudieron cargar los clientes");
    if (list) {
      list.innerHTML = renderEmptyState("bi-exclamation-triangle", "Error al cargar clientes");
    }
  }
}

function renderClientes() {
  const list = document.getElementById("clientesList");
  const count = document.getElementById("clientesCount");
  const label = document.getElementById("vendedorSeleccionadoLabel");
  if (!list || !count) return;

  const vendedor = deudasState.vendedorSeleccionado;
  const vendedorNombre = vendedor?.nombreCompleto || vendedor?.nombre || "";
  actualizarChipSeleccion(label, vendedorNombre || "Sin vendedor", Boolean(vendedorNombre));
  if (!vendedor) {
    count.textContent = "0";
    list.innerHTML = renderEmptyState("bi-person", "Seleccione un vendedor");
    return;
  }

  const term = getSearchValue("clienteSearch");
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
    list.innerHTML = renderEmptyState(
      "bi-people",
      term ? "Sin resultados" : "Sin clientes con credito"
    );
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
      <div class="deudas-card-title-row">
        <div class="min-w-0">
          <h6 class="deudas-card-title">${escapeHtml(cliente.nombre || "")}</h6>
          <small>${escapeHtml(cliente.documento || "")}</small>
        </div>
      </div>
      <div class="deudas-card-meta">
        <div class="deudas-meta">
          <span>Deuda: ${formatMoney(cliente.totalDeudaPendiente)}</span>
          <span>Abonos vencidos: ${cliente.cantCuotasVencidas || 0}</span>
        </div>
        <div class="deudas-meta">
          <span>Abonos pendientes: ${cliente.cantCuotasPendientes || 0}</span>
          <span>Ult. venc.: ${formatDate(cliente.ultimoVencimiento)}</span>
        </div>
        <div class="deudas-meta">
          <span>Prox. venc.: ${formatDate(cliente.proximoVencimiento)}</span>
        </div>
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
  const vendedorId = deudasState.vendedorSeleccionado?.id;
  const list = document.getElementById("comprobantesList");
  if (list) {
    list.innerHTML = renderEmptyState("bi-hourglass-split", "Cargando comprobantes...");
  }
  if (!vendedorId) {
    if (list) {
      list.innerHTML = renderEmptyState("bi-person", "Seleccione un vendedor");
    }
    return;
  }
  try {
    const http = await getHttp();
    const url = `/api/deudas/vendedores/${vendedorId}/clientes/${clienteId}/comprobantes`;
    const response = http ? await http.get(url)
      : await fetchJson(url);
    deudasState.comprobantes = response?.data || response || [];
    renderComprobantes();
  } catch (error) {
    showError(error, "No se pudieron cargar los comprobantes");
    if (list) {
      list.innerHTML = renderEmptyState("bi-exclamation-triangle", "Error al cargar comprobantes");
    }
  }
}

function renderComprobantes() {
  const list = document.getElementById("comprobantesList");
  const count = document.getElementById("comprobantesCount");
  const label = document.getElementById("clienteSeleccionadoLabel");
  if (!list || !count) return;

  if (!deudasState.vendedorSeleccionado) {
    actualizarChipSeleccion(label, "Sin cliente", false);
    list.innerHTML = renderEmptyState("bi-person", "Seleccione un vendedor");
    count.textContent = "0";
    return;
  }

  const cliente = deudasState.clienteSeleccionado;
  if (!cliente) {
    actualizarChipSeleccion(label, "Sin cliente", false);
    list.innerHTML = renderEmptyState("bi-people", "Seleccione un cliente");
    count.textContent = "0";
    return;
  }

  actualizarChipSeleccion(label, cliente.nombre || "Cliente seleccionado", true);
  const term = getSearchValue("comprobanteSearch");
  let comprobantes = deudasState.comprobantes || [];
  if (term) {
    comprobantes = comprobantes.filter((comp) => {
      return buildComprobanteSearchText(comp, cliente).includes(term);
    });
  }
  count.textContent = comprobantes.length;

  if (!comprobantes.length) {
    list.innerHTML = renderEmptyState(
      "bi-receipt",
      term ? "Sin resultados" : "Sin comprobantes de credito"
    );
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
      <div class="deudas-card-title-row">
        <div class="min-w-0">
          <h6 class="deudas-card-title">${escapeHtml(comp.numero || "")}</h6>
          <small>Emision: ${formatDateTime(comp.fechaEmisionReal)}</small>
        </div>
      </div>
      <div class="deudas-card-meta">
        <div class="deudas-meta">
          <span>Total: ${formatMoney(comp.total)}</span>
          <span>Pagado: ${formatMoney(comp.totalPagado)}</span>
        </div>
        <div class="deudas-meta">
          <span>Saldo: ${formatMoney(comp.saldo)}</span>
          <span>Estado: <span class="deudas-chip deudas-chip--muted">${renderEstado(comp.estado)}</span></span>
        </div>
        <div class="deudas-meta">
          <span>Origen:</span>
          ${renderOrigenDeudaBadge(comp.origenDeuda, comp.origenOverride)}
        </div>
        <div class="deudas-meta">
          <span>Origen local:</span>
          <span class="deudas-chip deudas-chip--muted">${renderOrigenDeuda(comp.origenLocal)}</span>
        </div>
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
  const list = document.getElementById("cuotasList");
  const pagoCopy = resolvePagoCopy();
  if (list) {
    list.innerHTML = renderEmptyState("bi-hourglass-split", `Cargando ${pagoCopy.plural}...`);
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
    showError(error, `No se pudieron cargar los ${pagoCopy.plural}`);
    if (list) {
      list.innerHTML = renderEmptyState("bi-exclamation-triangle", `Error al cargar ${pagoCopy.plural}`);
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
  const list = document.getElementById("cuotasList");
  const label = document.getElementById("comprobanteSeleccionadoLabel");
  const abrirPagoBtn = document.getElementById("abrirPagoBtn");
  const abrirDeudaBtn = document.getElementById("abrirDeudaBtn");
  const verAbonosBtn = document.getElementById("verAbonosBtn");
  const secuenciaInfo = document.getElementById("cuotaSecuencialInfo");

  if (!list) return;

  const comprobante = deudasState.comprobanteSeleccionado;
  actualizarUiPagoOrigen();
  actualizarHintAcciones(comprobante);
  if (!comprobante) {
    actualizarChipSeleccion(label, "Sin comprobante", false);
    list.innerHTML = renderEmptyState("bi-receipt", "Seleccione un comprobante");
    if (abrirPagoBtn) abrirPagoBtn.disabled = true;
    if (abrirDeudaBtn) abrirDeudaBtn.disabled = true;
    if (verAbonosBtn) verAbonosBtn.disabled = true;
    actualizarResumen(null);
    actualizarEliminarDeudaBtn();
    return;
  }

  actualizarChipSeleccion(label, comprobante.numero || "Comprobante", true);
  if (verAbonosBtn) verAbonosBtn.disabled = !comprobante.comprobanteId;
  const cuotas = deudasState.cuotas || [];
  const primeraPendiente = obtenerPrimeraPendiente(cuotas);
  const pagoCopy = resolvePagoCopy();
  const term = getSearchValue("cuotaSearch");

  actualizarResumen(deudasState.resumen);

  if (!cuotas.length) {
    const mensajeVacio = comprobante.estado === "PENDIENTE_DEUDA"
      ? "Sin deuda generada"
      : `Sin ${pagoCopy.plural} registrados`;
    list.innerHTML = renderEmptyState("bi-cash-coin", mensajeVacio);
    if (abrirPagoBtn) abrirPagoBtn.disabled = true;
    if (abrirDeudaBtn) {
      const puedeGenerar = comprobante.estado === "PENDIENTE_DEUDA";
      abrirDeudaBtn.disabled = !puedeGenerar;
    }
    if (secuenciaInfo) {
      secuenciaInfo.textContent = "";
      secuenciaInfo.classList.add("hidden");
    }
    actualizarEliminarDeudaBtn();
    return;
  }

  const cuotasFiltradas = term
    ? cuotas.filter((cuota) => buildCuotaSearchText(cuota).includes(term))
    : cuotas;

  if (!cuotasFiltradas.length) {
    list.innerHTML = renderEmptyState("bi-search", "Sin resultados");
    if (abrirPagoBtn) {
      abrirPagoBtn.disabled = deudasState.seleccionCuotas.size === 0;
    }
    if (abrirDeudaBtn) {
      abrirDeudaBtn.disabled = true;
    }
    actualizarEliminarDeudaBtn();
    if (secuenciaInfo) {
      if (primeraPendiente != null) {
        secuenciaInfo.textContent = `Debes registrar primero ${pagoCopy.articulo} ${pagoCopy.singular} ${primeraPendiente} antes de registrar ${pagoCopy.plural} posteriores.`;
        secuenciaInfo.classList.remove("hidden");
      } else {
        secuenciaInfo.textContent = "";
        secuenciaInfo.classList.add("hidden");
      }
    }
    return;
  }

  list.innerHTML = "";
  cuotasFiltradas.forEach((cuota) => {
    const card = document.createElement("div");
    const saldo = Number(cuota.saldo || 0);
    const mostrarLetras = esOrigenLetras(cuota.origenDeuda);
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
    const puedeSeleccionar = saldo > 0 && cuota.estado !== "ANULADA" && !bloqueada;
    const diasPorVencer = obtenerDiasPorVencer(cuota);
    const alertaHtml = diasPorVencer != null
      ? `<span class="deudas-alert" title="${pagoCopy.capital} por vencer en ${diasPorVencer} días">⚠️</span>`
      : "";
    const letraId = cuota.letraId;
    const confirmarBtn = mostrarLetras
      ? (letraId
        ? `<button type="button" class="btn btn-outline-success btn-sm deudas-btn" disabled title="Letra ${letraId}">` +
          `Letra ${letraId}</button>`
        : '<button type="button" class="btn btn-outline-success btn-sm deudas-btn btn-confirmar-letra" title="Confirmar letra">' +
          '<i class="bi bi-check2-circle me-1"></i>Confirmar</button>')
      : "";
    const pdfBtn = mostrarLetras
      ? '<button type="button" class="btn btn-outline-danger btn-sm deudas-btn btn-pdf-letras" title="PDF letras">' +
        '<i class="bi bi-file-earmark-pdf"></i></button>'
      : "";
    card.className = "cuota-card";
    if (estaSeleccionada) {
      card.classList.add("is-selected");
    }
    if (bloqueada) {
      card.classList.add("is-locked");
    }
    card.innerHTML = `
      <div class="cuota-card-header">
        <label class="cuota-card-title">
          <input type="checkbox" class="form-check-input deudas-check" ${estaSeleccionada ? "checked" : ""} ${puedeSeleccionar ? "" : "disabled"} ${bloqueada ? `title="Debes registrar primero ${pagoCopy.articulo} ${pagoCopy.singular} ${primeraPendiente}"` : ""}>
          <span>${pagoCopy.capital} ${cuota.nroCuota}</span>
        </label>
        ${estadoPill(cuota.estado)}
      </div>
      <div class="cuota-card-meta">
        <div>
          <span class="cuota-card-label">Vencimiento</span>
          <span>${formatDate(cuota.fechaVencimiento)} ${alertaHtml}</span>
        </div>
        <div>
          <span class="cuota-card-label">Monto</span>
          <span>${formatMoney(cuota.monto)}</span>
        </div>
        <div>
          <span class="cuota-card-label">Pagado</span>
          <span>${formatMoney(cuota.montoPagado)}</span>
        </div>
        <div>
          <span class="cuota-card-label">Saldo</span>
          <span>${formatMoney(cuota.saldo)}</span>
        </div>
        <div>
          <span class="cuota-card-label">Codigo banco</span>
          <span class="codigo-banco-cell">${codigoBanco}</span>
        </div>
        <div>
          <span class="cuota-card-label">Fuente</span>
          <span>${fuenteBadge}</span>
        </div>
        <div>
          <span class="cuota-card-label">Fecha codigo</span>
          <span>${fechaCodigo}</span>
        </div>
      </div>
      <div class="deudas-table-actions cuota-card-actions">
        <button type="button" class="btn btn-outline-secondary btn-sm deudas-btn btn-edit-codigo" ${puedeEditarCodigo ? "" : "disabled"}>Editar</button>
        ${confirmarBtn}
        ${pdfBtn}
      </div>
    `;
    const checkbox = card.querySelector("input");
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
    const editarBtn = card.querySelector(".btn-edit-codigo");
    if (editarBtn) {
      editarBtn.addEventListener("click", () => abrirModalCodigoBanco(cuota));
    }
    const confirmarBtnEl = card.querySelector(".btn-confirmar-letra");
    if (confirmarBtnEl) {
      confirmarBtnEl.addEventListener("click", () => confirmarLetraCuota(cuota));
    }
    const pdfBtnEl = card.querySelector(".btn-pdf-letras");
    if (pdfBtnEl) {
      pdfBtnEl.addEventListener("click", () => abrirPdfLetrasCuota(cuota));
    }
    list.appendChild(card);
  });

  if (abrirPagoBtn) {
    abrirPagoBtn.disabled = deudasState.seleccionCuotas.size === 0;
  }
  if (abrirDeudaBtn) {
    abrirDeudaBtn.disabled = true;
  }
  actualizarEliminarDeudaBtn();

  if (secuenciaInfo) {
    if (primeraPendiente != null) {
      secuenciaInfo.textContent = `Debes registrar primero ${pagoCopy.articulo} ${pagoCopy.singular} ${primeraPendiente} antes de registrar ${pagoCopy.plural} posteriores.`;
      secuenciaInfo.classList.remove("hidden");
    } else {
      secuenciaInfo.textContent = "";
      secuenciaInfo.classList.add("hidden");
    }
  }
}

function esOrigenLetras(valor) {
  return String(valor || "").toUpperCase() === "LETRAS";
}

function obtenerOrigenLocalActual() {
  const comprobante = deudasState.comprobanteSeleccionado;
  if (!comprobante) return null;
  const origen = comprobante.origenLocal;
  if (String(origen || "").toUpperCase() === "MIXTO") {
    return null;
  }
  return origen || null;
}

function esOrigenLocalLetras() {
  return String(obtenerOrigenLocalActual() || "").toUpperCase() === "LETRAS";
}

function resolvePagoCopy() {
  const letras = esOrigenLocalLetras();
  return {
    singular: letras ? "letra" : "abono",
    plural: letras ? "letras" : "abonos",
    articulo: letras ? "la" : "el",
    indefinido: letras ? "una" : "un",
    capital: letras ? "Letra" : "Abono",
    titulo: letras ? "Registrar letra" : "Registrar abono",
    botonHtml: letras
      ? '<i class="bi bi-journal-check me-1"></i>Registrar letra'
      : '<i class="bi bi-cash-coin me-1"></i>Registrar abono',
    montoHeader: letras ? "Monto de la letra" : "Monto del abono"
  };
}

function actualizarUiPagoOrigen() {
  const copy = resolvePagoCopy();
  const abrirPagoBtn = document.getElementById("abrirPagoBtn");
  if (abrirPagoBtn) {
    abrirPagoBtn.innerHTML = copy.botonHtml;
    abrirPagoBtn.setAttribute("aria-label", copy.titulo);
  }
  if (!esOrigenLocalLetras()) {
    return;
  }
  const modalTitle = document.getElementById("pagoModalTitle");
  if (modalTitle) modalTitle.textContent = copy.titulo;
  const fechaLabel = document.getElementById("pagoFechaLabel");
  if (fechaLabel) fechaLabel.textContent = `Fecha de ${copy.singular}`;
  const detalleTitle = document.getElementById("pagoDetalleTitle");
  if (detalleTitle) detalleTitle.textContent = `Detalle de ${copy.plural}`;
  const nroHeader = document.getElementById("pagoDetalleNroHeader");
  if (nroHeader) nroHeader.textContent = `Nro. ${copy.singular}`;
  const montoHeader = document.getElementById("pagoDetalleMontoHeader");
  if (montoHeader) montoHeader.textContent = copy.montoHeader;
  const guardarPagoBtn = document.getElementById("guardarPagoBtn");
  if (guardarPagoBtn && !deudasState.guardandoPago) {
    guardarPagoBtn.textContent = copy.titulo;
  }
}

function resolverCodigoBancoSeleccionado() {
  const codigos = new Set();
  deudasState.seleccionCuotas.forEach((cuota) => {
    const codigo = (cuota?.codigoPagoBanco || "").trim();
    if (codigo) {
      codigos.add(codigo);
    }
  });
  if (codigos.size === 1) {
    return Array.from(codigos)[0];
  }
  return "";
}

function prepararReferenciaPago() {
  const input = document.getElementById("pagoReferencia");
  if (!input) return;
  input.dataset.codigoBancoOriginal = "";
  if (!esOrigenLocalLetras()) {
    actualizarAdvertenciaReferenciaPago();
    return;
  }
  const codigo = resolverCodigoBancoSeleccionado();
  if (codigo) {
    input.value = codigo;
    input.dataset.codigoBancoOriginal = codigo;
  } else {
    input.value = "";
  }
  actualizarAdvertenciaReferenciaPago();
}

function prepararCuentaAbonoPago() {
  const bancoSelect = document.getElementById("pagoAbonoBanco");
  const cuentaInput = document.getElementById("pagoAbonoCuenta");
  if (!bancoSelect || !cuentaInput) return;
  cuentaInput.dataset.originalAccount = "";
  cuentaInput.dataset.originalAccountRaw = "";
  const cuenta = resolverCodigoBancoSeleccionado();
  if (cuenta) {
    cuentaInput.dataset.originalAccount = cuenta;
    cuentaInput.dataset.originalAccountRaw = normalizarCuenta(cuenta);
    const bancoMatch = resolverBancoPorCuenta(cuenta);
    if (bancoMatch) {
      bancoSelect.value = bancoMatch;
    }
  }
  actualizarCuentaAbono();
}

function actualizarAdvertenciaReferenciaPago() {
  const input = document.getElementById("pagoReferencia");
  const warning = document.getElementById("pagoReferenciaWarning");
  if (!input || !warning) return;
  if (!esOrigenLocalLetras()) {
    warning.classList.add("hidden");
    return;
  }
  const original = (input.dataset.codigoBancoOriginal || "").trim();
  const actual = (input.value || "").trim();
  if (!original || !actual || original === actual) {
    warning.classList.add("hidden");
    return;
  }
  warning.classList.remove("hidden");
}

async function confirmarLetraCuota(cuota) {
  const cuotaId = cuota?.cuotaId;
  if (!cuotaId) return;
  if (!esOrigenLetras(cuota.origenDeuda)) {
    showToastLocal("Solo disponible para deudas con letras", "warning");
    return;
  }
  if (cuota.letraId) {
    showToastLocal(`Letra ${cuota.letraId} ya confirmada`, "info");
    return;
  }
  const ok = await uiConfirm({
    title: "Confirmar letra",
    message: "Confirmar letra para esta cuota?",
    confirmText: "Confirmar",
    cancelText: "Cancelar",
    confirmDelay: 5,
    variant: "warning"
  });
  if (!ok) return;
  try {
    const http = await getHttp();
    const url = `/api/deudas/cuotas/${cuotaId}/confirmar-letra`;
    const response = http ? await http.post(url) : await fetchJson(url, "POST");
    const data = response?.data || response || null;
    if (data) {
      actualizarCuotaEstado(data);
      renderCuotas();
      const idLetra = data.letraId;
      showToastLocal(idLetra ? `Letra ${idLetra} confirmada` : "Letra confirmada", "success");
    }
  } catch (error) {
    showError(error, "No se pudo confirmar la letra");
  }
}

function abrirPdfLetrasCuota(cuota) {
  const cuotaId = cuota?.cuotaId;
  if (!cuotaId) return;
  if (!esOrigenLetras(cuota.origenDeuda)) {
    showToastLocal("Solo disponible para deudas con letras", "warning");
    return;
  }
  window.open(`/api/deudas/cuotas/${cuotaId}/pdf-letras`, "_blank", "noopener,noreferrer");
}

function puedeEliminarDeuda() {
  const comprobante = deudasState.comprobanteSeleccionado;
  if (!comprobante) return false;
  const cuotas = deudasState.cuotas || [];
  if (!cuotas.length) return false;
  return cuotas.every((cuota) => {
    const pagado = Number(cuota.montoPagado || 0);
    const tieneLetra = cuota.letraId != null;
    return pagado <= 0 && !tieneLetra;
  });
}

function actualizarEliminarDeudaBtn() {
  const btn = document.getElementById("eliminarDeudaBtn");
  if (!btn) return;
  btn.disabled = !puedeEliminarDeuda();
}

async function eliminarDeuda() {
  const comprobante = deudasState.comprobanteSeleccionado;
  if (!comprobante?.comprobanteId) {
    showToastLocal("Selecciona un comprobante", "warning");
    return;
  }
  if (!puedeEliminarDeuda()) {
    showToastLocal("No se puede eliminar la deuda", "warning");
    return;
  }
  const ok = await uiConfirm({
    title: "Eliminar deuda",
    message: "Eliminar toda la deuda de este comprobante?",
    confirmText: "Eliminar",
    cancelText: "Cancelar",
    confirmDelay: 5,
    variant: "danger"
  });
  if (!ok) return;
  try {
    const http = await getHttp();
    const url = `/api/deudas/comprobantes/${comprobante.comprobanteId}`;
    if (http?.delete) {
      await http.delete(url);
    } else {
      await fetchJson(url, "DELETE");
    }
    showToastLocal("Deuda eliminada", "success");
    deudasState.seleccionCuotas.clear();
    await cargarClientes();
    if (deudasState.clienteSeleccionado?.clienteId) {
      await cargarComprobantes(deudasState.clienteSeleccionado.clienteId);
    }
    if (comprobante) {
      await Promise.all([
        cargarCuotas(comprobante.comprobanteId),
        cargarPagos(comprobante.comprobanteId)
      ]);
    }
  } catch (error) {
    showError(error, "No se pudo eliminar la deuda");
  }
}

function renderCodigoPagoBancoFuenteBadge(fuente) {
  const label = resolveCodigoPagoBancoFuenteLabel(fuente);
  let clase = "codigo-banco-badge codigo-banco-legacy";
  if (fuente === "MANUAL_CUOTA") {
    clase = "codigo-banco-badge codigo-banco-manual";
  } else if (fuente === "AUTOCOMPLETADO_PAGO") {
    clase = "codigo-banco-badge codigo-banco-auto";
  }
  return `<span class="${clase}">${label}</span>`;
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
  const origen = detalle.origenDeuda || detalle.origenReal || "";
  const esAbonos = String(origen).toUpperCase() === "ABONOS";
  toggleCodigoBancoTipo(esAbonos);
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
  if (esAbonos) {
    const bancoSelect = document.getElementById("codigoBancoAbonoBanco");
    const bancoMatch = resolverBancoPorCuenta(detalle.codigoPagoBanco || "");
    if (bancoSelect) {
      bancoSelect.value = bancoMatch;
    }
    actualizarCuentaAbonoCodigoBanco();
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

  const estadoUpper = String(detalle.estado || "").toUpperCase();
  const esAnulada = estadoUpper === "ANULADA";
  toggleCodigoBancoEdicion(!esAnulada);
  if (!esAnulada) {
    if (esAbonos) {
      document.getElementById("codigoBancoAbonoBanco")?.focus();
    } else {
      input?.focus();
    }
  }
}

function toggleCodigoBancoEdicion(enabled) {
  const input = document.getElementById("codigoBancoInput");
  const bancoSelect = document.getElementById("codigoBancoAbonoBanco");
  const copyBtn = document.getElementById("codigoBancoAbonoCuentaCopyBtn");
  const esAbonos = deudasState.codigoBancoTipo === "ABONOS";
  if (input) {
    input.readOnly = !enabled || esAbonos;
  }
  if (bancoSelect) {
    bancoSelect.disabled = !enabled || !esAbonos;
  }
  if (copyBtn) {
    const cuenta = document.getElementById("codigoBancoAbonoCuenta")?.value || "";
    copyBtn.disabled = !enabled || !esAbonos || !cuenta;
  }
  actualizarEstadoGuardarCodigoBanco();
}

function toggleCodigoBancoTipo(esAbonos) {
  const letraFields = document.getElementById("codigoBancoLetraFields");
  const abonoFields = document.getElementById("codigoBancoAbonoFields");
  const titulo = document.getElementById("codigoBancoSectionTitle");
  deudasState.codigoBancoTipo = esAbonos ? "ABONOS" : "LETRAS";
  if (letraFields) {
    letraFields.classList.toggle("hidden", esAbonos);
  }
  if (abonoFields) {
    abonoFields.classList.toggle("hidden", !esAbonos);
  }
  if (titulo) {
    titulo.textContent = esAbonos ? "Cuenta de abono" : "Codigo banco";
  }
}

function limpiarModalCodigoBanco() {
  deudasState.cuotaCodigoBanco = null;
  deudasState.codigoBancoTipo = null;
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
  const bancoSelect = document.getElementById("codigoBancoAbonoBanco");
  if (bancoSelect) {
    bancoSelect.value = "";
    bancoSelect.disabled = true;
  }
  const cuentaInput = document.getElementById("codigoBancoAbonoCuenta");
  if (cuentaInput) {
    cuentaInput.value = "";
    delete cuentaInput.dataset.raw;
  }
  const copyBtn = document.getElementById("codigoBancoAbonoCuentaCopyBtn");
  if (copyBtn) {
    copyBtn.disabled = true;
  }
  toggleCodigoBancoTipo(false);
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

  if (!cambioCodigo) {
    showToastLocal("No hay cambios para guardar", "info");
    return;
  }

  await ejecutarGuardarCambiosCuota({
    cuotaId: cuota.cuotaId,
    codigo
  });
}

async function ejecutarGuardarCambiosCuota(payload) {
  setCodigoBancoLoadingState(true, "Guardando...");
  try {
    const http = await getHttp();
    let detalleActualizado = deudasState.cuotaCodigoBanco;
    const urlCodigo = `/api/cuotas/${payload.cuotaId}/codigo-banco`;
    const payloadCodigo = { codigoPagoBanco: payload.codigo || null };
    const respCodigo = http ? await http.put(urlCodigo, payloadCodigo)
      : await fetchJson(urlCodigo, "PUT", payloadCodigo);
    detalleActualizado = respCodigo?.data || respCodigo || detalleActualizado;
    deudasState.cuotaCodigoBanco = detalleActualizado;

    actualizarCuotaEstado(detalleActualizado);
    renderCuotas();
    renderDetalleCodigoBanco(detalleActualizado);
    showToastLocal("Cambios guardados", "success");
    const modalEl = document.getElementById("codigoBancoModal");
    if (modalEl && window.bootstrap?.Modal) {
      bootstrap.Modal.getOrCreateInstance(modalEl).hide();
    }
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
    btn.innerHTML = `<span class="spinner-border spinner-border-sm me-2" aria-hidden="true"></span>${label || "Guardando..."}`;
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
    alerta.classList.add("hidden");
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
    alerta.classList.remove("hidden");
    guardarBtn.disabled = true;
    toggleInputsDeuda(true);
  } else {
    alerta.classList.add("hidden");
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
      origenInfoEl.classList.remove("hidden");
    } else {
      origenInfoEl.textContent = "";
      origenInfoEl.classList.add("hidden");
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
    alerta.classList.add("hidden");
    return;
  }
  alerta.textContent = `⚠️ El comprobante indica origen ${origenReal}. ` +
    `Vas a registrar la deuda como ${origenSeleccionado}.`;
  alerta.classList.remove("hidden");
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
  if (!list) return;
  const pagoCopy = resolvePagoCopy();
  list.innerHTML = renderEmptyState("bi-hourglass-split", `Cargando ${pagoCopy.plural}...`);
  try {
    const http = await getHttp();
    const response = http ? await http.get(`/api/deudas/comprobantes/${comprobanteId}/pagos`)
      : await fetchJson(`/api/deudas/comprobantes/${comprobanteId}/pagos`);
    deudasState.pagos = response?.data || response || [];
    renderPagos();
  } catch (error) {
    showError(error, `No se pudieron cargar los ${pagoCopy.plural}`);
    if (list) {
      list.innerHTML = renderEmptyState("bi-exclamation-triangle", `Error al cargar ${pagoCopy.plural}`);
    }
  }
}

function renderPagos() {
  const list = document.getElementById("pagosList");
  const label = document.getElementById("pagosComprobanteLabel");
  if (!list) return;

  const comprobante = deudasState.comprobanteSeleccionado;
  if (!comprobante) {
    actualizarChipSeleccion(label, "Sin comprobante", false);
    list.innerHTML = renderEmptyState("bi-receipt", "Seleccione un comprobante");
    return;
  }

  actualizarChipSeleccion(label, comprobante.numero || "Comprobante", true);
  const pagoCopy = resolvePagoCopy();
  const origenLocal = obtenerOrigenLocalActual();
  const puedeEditarPago = origenLocal === "LETRAS" || origenLocal === "ABONOS";
  const refLabel = origenLocal === "ABONOS" ? "Cuenta" : "Ref";
  const term = getSearchValue("pagoSearch");
  let pagos = deudasState.pagos || [];
  if (term) {
    pagos = pagos.filter((pago) => buildPagoSearchText(pago).includes(term));
  }
  if (!pagos.length) {
    list.innerHTML = renderEmptyState(
      "bi-cash-coin",
      term ? "Sin resultados" : `Sin ${pagoCopy.plural} registrados`
    );
    return;
  }

  list.innerHTML = "";
  pagos.forEach((pago) => {
    const card = document.createElement("div");
    card.className = "pago-card";
    const evidenciasHtml = renderEvidencias(pago.evidencias || [], pago.pagoId);
    const detalleHtml = (pago.detalle || []).map((det) => {
      return `<li>${pagoCopy.capital} ${det.nroCuota}: ${formatMoney(det.montoAplicado)}</li>`;
    }).join("");

    const editarBtn = puedeEditarPago
      ? '<button type="button" class="btn btn-outline-secondary btn-sm deudas-btn btn-editar-pago">Editar</button>'
      : "";
    card.innerHTML = `
      <div class="pago-card-header">
        <div class="min-w-0">
          <h6>${formatDateTime(pago.fechaPago)}</h6>
          <small>${escapeHtml(pago.banco || "-")} - ${refLabel}: ${escapeHtml(pago.referenciaBanco || "-")}</small>
        </div>
        <div class="pago-card-actions">
          <span class="pago-card-amount">${formatMoney(pago.montoTotal)}</span>
          ${editarBtn}
        </div>
      </div>
      <div class="pago-card-meta">Usuario: ${escapeHtml(pago.usuarioNombre || "-")}</div>
      ${pago.observacion ? `<div class="pago-card-meta">Obs: ${escapeHtml(pago.observacion)}</div>` : ""}
      <div class="pago-card-evidencias">
        <div class="d-flex flex-wrap gap-2">${evidenciasHtml || '<span class="text-muted small">Sin evidencias</span>'}</div>
      </div>
      <ul class="pago-card-detalle">${detalleHtml}</ul>
    `;
    const editarBtnEl = card.querySelector(".btn-editar-pago");
    if (editarBtnEl) {
      editarBtnEl.addEventListener("click", () => abrirModalEditarPago(pago, origenLocal));
    }
    list.appendChild(card);
  });
}

function abrirModalEditarPago(pago, tipo) {
  const context = obtenerPagoEditContexto(tipo);
  const modalEl = document.getElementById(context.modalId);
  if (!modalEl || !window.bootstrap?.Modal) return;
  if (!pago?.pagoId) return;

  deudasState.pagoEdit = pago;
  deudasState.pagoEditTipo = context.tipo;
  deudasState.pagoEditEvidencias = (pago.evidencias || []).map((ev) => ({
    id: ++pagoEditEvidenciaSeq,
    url: ev.url,
    nombre: ev.nombre || ev.url || "Evidencia",
    mime: ev.mime || "",
    indice: ev.indice,
    isNew: false
  }));

  const comprobanteLabel = document.getElementById(context.modalComprobanteId);
  if (comprobanteLabel) {
    comprobanteLabel.textContent = deudasState.comprobanteSeleccionado?.numero || "Comprobante";
  }
  const fechaEl = document.getElementById(context.fechaId);
  if (fechaEl) fechaEl.value = formatDateTime(pago.fechaPago);
  const montoEl = document.getElementById(context.montoId);
  if (montoEl) montoEl.value = formatMoney(pago.montoTotal);
  const usuarioEl = document.getElementById(context.usuarioId);
  if (usuarioEl) usuarioEl.value = pago.usuarioNombre || "-";

  const detalleEl = document.getElementById(context.detalleId);
  if (detalleEl) {
    const etiqueta = context.tipo === "LETRAS" ? "Letra" : "Abono";
    const detalle = (pago.detalle || []).map((det) => {
      const nro = det.nroCuota != null ? det.nroCuota : "-";
      return `${etiqueta} ${nro}: ${formatMoney(det.montoAplicado)}`;
    }).join(" | ");
    detalleEl.textContent = detalle || "-";
  }

  const bancoSelect = document.getElementById(context.bancoId);
  const bancoValue = (pago.banco || "").trim();
  if (bancoSelect) {
    const opciones = Array.from(bancoSelect.options).map((opt) => opt.value);
    if (context.tipo === "LETRAS") {
      const bancoOtro = document.getElementById(context.bancoOtroId);
      if (bancoValue && opciones.includes(bancoValue)) {
        bancoSelect.value = bancoValue;
        if (bancoOtro) bancoOtro.value = "";
      } else {
        bancoSelect.value = bancoValue ? "OTRO" : "";
        if (bancoOtro) bancoOtro.value = bancoValue;
      }
      toggleBancoOtroEditar();
    } else {
      bancoSelect.value = opciones.includes(bancoValue) ? bancoValue : "";
    }
  }

  if (context.tipo === "LETRAS") {
    const referenciaEl = document.getElementById(context.referenciaId);
    if (referenciaEl) referenciaEl.value = pago.referenciaBanco || "";
  } else {
    const cuentaInput = document.getElementById(context.cuentaId);
    if (cuentaInput) {
      const originalCuenta = (pago.referenciaBanco || "").trim();
      cuentaInput.dataset.originalAccount = originalCuenta;
      cuentaInput.dataset.originalAccountRaw = originalCuenta.replace(/\D/g, "");
    }
    actualizarCuentaAbonoEdit();
  }

  const obsEl = document.getElementById(context.observacionId);
  if (obsEl) obsEl.value = pago.observacion || "";

  renderPagoEditEvidencias(context);

  const modal = bootstrap.Modal.getOrCreateInstance(modalEl);
  modal.show();
}

function renderPagoEditEvidencias(context) {
  const ctx = context || obtenerPagoEditContexto();
  const list = document.getElementById(ctx.evidenciaListId);
  if (!list) return;
  if (!deudasState.pagoEditEvidencias.length) {
    list.innerHTML = '<div class="text-muted small">Sin evidencias</div>';
    return;
  }
  list.innerHTML = "";
  deudasState.pagoEditEvidencias.forEach((ev) => {
    const item = document.createElement("div");
    item.className = "evidencia-item";
    const nombre = ev.nombre || ev.url || "Evidencia";
    const meta = ev.mime ? `${ev.mime}` : "";
    const linkHtml = ev.url
      ? `<a href="#" class="pago-evidencia-link deudas-chip deudas-chip--muted" data-pago-id="${deudasState.pagoEdit?.pagoId}" data-evidencia-index="${ev.indice}"><i class="bi bi-paperclip"></i>${escapeHtml(nombre)}</a>`
      : `<span class="deudas-chip deudas-chip--muted"><i class="bi bi-clock"></i>${escapeHtml(nombre)} (pendiente)</span>`;
    item.innerHTML = `
      <div class="evidencia-thumb evidencia-thumb--icon"><i class="bi bi-file-earmark-image"></i></div>
      <div class="evidencia-info">
        <div class="evidencia-nombre">${linkHtml}</div>
        ${meta ? `<div class="evidencia-meta">${escapeHtml(meta)}</div>` : ""}
        <div class="evidencia-actions">
          <button type="button" class="btn btn-link btn-sm text-danger p-0" data-evidencia-id="${ev.id}">Eliminar</button>
        </div>
      </div>
    `;
    const btn = item.querySelector("button");
    btn?.addEventListener("click", () => eliminarEvidenciaEdit(ev.id));
    list.appendChild(item);
  });
}

function manejarEvidenciasEditSeleccionadas(event) {
  const files = Array.from(event.target.files || []);
  event.target.value = "";
  if (!files.length) return;
  for (const file of files) {
    if (deudasState.pagoEditEvidencias.length >= MAX_EVIDENCIAS) {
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
    deudasState.pagoEditEvidencias.push({
      id: ++pagoEditEvidenciaSeq,
      file,
      nombre: file.name,
      mime: file.type,
      isNew: true
    });
  }
  renderPagoEditEvidencias();
}

function eliminarEvidenciaEdit(id) {
  const idx = deudasState.pagoEditEvidencias.findIndex((ev) => ev.id === id);
  if (idx >= 0) {
    deudasState.pagoEditEvidencias.splice(idx, 1);
    renderPagoEditEvidencias();
  }
}

async function guardarPagoEditado() {
  if (deudasState.guardandoPagoEdit) return;
  const pago = deudasState.pagoEdit;
  if (!pago?.pagoId) return;
  const context = obtenerPagoEditContexto();

  const bancoSelect = document.getElementById(context.bancoId);
  const bancoOtro = context.bancoOtroId ? document.getElementById(context.bancoOtroId) : null;
  const bancoSeleccionado = bancoSelect?.value?.trim() || "";
  if (!bancoSeleccionado) {
    showToastLocal("Selecciona un banco", "warning");
    bancoSelect?.focus();
    return;
  }
  const bancoFinal = context.tipo === "LETRAS" && bancoSeleccionado === "OTRO"
    ? (bancoOtro?.value?.trim() || "")
    : bancoSeleccionado;
  if (context.tipo === "LETRAS" && bancoSeleccionado === "OTRO" && !bancoFinal) {
    showToastLocal("Ingresa el banco", "warning");
    bancoOtro?.focus();
    return;
  }
  const referencia = context.tipo === "LETRAS"
    ? (document.getElementById(context.referenciaId)?.value?.trim() || "")
    : (document.getElementById(context.cuentaId)?.value?.trim() || "");
  if (!referencia) {
    showToastLocal(context.tipo === "LETRAS"
      ? "Referencia bancaria requerida"
      : "Selecciona un banco para completar la cuenta", "warning");
    return;
  }

  const nuevas = deudasState.pagoEditEvidencias.filter((ev) => ev.isNew && ev.file);
  let evidenciasFinales = deudasState.pagoEditEvidencias.filter((ev) => !ev.isNew && ev.url);
  if (nuevas.length) {
    try {
      const subidas = await Promise.all(
        nuevas.map((ev) => uploadEvidencia(ev.file, ev.nombre, ev.mime))
      );
      const nuevasEvidencias = subidas.map((ev) => ({
        id: ++pagoEditEvidenciaSeq,
        url: ev.url,
        nombre: ev.nombre,
        mime: ev.mime,
        isNew: false
      }));
      evidenciasFinales = evidenciasFinales.concat(nuevasEvidencias);
    } catch (error) {
      showToastLocal(error?.message || "No se pudieron subir las evidencias", "danger");
      return;
    }
  }

  const payload = {
    banco: bancoFinal,
    referenciaBanco: referencia,
    observacion: document.getElementById(context.observacionId)?.value?.trim() || "",
    evidencias: evidenciasFinales.map((ev) => ({
      url: ev.url,
      nombre: ev.nombre || "",
      mime: ev.mime || ""
    }))
  };

  setPagoEditLoadingState(true, "Guardando...", context);
  try {
    const http = await getHttp();
    const url = `/api/deudas/pagos/${pago.pagoId}`;
    const response = http ? await http.put(url, payload) : await fetchJson(url, "PUT", payload);
    const data = response?.data || response || null;
    if (data) {
      const idx = (deudasState.pagos || []).findIndex((p) => p.pagoId === data.pagoId);
      if (idx >= 0) {
        deudasState.pagos[idx] = data;
      }
      renderPagos();
      const modalEl = document.getElementById(context.modalId);
      if (modalEl && window.bootstrap?.Modal) {
        bootstrap.Modal.getOrCreateInstance(modalEl).hide();
      }
      showToastLocal("Pago actualizado", "success");
    }
  } catch (error) {
    showError(error, "No se pudo actualizar el pago");
  } finally {
    setPagoEditLoadingState(false, null, context);
  }
}

function setPagoEditLoadingState(isLoading, label, context) {
  deudasState.guardandoPagoEdit = isLoading;
  const ctx = context || obtenerPagoEditContexto();
  const btn = document.getElementById(ctx.guardarBtnId);
  if (!btn) return;
  if (isLoading) {
    if (!btn.dataset.originalLabel) {
      btn.dataset.originalLabel = btn.innerHTML;
    }
    btn.disabled = true;
    btn.innerHTML = `<span class="spinner-border spinner-border-sm me-2" aria-hidden="true"></span>${label || "Guardando..."}`;
    return;
  }
  btn.disabled = false;
  if (btn.dataset.originalLabel) {
    btn.innerHTML = btn.dataset.originalLabel;
    delete btn.dataset.originalLabel;
  }
}

function limpiarPagoEdicion() {
  const context = obtenerPagoEditContexto();
  deudasState.pagoEdit = null;
  deudasState.pagoEditTipo = null;
  deudasState.pagoEditEvidencias = [];
  const input = document.getElementById(context.evidenciaInputId);
  if (input) {
    input.value = "";
  }
  if (context.tipo === "ABONOS") {
    const cuentaInput = document.getElementById(context.cuentaId);
    if (cuentaInput) {
      cuentaInput.value = "";
      delete cuentaInput.dataset.originalAccount;
      delete cuentaInput.dataset.originalAccountRaw;
      delete cuentaInput.dataset.raw;
    }
    const warning = document.getElementById(context.warningId);
    if (warning) {
      warning.classList.add("hidden");
    }
  }
  renderPagoEditEvidencias(context);
}

function abrirModalPago() {
  if (esOrigenLocalLetras()) {
    abrirModalPagoLetra();
    return;
  }
  abrirModalPagoAbono();
}

function abrirModalPagoLetra() {
  const context = obtenerPagoContexto("LETRAS");
  const modalEl = document.getElementById(context.modalId);
  if (!modalEl || !window.bootstrap?.Modal) return;

  const comprobante = deudasState.comprobanteSeleccionado;
  if (!comprobante) return;

  deudasState.pagoModalTipo = "LETRAS";
  actualizarUiPagoOrigen();
  const detalle = document.getElementById(context.detalleId);
  detalle.innerHTML = "";
  const secuenciaMsg = document.getElementById(context.secuenciaMsgId);
  const primeraPendiente = obtenerPrimeraPendiente(deudasState.cuotas || []);
  const pagoCopy = resolvePagoCopy();

  deudasState.seleccionCuotas.forEach((cuota) => {
    const tr = document.createElement("tr");
    tr.dataset.cuotaId = cuota.cuotaId;
    const nroCuota = Number(cuota.nroCuota || 0);
    const bloqueada = primeraPendiente != null && nroCuota > primeraPendiente;
    tr.innerHTML = `
      <td>${cuota.nroCuota}</td>
      <td>${formatMoney(cuota.saldo)}</td>
      <td>
        <input type="number" class="form-control form-control-sm deudas-input-amount text-end" min="0" step="0.01" value="${formatNumber(cuota.saldo)}" ${bloqueada ? "disabled" : ""}>
      </td>
    `;
    const input = tr.querySelector("input");
    if (!bloqueada) {
      input.addEventListener("input", () => actualizarMontoTotal(context));
    }
    detalle.appendChild(tr);
  });

  const comprobanteLabel = document.getElementById(context.modalComprobanteId);
  if (comprobanteLabel) comprobanteLabel.textContent = comprobante.numero || "";
  const fechaEl = document.getElementById(context.fechaId);
  if (fechaEl) fechaEl.value = toDatetimeLocal(new Date());
  const monedaEl = document.getElementById(context.monedaId);
  if (monedaEl) monedaEl.value = "PEN";
  const bancoSelect = document.getElementById(context.bancoId);
  if (bancoSelect) bancoSelect.value = "";
  const bancoOtro = document.getElementById(context.bancoOtroId);
  if (bancoOtro) bancoOtro.value = "";
  toggleBancoOtro();
  const referenciaEl = document.getElementById(context.referenciaId);
  if (referenciaEl) referenciaEl.value = "";
  prepararReferenciaPago();
  const obsEl = document.getElementById(context.observacionId);
  if (obsEl) obsEl.value = "";

  deudasState.evidencias = [];
  evidenciaSeq = 0;
  const evidenciaInput = document.getElementById(context.evidenciaInputId);
  if (evidenciaInput) evidenciaInput.value = "";
  renderEvidenciasPreview(context);

  actualizarMontoTotal(context);
  if (secuenciaMsg) {
    if (primeraPendiente != null) {
      secuenciaMsg.textContent = `Debes registrar primero ${pagoCopy.articulo} ${pagoCopy.singular} ${primeraPendiente} antes de registrar ${pagoCopy.plural} posteriores.`;
      secuenciaMsg.classList.remove("hidden");
    } else {
      secuenciaMsg.textContent = "";
      secuenciaMsg.classList.add("hidden");
    }
  }
  const modal = bootstrap.Modal.getOrCreateInstance(modalEl);
  modal.show();
}

function abrirModalPagoAbono() {
  const context = obtenerPagoContexto("ABONOS");
  const modalEl = document.getElementById(context.modalId);
  if (!modalEl || !window.bootstrap?.Modal) return;

  const comprobante = deudasState.comprobanteSeleccionado;
  if (!comprobante) return;

  deudasState.pagoModalTipo = "ABONOS";
  actualizarUiPagoOrigen();
  const detalle = document.getElementById(context.detalleId);
  detalle.innerHTML = "";
  const secuenciaMsg = document.getElementById(context.secuenciaMsgId);
  const primeraPendiente = obtenerPrimeraPendiente(deudasState.cuotas || []);
  const pagoCopy = resolvePagoCopy();

  deudasState.seleccionCuotas.forEach((cuota) => {
    const tr = document.createElement("tr");
    tr.dataset.cuotaId = cuota.cuotaId;
    const nroCuota = Number(cuota.nroCuota || 0);
    const bloqueada = primeraPendiente != null && nroCuota > primeraPendiente;
    tr.innerHTML = `
      <td>${cuota.nroCuota}</td>
      <td>${formatMoney(cuota.saldo)}</td>
      <td>
        <input type="number" class="form-control form-control-sm deudas-input-amount text-end" min="0" step="0.01" value="${formatNumber(cuota.saldo)}" ${bloqueada ? "disabled" : ""}>
      </td>
    `;
    const input = tr.querySelector("input");
    if (!bloqueada) {
      input.addEventListener("input", () => actualizarMontoTotal(context));
    }
    detalle.appendChild(tr);
  });

  const comprobanteLabel = document.getElementById(context.modalComprobanteId);
  if (comprobanteLabel) comprobanteLabel.textContent = comprobante.numero || "";
  const fechaEl = document.getElementById(context.fechaId);
  if (fechaEl) fechaEl.value = toDatetimeLocal(new Date());
  const monedaEl = document.getElementById(context.monedaId);
  if (monedaEl) monedaEl.value = "PEN";
  const bancoSelect = document.getElementById(context.bancoId);
  if (bancoSelect) bancoSelect.value = "";
  prepararCuentaAbonoPago();
  const obsEl = document.getElementById(context.observacionId);
  if (obsEl) obsEl.value = "";

  deudasState.evidencias = [];
  evidenciaSeq = 0;
  const evidenciaInput = document.getElementById(context.evidenciaInputId);
  if (evidenciaInput) evidenciaInput.value = "";
  renderEvidenciasPreview(context);

  actualizarMontoTotal(context);
  if (secuenciaMsg) {
    if (primeraPendiente != null) {
      secuenciaMsg.textContent = `Debes registrar primero ${pagoCopy.articulo} ${pagoCopy.singular} ${primeraPendiente} antes de registrar ${pagoCopy.plural} posteriores.`;
      secuenciaMsg.classList.remove("hidden");
    } else {
      secuenciaMsg.textContent = "";
      secuenciaMsg.classList.add("hidden");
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

function renderEvidenciasPreview(context) {
  const ctx = context || obtenerPagoContexto();
  const container = document.getElementById(ctx.evidenciaListId);
  const uploadBtn = document.getElementById(ctx.evidenciaUploadBtnId);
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
          <button type="button" class="btn btn-link btn-sm text-primary p-0 me-2" data-action="ver">Ver</button>
          <button type="button" class="btn btn-link btn-sm text-danger p-0" data-action="eliminar">Eliminar</button>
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
  bancoOtro.classList.toggle("hidden", !esOtro);
  bancoOtro.disabled = !esOtro;
  if (!esOtro) {
    bancoOtro.value = "";
  }
}

function toggleBancoOtroEditar() {
  const bancoSelect = document.getElementById("pagoEditBanco");
  const bancoOtro = document.getElementById("pagoEditBancoOtro");
  if (!bancoSelect || !bancoOtro) return;
  const esOtro = bancoSelect.value === "OTRO";
  bancoOtro.classList.toggle("hidden", !esOtro);
  bancoOtro.disabled = !esOtro;
  if (!esOtro) {
    bancoOtro.value = "";
  }
}

function actualizarCuentaAbono() {
  const bancoSelect = document.getElementById("pagoAbonoBanco");
  const cuentaInput = document.getElementById("pagoAbonoCuenta");
  const copyBtn = document.getElementById("pagoAbonoCuentaCopyBtn");
  if (!bancoSelect || !cuentaInput) return;
  const banco = bancoSelect.value?.trim() || "";
  const cuenta = CUENTAS_ABONO[banco] || "";
  cuentaInput.value = cuenta;
  cuentaInput.dataset.raw = cuenta ? cuenta.replace(/\D/g, "") : "";
  if (copyBtn) {
    copyBtn.disabled = !cuenta;
  }
  actualizarAdvertenciaCuentaAbono();
}

async function copiarCuentaAbono() {
  const cuentaInput = document.getElementById("pagoAbonoCuenta");
  if (!cuentaInput) return;
  const raw = cuentaInput.dataset.raw || cuentaInput.value.replace(/\D/g, "");
  if (!raw) {
    showToastLocal("Selecciona un banco para copiar la cuenta", "warning");
    return;
  }
  try {
    await navigator.clipboard.writeText(raw);
    showToastLocal("Numero de cuenta copiado", "success");
  } catch (error) {
    showToastLocal("No se pudo copiar la cuenta", "danger");
  }
}

function normalizarCuenta(value) {
  return (value || "").replace(/\D/g, "");
}

function resolverBancoPorCuenta(cuenta) {
  const raw = normalizarCuenta(cuenta);
  if (!raw) return "";
  for (const banco of Object.keys(CUENTAS_ABONO)) {
    const cuentaBanco = normalizarCuenta(CUENTAS_ABONO[banco]);
    if (cuentaBanco && cuentaBanco === raw) {
      return banco;
    }
  }
  return "";
}

function actualizarAdvertenciaCuentaAbono() {
  const cuentaInput = document.getElementById("pagoAbonoCuenta");
  const warning = document.getElementById("pagoAbonoCuentaWarning");
  if (!cuentaInput || !warning) return;
  const originalRaw = cuentaInput.dataset.originalAccountRaw || "";
  const actualRaw = cuentaInput.dataset.raw || normalizarCuenta(cuentaInput.value);
  if (!originalRaw || !actualRaw || originalRaw === actualRaw) {
    warning.classList.add("hidden");
    return;
  }
  warning.classList.remove("hidden");
}

function actualizarCuentaAbonoCodigoBanco() {
  const bancoSelect = document.getElementById("codigoBancoAbonoBanco");
  const cuentaInput = document.getElementById("codigoBancoAbonoCuenta");
  const copyBtn = document.getElementById("codigoBancoAbonoCuentaCopyBtn");
  const hiddenInput = document.getElementById("codigoBancoInput");
  if (!bancoSelect || !cuentaInput || !hiddenInput) return;
  const banco = bancoSelect.value?.trim() || "";
  const cuenta = CUENTAS_ABONO[banco] || "";
  cuentaInput.value = cuenta;
  cuentaInput.dataset.raw = cuenta ? cuenta.replace(/\D/g, "") : "";
  hiddenInput.value = cuenta;
  if (copyBtn) {
    copyBtn.disabled = !cuenta;
  }
}

async function copiarCuentaAbonoCodigoBanco() {
  const cuentaInput = document.getElementById("codigoBancoAbonoCuenta");
  if (!cuentaInput) return;
  const raw = cuentaInput.dataset.raw || normalizarCuenta(cuentaInput.value);
  if (!raw) {
    showToastLocal("Selecciona un banco para copiar la cuenta", "warning");
    return;
  }
  try {
    await navigator.clipboard.writeText(raw);
    showToastLocal("Numero de cuenta copiado", "success");
  } catch (error) {
    showToastLocal("No se pudo copiar la cuenta", "danger");
  }
}

function actualizarCuentaAbonoEdit() {
  const context = obtenerPagoEditContexto();
  if (context.tipo !== "ABONOS") return;
  const bancoSelect = document.getElementById(context.bancoId);
  const cuentaInput = document.getElementById(context.cuentaId);
  const warning = document.getElementById(context.warningId);
  const copyBtn = document.getElementById(context.cuentaCopyBtnId);
  if (!bancoSelect || !cuentaInput) return;
  const banco = bancoSelect.value?.trim() || "";
  const cuenta = CUENTAS_ABONO[banco] || "";
  cuentaInput.value = cuenta;
  cuentaInput.dataset.raw = cuenta ? cuenta.replace(/\D/g, "") : "";
  if (copyBtn) {
    copyBtn.disabled = !cuenta;
  }
  if (warning) {
    const originalRaw = cuentaInput.dataset.originalAccountRaw || "";
    const actualRaw = cuentaInput.dataset.raw || "";
    if (!originalRaw || !actualRaw || originalRaw === actualRaw) {
      warning.classList.add("hidden");
    } else {
      warning.classList.remove("hidden");
    }
  }
}

async function copiarCuentaAbonoEdit() {
  const context = obtenerPagoEditContexto();
  if (context.tipo !== "ABONOS") return;
  const cuentaInput = document.getElementById(context.cuentaId);
  if (!cuentaInput) return;
  const raw = cuentaInput.dataset.raw || cuentaInput.value.replace(/\D/g, "");
  if (!raw) {
    showToastLocal("Selecciona un banco para copiar la cuenta", "warning");
    return;
  }
  try {
    await navigator.clipboard.writeText(raw);
    showToastLocal("Numero de cuenta copiado", "success");
  } catch (error) {
    showToastLocal("No se pudo copiar la cuenta", "danger");
  }
}

function actualizarMontoTotal(context) {
  const ctx = context || obtenerPagoContexto();
  const rows = document.querySelectorAll(`#${ctx.detalleId} tr`);
  let total = 0;
  rows.forEach((row) => {
    const input = row.querySelector("input");
    const value = parseFloat(input?.value || "0");
    if (!Number.isNaN(value)) {
      total += value;
    }
  });
  const montoEl = document.getElementById(ctx.montoId);
  if (montoEl) {
    montoEl.value = formatNumber(total);
  }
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
  const context = obtenerPagoContexto();
  const esLetras = context.tipo === "LETRAS";
  const pagoCopy = resolvePagoCopy();

  const detalleRows = Array.from(document.querySelectorAll(`#${context.detalleId} tr`));
  const detalle = detalleRows.map((row) => {
    const cuotaId = Number(row.dataset.cuotaId);
    const input = row.querySelector("input");
    const montoAplicado = parseFloat(input?.value || "0");
    return { cuotaId, montoAplicado };
  }).filter((item) => item.montoAplicado > 0);

  if (!detalle.length) {
    showToastLocal(`Selecciona al menos ${pagoCopy.indefinido} ${pagoCopy.singular} con monto valido`, "warning");
    return;
  }

  const bancoSelect = document.getElementById(context.bancoId);
  const bancoOtro = context.bancoOtroId ? document.getElementById(context.bancoOtroId) : null;
  const bancoSeleccionado = bancoSelect?.value?.trim() || "";
  if (!bancoSeleccionado) {
    showToastLocal("Selecciona un banco", "warning");
    bancoSelect?.focus();
    return;
  }
  const bancoFinal = esLetras && bancoSeleccionado === "OTRO"
    ? (bancoOtro?.value?.trim() || "")
    : bancoSeleccionado;
  if (esLetras && bancoSeleccionado === "OTRO" && !bancoFinal) {
    showToastLocal("Ingresa el banco", "warning");
    bancoOtro?.focus();
    return;
  }
  const referenciaBanco = esLetras
    ? (document.getElementById(context.referenciaId)?.value || "").trim()
    : (document.getElementById(context.cuentaId)?.value || "").trim();
  if (!referenciaBanco) {
    showToastLocal(esLetras ? "Referencia bancaria requerida" : "Selecciona un banco para completar la cuenta", "warning");
    return;
  }

  setPagoLoadingState(true, "Guardando...", context);
  let evidencias = [];
  try {
    evidencias = await subirEvidencias();
  } catch (error) {
    const msg = error?.message || "No se pudieron subir las evidencias";
    showToastLocal(msg, "danger");
    setPagoLoadingState(false, null, context);
    return;
  }

  const payload = {
    comprobanteId: comprobante.comprobanteId,
    fechaPago: document.getElementById(context.fechaId)?.value || null,
    moneda: document.getElementById(context.monedaId)?.value,
    montoTotal: parseFloat(document.getElementById(context.montoId)?.value || "0"),
    banco: bancoFinal,
    referenciaBanco,
    observacion: document.getElementById(context.observacionId)?.value?.trim() || "",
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
    const mensaje = `Se registro S/ ${formatNumber(totalAplicado)} aplicado a ${detalle.length} ${pagoCopy.plural}`;
    showToastLocal(mensaje, "success");
    limpiarEvidenciasPreview();

    const modalEl = document.getElementById(context.modalId);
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
    showError(error, `No se pudo registrar ${pagoCopy.articulo} ${pagoCopy.singular}`);
  } finally {
    setPagoLoadingState(false, null, context);
  }
}

function setPagoLoadingState(isLoading, label, context) {
  deudasState.guardandoPago = isLoading;
  const ctx = context || obtenerPagoContexto();
  const btn = document.getElementById(ctx.guardarBtnId);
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

function limpiarEvidenciasPreview(tipo) {
  deudasState.evidencias.forEach((ev) => {
    if (ev?.previewUrl) {
      URL.revokeObjectURL(ev.previewUrl);
    }
  });
  deudasState.evidencias = [];
  evidenciaSeq = 0;
  const ctx = obtenerPagoContexto(tipo);
  const input = document.getElementById(ctx.evidenciaInputId);
  if (input) {
    input.value = "";
  }
  renderEvidenciasPreview(ctx);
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
    const metaHtml = meta ? `<span class="deudas-evidencia-meta">${escapeHtml(meta)}</span>` : "";
    const safePagoId = pagoId != null ? String(pagoId) : "";
    const indiceAttr = indice !== "" ? String(indice) : "";
    const dataAttrs = `data-pago-id="${escapeAttr(safePagoId)}" data-evidencia-index="${escapeAttr(indiceAttr)}" data-evidencia-url="${escapeAttr(url)}"`;
    return `<a href="#" class="pago-evidencia-link deudas-chip deudas-chip--muted" ${dataAttrs}>` +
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
    PAGADA: "estado-pill estado-pagada",
    PENDIENTE: "estado-pill estado-pendiente",
    VENCIDA: "estado-pill estado-vencida",
    ANULADA: "estado-pill estado-anulada"
  }[estado] || "estado-pill estado-anulada";
  return `<span class="${clase}">${escapeHtml(estado || "-")}</span>`;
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
  return `<span class="deudas-chip deudas-chip--muted"><span class="origen-deuda-tag">${escapeHtml(label)}</span>${icon}</span>`;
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
  if (alerta) alerta.classList.add("hidden");
  if (previewBody) {
    previewBody.innerHTML = '<tr><td colspan="3" class="deudas-empty-cell" id="deudaPreviewEmpty">Complete los datos</td></tr>';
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
    tbody.innerHTML = '<tr><td colspan="3" class="deudas-empty-cell" id="deudaPreviewEmpty">Complete los datos</td></tr>';
    return;
  }

  const totalCentimos = Math.round(total * 100);
  const base = Math.floor(totalCentimos / cuotas);
  let acumulado = 0;
  const baseDate = parseFechaLocalISO(fechaBase);
  if (!baseDate) {
    tbody.innerHTML = '<tr><td colspan="3" class="deudas-empty-cell" id="deudaPreviewEmpty">Fecha inválida</td></tr>';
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
      <td class="px-2 py-2">${i}</td>
      <td class="px-2 py-2 text-muted">${fechaTexto}</td>
      <td class="px-2 py-2 text-end">S/ ${monto}</td>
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
  if (res.status === 204) {
    return null;
  }
  const contentType = res.headers.get("content-type") || "";
  if (!contentType.includes("application/json")) {
    return null;
  }
  return res.json();
}

function showError(error, fallback) {
  const message = error?.response?.data?.message || error?.response?.data?.detail || fallback;
  showToastLocal(message || fallback, "danger");
}

function uiConfirm(options) {
  if (window.UIFeedback?.confirm) {
    return window.UIFeedback.confirm(options);
  }
  return Promise.resolve(window.confirm(options?.message || "Confirmar accion?"));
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
