const ESTADOS_ANULADOS = new Set(["ANULADO_POR_BAJA", "ANULADO_POR_NC"]);
const DEFAULT_PAGE_SIZE = 30;
const cvListState = {
  texto: "",
  estado: "TODOS",
  tipo: "TODOS",
  formaPago: "TODOS",
  tipoPago: "TODOS",
  page: 0,
  size: DEFAULT_PAGE_SIZE,
  totalPages: 0,
  totalElements: 0,
  requestId: 0,
  abortController: null,
  debounceTimer: null
};

document.addEventListener("DOMContentLoaded", () => {
  inicializarFiltros();
  cargarComprobantes();
});

function inicializarFiltros() {
  const buscarInput = document.getElementById("cvBuscarInput");
  const estadoSelect = document.getElementById("cvEstadoSelect");
  const formaPagoSelect = document.getElementById("cvFormaPagoSelect");
  const tipoPagoSelect = document.getElementById("cvTipoPagoSelect");
  const sizeSelect = document.getElementById("cvSizeSelect");
  const limpiarBtn = document.getElementById("cvLimpiarBtn");

  buscarInput?.addEventListener("input", () => {
    if (cvListState.debounceTimer) clearTimeout(cvListState.debounceTimer);
    cvListState.debounceTimer = setTimeout(() => {
      cvListState.texto = (buscarInput.value || "").trim();
      cvListState.page = 0;
      cargarComprobantes();
    }, 400);
  });

  estadoSelect?.addEventListener("change", () => {
    cvListState.estado = estadoSelect.value || "TODOS";
    cvListState.page = 0;
    cargarComprobantes();
  });

  formaPagoSelect?.addEventListener("change", () => {
    cvListState.formaPago = formaPagoSelect.value || "TODOS";
    cvListState.page = 0;
    cargarComprobantes();
  });

  tipoPagoSelect?.addEventListener("change", () => {
    cvListState.tipoPago = tipoPagoSelect.value || "TODOS";
    cvListState.page = 0;
    cargarComprobantes();
  });

  sizeSelect?.addEventListener("change", () => {
    const size = Number(sizeSelect.value || DEFAULT_PAGE_SIZE);
    cvListState.size = Number.isFinite(size) && size > 0 ? size : DEFAULT_PAGE_SIZE;
    cvListState.page = 0;
    cargarComprobantes();
  });

  document.querySelectorAll("#cvTipoButtons button").forEach(btn => {
    btn.addEventListener("click", () => {
      const tipo = btn.dataset.tipo || "TODOS";
      actualizarTipoComprobante(tipo);
    });
  });

  limpiarBtn?.addEventListener("click", () => limpiarFiltros());

  actualizarTipoComprobante(cvListState.tipo, true);
}

function actualizarTipoComprobante(tipo, skipLoad = false) {
  cvListState.tipo = tipo || "TODOS";
  document.querySelectorAll("#cvTipoButtons button").forEach(btn => {
    btn.classList.toggle("active", (btn.dataset.tipo || "TODOS") === cvListState.tipo);
  });
  const formaGroup = document.getElementById("cvFormaPagoGroup");
  const tipoGroup = document.getElementById("cvTipoPagoGroup");
  if (cvListState.tipo === "FACTURA") {
    if (formaGroup) formaGroup.classList.remove("d-none");
    if (tipoGroup) tipoGroup.classList.add("d-none");
    cvListState.tipoPago = "TODOS";
    const tipoPagoSelect = document.getElementById("cvTipoPagoSelect");
    if (tipoPagoSelect) tipoPagoSelect.value = "TODOS";
  } else if (cvListState.tipo === "BOLETA") {
    if (formaGroup) formaGroup.classList.add("d-none");
    if (tipoGroup) tipoGroup.classList.remove("d-none");
    cvListState.formaPago = "TODOS";
    const formaSelect = document.getElementById("cvFormaPagoSelect");
    if (formaSelect) formaSelect.value = "TODOS";
  } else {
    if (formaGroup) formaGroup.classList.add("d-none");
    if (tipoGroup) tipoGroup.classList.add("d-none");
    cvListState.formaPago = "TODOS";
    cvListState.tipoPago = "TODOS";
    const formaSelect = document.getElementById("cvFormaPagoSelect");
    const tipoPagoSelect = document.getElementById("cvTipoPagoSelect");
    if (formaSelect) formaSelect.value = "TODOS";
    if (tipoPagoSelect) tipoPagoSelect.value = "TODOS";
  }
  cvListState.page = 0;
  if (!skipLoad) cargarComprobantes();
}

function limpiarFiltros() {
  const buscarInput = document.getElementById("cvBuscarInput");
  const estadoSelect = document.getElementById("cvEstadoSelect");
  const sizeSelect = document.getElementById("cvSizeSelect");
  if (buscarInput) buscarInput.value = "";
  if (estadoSelect) estadoSelect.value = "TODOS";
  if (sizeSelect) sizeSelect.value = String(DEFAULT_PAGE_SIZE);
  cvListState.texto = "";
  cvListState.estado = "TODOS";
  cvListState.tipo = "TODOS";
  cvListState.formaPago = "TODOS";
  cvListState.tipoPago = "TODOS";
  cvListState.page = 0;
  cvListState.size = DEFAULT_PAGE_SIZE;
  actualizarTipoComprobante("TODOS", true);
  cargarComprobantes();
}

async function cargarComprobantes() {
  const estadoEl = document.getElementById("cvBorradoresEstado");
  const tbody = document.getElementById("cvBorradoresBody");
  const cards = document.getElementById("cvBorradoresCards");
  if (!tbody && !cards) return;
  if (cvListState.abortController) {
    cvListState.abortController.abort();
  }
  const controller = new AbortController();
  cvListState.abortController = controller;
  const requestId = ++cvListState.requestId;
  if (estadoEl) {
    estadoEl.innerHTML = '<span class="spinner-border spinner-border-sm me-1"></span>Cargando...';
  }
  if (tbody) {
    tbody.innerHTML = '<tr><td colspan="12" class="text-center text-muted py-4">Cargando...</td></tr>';
  }
  if (cards) {
    cards.innerHTML = '<div class="npn-listado-card npn-listado-card--empty text-muted text-center">Cargando...</div>';
  }
  try {
    const params = construirParamsListado();
    const resp = await window.http.get("/api/comprobantes/borradores", {
      params,
      signal: controller.signal
    });
    if (requestId !== cvListState.requestId) return;
    const payload = resp?.data || {};
    const datos = Array.isArray(payload.content) ? payload.content : [];
    cvListState.page = Number.isFinite(payload.page) ? payload.page : cvListState.page;
    cvListState.size = Number.isFinite(payload.size) ? payload.size : cvListState.size;
    cvListState.totalElements = Number.isFinite(payload.totalElements) ? payload.totalElements : 0;
    cvListState.totalPages = Number.isFinite(payload.totalPages) ? payload.totalPages : 0;
    renderBorradores(datos);
    actualizarResumen();
    if (estadoEl) {
      estadoEl.textContent = datos.length ? "" : "Sin comprobantes para los filtros.";
    }
  } catch (e) {
    if (e?.code === "ERR_CANCELED") {
      return;
    }
    console.error("Error cargando comprobantes", e?.response || e);
    if (estadoEl) {
      estadoEl.textContent = e?.response?.data?.message || "No se pudieron cargar los comprobantes";
    }
    if (tbody) {
      tbody.innerHTML = '<tr><td colspan="12" class="text-center text-danger py-4">Error al cargar</td></tr>';
    }
    if (cards) {
      cards.innerHTML = '<div class="npn-listado-card npn-listado-card--empty text-danger text-center">Error al cargar</div>';
    }
    cvListState.totalElements = 0;
    cvListState.totalPages = 0;
    actualizarResumen();
    renderPaginacion();
  } finally {
    if (cvListState.abortController === controller) {
      cvListState.abortController = null;
    }
  }
}

function construirParamsListado() {
  const params = {
    page: cvListState.page || 0,
    size: cvListState.size || DEFAULT_PAGE_SIZE
  };
  if (cvListState.texto) {
    params.texto = cvListState.texto;
  }
  if (cvListState.estado && cvListState.estado !== "TODOS") {
    params.estado = cvListState.estado;
  }
  if (cvListState.tipo && cvListState.tipo !== "TODOS") {
    params.tipo = cvListState.tipo;
  }
  if (cvListState.tipo === "FACTURA" && cvListState.formaPago && cvListState.formaPago !== "TODOS") {
    params.formaPago = cvListState.formaPago;
  }
  if (cvListState.tipo === "BOLETA" && cvListState.tipoPago && cvListState.tipoPago !== "TODOS") {
    params.tipoPago = cvListState.tipoPago;
  }
  return params;
}

function renderBorradores(lista) {
  const tbody = document.getElementById("cvBorradoresBody");
  const cards = document.getElementById("cvBorradoresCards");
  if (!tbody && !cards) return;
  if (!lista.length) {
    if (tbody) {
      tbody.innerHTML = '<tr><td colspan="12" class="text-center text-muted py-4">Sin comprobantes</td></tr>';
    }
    if (cards) {
      cards.innerHTML = '<div class="npn-listado-card npn-listado-card--empty text-muted text-center">Sin comprobantes</div>';
    }
    renderPaginacion();
    return;
  }
  const rows = [];
  const cardsHtml = [];
  lista.forEach(item => {
    const fecha = formatearFecha(item.fechaEmisionReal || item.fechaEmision || item.fechaBorrador || item.fechaAnulacion);
    const venc = formatearFecha(item.fechaVencimiento);
    const numero = obtenerNumeroDisplay(item);
    const formaTipo = `${item.formaPago || "-"} / ${item.tipoPago || "-"}`;
    const acciones = construirAcciones(item, numero);
    const estadoClass = estadoClase(item.estado);
    const estadoLabelText = estadoLabel(item.estado);
    rows.push(`
      <tr data-id="${item.id}">
        <td><span class="npn-listado-main">${esc(item.tipo) || "-"}</span></td>
        <td class="npn-listado-num">${esc(numero)}</td>
        <td class="npn-listado-date">${fecha}</td>
        <td><span class="npn-listado-main">${esc(item.clienteNombre) || "-"}</span></td>
        <td><span class="npn-listado-main">${esc(item.funcionarioNombre) || "–"}</span></td>
        <td><span class="npn-listado-sub">${esc(formaTipo)}</span></td>
        <td><span class="npn-listado-date">${venc}</span></td>
        <td class="text-center"><span class="npn-listado-main">${item.cuotas ?? "-"}</span></td>
        <td class="text-end npn-listado-total">${formatearMoneda(item.total)}</td>
        <td><span class="npn-listado-estado ${estadoClass}">${esc(estadoLabelText)}</span></td>
        <td><span class="npn-listado-main">${esc(item.notaPedidoNumero) || "-"}</span></td>
        <td class="text-center">${acciones}</td>
      </tr>
    `);
    cardsHtml.push(`
      <article class="npn-listado-card">
        <div class="npn-listado-card-header">
          <div>
            <div class="npn-listado-title">${esc(numero)}</div>
            <div class="npn-listado-status ${estadoClass}">${esc(estadoLabelText)}</div>
          </div>
          <div class="npn-listado-total">${formatearMoneda(item.total)}</div>
        </div>
        <div class="npn-listado-card-body">
          <div class="npn-listado-field">
            <span class="npn-listado-field-label">Tipo</span>
            <span class="npn-listado-field-value">${esc(item.tipo) || "-"}</span>
          </div>
          <div class="npn-listado-field">
            <span class="npn-listado-field-label">Fecha</span>
            <span class="npn-listado-field-value">${fecha}</span>
          </div>
          <div class="npn-listado-field">
            <span class="npn-listado-field-label">Cliente</span>
            <span class="npn-listado-field-value">${esc(item.clienteNombre) || "-"}</span>
          </div>
          <div class="npn-listado-field">
            <span class="npn-listado-field-label">Vendedor</span>
            <span class="npn-listado-field-value">${esc(item.funcionarioNombre) || "–"}</span>
          </div>
          <div class="npn-listado-field">
            <span class="npn-listado-field-label">Pago</span>
            <span class="npn-listado-field-value">${esc(formaTipo)}</span>
          </div>
          <div class="npn-listado-field">
            <span class="npn-listado-field-label">Vence</span>
            <span class="npn-listado-field-value">${venc}</span>
          </div>
          <div class="npn-listado-field">
            <span class="npn-listado-field-label">Abonos</span>
            <span class="npn-listado-field-value">${item.cuotas ?? "-"}</span>
          </div>
          <div class="npn-listado-field">
            <span class="npn-listado-field-label">Nota</span>
            <span class="npn-listado-field-value">${esc(item.notaPedidoNumero) || "-"}</span>
          </div>
        </div>
        <div class="npn-listado-actions">${acciones}</div>
      </article>
    `);
  });
  if (tbody) {
    tbody.innerHTML = rows.join("");
  }
  if (cards) {
    cards.innerHTML = cardsHtml.join("");
  }
  renderPaginacion();
}

function actualizarResumen() {
  const resumenEl = document.getElementById("cvBorradoresResumen");
  if (!resumenEl) return;
  const total = Number(cvListState.totalElements || 0);
  if (total <= 0) {
    resumenEl.textContent = "Mostrando 0 de 0";
    return;
  }
  const start = cvListState.page * cvListState.size + 1;
  const end = Math.min(total, (cvListState.page + 1) * cvListState.size);
  resumenEl.textContent = `Mostrando ${start}-${end} de ${total}`;
}

function renderPaginacion() {
  const pagination = document.getElementById("cvBorradoresPagination");
  if (!pagination) return;
  const totalPages = cvListState.totalPages || 0;
  const current = cvListState.page || 0;
  if (totalPages <= 1) {
    pagination.innerHTML = "";
    return;
  }
  const items = [];
  const prevDisabled = current <= 0 ? "disabled" : "";
  items.push(`<li class="page-item ${prevDisabled}">
      <button class="page-link" type="button" data-page="${current - 1}" ${prevDisabled}>Anterior</button>
    </li>`);

  const start = Math.max(0, current - 2);
  const end = Math.min(totalPages - 1, current + 2);
  for (let i = start; i <= end; i++) {
    const active = i === current ? "active" : "";
    items.push(`<li class="page-item ${active}">
        <button class="page-link" type="button" data-page="${i}">${i + 1}</button>
      </li>`);
  }

  const nextDisabled = current >= totalPages - 1 ? "disabled" : "";
  items.push(`<li class="page-item ${nextDisabled}">
      <button class="page-link" type="button" data-page="${current + 1}" ${nextDisabled}>Siguiente</button>
    </li>`);

  pagination.innerHTML = items.join("");
  pagination.querySelectorAll("button[data-page]").forEach(btn => {
    btn.addEventListener("click", () => {
      const page = Number(btn.dataset.page);
      if (Number.isNaN(page) || page === cvListState.page) return;
      if (page < 0 || page >= totalPages) return;
      cvListState.page = page;
      cargarComprobantes();
    });
  });
}

function construirAcciones(item, numero) {
  const estado = String(item.estado || "").toUpperCase();
  const accionesMain = [];
  const accionesDocs = [];
  if (estado === "BORRADOR") {
    accionesMain.push(`
      <button class="btn btn-sm btn-outline-primary" onclick="cvEditar(${item.id})" title="Editar">
        <i class="bi bi-pencil"></i>
      </button>
    `);
    accionesMain.push(`
      <button class="btn btn-sm btn-success" onclick="cvEmitir(${item.id})" title="Emitir">
        <i class="bi bi-receipt"></i>
      </button>
    `);
  }
  if (estado === "EMITIDA") {
    const sunatEstado = String(item.sunatEstado || "").toUpperCase();
    const bajaEstado = String(item.sunatBajaEstado || "").toUpperCase();
    const bajaPendiente = bajaEstado === "PENDIENTE";
    const bajaAceptada = bajaEstado === "ACEPTADA";
    const puedeBaja = item.estado === "EMITIDA" && sunatEstado === "ACEPTADA" && !bajaPendiente && !bajaAceptada;
    const imprimir = item.imprimirUrl
      ? `<button class="btn btn-sm btn-outline-success" onclick="cvImprimir('${esc(item.imprimirUrl)}')" title="Imprimir">
          <i class="bi bi-printer"></i>
        </button>`
      : "";
    const pdfBtn = item.tipo === "FACTURA" || item.tipo === "BOLETA"
      ? `<button class="btn btn-sm btn-outline-danger" onclick="cvPdf(${item.id}, '${esc(item.tipo)}')" title="PDF">
          <i class="bi bi-file-earmark-pdf"></i>
        </button>`
      : "";
    const guiaId = item.guiaRemisionId || item.guiaId || null;
    const guiaNumero = item.guiaRemisionNumero || item.guiaNumero || "";
    const guiaBtn = guiaId
      ? `<button class="btn btn-sm btn-outline-info" onclick="verGuiaRemision(${guiaId})" title="Ver guía de remisión">
          <i class="bi bi-truck"></i>${guiaNumero ? ` ${esc(guiaNumero)}` : ""}
        </button>`
      : `<button class="btn btn-sm btn-outline-info" onclick="abrirGuiaDesdeComprobante(${item.id})" title="Crear guía de remisión">
          <i class="bi bi-truck"></i> Guía
        </button>`;
    const bajaBtn = puedeBaja
      ? `<button class="btn btn-sm btn-outline-danger" onclick="cvCancelar(${item.id}, '${esc(numero)}')" title="Dar de baja">
          <i class="bi bi-x-circle"></i>
        </button>`
      : "";
    const bajaConsultarBtn = bajaPendiente
      ? `<button class="btn btn-sm btn-outline-warning" onclick="cvCancelar(${item.id}, '${esc(numero)}', '${esc(bajaEstado)}', '${esc(item.sunatBajaTicket || "")}', '${esc(item.sunatBajaMensaje || "")}')" title="Consultar baja">
          <i class="bi bi-clock-history"></i>
        </button>`
      : "";
    accionesMain.push(`
      <button class="btn btn-sm btn-outline-secondary" onclick="cvVer(${item.id})" title="Ver">
        <i class="bi bi-eye"></i>
      </button>
    `);
    if (bajaConsultarBtn) accionesMain.push(bajaConsultarBtn);
    if (bajaBtn) accionesMain.push(bajaBtn);
    if (imprimir) accionesDocs.push(imprimir);
    if (pdfBtn) accionesDocs.push(pdfBtn);
    if (guiaBtn) accionesDocs.push(guiaBtn);
  }
  if (!accionesMain.length) {
    accionesMain.push(`
      <button class="btn btn-sm btn-outline-secondary" onclick="cvVer(${item.id})" title="Ver">
        <i class="bi bi-eye"></i>
      </button>
    `);
  }
  return `
    <div class="npn-acciones">
      ${accionesMain.length ? `<div class="npn-acciones-row">${accionesMain.join("")}</div>` : ""}
      ${accionesDocs.length ? `<div class="npn-acciones-row">${accionesDocs.join("")}</div>` : ""}
    </div>
  `;
}

function cvEditar(id) {
  window.location.href = `/facturacion/borradores/editar?id=${id}`;
}

function cvVer(id) {
  window.location.href = `/facturacion/borradores/editar?id=${id}`;
}

async function cvEmitir(id) {
  // Antes: window.confirm(...) para emitir comprobante.
  const ok = await uiConfirm({
    title: "Emitir comprobante",
    message: "¿Emitir este comprobante?",
    confirmText: "Emitir",
    cancelText: "Cancelar",
    variant: "warning"
  });
  if (!ok) return;
  try {
    const resp = await window.http.post(`/api/comprobante-venta/${id}/emitir`);
    const numero = resp.data?.numero || `${resp.data?.serie || ""}-${String(resp.data?.correlativo || "").padStart(8, "0")}`;
    toastSuccess(`Comprobante emitido: ${numero}`);
    cargarComprobantes();
  } catch (e) {
    console.error("Error emitiendo borrador", e?.response || e);
    toastError(e?.response?.data?.message || "No se pudo emitir el comprobante");
  }
}

async function cvCancelar(id, numero, bajaEstado = "", bajaTicket = "", bajaMensaje = "") {
  if (!id) return;
  ensureBajaModal();
  bajaContext = {
    id,
    numero,
    estado: bajaEstado || "",
    ticket: bajaTicket || "",
    mensaje: bajaMensaje || ""
  };
  limpiarBajaModal();
  const label = document.getElementById("bajaComprobanteLabel");
  if (label) {
    label.textContent = numero || `#${id}`;
  }
  renderBajaModalState();
  bajaModalInstance?.show();
}


function cvImprimir(url) {
  if (!url) return;
  const safeUrl = esc(url);
  const ventana = window.open("", "_blank");
  if (!ventana) return;
  ventana.document.write(`
    <html>
      <head><title>Imprimir comprobante</title></head>
      <body style="margin:0;text-align:center;">
        <img src="${safeUrl}" style="max-width:100%;max-height:100vh;" onload="window.focus(); window.print();" />
      </body>
    </html>
  `);
  ventana.document.close();
}

function cvPdf(id, tipo) {
  if (!id || !tipo) return;
  const safeTipo = String(tipo).toUpperCase();
  window.open(`/api/pdf/${safeTipo}/${id}`, "_blank", "noopener,noreferrer");
}

function construirNumero(serie, correlativo) {
  if (!serie || !correlativo) return "Pendiente";
  return `${serie}-${String(correlativo).padStart(8, "0")}`;
}

function obtenerNumeroDisplay(item) {
  const numero = (item?.numero || "").trim();
  if (numero && numero !== "-" && numero !== "—") {
    return numero;
  }
  if (!item?.serie || !item?.correlativo) return "Pendiente";
  return `${item.serie}-${String(item.correlativo).padStart(8, "0")}`;
}

function estadoTexto(estado) {
  const upper = String(estado || "").toUpperCase();
  if (upper === "BORRADOR") return "pendientes";
  if (upper === "EMITIDA") return "aprobados";
  if (upper === "ANULADOS") return "cancelados";
  if (ESTADOS_ANULADOS.has(upper)) return "cancelados";
  return "pendientes";
}

function estadoLabel(estado) {
  const upper = String(estado || "").toUpperCase();
  if (upper === "BORRADOR") return "Pendiente";
  if (upper === "EMITIDA") return "Aprobado";
  if (ESTADOS_ANULADOS.has(upper)) return "Cancelado";
  return upper || "-";
}

function estadoClase(estado) {
  const upper = String(estado || "").toUpperCase();
  if (upper === "BORRADOR") return "npn-listado-estado--warning";
  if (upper === "EMITIDA") return "npn-listado-estado--success";
  if (ESTADOS_ANULADOS.has(upper) || upper === "ANULADOS") return "npn-listado-estado--danger";
  return "";
}

function formatearFecha(valor) {
  if (window.DateUtils?.formatDateTime) {
    const formatted = window.DateUtils.formatDateTime(valor);
    return formatted || "-";
  }
  if (!valor) return "-";
  return String(valor);
}

function formatearFechaHora(valor) {
  if (window.DateUtils?.formatDateTime) {
    return window.DateUtils.formatDateTime(valor) || "-";
  }
  if (!valor) return "-";
  return String(valor);
}

function formatearMoneda(valor) {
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

let guiaModalInstance;
let guiaContext = null;
let bajaModalInstance;
let bajaContext = null;

function ensureGuiaModal() {
  if (document.getElementById("guiaRemisionModal")) {
    guiaModalInstance = bootstrap.Modal.getOrCreateInstance(document.getElementById("guiaRemisionModal"));
    return;
  }
  const modalHtml = `
    <div class="modal fade" id="guiaRemisionModal" tabindex="-1" aria-hidden="true">
      <div class="modal-dialog modal-lg modal-dialog-scrollable">
        <div class="modal-content">
          <div class="modal-header">
            <h5 class="modal-title">Guía de Remisión</h5>
            <button type="button" class="btn-close" data-bs-dismiss="modal" aria-label="Cerrar"></button>
          </div>
          <div class="modal-body">
            <form id="guiaRemisionForm">
              <div class="row g-3">
                <div class="col-md-6">
                  <label class="form-label small fw-semibold">Modalidad de traslado</label>
                  <select class="form-select form-select-sm" id="guiaModalidad" required>
                    <option value="">Seleccione</option>
                    <option value="PRIVADA">Privada</option>
                    <option value="PUBLICA">Pública</option>
                  </select>
                </div>
                <div class="col-md-6">
                  <label class="form-label small fw-semibold">Motivo de traslado</label>
                  <select class="form-select form-select-sm" id="guiaMotivo" required>
                    <option value="">Seleccione</option>
                    <option value="VENTA">VENTA</option>
                    <option value="CONSIGNACION">CONSIGNACION</option>
                  </select>
                </div>
                <div class="col-md-6">
                  <label class="form-label small fw-semibold">Fecha inicio traslado</label>
                  <input type="date" class="form-control form-control-sm" id="guiaFechaInicio">
                </div>
                <div class="col-md-6">
                  <label class="form-label small fw-semibold">Peso bruto total (KGM)</label>
                  <input type="number" step="0.01" min="0" class="form-control form-control-sm" id="guiaPesoBruto" required>
                </div>
                <div class="col-12">
                  <label class="form-label small fw-semibold">Descripción de motivo</label>
                  <input type="text" class="form-control form-control-sm" id="guiaDescripcionMotivo">
                </div>
              </div>

              <div class="mt-3 p-3 border rounded" id="guiaPrivadaBlock">
                <div class="row g-3">
                  <div class="col-md-6">
                    <label class="form-label small fw-semibold">Conductor ID</label>
                    <input type="number" class="form-control form-control-sm" id="guiaConductorId">
                  </div>
                  <div class="col-md-6">
                    <label class="form-label small fw-semibold">Placa vehículo</label>
                    <input type="text" class="form-control form-control-sm" id="guiaPlacaVehiculo">
                  </div>
                </div>
              </div>

              <div class="mt-3 p-3 border rounded d-none" id="guiaPublicaBlock">
                <div class="row g-3">
                  <div class="col-md-6">
                    <label class="form-label small fw-semibold">Empresa transporte</label>
                    <input type="text" class="form-control form-control-sm" id="guiaEmpresaTransporte">
                  </div>
                  <div class="col-md-6">
                    <label class="form-label small fw-semibold">RUC transporte</label>
                    <input type="text" class="form-control form-control-sm" id="guiaEmpresaRuc">
                  </div>
                  <div class="col-12">
                    <label class="form-label small fw-semibold">Dirección transporte</label>
                    <input type="text" class="form-control form-control-sm" id="guiaEmpresaDireccion">
                  </div>
                </div>
              </div>
            </form>
          </div>
          <div class="modal-footer">
            <button type="button" class="btn btn-secondary" data-bs-dismiss="modal">Cancelar</button>
            <button type="button" class="btn btn-primary" id="guiaGuardarBtn">Crear guía</button>
          </div>
        </div>
      </div>
    </div>
  `;
  document.body.insertAdjacentHTML("beforeend", modalHtml);
  const modalEl = document.getElementById("guiaRemisionModal");
  guiaModalInstance = bootstrap.Modal.getOrCreateInstance(modalEl);
  document.getElementById("guiaModalidad")?.addEventListener("change", actualizarModalidadGuia);
  document.getElementById("guiaGuardarBtn")?.addEventListener("click", enviarGuiaDesdeModal);
}

function ensureBajaModal() {
  if (document.getElementById("bajaSunatModal")) {
    bajaModalInstance = bootstrap.Modal.getOrCreateInstance(document.getElementById("bajaSunatModal"));
    return;
  }
  const modalHtml = `
    <div class="modal fade" id="bajaSunatModal" tabindex="-1" aria-hidden="true">
      <div class="modal-dialog modal-dialog-centered">
        <div class="modal-content">
          <div class="modal-header bg-danger text-white">
            <h5 class="modal-title">Dar de baja</h5>
            <button type="button" class="btn-close btn-close-white" data-bs-dismiss="modal" aria-label="Cerrar"></button>
          </div>
          <div class="modal-body">
            <div class="mb-2 small text-muted">Comprobante: <span class="fw-semibold" id="bajaComprobanteLabel">-</span></div>
            <div id="bajaInputBlock">
              <div class="mb-3">
                <label class="form-label small fw-semibold">Motivo de baja *</label>
                <textarea class="form-control form-control-sm" id="bajaMotivo" rows="3" maxlength="255"
                  placeholder="Escribe el motivo de baja (máx. 255)"></textarea>
                <div class="form-text">Obligatorio. Máx 255 caracteres.</div>
                <div class="text-danger small" id="bajaMotivoError"></div>
              </div>
              <div class="form-check">
                <input class="form-check-input" type="checkbox" id="bajaConfirmCheck">
                <label class="form-check-label small" for="bajaConfirmCheck">
                  Confirmo dar de baja este comprobante.
                </label>
              </div>
            </div>
            <div class="border rounded p-2 d-none mt-3" id="bajaStatusBlock">
              <div class="small text-muted">Ticket SUNAT: <span class="fw-semibold" id="bajaTicketLabel">-</span></div>
              <div class="small text-muted">Estado: <span class="fw-semibold" id="bajaEstadoLabel">-</span></div>
              <div class="small text-muted" id="bajaMensajeLabel"></div>
            </div>
          </div>
          <div class="modal-footer">
            <div class="text-danger small me-auto" id="bajaModalError"></div>
            <button type="button" class="btn btn-secondary btn-sm" data-bs-dismiss="modal">Cancelar</button>
            <button type="button" class="btn btn-outline-primary btn-sm d-none" id="bajaConsultarBtn">Consultar SUNAT</button>
            <button type="button" class="btn btn-danger btn-sm" id="bajaConfirmBtn">Dar de baja</button>
          </div>
        </div>
      </div>
    </div>
  `;
  document.body.insertAdjacentHTML("beforeend", modalHtml);
  const modalEl = document.getElementById("bajaSunatModal");
  bajaModalInstance = bootstrap.Modal.getOrCreateInstance(modalEl);
  document.getElementById("bajaConfirmBtn")?.addEventListener("click", enviarBajaDesdeModal);
  document.getElementById("bajaConsultarBtn")?.addEventListener("click", consultarBajaDesdeModal);
}

function limpiarBajaModal() {
  const motivo = document.getElementById("bajaMotivo");
  const error = document.getElementById("bajaMotivoError");
  const general = document.getElementById("bajaModalError");
  const check = document.getElementById("bajaConfirmCheck");
  const status = document.getElementById("bajaStatusBlock");
  const inputBlock = document.getElementById("bajaInputBlock");
  const ticket = document.getElementById("bajaTicketLabel");
  const estado = document.getElementById("bajaEstadoLabel");
  const mensaje = document.getElementById("bajaMensajeLabel");
  const consult = document.getElementById("bajaConsultarBtn");
  const confirm = document.getElementById("bajaConfirmBtn");
  if (motivo) motivo.value = "";
  if (error) error.textContent = "";
  if (general) general.textContent = "";
  if (check) check.checked = false;
  if (ticket) ticket.textContent = "-";
  if (estado) estado.textContent = "-";
  if (mensaje) mensaje.textContent = "";
  if (status) status.classList.add("d-none");
  if (inputBlock) inputBlock.classList.remove("d-none");
  if (consult) consult.classList.add("d-none");
  if (confirm) confirm.classList.remove("d-none");
}

function renderBajaModalState() {
  const inputBlock = document.getElementById("bajaInputBlock");
  const statusBlock = document.getElementById("bajaStatusBlock");
  const ticketEl = document.getElementById("bajaTicketLabel");
  const estadoEl = document.getElementById("bajaEstadoLabel");
  const mensajeEl = document.getElementById("bajaMensajeLabel");
  const consultBtn = document.getElementById("bajaConsultarBtn");
  const confirmBtn = document.getElementById("bajaConfirmBtn");

  const estado = String(bajaContext?.estado || "").toUpperCase();
  const ticket = bajaContext?.ticket || "";
  const mensaje = bajaContext?.mensaje || "";
  const pendiente = estado === "PENDIENTE" && ticket;
  const aceptada = estado === "ACEPTADA";
  const showStatus = pendiente || aceptada;

  if (ticketEl) ticketEl.textContent = ticket || "-";
  if (estadoEl) estadoEl.textContent = estado || "-";
  if (mensajeEl) mensajeEl.textContent = mensaje || "";

  if (inputBlock) inputBlock.classList.toggle("d-none", showStatus);
  if (statusBlock) statusBlock.classList.toggle("d-none", !showStatus);
  if (confirmBtn) confirmBtn.classList.toggle("d-none", showStatus);
  if (consultBtn) consultBtn.classList.toggle("d-none", !pendiente);
}

async function enviarBajaDesdeModal() {
  if (!bajaContext?.id) return;
  const motivoInput = document.getElementById("bajaMotivo");
  const error = document.getElementById("bajaMotivoError");
  const general = document.getElementById("bajaModalError");
  const check = document.getElementById("bajaConfirmCheck");
  const btn = document.getElementById("bajaConfirmBtn");
  if (error) error.textContent = "";
  if (general) general.textContent = "";
  const motivo = (motivoInput?.value || "").trim();
  if (!motivo) {
    if (error) error.textContent = "Motivo es obligatorio.";
    return;
  }
  if (motivo.length < 5) {
    if (error) error.textContent = "Motivo debe tener al menos 5 caracteres.";
    return;
  }
  if (motivo.length > 255) {
    if (error) error.textContent = "Motivo supera 255 caracteres.";
    return;
  }
  if (!check?.checked) {
    if (general) general.textContent = "Confirma la baja antes de continuar.";
    return;
  }
  if (btn) {
    btn.disabled = true;
    btn.innerHTML = '<span class="spinner-border spinner-border-sm me-1"></span>Procesando';
  }
  try {
    const resp = await window.http.post(`/api/sunat/comprobantes/${bajaContext.id}/baja`, { motivo });
    const data = resp.data || {};
    bajaContext.estado = data.sunatBajaEstado || "PENDIENTE";
    bajaContext.ticket = data.sunatBajaTicket || "";
    bajaContext.mensaje = data.sunatBajaMensaje || "";
    renderBajaModalState();
    const numero = data.numero || bajaContext.numero || bajaContext.id;
    if (bajaContext.ticket) {
      toastSuccess(`Baja enviada a SUNAT: ${numero} (ticket ${bajaContext.ticket})`);
    } else {
      toastSuccess(`Baja enviada a SUNAT: ${numero}`);
    }
  } catch (e) {
    console.error("Error dando de baja comprobante", e?.response || e);
    const msg = e?.response?.data?.message || "No se pudo dar de baja el comprobante";
    if (general) {
      general.textContent = msg;
    } else {
      toastError(msg);
    }
  } finally {
    if (btn) {
      btn.disabled = false;
      btn.innerHTML = "Dar de baja";
    }
  }
}

async function consultarBajaDesdeModal() {
  if (!bajaContext?.id) return;
  const general = document.getElementById("bajaModalError");
  const btn = document.getElementById("bajaConsultarBtn");
  if (general) general.textContent = "";
  if (btn) {
    btn.disabled = true;
    btn.innerHTML = '<span class="spinner-border spinner-border-sm me-1"></span>Consultando';
  }
  try {
    const resp = await window.http.post(`/api/sunat/baja/${bajaContext.id}/consultar`);
    const data = resp.data || {};
    bajaContext.estado = data.sunatBajaEstado || bajaContext.estado;
    bajaContext.ticket = data.sunatBajaTicket || bajaContext.ticket;
    bajaContext.mensaje = data.sunatBajaMensaje || "";
    renderBajaModalState();

    const estado = String(bajaContext.estado || "").toUpperCase();
    if (estado === "ACEPTADA") {
      toastSuccess("SUNAT ACEPTÓ la baja");
      bajaModalInstance?.hide();
      cargarComprobantes();
    } else if (estado === "RECHAZADA") {
      toastError(`SUNAT rechazó la baja: ${bajaContext.mensaje || "Sin detalle"}`);
      cargarComprobantes();
    } else {
      toastSuccess("SUNAT aún en proceso (PENDIENTE)");
    }
  } catch (e) {
    console.error("Error consultando baja SUNAT", e?.response || e);
    const msg = e?.response?.data?.message || "No se pudo consultar la baja";
    if (general) {
      general.textContent = msg;
    } else {
      toastError(msg);
    }
  } finally {
    if (btn) {
      btn.disabled = false;
      btn.innerHTML = "Consultar SUNAT";
    }
  }
}

function actualizarModalidadGuia() {
  const modalidad = document.getElementById("guiaModalidad")?.value || "";
  const privada = document.getElementById("guiaPrivadaBlock");
  const publica = document.getElementById("guiaPublicaBlock");
  if (!privada || !publica) return;
  if (modalidad === "PUBLICA") {
    privada.classList.add("d-none");
    publica.classList.remove("d-none");
  } else {
    privada.classList.remove("d-none");
    publica.classList.add("d-none");
  }
}

function abrirGuiaDesdeComprobante(id) {
  if (!id) return;
  window.location.href = `/guia-remision/nueva?comprobanteVentaId=${id}`;
}

function verGuiaRemision(id) {
  if (!id) {
    toastError("No se encontró la guía");
    return;
  }
  window.location.href = `/guias-remision/ver?id=${id}`;
}

function limpiarGuiaModal() {
  document.getElementById("guiaModalidad").value = "";
  document.getElementById("guiaMotivo").value = "";
  document.getElementById("guiaFechaInicio").value = "";
  document.getElementById("guiaPesoBruto").value = "";
  document.getElementById("guiaDescripcionMotivo").value = "";
  document.getElementById("guiaConductorId").value = "";
  document.getElementById("guiaPlacaVehiculo").value = "";
  document.getElementById("guiaEmpresaTransporte").value = "";
  document.getElementById("guiaEmpresaRuc").value = "";
  document.getElementById("guiaEmpresaDireccion").value = "";
  actualizarModalidadGuia();
}

function construirPayloadGuia() {
  const modalidad = document.getElementById("guiaModalidad").value;
  const motivo = document.getElementById("guiaMotivo").value;
  const fecha = document.getElementById("guiaFechaInicio").value || null;
  const peso = Number(document.getElementById("guiaPesoBruto").value || 0);
  const descripcion = document.getElementById("guiaDescripcionMotivo").value?.trim() || null;
  const conductorId = Number(document.getElementById("guiaConductorId").value || 0) || null;
  const placa = document.getElementById("guiaPlacaVehiculo").value?.trim() || null;
  const empresa = document.getElementById("guiaEmpresaTransporte").value?.trim() || null;
  const ruc = document.getElementById("guiaEmpresaRuc").value?.trim() || null;
  const direccion = document.getElementById("guiaEmpresaDireccion").value?.trim() || null;

  const errors = [];
  if (!modalidad) errors.push("Modalidad es obligatoria");
  if (!motivo) errors.push("Motivo es obligatorio");
  if (!peso || peso <= 0) errors.push("Peso bruto total es obligatorio");
  if (modalidad === "PRIVADA") {
    if (!conductorId) errors.push("Conductor es obligatorio");
    if (!placa) errors.push("Placa es obligatoria");
  }
  if (modalidad === "PUBLICA") {
    if (!empresa) errors.push("Empresa transporte es obligatoria");
    if (!ruc || !/^\d{11}$/.test(ruc)) errors.push("RUC transporte inválido");
    if (!direccion) errors.push("Dirección transporte es obligatoria");
  }
  return {
    errors,
    payload: {
      modalidadTraslado: modalidad || null,
      conductorId,
      placaVehiculo: placa,
      empresaTransporte: empresa,
      empresaTransporteRuc: ruc,
      empresaTransporteDireccion: direccion,
      fechaInicioTraslado: fecha,
      pesoBrutoTotal: peso || null,
      motivoTraslado: motivo || null,
      descripcionMotivo: descripcion
    }
  };
}

async function enviarGuiaDesdeModal() {
  if (!guiaContext?.id) return;
  const { errors, payload } = construirPayloadGuia();
  if (errors.length) {
    toastError(errors[0]);
    return;
  }
  const btn = document.getElementById("guiaGuardarBtn");
  btn?.setAttribute("disabled", "disabled");
  try {
    const url = `/api/comprobante-venta/${guiaContext.id}/guia-remision`;
    const resp = await window.http.post(url, payload);
    const serie = resp.data?.serie || "T001";
    const correlativo = resp.data?.correlativo || "";
    const numero = resp.data?.numero || `${serie}-${String(correlativo).padStart(8, "0")}`;
    toastSuccess(`Guía creada correctamente: ${numero}`);
    guiaModalInstance?.hide();
    cargarComprobantes();
  } catch (e) {
    const msg = e?.response?.data?.message || "No se pudo crear la guía";
    toastError(`No se pudo crear guía: ${msg}`);
  } finally {
    btn?.removeAttribute("disabled");
  }
}

function toastSuccess(msg) {
  if (window.UIFeedback?.toastSuccess) {
    window.UIFeedback.toastSuccess(msg);
    return;
  }
  if (typeof window.showToast === "function") {
    window.showToast(msg, 3500, "success");
  } else {
    alert(msg);
  }
}

function toastError(msg) {
  if (window.UIFeedback?.toastError) {
    window.UIFeedback.toastError(msg);
    return;
  }
  if (typeof window.showToast === "function") {
    window.showToast(msg, 5500, "danger");
  } else {
    alert(msg);
  }
}

function uiConfirm(options) {
  if (window.UIFeedback?.confirm) {
    return window.UIFeedback.confirm(options);
  }
  return Promise.resolve(window.confirm(options?.message || "¿Confirmar accion?"));
}
