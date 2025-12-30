const SERIES_MAP = { FACTURA: "F001", BOLETA: "B001" };
const TIPO_PAGO_OPTIONS = {
  CONTADO: ["EFECTIVO", "TRANSFERENCIA", "YAPE", "PLIN", "DEPOSITO"],
  CREDITO: ["LETRAS", "ABONOS"]
};
const facturacionState = {
  notaId: null,
  nota: null,
  borrador: null,
  fechaVencimientoManual: false
};
const aprobacionState = {
  notaId: null,
  nota: null
};
let facturacionModal;
let aprobacionModal;
let npnListadoCache = null;
let npnListadoPromise = null;
let npnListadoToken = 0;
let npnListadoTimer = null;
const LISTADO_PAGE_SIZE = 30;
const LISTADO_DEBOUNCE_MS = 400;
const LISTADO_SCROLL_THRESHOLD = 140;
let npnListadoScrollBound = false;
const npnListadoState = {
  texto: "",
  estados: [],
  ventaConfirmada: null,
  fechaInicio: "",
  fechaFin: "",
  page: 0,
  size: LISTADO_PAGE_SIZE,
  totalElements: 0,
  totalPages: 0,
  loadingMore: false,
  hasMore: true,
};

document.addEventListener("DOMContentLoaded", () => {
  inicializarFacturacionModal();
  inicializarAprobacionModal();
  inicializarFiltrosListado();
  bindListadoScroll();
  cargarListado();
  window.addEventListener("pageshow", (ev) => {
    if (ev.persisted) {
      npnListadoCache = null;
      cargarListado(true);
    }
  });
});

function inicializarFacturacionModal() {
  const modalEl = document.getElementById("facturacionModal");
  if (!modalEl) return;
  facturacionModal = new bootstrap.Modal(modalEl);
  document.getElementById("factTipo")?.addEventListener("change", () => {
    aplicarReglasComprobanteCliente(facturacionState.nota, true);
    actualizarSeriePreview();
    renderReceptorPreview(false);
  });
  document.getElementById("factFormaPago")?.addEventListener("change", () => {
    actualizarOpcionesTipoPago();
    actualizarCamposCredito();
  });
  document.getElementById("factFechaEmision")?.addEventListener("change", () => {
    facturacionState.fechaVencimientoManual = false;
    recalcularFechaVencimiento();
  });
  document.getElementById("factFrecuencia")?.addEventListener("input", () => {
    facturacionState.fechaVencimientoManual = false;
    recalcularFechaVencimiento();
  });
  document.getElementById("factFechaVencimiento")?.addEventListener("input", () => {
    facturacionState.fechaVencimientoManual = true;
  });
  document.getElementById("factGuardarBtn")?.addEventListener("click", () => guardarBorrador());
  document.getElementById("factEmitirBtn")?.addEventListener("click", () => emitirComprobante());
  modalEl.addEventListener("hidden.bs.modal", limpiarModalFacturacion);
  actualizarOpcionesTipoPago();
}

function inicializarAprobacionModal() {
  const modalEl = document.getElementById("aprobacionModal");
  if (!modalEl) return;
  aprobacionModal = new bootstrap.Modal(modalEl);
  document.getElementById("aprobAprobarBtn")?.addEventListener("click", confirmarAprobacionNota);
  document.getElementById("aprobEditarBtn")?.addEventListener("click", () => {
    if (!aprobacionState.notaId) return;
    window.location.href = `/nota-pedido/nuevo?id=${aprobacionState.notaId}`;
  });
  modalEl.addEventListener("hidden.bs.modal", limpiarModalAprobacion);
}

function inicializarFiltrosListado() {
  const inputTexto = document.getElementById("npnFiltroTexto");
  const inputFechaInicio = document.getElementById("npnFiltroFechaInicio");
  const inputFechaFin = document.getElementById("npnFiltroFechaFin");
  const btnLimpiar = document.getElementById("npnLimpiarFiltros");
  const estadoButtons = Array.from(document.querySelectorAll("#npnFiltroEstadoGroup [data-estado]"));
  const ventaButtons = Array.from(document.querySelectorAll("#npnFiltroVentaGroup [data-venta]"));
  const pagination = document.getElementById("npnListadoPagination");

  const hoy = new Date();
  const inicio = new Date();
  inicio.setDate(hoy.getDate() - 30);
  if (inputFechaInicio) inputFechaInicio.value = formatDateInputLima(inicio);
  if (inputFechaFin) inputFechaFin.value = formatDateInputLima(hoy);
  npnListadoState.fechaInicio = inputFechaInicio?.value || "";
  npnListadoState.fechaFin = inputFechaFin?.value || "";
  ajustarRangoFechas();

  inputTexto?.addEventListener("input", () => {
    npnListadoState.texto = (inputTexto.value || "").trim();
    npnListadoState.page = 0;
    programarCargaListado();
  });

  inputFechaInicio?.addEventListener("change", () => {
    npnListadoState.fechaInicio = inputFechaInicio.value || "";
    ajustarRangoFechas("inicio");
    npnListadoState.page = 0;
    cargarListado(true);
  });

  inputFechaFin?.addEventListener("change", () => {
    npnListadoState.fechaFin = inputFechaFin.value || "";
    ajustarRangoFechas("fin");
    npnListadoState.page = 0;
    cargarListado(true);
  });

  aplicarEstadoFiltro(
    estadoButtons.find(btn => btn.classList.contains("active"))?.dataset.estado || "TODOS"
  );
  aplicarVentaFiltro(
    ventaButtons.find(btn => btn.classList.contains("active"))?.dataset.venta || "TODOS"
  );
  estadoButtons.forEach((btn) => {
    btn.addEventListener("click", () => {
      if (btn.classList.contains("active")) {
        return;
      }
      aplicarEstadoFiltro(btn.dataset.estado || "TODOS");
      npnListadoState.page = 0;
      cargarListado(true);
    });
  });
  ventaButtons.forEach((btn) => {
    btn.addEventListener("click", () => {
      if (btn.classList.contains("active")) {
        return;
      }
      aplicarVentaFiltro(btn.dataset.venta || "TODOS");
      npnListadoState.page = 0;
      cargarListado(true);
    });
  });

  btnLimpiar?.addEventListener("click", () => {
    limpiarFiltrosListado();
  });

  pagination?.addEventListener("click", (event) => {
    const button = event.target.closest("button[data-page]");
    if (!button) return;
    const page = Number(button.dataset.page);
    if (!Number.isFinite(page) || page < 0 || page === npnListadoState.page) return;
    npnListadoState.page = page;
    cargarListado(true);
  });
}

function bindListadoScroll() {
  if (npnListadoScrollBound) return;
  const cards = document.getElementById("npnListadoCards");
  if (!cards) return;
  cards.addEventListener("scroll", onListadoScroll, { passive: true });
  npnListadoScrollBound = true;
}

function onListadoScroll(ev) {
  const el = ev.target;
  if (!el || npnListadoState.loadingMore || !npnListadoState.hasMore) return;
  if (el.scrollTop + el.clientHeight >= el.scrollHeight - LISTADO_SCROLL_THRESHOLD) {
    cargarMasListado();
  }
}

async function cargarMasListado() {
  if (npnListadoState.loadingMore || npnListadoPromise || !npnListadoState.hasMore) return;
  npnListadoState.page += 1;
  await cargarListado(false, { append: true });
}

function maybeAutoLoadMore() {
  const cards = document.getElementById("npnListadoCards");
  if (!cards || npnListadoState.loadingMore || !npnListadoState.hasMore) return;
  if (cards.scrollHeight <= cards.clientHeight + LISTADO_SCROLL_THRESHOLD) {
    cargarMasListado();
  }
}

function aplicarEstadoFiltro(estado) {
  const valor = estado || "TODOS";
  const botones = Array.from(document.querySelectorAll("#npnFiltroEstadoGroup [data-estado]"));
  botones.forEach((btn) => {
    const activo = btn.dataset.estado === valor;
    btn.classList.toggle("active", activo);
    btn.setAttribute("aria-pressed", activo ? "true" : "false");
  });
  npnListadoState.estados = valor === "TODOS" ? [] : [valor];
}

function aplicarVentaFiltro(venta) {
  const valor = venta || "TODOS";
  const botones = Array.from(document.querySelectorAll("#npnFiltroVentaGroup [data-venta]"));
  botones.forEach((btn) => {
    const activo = btn.dataset.venta === valor;
    btn.classList.toggle("active", activo);
    btn.setAttribute("aria-pressed", activo ? "true" : "false");
  });
  npnListadoState.ventaConfirmada = valor === "CONFIRMADA" ? true : null;
}

function ajustarRangoFechas(origen) {
  const inputFechaInicio = document.getElementById("npnFiltroFechaInicio");
  const inputFechaFin = document.getElementById("npnFiltroFechaFin");
  if (!inputFechaInicio || !inputFechaFin) return;
  const inicioVal = inputFechaInicio.value || "";
  const finVal = inputFechaFin.value || "";

  inputFechaInicio.max = finVal || "";
  inputFechaFin.min = inicioVal || "";

  if (inicioVal && finVal && finVal < inicioVal) {
    inputFechaFin.value = inicioVal;
    npnListadoState.fechaFin = inicioVal;
  }
}

function limpiarFiltrosListado() {
  const inputTexto = document.getElementById("npnFiltroTexto");
  const inputFechaInicio = document.getElementById("npnFiltroFechaInicio");
  const inputFechaFin = document.getElementById("npnFiltroFechaFin");

  if (inputTexto) inputTexto.value = "";
  aplicarEstadoFiltro("TODOS");
  aplicarVentaFiltro("TODOS");
  const hoy = new Date();
  const inicio = new Date();
  inicio.setDate(hoy.getDate() - 30);
  if (inputFechaInicio) inputFechaInicio.value = formatDateInputLima(inicio);
  if (inputFechaFin) inputFechaFin.value = formatDateInputLima(hoy);

  npnListadoState.texto = "";
  npnListadoState.fechaInicio = inputFechaInicio?.value || "";
  npnListadoState.fechaFin = inputFechaFin?.value || "";
  ajustarRangoFechas();
  npnListadoState.page = 0;
  cargarListado(true);
}

function programarCargaListado() {
  if (npnListadoTimer) {
    clearTimeout(npnListadoTimer);
  }
  npnListadoTimer = setTimeout(() => {
    cargarListado(true);
  }, LISTADO_DEBOUNCE_MS);
}

async function cargarListado(force = false, options = {}) {
  const append = Boolean(options.append);
  const estadoTxt = document.getElementById("npnListadoEstado");
  const tbody = document.getElementById("npnListadoBody");
  const cards = document.getElementById("npnListadoCards");
  if (!tbody && !cards) return;
  if (!append) {
    npnListadoCache = null;
    npnListadoState.hasMore = true;
    renderListadoSkeleton();
    if (estadoTxt) {
      estadoTxt.textContent = "Cargando...";
      estadoTxt.classList.remove("d-none");
    }
  } else if (estadoTxt) {
    estadoTxt.textContent = "Cargando más...";
    estadoTxt.classList.remove("d-none");
  }
  if (!force && npnListadoPromise) {
    return npnListadoPromise;
  }
  npnListadoState.loadingMore = append;
  const token = ++npnListadoToken;
  try {
    const params = new URLSearchParams();
    params.set("page", npnListadoState.page.toString());
    params.set("size", npnListadoState.size.toString());
    if (npnListadoState.texto) params.set("texto", npnListadoState.texto);
    if (npnListadoState.estados.length) params.set("estado", npnListadoState.estados.join(","));
    if (npnListadoState.ventaConfirmada !== null) {
      params.set("ventaConfirmada", npnListadoState.ventaConfirmada ? "true" : "false");
    }
    if (npnListadoState.fechaInicio) params.set("fechaInicio", npnListadoState.fechaInicio);
    if (npnListadoState.fechaFin) params.set("fechaFin", npnListadoState.fechaFin);
    npnListadoPromise = window.http.get(`/api/nota-pedido/page?${params.toString()}`);
    const resp = await npnListadoPromise;
    if (token !== npnListadoToken) {
      return;
    }
    const pageData = resp.data && Array.isArray(resp.data.content)
      ? resp.data
      : {
        content: Array.isArray(resp.data) ? resp.data : [],
        totalElements: Array.isArray(resp.data) ? resp.data.length : 0,
        totalPages: 1,
        number: npnListadoState.page,
        size: npnListadoState.size,
        numberOfElements: Array.isArray(resp.data) ? resp.data.length : 0
      };
    const pageNumber = typeof pageData.number === "number" ? pageData.number : npnListadoState.page;
    if (append) {
      npnListadoCache = (npnListadoCache || []).concat(pageData.content || []);
    } else {
      npnListadoCache = pageData.content;
    }
    if (typeof pageData.number === "number") {
      npnListadoState.page = pageData.number;
    }
    if (pageData.totalPages && npnListadoState.page >= pageData.totalPages) {
      if (append) {
        npnListadoState.hasMore = false;
        return;
      }
      npnListadoState.page = Math.max(pageData.totalPages - 1, 0);
      return cargarListado(true);
    }
    npnListadoState.totalElements = pageData.totalElements || 0;
    npnListadoState.totalPages = pageData.totalPages || 0;
    npnListadoState.hasMore = pageData.totalPages
      ? (pageNumber + 1 < pageData.totalPages)
      : (pageData.content || []).length === npnListadoState.size;
    renderListado(pageData.content || [], { append });
    renderResumenListado(pageData);
    if (estadoTxt) {
      estadoTxt.textContent = "";
      estadoTxt.classList.add("d-none");
    }
    requestAnimationFrame(maybeAutoLoadMore);
  } catch (e) {
    console.error("Error cargando notas", e?.response || e);
    if (tbody) {
      tbody.innerHTML = '<tr><td colspan="7" class="text-center text-danger py-3">No se pudieron cargar las notas</td></tr>';
    }
    if (cards) {
      cards.innerHTML = '<div class="npn-listado-card npn-listado-card--empty text-danger text-center">No se pudieron cargar las notas</div>';
    }
    npnListadoCache = [];
    renderResumenListado({ totalElements: 0, numberOfElements: 0 });
    if (estadoTxt) {
      estadoTxt.textContent = "Error al cargar notas";
      estadoTxt.classList.remove("d-none");
    }
    toastError(e?.response?.data?.message || e.message || "No se pudieron cargar las notas");
  } finally {
    npnListadoPromise = null;
    npnListadoState.loadingMore = false;
  }
}

function renderListadoSkeleton(rows = 5) {
  const tbody = document.getElementById("npnListadoBody");
  const cards = document.getElementById("npnListadoCards");
  if (!tbody && !cards) return;
  const skeletonRow = `
    <tr>
      <td colspan="7" class="py-3">
        <div class="d-flex align-items-center gap-2 text-muted small">
          <span class="spinner-border spinner-border-sm" role="status" aria-hidden="true"></span>
          Cargando notas de pedido...
        </div>
      </td>
    </tr>
  `;
  const filler = Array.from({ length: Math.max(rows - 1, 0) }).map(() => `
    <tr>
      <td class="placeholder-glow"><span class="placeholder col-5"></span></td>
      <td class="placeholder-glow"><span class="placeholder col-6"></span></td>
      <td class="placeholder-glow"><span class="placeholder col-7"></span></td>
      <td class="placeholder-glow"><span class="placeholder col-6"></span></td>
      <td class="placeholder-glow"><span class="placeholder col-4"></span></td>
      <td class="placeholder-glow text-end"><span class="placeholder col-4"></span></td>
      <td class="placeholder-glow text-center"><span class="placeholder col-6"></span></td>
    </tr>
  `).join("");
  if (tbody) {
    tbody.innerHTML = skeletonRow + filler;
  }
  if (cards) {
    renderListadoCardsSkeleton(rows);
  }
}

function renderListadoCardsSkeleton(rows = 5) {
  const cards = document.getElementById("npnListadoCards");
  if (!cards) return;
  const filler = Array.from({ length: Math.max(rows, 1) }).map(() => `
    <div class="npn-listado-card npn-listado-card--skeleton">
      <div class="placeholder-glow d-flex justify-content-between">
        <span class="placeholder col-5"></span>
        <span class="placeholder col-3"></span>
      </div>
      <div class="placeholder-glow mt-2">
        <span class="placeholder col-4"></span>
        <span class="placeholder col-7"></span>
      </div>
      <div class="placeholder-glow mt-2">
        <span class="placeholder col-6"></span>
      </div>
    </div>
  `).join("");
  cards.innerHTML = filler;
}

function renderListado(lista, options = {}) {
  const append = Boolean(options.append);
  const tbody = document.getElementById("npnListadoBody");
  const cards = document.getElementById("npnListadoCards");
  if (!tbody && !cards) return;
  if (!lista.length) {
    if (append) {
      return;
    }
    if (tbody) {
      tbody.innerHTML = '<tr><td colspan="7" class="text-center text-muted py-3">No se encontraron notas de pedido con los filtros aplicados</td></tr>';
    }
    if (cards) {
      cards.innerHTML = '<div class="npn-listado-card npn-listado-card--empty text-muted text-center">No se encontraron notas de pedido con los filtros aplicados</div>';
    }
    return;
  }
  const rows = [];
  const cardsHtml = [];
  lista.forEach(n => {
    const estado = n.estado || "";
    const esPendiente = estado === "PENDIENTE";
    const esConfirmada = estado === "CONFIRMADA";
    const esCancelada = estado === "CANCELADA";
    const ventaConfirmada = Boolean(n.ventaConfirmada);
    const fechaVentaConfirmada = n.fechaVentaConfirmada ? formatearFechaHora(n.fechaVentaConfirmada) : "";
    const ventaConfirmadaPor = n.ventaConfirmadaPorNombre || "";
    const tieneEmitido = Boolean(n.tieneComprobante);
    const tieneBorrador = Boolean(n.comprobanteBorradorId);
    const comprobanteEstado = (n.comprobanteEstado || "").toUpperCase();
    const tieneComprobanteActivo = typeof n.tieneComprobanteActivo === "boolean"
      ? n.tieneComprobanteActivo
      : (comprobanteEstado === "EMITIDA" || comprobanteEstado === "BORRADOR" || tieneBorrador);
    const cerrada = comprobanteEstado === "EMITIDA"
      || comprobanteEstado === "ANULADO_POR_BAJA"
      || comprobanteEstado === "ANULADO_POR_NC";
    const guiaId = n.guiaRemisionId || n.guiaId || null;
    const guiaNumero = n.guiaRemisionNumero || n.guiaNumero || "";
    const accionesMain = [];
    const accionesMeta = [];
    const accionesDocs = [];
    const esEditable = esPendiente && !cerrada && !esCancelada;
    const editarTitulo = esEditable ? "Editar" : "Ver";
    const editarIcon = esEditable ? "pencil" : "eye";
    accionesMain.push(`<button class="btn btn-sm btn-outline-primary npn-action-btn" title="${editarTitulo}" aria-label="${editarTitulo}" onclick="editarNota(${n.id})"><i class="bi bi-${editarIcon}"></i></button>`);
    if (esPendiente && !cerrada) {
      accionesMain.push(`<button class="btn btn-sm btn-success npn-action-btn" onclick="aprobarNota(${n.id})" title="Aprobar"><i class="bi bi-check2"></i></button>`);
    }
    if ((esPendiente || esConfirmada) && !esCancelada) {
      const ocultarCancelacion = (esConfirmada && tieneBorrador)
        || (esConfirmada && comprobanteEstado === "EMITIDA");
      if (!ocultarCancelacion) {
        if (!tieneComprobanteActivo) {
          accionesMain.push(`<button class="btn btn-sm btn-outline-danger npn-action-btn" onclick="cancelarNota(${n.id})" title="Cancelar"><i class="bi bi-x-circle"></i></button>`);
        } else {
          accionesMain.push(`<button class="btn btn-sm btn-outline-danger npn-action-btn disabled" title="No se puede cancelar: existe comprobante activo asociado" disabled><i class="bi bi-x-circle"></i></button>`);
        }
      }
    }
    if (esConfirmada && !ventaConfirmada && !cerrada) {
      accionesMain.push(`<button class="btn btn-sm btn-outline-primary npn-action-btn" onclick="abrirFacturacion(${n.id})" title="Facturar"><i class="bi bi-receipt"></i>Facturar</button>`);
    }
    const tieneComprobanteCualquiera = tieneComprobanteActivo
      || tieneEmitido
      || tieneBorrador
      || Boolean(comprobanteEstado)
      || Boolean(n.comprobanteId);
    if (esConfirmada && !ventaConfirmada && !tieneComprobanteCualquiera) {
      accionesMain.push(`<button class="btn btn-sm btn-outline-success npn-action-btn" onclick="confirmarVentaNota(${n.id})" title="Marcar como venta"><i class="bi bi-cash-coin"></i>Marcar como venta</button>`);
    }
    if (esConfirmada && ventaConfirmada) {
      accionesMeta.push(`<span class="badge text-bg-success npn-action-badge">Venta confirmada</span>`);
    }
    if (esConfirmada && tieneBorrador) {
      accionesMeta.push(`<span class="badge text-bg-warning npn-action-badge">Facturada (BORRADOR)</span>`);
    }
    if (esConfirmada && cerrada) {
      const numero = n.comprobanteNumero ? ` ${esc(n.comprobanteNumero)}` : "";
      const esAnulado = comprobanteEstado === "ANULADO_POR_BAJA" || comprobanteEstado === "ANULADO_POR_NC";
      const badgeClass = esAnulado ? "text-bg-secondary" : "text-bg-success";
      accionesMeta.push(`<span class="badge ${badgeClass} npn-action-badge">Cerrada (${comprobanteEstado || "EMITIDA"})${numero}</span>`);
    }
    if (esConfirmada && guiaId) {
      const numeroGuia = guiaNumero ? ` ${esc(guiaNumero)}` : "";
      accionesDocs.push(`<button class="btn btn-sm btn-outline-info npn-action-btn" onclick="verGuiaRemision(${guiaId})" title="Ver guía de remisión"><i class="bi bi-truck"></i>Guía${numeroGuia}</button>`);
    } else if (esConfirmada && !guiaId) {
      accionesDocs.push(`<button class="btn btn-sm btn-outline-info npn-action-btn" onclick="abrirGuiaDesdeNota(${n.id})" title="Crear guía de remisión"><i class="bi bi-truck"></i>Guía</button>`);
    }
    if (esPendiente || esConfirmada) {
      accionesDocs.push(`<button class="btn btn-sm btn-outline-danger npn-action-btn" data-numero="${escAttr(n.numero || "")}" onclick="generarPdf(${n.id}, this.dataset.numero)" title="PDF"><i class="bi bi-file-earmark-pdf"></i>PDF</button>`);
    }
    const acciones = `
      <div class="npn-acciones">
        ${accionesMeta.length ? `<div class="npn-acciones-row npn-acciones-row--meta">${accionesMeta.join("")}</div>` : ""}
        ${accionesMain.length ? `<div class="npn-acciones-row npn-acciones-row--primary">${accionesMain.join("")}</div>` : ""}
        ${accionesDocs.length ? `<div class="npn-acciones-row npn-acciones-row--secondary">${accionesDocs.join("")}</div>` : ""}
      </div>
    `;
    const fechaCreacion = n.fechaCreacion ? formatearFecha(n.fechaCreacion) : "-";
    const estadoKey = (estado || "").toUpperCase();
    const estadoClassMap = {
      PENDIENTE: "npn-listado-estado--warning",
      CONFIRMADA: "npn-listado-estado--success",
      PERMITIDA: "npn-listado-estado--success",
      CANCELADA: "npn-listado-estado--danger",
      ANULADA: "npn-listado-estado--danger"
    };
    const estadoClass = estadoClassMap[estadoKey] || "";
    const mostrarAprobacion = (estado === "CONFIRMADA" || estado === "PERMITIDA") && n.fechaAprobacion;
    const fechaAprobacion = mostrarAprobacion ? formatearFechaHora(n.fechaAprobacion) : "";
    const aprobacionHtml = fechaAprobacion
      ? `<div class="npn-listado-sub">Aprobación: ${esc(fechaAprobacion)}</div>`
      : "";
    const creadoPor = n.creadoPorNombre || "—";
    const aprobadoPor = n.aprobadoPorNombre || "";
    const creadoPorHtml = `<div class="npn-listado-sub">Creado por: ${esc(creadoPor)}</div>`;
    const aprobadoPorHtml = aprobadoPor
      ? `<div class="npn-listado-sub">Aprobado por: ${esc(aprobadoPor)}</div>`
      : "";
    const ventaDetalle = ventaConfirmada
      ? [fechaVentaConfirmada, ventaConfirmadaPor].filter(Boolean).join(" · ")
      : "";
    const ventaHtml = ventaConfirmada
      ? `<div class="npn-listado-sub text-success">Venta confirmada: ${esc(ventaDetalle || "Sí")}</div>`
      : `<div class="npn-listado-sub text-muted">Venta confirmada: No</div>`;
    const numeroLabel = esc(n.numero || (estado === "PENDIENTE" ? "Pendiente" : "—"));
    const cardHtml = `
      <article class="npn-listado-card">
        <div class="npn-listado-card-header">
          <div>
            <div class="npn-listado-title">${numeroLabel}</div>
            <div class="npn-listado-status ${estadoClass}">${esc(estado || "—")}</div>
          </div>
        </div>
        <div class="npn-listado-card-body">
          <div class="npn-listado-field">
            <span class="npn-listado-field-label">Cliente</span>
            <span class="npn-listado-field-value">${esc(n.clienteNombre || "")}</span>
          </div>
          <div class="npn-listado-field">
            <span class="npn-listado-field-label">Fecha</span>
            <span class="npn-listado-field-value">${fechaCreacion}</span>
          </div>
          <div class="npn-listado-field">
            <span class="npn-listado-field-label">Total</span>
            <span class="npn-listado-field-value npn-listado-total">${formatearMoneda(n.total)}</span>
          </div>
          <div class="npn-listado-field">
            <span class="npn-listado-field-label">Vendedor</span>
            <span class="npn-listado-field-value">${esc(n.vendedorNombre || "–")}</span>
          </div>
          <div class="npn-listado-field">
            <span class="npn-listado-field-label">Creado por</span>
            <span class="npn-listado-field-value">${esc(creadoPor)}</span>
          </div>
          ${aprobadoPor ? `
          <div class="npn-listado-field">
            <span class="npn-listado-field-label">Aprobado por</span>
            <span class="npn-listado-field-value">${esc(aprobadoPor)}</span>
          </div>
          ` : ""}
          <div class="npn-listado-field">
            <span class="npn-listado-field-label">Venta confirmada</span>
            <span class="npn-listado-field-value">${ventaConfirmada ? esc(ventaDetalle || "Sí") : "No"}</span>
          </div>
          ${aprobacionHtml ? `<div class="npn-listado-approval">${aprobacionHtml}</div>` : ""}
        </div>
        <div class="npn-listado-actions">${acciones}</div>
      </article>
    `;
    const rowHtml = `
      <tr>
        <td><div class="npn-listado-num">${numeroLabel}</div></td>
        <td>
          <div class="npn-listado-date">${fechaCreacion}</div>
          ${aprobacionHtml}
        </td>
        <td><div class="npn-listado-main">${esc(n.clienteNombre || "")}</div></td>
        <td>
          <div class="npn-listado-main">${esc(n.vendedorNombre || "–")}</div>
          ${creadoPorHtml}
          ${aprobadoPorHtml}
          ${ventaHtml}
        </td>
        <td><span class="npn-listado-estado ${estadoClass}">${esc(estado || "—")}</span></td>
        <td class="text-end"><div class="npn-listado-total">${formatearMoneda(n.total)}</div></td>
        <td class="text-center npn-acciones-col">${acciones}</td>
      </tr>
    `;
    rows.push(rowHtml);
    cardsHtml.push(cardHtml);
  });
  if (tbody) {
    if (append) {
      tbody.insertAdjacentHTML("beforeend", rows.join(""));
    } else {
      tbody.innerHTML = rows.join("");
    }
  }
  if (cards) {
    if (append) {
      cards.insertAdjacentHTML("beforeend", cardsHtml.join(""));
    } else {
      cards.innerHTML = cardsHtml.join("");
    }
  }
}

function renderResumenListado(pageData) {
  const resumen = document.getElementById("npnListadoResumen");
  if (!resumen) return;
  const total = pageData?.totalElements ?? 0;
  const count = Array.isArray(npnListadoCache)
    ? npnListadoCache.length
    : (pageData?.numberOfElements ?? (Array.isArray(pageData?.content) ? pageData.content.length : 0));
  resumen.textContent = total
    ? `Mostrando ${count} notas de pedido de ${total}`
    : "Mostrando 0 notas de pedido";
}

function renderPaginacionListado(pageData) {
  const pagination = document.getElementById("npnListadoPagination");
  if (!pagination) return;
  const totalPages = pageData?.totalPages ?? 0;
  if (!totalPages || totalPages <= 1) {
    pagination.innerHTML = "";
    return;
  }
  const current = pageData?.number ?? npnListadoState.page;
  const pages = [];
  for (let i = 0; i < totalPages; i++) {
    pages.push(`
      <li class="page-item ${i === current ? "active" : ""}">
        <button class="page-link" type="button" data-page="${i}">${i + 1}</button>
      </li>
    `);
  }
  pagination.innerHTML = pages.join("");
}

function formatearFecha(f) {
  if (window.DateUtils?.formatDateTime) {
    const formatted = window.DateUtils.formatDateTime(f);
    return formatted || "-";
  }
  if (!f) return "-";
  return String(f);
}

function formatearFechaHora(valor) {
  if (window.DateUtils?.formatDateTime) {
    return window.DateUtils.formatDateTime(valor);
  }
  if (!valor) return "";
  return String(valor);
}

function formatearMoneda(valor) {
  const num = Number(valor || 0);
  return `S/ ${num.toFixed(2)}`;
}

function formatDateInputLima(value) {
  const d = window.DateUtils && window.DateUtils._parseToDate
    ? window.DateUtils._parseToDate(value)
    : (value instanceof Date ? value : new Date(value));

  if (!d || Number.isNaN(d.getTime())) return "";

  return new Intl.DateTimeFormat("en-CA", {
    timeZone: "America/Lima",
    year: "numeric",
    month: "2-digit",
    day: "2-digit",
  }).format(d);
}

function formatSignedMoney(valor) {
  const num = Number(valor || 0);
  const abs = formatearMoneda(Math.abs(num));
  if (num < 0) return `-${abs}`;
  if (num > 0) return `+${abs}`;
  return abs;
}

function roundTo(valor, decimales) {
  const num = Number(valor);
  if (!isFinite(num)) return 0;
  const factor = Math.pow(10, decimales || 2);
  return Math.round((num + Number.EPSILON) * factor) / factor;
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
  if (texto == null) return "";
  return String(texto)
    .replace(/&/g, "&amp;")
    .replace(/"/g, "&quot;")
    .replace(/</g, "&lt;")
    .replace(/>/g, "&gt;");
}

function parseContentDispositionFilename(header) {
  if (!header) return null;
  const utf8Match = header.match(/filename\*=UTF-8''([^;]+)/i);
  if (utf8Match) {
    try {
      return decodeURIComponent(utf8Match[1].replace(/\"/g, ""));
    } catch (_) {
      return utf8Match[1];
    }
  }
  const match = header.match(/filename=\"?([^\";]+)\"?/i);
  return match ? match[1] : null;
}

function normalizarNumeroNota(numero) {
  if (!numero) return "";
  return String(numero).trim().replace(/\s+/g, "");
}

function resolveNotaPedidoFilename(header, numeroFallback) {
  const fromHeader = parseContentDispositionFilename(header);
  if (fromHeader) return fromHeader;
  const normalizado = normalizarNumeroNota(numeroFallback);
  if (normalizado && normalizado.toUpperCase() !== "PENDIENTE" && normalizado !== "-") {
    return `NOTAPEDIDO-${normalizado}.pdf`;
  }
  return "NOTAPEDIDO.pdf";
}

const PDF_DEBUG = false;

async function resolvePdfErrorMessage(error) {
  const resp = error?.response;
  const data = resp?.data;
  if (data instanceof Blob) {
    const text = await data.text();
    try {
      const json = JSON.parse(text);
      return json?.message || json?.detail || text || "Error al generar PDF";
    } catch (_) {
      return text || "Error al generar PDF";
    }
  }
  if (typeof data === "string") {
    return data;
  }
  if (data?.message) {
    return data.message;
  }
  if (error?.message) {
    return error.message;
  }
  return "Error al generar PDF";
}

async function generarPdf(id, numeroFallback) {
  const pdfUrl = `/api/pedidos/generar-pdf/${id}`;
  if (PDF_DEBUG) {
    console.info("[PDF] request", { url: pdfUrl, id, numeroFallback });
  }
  try {
    const resp = await window.http.get(pdfUrl, {
      responseType: "blob"
    });
    if (PDF_DEBUG) {
      console.info("[PDF] response", {
        status: resp.status,
        contentType: resp.headers?.["content-type"],
        contentDisposition: resp.headers?.["content-disposition"]
      });
    }
    const contentType = resp.headers?.["content-type"] || "";
    if (contentType && !contentType.includes("application/pdf")) {
      const text = await resp.data.text();
      throw new Error(text || "Respuesta no PDF");
    }
    const filename = resolveNotaPedidoFilename(resp.headers?.["content-disposition"], numeroFallback);
    const url = window.URL.createObjectURL(
      new Blob([resp.data], { type: "application/pdf" })
    );
    const a = document.createElement("a");
    a.href = url;
    a.download = filename;
    document.body.appendChild(a);
    a.click();
    document.body.removeChild(a);
    window.URL.revokeObjectURL(url);
  } catch (e) {
    if (PDF_DEBUG) {
      console.info("[PDF] error", {
        url: pdfUrl,
        status: e?.response?.status,
        headers: e?.response?.headers
      });
    }
    console.error("Error generando PDF", e?.response || e);
    const mensaje = await resolvePdfErrorMessage(e);
    toastError(mensaje);
  }
}

function toastInfo(msg) {
  if (window.UIFeedback?.toastInfo) {
    window.UIFeedback.toastInfo(msg);
    return;
  }
  if (typeof window.showToast === "function") {
    window.showToast(msg, 3500);
  } else {
    alert(msg);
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

function getNotaCacheById(id) {
  if (!npnListadoCache || !Array.isArray(npnListadoCache)) return null;
  return npnListadoCache.find(n => Number(n.id) === Number(id)) || null;
}

let ventaModalInstance;
let ventaModalResolver;

function ensureVentaModal() {
  if (document.getElementById("npnVentaModal")) return;
  const modalHtml = `
    <div class="modal fade" id="npnVentaModal" tabindex="-1" aria-hidden="true">
      <div class="modal-dialog modal-lg modal-dialog-centered">
        <div class="modal-content">
          <div class="modal-header">
            <h5 class="modal-title">Marcar Nota de Pedido como venta</h5>
            <button type="button" class="btn-close" data-bs-dismiss="modal" aria-label="Cerrar"></button>
          </div>
          <div class="modal-body">
            <div class="mb-3">
              <div class="text-muted small">Nota</div>
              <div class="fw-semibold" id="npnVentaNotaLabel">-</div>
            </div>
            <div class="alert alert-warning small mb-3">
              Se descontará el stock inmediatamente.
            </div>
            <label class="form-label small fw-semibold">Motivo (opcional)</label>
            <textarea id="npnVentaMotivo" class="form-control" rows="2" placeholder="Detalle opcional"></textarea>
          </div>
          <div class="modal-footer">
            <button type="button" class="btn btn-secondary" data-bs-dismiss="modal">Cancelar</button>
            <button type="button" class="btn btn-success" id="npnVentaConfirmBtn">Confirmar venta</button>
          </div>
        </div>
      </div>
    </div>
  `;
  document.body.insertAdjacentHTML("beforeend", modalHtml);
  const modalEl = document.getElementById("npnVentaModal");
  ventaModalInstance = bootstrap.Modal.getOrCreateInstance(modalEl);
  modalEl.addEventListener("hidden.bs.modal", () => {
    if (ventaModalResolver) {
      ventaModalResolver(null);
      ventaModalResolver = null;
    }
  });
  document.getElementById("npnVentaConfirmBtn")?.addEventListener("click", () => {
    const motivo = document.getElementById("npnVentaMotivo")?.value || "";
    if (ventaModalResolver) {
      const resolver = ventaModalResolver;
      ventaModalResolver = null;
      ventaModalInstance?.hide();
      resolver(motivo.trim());
    }
  });
}

function mostrarVentaModal(nota) {
  ensureVentaModal();
  const label = nota?.numero || (nota?.id ? `NP ${nota.id}` : "Nota de pedido");
  const motivoInput = document.getElementById("npnVentaMotivo");
  if (motivoInput) motivoInput.value = "";
  const notaLabel = document.getElementById("npnVentaNotaLabel");
  if (notaLabel) notaLabel.textContent = label;
  return new Promise(resolve => {
    ventaModalResolver = resolve;
    ventaModalInstance?.show();
  });
}

let cancelModalInstance;
let cancelModalResolver;
let cancelCountdownTimer = null;

function ensureCancelModal() {
  if (document.getElementById("npnCancelModal")) return;
  const modalHtml = `
    <div class="modal fade" id="npnCancelModal" tabindex="-1" aria-hidden="true">
      <div class="modal-dialog modal-lg modal-dialog-centered">
        <div class="modal-content">
          <div class="modal-header">
            <h5 class="modal-title">Cancelar Nota de Pedido</h5>
            <button type="button" class="btn-close" data-bs-dismiss="modal" aria-label="Cerrar"></button>
          </div>
          <div class="modal-body">
            <div class="mb-3">
              <div class="text-muted small">Nota</div>
              <div class="fw-semibold" id="npnCancelNotaLabel">-</div>
            </div>
            <div class="alert alert-danger small mb-3 d-none" id="npnCancelWarning">
              Se devolverá el stock.
            </div>
            <label class="form-label small fw-semibold">Motivo de cancelación</label>
            <textarea id="npnCancelMotivo" class="form-control" rows="2" placeholder="Ingrese el motivo"></textarea>
            <div class="text-danger small mt-2 d-none" id="npnCancelError">Motivo obligatorio.</div>
          </div>
          <div class="modal-footer">
            <button type="button" class="btn btn-secondary" data-bs-dismiss="modal">Cancelar</button>
            <button type="button" class="btn btn-danger" id="npnCancelConfirmBtn">Confirmar cancelación</button>
          </div>
        </div>
      </div>
    </div>
  `;
  document.body.insertAdjacentHTML("beforeend", modalHtml);
  const modalEl = document.getElementById("npnCancelModal");
  cancelModalInstance = bootstrap.Modal.getOrCreateInstance(modalEl);
  modalEl.addEventListener("hidden.bs.modal", () => {
    if (cancelCountdownTimer) {
      clearInterval(cancelCountdownTimer);
      cancelCountdownTimer = null;
    }
    if (cancelModalResolver) {
      cancelModalResolver(null);
      cancelModalResolver = null;
    }
  });
  document.getElementById("npnCancelConfirmBtn")?.addEventListener("click", () => {
    const motivoInput = document.getElementById("npnCancelMotivo");
    const motivo = motivoInput?.value?.trim() || "";
    const errorEl = document.getElementById("npnCancelError");
    if (!motivo) {
      if (errorEl) errorEl.classList.remove("d-none");
      return;
    }
    if (errorEl) errorEl.classList.add("d-none");
    if (cancelModalResolver) {
      const resolver = cancelModalResolver;
      cancelModalResolver = null;
      cancelModalInstance?.hide();
      resolver(motivo);
    }
  });
}

function mostrarCancelModal(nota, requiereCountdown) {
  ensureCancelModal();
  const label = nota?.numero || (nota?.id ? `NP ${nota.id}` : "Nota de pedido");
  const motivoInput = document.getElementById("npnCancelMotivo");
  if (motivoInput) motivoInput.value = "";
  const notaLabel = document.getElementById("npnCancelNotaLabel");
  if (notaLabel) notaLabel.textContent = label;
  const warningEl = document.getElementById("npnCancelWarning");
  if (warningEl) {
    warningEl.classList.toggle("d-none", !requiereCountdown);
  }
  const errorEl = document.getElementById("npnCancelError");
  if (errorEl) errorEl.classList.add("d-none");
  const confirmBtn = document.getElementById("npnCancelConfirmBtn");
  if (confirmBtn) {
    confirmBtn.disabled = false;
    confirmBtn.textContent = "Confirmar cancelación";
  }
  if (cancelCountdownTimer) {
    clearInterval(cancelCountdownTimer);
    cancelCountdownTimer = null;
  }
  if (requiereCountdown && confirmBtn) {
    let remaining = 5;
    confirmBtn.disabled = true;
    confirmBtn.textContent = `Confirmar (${remaining})`;
    cancelCountdownTimer = setInterval(() => {
      remaining -= 1;
      if (remaining <= 0) {
        clearInterval(cancelCountdownTimer);
        cancelCountdownTimer = null;
        confirmBtn.disabled = false;
        confirmBtn.textContent = "Confirmar cancelación";
      } else {
        confirmBtn.textContent = `Confirmar (${remaining})`;
      }
    }, 1000);
  }
  return new Promise(resolve => {
    cancelModalResolver = resolve;
    cancelModalInstance?.show();
  });
}

let guiaModalInstance;
let guiaContext = null;

function ensureGuiaModal() {
  if (document.getElementById("guiaRemisionModal")) return;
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

function abrirGuiaDesdeNota(id) {
  if (!id) return;
  window.location.href = `/guia-remision/nueva?notaPedidoId=${id}`;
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
    const url = `/api/nota-pedido/${guiaContext.id}/guia-remision`;
    const resp = await window.http.post(url, payload);
    const serie = resp.data?.serie || "T001";
    const correlativo = resp.data?.correlativo || "";
    const numero = resp.data?.numero || `${serie}-${String(correlativo).padStart(8, "0")}`;
    toastSuccess(`Guía creada correctamente: ${numero}`);
    guiaModalInstance?.hide();
    cargarListado();
  } catch (e) {
    const msg = e?.response?.data?.message || "No se pudo crear la guía";
    toastError(`No se pudo crear guía: ${msg}`);
  } finally {
    btn?.removeAttribute("disabled");
  }
}

function editarNota(id) {
  window.location.href = `/nota-pedido/nuevo?id=${id}`;
}

function irBorrador(id) {
  if (!id) return;
  window.location.href = `/facturacion/borradores/editar?id=${id}`;
}

async function aprobarNota(id) {
  await abrirAprobacion(id);
}

async function abrirAprobacion(id) {
  if (!aprobacionModal) return;
  aprobacionState.notaId = id;
  aprobacionState.nota = null;
  setAprobacionLoading(true);
  aprobacionModal.show();
  try {
    const resp = await window.http.get(`/api/nota-pedido/${id}`);
    aprobacionState.nota = resp.data;
    renderModalAprobacion();
    setAprobacionLoading(false);
  } catch (e) {
    console.error("Error cargando nota para aprobar", e?.response || e);
    toastError(e?.response?.data?.message || "No se pudo obtener la nota");
    aprobacionModal.hide();
  }
}

function setAprobacionLoading(show) {
  const loader = document.getElementById("aprobModalLoader");
  const content = document.getElementById("aprobModalContent");
  if (loader) loader.classList.toggle("d-none", !show);
  if (content) content.classList.toggle("d-none", show);
  const aprobarBtn = document.getElementById("aprobAprobarBtn");
  const editarBtn = document.getElementById("aprobEditarBtn");
  if (show) {
    if (aprobarBtn) aprobarBtn.disabled = true;
    if (editarBtn) editarBtn.disabled = true;
  }
}

function limpiarModalAprobacion() {
  setAprobacionLoading(false);
  aprobacionState.notaId = null;
  aprobacionState.nota = null;
}

function renderModalAprobacion() {
  const nota = aprobacionState.nota;
  if (!nota) return;
  const serie = nota.serie || "-";
  const numero = nota.numero || (nota.serie && nota.correlativo != null
    ? `${nota.serie}-${String(nota.correlativo).padStart(8, "0")}`
    : "Pendiente");
  document.getElementById("aprobSerie").textContent = serie;
  document.getElementById("aprobNumero").textContent = numero;
  document.getElementById("aprobFecha").textContent = nota.fechaCreacion ? formatearFecha(nota.fechaCreacion) : "-";
  document.getElementById("aprobCliente").textContent = nota.clienteNombre || "-";
  document.getElementById("aprobDocumento").textContent = nota.clienteDocumento || nota.clienteRuc || "-";
  document.getElementById("aprobDireccion").textContent = nota.clienteDireccion || "-";
  document.getElementById("aprobNotaNumero").textContent = numero;
  document.getElementById("aprobVendedor").textContent = nota.vendedorNombre || "-";
  const badge = document.getElementById("aprobEstadoBadge");
  if (badge) {
    const estado = (nota.estado || "PENDIENTE").toUpperCase();
    badge.textContent = estado;
    badge.classList.remove("d-none", "text-bg-warning", "text-bg-success", "text-bg-secondary", "text-bg-danger");
    const badgeClass = estado === "PENDIENTE"
      ? "text-bg-warning"
      : estado === "CONFIRMADA"
        ? "text-bg-success"
        : estado === "CANCELADA"
          ? "text-bg-danger"
          : "text-bg-secondary";
    badge.classList.add(badgeClass);
  }
  const aprobarBtn = document.getElementById("aprobAprobarBtn");
  if (aprobarBtn) {
    aprobarBtn.disabled = (nota.estado || "").toUpperCase() !== "PENDIENTE";
  }
  const editarBtn = document.getElementById("aprobEditarBtn");
  if (editarBtn) {
    editarBtn.disabled = !aprobacionState.notaId;
  }
  renderAprobacionAjuste(nota);
  renderAprobacionDetalles(nota);
  document.getElementById("aprobSubtotal").textContent = formatearMoneda(nota.subtotal);
  document.getElementById("aprobIgv").textContent = formatearMoneda(nota.igv);
  document.getElementById("aprobTotal").textContent = formatearMoneda(nota.total);
}

function renderAprobacionAjuste(nota) {
  const block = document.getElementById("aprobAjusteBlock");
  if (!block) return;
  const monto = Number(nota?.ajusteMonto || 0);
  if (!monto) {
    block.classList.add("d-none");
    return;
  }
  const tipo = String(nota.ajusteTipo || "").toUpperCase();
  const forma = String(nota.ajusteForma || "").toUpperCase();
  const valor = nota.ajusteValor != null
    ? (forma === "PORCENTAJE"
      ? `${Number(nota.ajusteValor).toFixed(0)}%`
      : formatearMoneda(nota.ajusteValor))
    : "-";
  const montoFmt = `${monto >= 0 ? "+" : "-"}${formatearMoneda(Math.abs(monto))}`;
  document.getElementById("aprobAjusteTipo").textContent = tipo || "-";
  document.getElementById("aprobAjusteForma").textContent = forma || "-";
  document.getElementById("aprobAjusteValor").textContent = valor;
  document.getElementById("aprobAjusteMonto").textContent = montoFmt;
  block.classList.remove("d-none");
}

function renderAprobacionDetalles(nota) {
  const tbody = document.getElementById("aprobDetalleBody");
  if (!tbody) return;
  const detalles = Array.isArray(nota?.detalles)
    ? nota.detalles
    : (nota?.detalleProductos && Array.isArray(nota.detalleProductos))
      ? nota.detalleProductos
      : [];
  const hasAjuste = Math.abs(Number(nota?.ajusteMonto || 0)) > 0;
  toggleAprobacionAjusteColumns(hasAjuste);
  const colSpan = hasAjuste ? 5 : 4;
  if (!detalles.length) {
    tbody.innerHTML = `<tr><td colspan="${colSpan}" class="text-center text-muted">Sin productos</td></tr>`;
    return;
  }
  tbody.innerHTML = detalles.map(det => {
    const totalItem = det.totalItem != null
      ? Number(det.totalItem)
      : (det.total != null ? Number(det.total) : 0);
    const codigo = det.productoSku || det.productoCodigoInventario || det.codigoInventario || det.sku || "";
    const nombreProducto = det.productoNombre || det.nombre || det.productoId || "-";
    const productoLabel = codigo ? `${codigo} - ${nombreProducto}` : nombreProducto;
    const incremento = Number(det.incrementoValor || 0);
    const descuento = Number(det.descuentoValor || 0);
    let ajusteItem = 0;
    if (descuento > 0) {
      ajusteItem = -descuento;
    } else if (incremento > 0) {
      ajusteItem = incremento;
    }
    const ajusteCell = hasAjuste
      ? `<td class="text-end aprob-ajuste-col">${formatSignedMoney(ajusteItem)}</td>`
      : "";
    const precioUnitario = Number(det.precioUnitario || 0);
    return `
      <tr>
        <td>${esc(productoLabel)}</td>
        <td class="text-center">${det.cantidad || 0}</td>
        <td class="text-end">${formatearMoneda(precioUnitario)}</td>
        ${ajusteCell}
        <td class="text-end">${formatearMoneda(totalItem)}</td>
      </tr>
    `;
  }).join("");
}

function toggleAprobacionAjusteColumns(hasAjuste) {
  document.querySelectorAll(".aprob-ajuste-col").forEach(el => {
    el.classList.toggle("d-none", !hasAjuste);
  });
  const header = document.getElementById("aprobTotalHeader");
  if (header) {
    header.textContent = hasAjuste ? "Total ítem" : "Total";
  }
}

async function confirmarAprobacionNota() {
  if (!aprobacionState.notaId) return;
  const btn = document.getElementById("aprobAprobarBtn");
  btn?.setAttribute("disabled", "disabled");
  const originalText = btn?.textContent || "";
  if (btn) btn.textContent = "Aprobando...";
  try {
    await window.http.post(`/api/nota-pedido/${aprobacionState.notaId}/aprobar`);
    toastSuccess("Nota aprobada");
    aprobacionModal?.hide();
    cargarListado(true);
  } catch (e) {
    console.error("Error aprobando nota", e?.response?.data || e);
    toastError(e?.response?.data?.message || "No se pudo aprobar la nota");
  } finally {
    if (btn) {
      btn.textContent = originalText || "Aprobar";
      btn.removeAttribute("disabled");
    }
  }
}

async function confirmarVentaNota(id) {
  const nota = getNotaCacheById(id);
  const motivo = await mostrarVentaModal(nota);
  if (motivo === null) return;
  try {
    await window.http.post(`/api/nota-pedido/${id}/confirmar-venta`, { motivo: motivo || null });
    toastSuccess("Nota marcada como venta. Stock descontado.");
    cargarListado();
  } catch (e) {
    console.error("Error confirmando venta", e?.response?.data || e);
    toastError(e?.response?.data?.message || "No se pudo marcar como venta");
  }
}

async function cancelarNota(id) {
  const nota = getNotaCacheById(id);
  const requiereCountdown = Boolean(nota?.ventaConfirmada);
  const motivo = await mostrarCancelModal(nota, requiereCountdown);
  if (motivo === null) return;
  try {
    await window.http.post(`/api/nota-pedido/${id}/cancelar`, { motivo });
    toastSuccess("Nota cancelada");
    cargarListado();
  } catch (e) {
    console.error("Error cancelando nota", e?.response?.data || e);
    toastError(e?.response?.data?.message || "No se pudo cancelar la nota");
  }
}

async function abrirFacturacion(id) {
  if (!facturacionModal) return;
  facturacionState.notaId = id;
  facturacionState.nota = null;
  facturacionState.borrador = null;
  setFacturacionLoading(true);
  facturacionModal.show();
  try {
    const resp = await window.http.get(`/api/nota-pedido/${id}`);
    facturacionState.nota = resp.data;
    facturacionState.borrador = resp.data?.comprobanteBorrador || null;
    if (facturacionState.nota?.ventaConfirmada) {
      toastError("No se puede facturar: la nota ya fue marcada como venta.");
      facturacionModal.hide();
      return;
    }
    renderModalFacturacion();
    setFacturacionLoading(false);
    renderReceptorPreview(false);
  } catch (e) {
    console.error("Error cargando nota para facturación", e?.response || e);
    toastError(e?.response?.data?.message || "No se pudo obtener la nota");
    facturacionModal.hide();
  }
}

function renderModalFacturacion() {
  const nota = facturacionState.nota;
  if (!nota) return;
  const borrador = facturacionState.borrador;
  document.getElementById("factCliente").textContent = nota.clienteNombre || "-";
  document.getElementById("factDocumento").textContent = nota.clienteDocumento || "-";
  document.getElementById("factDireccion").textContent = nota.clienteDireccion || "-";
  document.getElementById("factNotaNumero").textContent = nota.numero || "-";
  document.getElementById("factVendedor").textContent = nota.vendedorNombre || "-";
  document.getElementById("factSubtotal").textContent = formatearMoneda(nota.subtotal);
  document.getElementById("factIgv").textContent = formatearMoneda(nota.igv);
  document.getElementById("factTotal").textContent = formatearMoneda(nota.total);
  renderAjusteResumen(nota);
  renderFacturacionDetalles(nota, nota.detalles || []);

  const tipoSelect = document.getElementById("factTipo");
  tipoSelect.value = borrador?.tipo || "FACTURA";
  aplicarReglasComprobanteCliente(nota, false);
  actualizarSeriePreview();
  renderReceptorPreview(false);
  const formaSelect = document.getElementById("factFormaPago");
  formaSelect.value = borrador?.formaPago || "CONTADO";
  actualizarOpcionesTipoPago(borrador?.tipoPago);
  actualizarCamposCredito();

  const fechaEmision = document.getElementById("factFechaEmision");
  fechaEmision.value = borrador?.fechaEmision
    ? formatDateInputLima(borrador.fechaEmision)
    : formatDateInputLima(new Date());
  document.getElementById("factFechaVencimiento").value = borrador?.fechaVencimiento || "";
  document.getElementById("factCuotas").value = borrador?.cuotas ?? "";
  document.getElementById("factFrecuencia").value = borrador?.frecuenciaDias ?? "";
  document.getElementById("factObservaciones").value = borrador?.observaciones || "";
  facturacionState.fechaVencimientoManual = Boolean(borrador?.fechaVencimiento);

  const badge = document.getElementById("factBorradorEstado");
  if (borrador?.estado === "BORRADOR") {
    badge.classList.remove("d-none");
    badge.textContent = `Borrador #${borrador.id}`;
  } else {
    badge.classList.add("d-none");
  }
}

function renderAjusteResumen(nota) {
  const block = document.getElementById("factAjusteBlock");
  if (!block) return;
  const monto = Number(nota?.ajusteMonto || 0);
  if (!monto) {
    block.classList.add("d-none");
    return;
  }
  const tipo = String(nota.ajusteTipo || "").toUpperCase();
  const forma = String(nota.ajusteForma || "").toUpperCase();
  const valor = nota.ajusteValor != null
    ? (forma === "PORCENTAJE"
      ? `${Number(nota.ajusteValor).toFixed(0)}%`
      : formatearMoneda(nota.ajusteValor))
    : "-";
  const montoFmt = `${monto >= 0 ? "+" : "-"}${formatearMoneda(Math.abs(monto))}`;
  document.getElementById("factAjusteTipo").textContent = tipo || "-";
  document.getElementById("factAjusteForma").textContent = forma || "-";
  document.getElementById("factAjusteValor").textContent = valor;
  document.getElementById("factAjusteMonto").textContent = montoFmt;
  block.classList.remove("d-none");
}

function renderFacturacionDetalles(nota, detalles) {
  const tbody = document.getElementById("factDetalleBody");
  if (!tbody) return;
  const hasAjuste = Math.abs(Number(nota?.ajusteMonto || 0)) > 0;
  toggleFacturacionAjusteColumns(hasAjuste);
  const colSpan = hasAjuste ? 5 : 4;
  if (!detalles.length) {
    tbody.innerHTML = `<tr><td colspan="${colSpan}" class="text-center text-muted">Sin productos</td></tr>`;
    return;
  }
  tbody.innerHTML = detalles.map((det, index) => {
    const totalItem = det.totalItem != null
      ? Number(det.totalItem)
      : (det.total != null ? Number(det.total) : 0);
    const codigo = det.productoSku || det.productoCodigoInventario || det.codigoInventario || det.sku || "";
    const nombreProducto = det.productoNombre || det.nombre || det.productoId || "-";
    const productoLabel = codigo ? `${codigo} - ${nombreProducto}` : nombreProducto;
    const incremento = Number(det.incrementoValor || 0);
    const descuento = Number(det.descuentoValor || 0);
    let ajusteItem = 0;
    if (descuento > 0) {
      ajusteItem = -descuento;
    } else if (incremento > 0) {
      ajusteItem = incremento;
    }
    const ajusteCell = hasAjuste
      ? `<td class="text-end fact-ajuste-col">${formatSignedMoney(ajusteItem)}</td>`
      : "";
    const totalCell = totalItem;
    const precioUnitario = Number(det.precioUnitario || 0);
    return `
      <tr>
        <td>${esc(productoLabel)}</td>
        <td class="text-center">${det.cantidad || 0}</td>
        <td class="text-end">${formatearMoneda(precioUnitario)}</td>
        ${ajusteCell}
        <td class="text-end">${formatearMoneda(totalCell)}</td>
      </tr>
    `;
  }).join("");
}

function toggleFacturacionAjusteColumns(hasAjuste) {
  document.querySelectorAll(".fact-ajuste-col").forEach(el => {
    el.classList.toggle("d-none", !hasAjuste);
  });
  const header = document.getElementById("factTotalHeader");
  if (header) {
    header.textContent = hasAjuste ? "Total ítem" : "Total";
  }
}


function actualizarSeriePreview() {
  const tipo = document.getElementById("factTipo")?.value || "FACTURA";
  const serie = SERIES_MAP[tipo] || "";
  document.getElementById("factSerieLbl").textContent = serie || "—";
}

function aplicarReglasComprobanteCliente(nota, informar) {
  const tipoSelect = document.getElementById("factTipo");
  if (!tipoSelect || !nota) return;
  const persona = (nota.clienteTipoPersonaCodigo || "").toUpperCase();
  const ruc = (nota.clienteRuc || "").toString().trim();
  const facturaOption = tipoSelect.querySelector('option[value="FACTURA"]');
  const boletaOption = tipoSelect.querySelector('option[value="BOLETA"]');

  if (persona === "JURIDICA") {
    if (facturaOption) facturaOption.disabled = false;
    if (boletaOption) boletaOption.disabled = true;
    tipoSelect.value = "FACTURA";
    tipoSelect.disabled = true;
  } else if (persona === "NATURAL") {
    if (boletaOption) boletaOption.disabled = false;
    if (facturaOption) facturaOption.disabled = !/^\d{11}$/.test(ruc);
    tipoSelect.disabled = false;
    if (!/^\d{11}$/.test(ruc) && tipoSelect.value === "FACTURA") {
      tipoSelect.value = "BOLETA";
      if (informar) {
        toastInfo("Cliente natural sin RUC: solo se permite BOLETA.");
      }
    }
  } else {
    if (facturaOption) facturaOption.disabled = false;
    if (boletaOption) boletaOption.disabled = false;
    tipoSelect.disabled = false;
  }
  renderReceptorPreview(false);
}

function actualizarOpcionesTipoPago(prefValue) {
  const forma = document.getElementById("factFormaPago")?.value || "CONTADO";
  const select = document.getElementById("factTipoPago");
  if (!select) return;
  const opciones = TIPO_PAGO_OPTIONS[forma] || [];
  select.innerHTML = opciones.map(op => `<option value="${op}">${op}</option>`).join("");
  const normalizedPref = normalizarTipoPago(prefValue);
  if (normalizedPref && opciones.includes(normalizedPref)) {
    select.value = normalizedPref;
  }
}

function normalizarTipoPago(valor) {
  if (!valor) return null;
  const upper = String(valor).trim().toUpperCase();
  return upper === "CUOTAS" ? "ABONOS" : upper;
}

function actualizarCamposCredito() {
  const forma = document.getElementById("factFormaPago")?.value || "CONTADO";
  const creditGroup = document.querySelectorAll(".fact-credito");
  creditGroup.forEach(el => {
    if (forma === "CREDITO") {
      el.classList.remove("d-none");
    } else {
      el.classList.add("d-none");
    }
  });
}

function recalcularFechaVencimiento() {
  const forma = document.getElementById("factFormaPago")?.value || "CONTADO";
  if (forma !== "CREDITO") return;
  if (facturacionState.fechaVencimientoManual) return;
  const frecuenciaRaw = document.getElementById("factFrecuencia")?.value || "";
  const frecuencia = parseInt(frecuenciaRaw, 10);
  if (!frecuencia || frecuencia < 1) return;

  const fechaBase = obtenerFechaBaseEmision();
  if (!fechaBase) return;
  const nuevaFecha = new Date(fechaBase);
  nuevaFecha.setDate(nuevaFecha.getDate() + frecuencia);
  document.getElementById("factFechaVencimiento").value = formatearFechaInputLocal(nuevaFecha);
}

function obtenerFechaBaseEmision() {
  const fechaEmision = document.getElementById("factFechaEmision")?.value || "";
  if (!fechaEmision) {
    return inicioDiaLocal(new Date());
  }
  const fecha = new Date(`${fechaEmision}T00:00:00`);
  return Number.isNaN(fecha.getTime()) ? inicioDiaLocal(new Date()) : fecha;
}

function formatearFechaInputLocal(fecha) {
  if (!(fecha instanceof Date) || Number.isNaN(fecha.getTime())) return "";
  const pad = (n) => String(n).padStart(2, "0");
  return `${fecha.getFullYear()}-${pad(fecha.getMonth() + 1)}-${pad(fecha.getDate())}`;
}

function inicioDiaLocal(fecha) {
  return new Date(fecha.getFullYear(), fecha.getMonth(), fecha.getDate());
}

function setFacturacionLoading(show) {
  const loader = document.getElementById("factModalLoader");
  const content = document.getElementById("factModalContent");
  loader?.classList.toggle("d-none", !show);
  content?.classList.toggle("d-none", show);
  const guardar = document.getElementById("factGuardarBtn");
  const emitir = document.getElementById("factEmitirBtn");
  if (show) {
    guardar?.setAttribute("disabled", "disabled");
    emitir?.setAttribute("disabled", "disabled");
  } else {
    guardar?.removeAttribute("disabled");
    emitir?.removeAttribute("disabled");
  }
}

function limpiarModalFacturacion() {
  setFacturacionLoading(false);
  facturacionState.nota = null;
  facturacionState.borrador = null;
  document.getElementById("factDetalleBody").innerHTML = "";
  document.getElementById("factObservaciones").value = "";
  document.getElementById("factFechaEmision").value = "";
  document.getElementById("factFechaVencimiento").value = "";
  document.getElementById("factCuotas").value = "";
  document.getElementById("factFrecuencia").value = "";
  document.getElementById("factBorradorEstado").classList.add("d-none");
  facturacionState.fechaVencimientoManual = false;
  const docEl = document.getElementById("factReceptorDoc");
  const nombreEl = document.getElementById("factReceptorNombre");
  const errorEl = document.getElementById("factReceptorError");
  if (docEl) docEl.textContent = "-";
  if (nombreEl) nombreEl.textContent = "-";
  if (errorEl) {
    errorEl.textContent = "";
    errorEl.classList.add("d-none");
  }
}

function obtenerFacturacionPayload() {
  const observaciones = construirObservacionConAjuste(
    document.getElementById("factObservaciones").value?.trim() || ""
  );
  return {
    tipo: document.getElementById("factTipo").value,
    fechaEmision: document.getElementById("factFechaEmision").value || null,
    formaPago: document.getElementById("factFormaPago").value,
    tipoPago: document.getElementById("factTipoPago").value,
    fechaVencimiento: document.getElementById("factFechaVencimiento").value || null,
    cuotas: Number(document.getElementById("factCuotas").value) || null,
    frecuenciaDias: Number(document.getElementById("factFrecuencia").value) || null,
    observaciones: observaciones || null
  };
}

function construirObservacionConAjuste(texto) {
  const nota = facturacionState.nota;
  const monto = Number(nota?.ajusteMonto || 0);
  if (!nota?.ajusteTipo || !nota?.ajusteForma || !monto) {
    return texto;
  }
  const yaIncluye = (texto || "").toLowerCase().includes("ajuste:");
  if (yaIncluye) {
    return texto;
  }
  const tipo = String(nota.ajusteTipo || "").toUpperCase();
  const forma = String(nota.ajusteForma || "").toUpperCase();
  const valor = nota.ajusteValor != null
    ? (forma === "PORCENTAJE"
      ? `${Number(nota.ajusteValor).toFixed(0)}%`
      : formatearMoneda(nota.ajusteValor))
    : "-";
  const montoFmt = `${monto >= 0 ? "+" : "-"}${formatearMoneda(Math.abs(monto))}`;
  const linea = `Ajuste: ${tipo} ${forma} ${valor} (monto ${montoFmt})`;
  return texto ? `${texto}\n${linea}` : linea;
}

function validarTipoComprobanteClienteUI() {
  const nota = facturacionState.nota;
  if (!nota) return true;
  const info = obtenerReceptorPreview(nota);
  renderReceptorPreview(false);
  if (info.error) {
    toastError(info.error);
    return false;
  }
  return true;
}

function obtenerReceptorPreview(nota) {
  const tipo = document.getElementById("factTipo")?.value || "FACTURA";
  const persona = (nota?.clienteTipoPersonaCodigo || "").toUpperCase();
  const nombre = (nota?.clienteNombre || "").trim();
  const dni = (nota?.clienteDocumento || "").toString().trim();
  const ruc = (nota?.clienteRuc || "").toString().trim();
  let docTipo = "";
  let docNumero = "";
  let error = "";

  if (persona === "JURIDICA") {
    docTipo = "RUC";
    docNumero = ruc || dni;
    if (tipo !== "FACTURA") {
      error = "Cliente jurídico solo puede emitir FACTURA.";
    } else if (!/^\d{11}$/.test(docNumero)) {
      error = "El RUC del cliente jurídico debe tener 11 dígitos.";
    }
  } else if (persona === "NATURAL") {
    if (tipo === "FACTURA") {
      docTipo = "RUC";
      docNumero = ruc;
      if (!/^\d{11}$/.test(docNumero)) {
        error = "Factura requiere RUC (11 dígitos).";
      }
    } else {
      docTipo = "DNI";
      docNumero = dni;
      if (!/^\d{8}$/.test(docNumero)) {
        error = "Boleta requiere DNI (8 dígitos).";
      }
    }
  } else {
    docTipo = "Documento";
    docNumero = dni || ruc;
    if (!docNumero) {
      error = "Documento del cliente inválido.";
    }
  }

  if (!error && !nombre) {
    error = "Nombre receptor requerido.";
  }

  return {
    tipo,
    docTipo,
    docNumero,
    nombre,
    error
  };
}

function renderReceptorPreview(informar) {
  const nota = facturacionState.nota;
  const docEl = document.getElementById("factReceptorDoc");
  const nombreEl = document.getElementById("factReceptorNombre");
  const errorEl = document.getElementById("factReceptorError");
  if (!nota) {
    if (docEl) docEl.textContent = "-";
    if (nombreEl) nombreEl.textContent = "-";
    if (errorEl) errorEl.classList.add("d-none");
    return;
  }
  const info = obtenerReceptorPreview(nota);
  if (docEl) {
    const label = info.docTipo ? `Se emitirá con ${info.docTipo}: ${info.docNumero || "-"}` : "Documento receptor: -";
    docEl.textContent = label;
  }
  if (nombreEl) {
    nombreEl.textContent = info.nombre ? `Nombre receptor: ${info.nombre}` : "Nombre receptor: -";
  }
  if (errorEl) {
    if (info.error) {
      errorEl.textContent = info.error;
      errorEl.classList.remove("d-none");
    } else {
      errorEl.textContent = "";
      errorEl.classList.add("d-none");
    }
  }
  const enabled = !info.error;
  toggleFacturacionAcciones(enabled);
  if (informar && info.error) {
    toastInfo(info.error);
  }
}

function toggleFacturacionAcciones(enabled) {
  const guardar = document.getElementById("factGuardarBtn");
  const emitir = document.getElementById("factEmitirBtn");
  if (enabled) {
    guardar?.removeAttribute("disabled");
    emitir?.removeAttribute("disabled");
  } else {
    guardar?.setAttribute("disabled", "disabled");
    emitir?.setAttribute("disabled", "disabled");
  }
}

async function guardarBorrador(silencioso = false) {
  if (!facturacionState.notaId) return null;
  if (!validarTipoComprobanteClienteUI()) return null;
  const btn = document.getElementById("factGuardarBtn");
  btn?.setAttribute("disabled", "disabled");
  try {
    const payload = obtenerFacturacionPayload();
    const resp = await window.http.post(`/api/nota-pedido/${facturacionState.notaId}/facturar/borrador`, payload);
    facturacionState.borrador = resp.data;
    if (!silencioso) {
      toastSuccess("Borrador guardado");
      facturacionModal?.hide();
    }
    renderModalFacturacion();
    return resp.data;
  } catch (e) {
    console.error("Error guardando borrador", e?.response || e);
    toastError(e?.response?.data?.message || "No se pudo guardar el borrador");
    return null;
  } finally {
    btn?.removeAttribute("disabled");
  }
}

async function emitirComprobante() {
  if (!validarTipoComprobanteClienteUI()) return;
  const borradorResp = await guardarBorrador(true);
  const borradorId = borradorResp?.id || facturacionState.borrador?.id;
  if (!borradorId) {
    toastError("No se pudo preparar el borrador para emitir");
    return;
  }
  const btn = document.getElementById("factEmitirBtn");
  btn?.setAttribute("disabled", "disabled");
  try {
    const resp = await window.http.post(`/api/comprobante-venta/${borradorId}/emitir`);
    const numero = resp.data?.numero || `${resp.data?.serie || ""}-${String(resp.data?.correlativo || "").padStart(8, "0")}`;
    toastSuccess(`Comprobante emitido: ${numero}`);
    facturacionModal.hide();
    cargarListado();
  } catch (e) {
    console.error("Error emitiendo comprobante", e?.response || e);
    toastError(e?.response?.data?.message || "No se pudo emitir el comprobante");
  } finally {
    btn?.removeAttribute("disabled");
  }
}
