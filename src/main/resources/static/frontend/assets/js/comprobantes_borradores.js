const ESTADOS_POSITIVOS = new Set(["APROBADO", "ACEPTADO", "EMITIDA", "EMITIDO"]);
const ESTADOS_PROCESO = new Set(["PENDIENTE", "BORRADOR", "EN_PROCESO", "ENPROCESO"]);
const ESTADOS_NEGATIVOS = new Set([
  "CANCELADO",
  "CANCELADA",
  "ANULADO",
  "ANULADA",
  "ANULADOS",
  "ANULADO_POR_BAJA",
  "ANULADO_POR_NC",
  "DADO_DE_BAJA",
  "DADO_DE_BAJA_POR_NC",
  "BAJA",
  "BAJA_POR_NC"
]);
const ESTADO_LABELS = {
  BORRADOR: "Borrador",
  PENDIENTE: "Pendiente",
  EMITIDA: "Emitida",
  EMITIDO: "Emitido",
  APROBADO: "Aprobado",
  ACEPTADO: "Aceptado",
  CANCELADO: "Cancelado",
  CANCELADA: "Cancelada",
  ANULADO: "Anulado",
  ANULADA: "Anulada",
  ANULADO_POR_BAJA: "Dado de baja",
  ANULADO_POR_NC: "Dado de baja por NC",
  DADO_DE_BAJA: "Dado de baja",
  DADO_DE_BAJA_POR_NC: "Dado de baja por NC",
  BAJA: "Dado de baja",
  BAJA_POR_NC: "Dado de baja por NC"
};
const SUNAT_LABELS = {
  ACEPTADA: "Aceptada",
  PENDIENTE: "Pendiente",
  RECHAZADA: "Rechazada"
};
const SUNAT_REENVIO_COOLDOWN_MS = 2 * 60 * 1000;
const EMPTY_VALUE = "—";
const DEFAULT_PAGE_SIZE = 30;
const SCROLL_OFFSET_PX = 160;
const cvListState = {
  texto: "",
  estado: "TODOS",
  tipo: "TODOS",
  formaPago: "TODOS",
  tipoPago: "TODOS",
  vendedorId: "TODOS",
  page: 0,
  size: DEFAULT_PAGE_SIZE,
  totalPages: 0,
  totalElements: 0,
  requestId: 0,
  abortController: null,
  debounceTimer: null
};

let vendedoresCache = [];
let vendedoresCachePromise = null;
let loading = false;
let loadedCount = 0;
let scrollBound = false;

document.addEventListener("DOMContentLoaded", () => {
  inicializarFiltros();
  bindScrollCarga();
  cargarComprobantes();
});

function inicializarFiltros() {
  const buscarInput = document.getElementById("cvBuscarInput");
  const estadoSelect = document.getElementById("cvEstadoSelect");
  const formaPagoSelect = document.getElementById("cvFormaPagoSelect");
  const tipoPagoSelect = document.getElementById("cvTipoPagoSelect");
  const vendedorSelect = document.getElementById("cvVendedorSelect");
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

  vendedorSelect?.addEventListener("change", () => {
    cvListState.vendedorId = vendedorSelect.value || "TODOS";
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
  cargarVendedoresFiltro();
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
  const vendedorSelect = document.getElementById("cvVendedorSelect");
  if (buscarInput) buscarInput.value = "";
  if (estadoSelect) estadoSelect.value = "TODOS";
  if (vendedorSelect) vendedorSelect.value = "TODOS";
  cvListState.texto = "";
  cvListState.estado = "TODOS";
  cvListState.tipo = "TODOS";
  cvListState.formaPago = "TODOS";
  cvListState.tipoPago = "TODOS";
  cvListState.vendedorId = "TODOS";
  cvListState.page = 0;
  cvListState.size = DEFAULT_PAGE_SIZE;
  actualizarTipoComprobante("TODOS", true);
  cargarComprobantes();
}

async function cargarVendedoresFiltro(force = false) {
  const select = document.getElementById("cvVendedorSelect");
  if (!select) return;
  if (!force && vendedoresCache.length) {
    renderVendedoresFiltro(select, vendedoresCache);
    return;
  }
  if (!force && vendedoresCachePromise) {
    await vendedoresCachePromise;
    renderVendedoresFiltro(select, vendedoresCache);
    return;
  }
  vendedoresCachePromise = window.http.get("/api/funcionarios/vendedores")
    .then(resp => {
      vendedoresCache = Array.isArray(resp.data) ? resp.data : [];
      return vendedoresCache;
    })
    .catch(e => {
      console.error("No se pudieron cargar vendedores", e?.response || e);
      vendedoresCache = [];
      return vendedoresCache;
    })
    .finally(() => {
      vendedoresCachePromise = null;
    });
  await vendedoresCachePromise;
  renderVendedoresFiltro(select, vendedoresCache);
}

function renderVendedoresFiltro(select, data) {
  const opciones = ['<option value="TODOS">Todos</option>'].concat(
    (data || []).map(v => `<option value="${v.id}">${esc(v.nombreCompleto || "")}</option>`)
  );
  select.innerHTML = opciones.join("");
  select.value = cvListState.vendedorId || "TODOS";
}

async function cargarComprobantes({ append = false } = {}) {
  const estadoEl = document.getElementById("cvBorradoresEstado");
  const tbody = document.getElementById("cvBorradoresBody");
  const cards = document.getElementById("cvBorradoresCards");
  if (!tbody && !cards) return;
  if (append) {
    if (loading) return;
    if (cvListState.totalElements && loadedCount >= cvListState.totalElements) return;
  } else if (cvListState.abortController) {
    cvListState.abortController.abort();
  }
  const nextPage = append && loadedCount > 0 ? cvListState.page + 1 : 0;
  if (append && cvListState.totalPages && nextPage >= cvListState.totalPages) return;
  const controller = new AbortController();
  cvListState.abortController = controller;
  const requestId = ++cvListState.requestId;
  loading = true;
  if (estadoEl) {
    estadoEl.innerHTML = '<span class="spinner-border spinner-border-sm me-1"></span>Cargando...';
  }
  if (!append) {
    loadedCount = 0;
    cvListState.page = 0;
    if (tbody) {
      tbody.innerHTML = '<tr><td colspan="12" class="text-center text-muted py-4">Cargando...</td></tr>';
    }
    if (cards) {
      cards.innerHTML = '<div class="npn-listado-card npn-listado-card--empty text-muted text-center">Cargando...</div>';
    }
  }
  try {
    const params = construirParamsListado(nextPage);
    const resp = await window.http.get("/api/comprobantes/borradores", {
      params,
      signal: controller.signal
    });
    if (requestId !== cvListState.requestId) return;
    const payload = resp?.data || {};
    const datos = Array.isArray(payload.content) ? payload.content : [];
    cvListState.page = Number.isFinite(payload.page) ? payload.page : nextPage;
    cvListState.size = Number.isFinite(payload.size) ? payload.size : cvListState.size;
    cvListState.totalElements = Number.isFinite(payload.totalElements) ? payload.totalElements : 0;
    cvListState.totalPages = Number.isFinite(payload.totalPages) ? payload.totalPages : 0;
    const nextLoadedCount = append ? loadedCount + datos.length : datos.length;
    if (!cvListState.totalElements && !cvListState.totalPages && nextLoadedCount) {
      cvListState.totalElements = nextLoadedCount;
    }
    if (append) {
      if (datos.length) {
        renderBorradores(datos, true);
        loadedCount += datos.length;
      }
    } else {
      renderBorradores(datos, false);
      loadedCount = datos.length;
    }
    actualizarResumen();
    if (estadoEl) {
      if (!cvListState.totalElements && !loadedCount) {
        estadoEl.textContent = "Sin comprobantes para los filtros.";
      } else {
        estadoEl.textContent = "";
      }
    }
    maybeAutoLoadNext();
  } catch (e) {
    if (e?.code === "ERR_CANCELED") {
      return;
    }
    console.error("Error cargando comprobantes", e?.response || e);
    if (estadoEl) {
      estadoEl.textContent = e?.response?.data?.message || "No se pudieron cargar los comprobantes";
    }
    if (!append) {
      if (tbody) {
        tbody.innerHTML = '<tr><td colspan="12" class="text-center text-danger py-4">Error al cargar</td></tr>';
      }
      if (cards) {
        cards.innerHTML = '<div class="npn-listado-card npn-listado-card--empty text-danger text-center">Error al cargar</div>';
      }
      cvListState.totalElements = 0;
      cvListState.totalPages = 0;
    }
    actualizarResumen();
  } finally {
    if (requestId === cvListState.requestId) {
      loading = false;
    }
    if (cvListState.abortController === controller) {
      cvListState.abortController = null;
    }
  }
}

function construirParamsListado(pageOverride) {
  const params = {
    page: Number.isFinite(pageOverride) ? pageOverride : (cvListState.page || 0),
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
  if (cvListState.vendedorId && cvListState.vendedorId !== "TODOS") {
    params.vendedorId = cvListState.vendedorId;
  }
  return params;
}

function renderBorradores(lista, append = false) {
  const tbody = document.getElementById("cvBorradoresBody");
  const cards = document.getElementById("cvBorradoresCards");
  if (!tbody && !cards) return;
  if (!lista.length) {
    if (!append) {
      if (tbody) {
        tbody.innerHTML = '<tr><td colspan="12" class="text-center text-muted py-4">Sin comprobantes</td></tr>';
      }
      if (cards) {
        cards.innerHTML = '<div class="npn-listado-card npn-listado-card--empty text-muted text-center">Sin comprobantes</div>';
      }
    }
    return;
  }
  const rows = [];
  const cardsHtml = [];
  lista.forEach(item => {
    const fecha = formatearFecha(item.fechaEmisionReal || item.fechaEmision || item.fechaBorrador || item.fechaAnulacion);
    const esCredito = String(item.formaPago || "").toUpperCase() === "CREDITO";
    const venc = esCredito ? formatearFecha(item.fechaVencimiento) : "";
    const cuotas = esCredito ? (item.cuotas ?? "-") : "";
    const numero = obtenerNumeroDisplay(item);
    const formaTipo = `${item.formaPago || "-"} / ${item.tipoPago || "-"}`;
    const acciones = construirAcciones(item, numero);
    const estadoClass = estadoClase(item.estado);
    const estadoLabelText = estadoLabel(item.estado);
    const sunatEstado = String(item.sunatEstado || "").toUpperCase();
    const sunatBajaEstado = String(item.sunatBajaEstado || "").toUpperCase();
    const estadoComp = String(item.estado || "").toUpperCase();
    const esEmitida = estadoComp === "EMITIDA" || estadoComp === "EMITIDO";
    const esBaja = estadoComp === "ANULADO_POR_BAJA" || estadoComp === "ANULADO_POR_NC";
    const bajaAceptada = (estadoComp === "ANULADO_POR_BAJA" && sunatBajaEstado === "ACEPTADA")
      || estadoComp === "ANULADO_POR_NC";
    const sunatClass = esEmitida && sunatEstado === "ACEPTADA"
      ? "cv-sunat-card--success"
      : esBaja && bajaAceptada
        ? "cv-sunat-card--danger"
        : "";
    const creadoPor = item.creadoPorNombre || item.usuarioNombre || "—";
    const aprobadoPor = item.aprobadoPorNombre || "";
    const creadoPorHtml = `<div class="npn-listado-sub">Creado por: ${esc(creadoPor)}</div>`;
    const aprobadoPorHtml = aprobadoPor
      ? `<div class="npn-listado-sub">Aprobado por: ${esc(aprobadoPor)}</div>`
      : "";
    rows.push(`
      <tr data-id="${item.id}">
        <td><span class="npn-listado-main">${esc(item.tipo) || "-"}</span></td>
        <td class="npn-listado-num">${esc(numero)}</td>
        <td class="npn-listado-date">${fecha}</td>
        <td><span class="npn-listado-main">${esc(item.clienteNombre) || "-"}</span></td>
        <td>
          <span class="npn-listado-main">${esc(item.funcionarioNombre) || "–"}</span>
          ${creadoPorHtml}
          ${aprobadoPorHtml}
        </td>
        <td><span class="npn-listado-sub">${esc(formaTipo)}</span></td>
        <td><span class="npn-listado-date">${venc}</span></td>
        <td class="text-center"><span class="npn-listado-main">${cuotas}</span></td>
        <td class="text-end npn-listado-total">${formatearMoneda(item.total)}</td>
        <td><span class="npn-listado-estado ${estadoClass}">${esc(estadoLabelText)}</span></td>
        <td><span class="npn-listado-main">${esc(item.notaPedidoNumero) || "-"}</span></td>
        <td class="text-center">${acciones}</td>
      </tr>
    `);
    cardsHtml.push(`
      <article class="npn-listado-card ${sunatClass}">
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
            <span class="npn-listado-field-label">Pago</span>
            <span class="npn-listado-field-value">${esc(formaTipo)}</span>
          </div>
          ${esCredito ? `
          <div class="npn-listado-field">
            <span class="npn-listado-field-label">Vence</span>
            <span class="npn-listado-field-value">${venc}</span>
          </div>
          <div class="npn-listado-field">
            <span class="npn-listado-field-label">Abonos</span>
            <span class="npn-listado-field-value">${cuotas}</span>
          </div>
          ` : ""}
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

function actualizarResumen() {
  const resumenEl = document.getElementById("cvBorradoresResumen");
  if (!resumenEl) return;
  const total = Number(cvListState.totalElements || 0);
  const loaded = Number(loadedCount || 0);
  if (total <= 0) {
    if (loaded > 0) {
      resumenEl.textContent = `Mostrando 1-${loaded} de ${loaded}`;
    } else {
      resumenEl.textContent = "Mostrando 0 de 0";
    }
    return;
  }
  const safeLoaded = Math.min(total, loaded);
  if (safeLoaded <= 0) {
    resumenEl.textContent = `Mostrando 0 de ${total}`;
    return;
  }
  resumenEl.textContent = `Mostrando 1-${safeLoaded} de ${total}`;
}

function bindScrollCarga() {
  if (scrollBound) return;
  const containers = obtenerContenedoresScroll();
  if (!containers.length) return;
  containers.forEach(container => {
    container.addEventListener("scroll", handleScrollCarga, { passive: true });
  });
  scrollBound = true;
}

function obtenerContenedoresScroll() {
  const containers = Array.from(document.querySelectorAll(".npn-listado-scroll"));
  return containers;
}

function esContenedorVisible(container) {
  return container && !container.classList.contains("d-none") && container.offsetParent !== null;
}

function handleScrollCarga(event) {
  if (loading || loadedCount === 0) return;
  const container = event?.target;
  if (!container) return;
  if (container.scrollTop + container.clientHeight >= container.scrollHeight - SCROLL_OFFSET_PX) {
    cargarComprobantes({ append: true });
  }
}

function maybeAutoLoadNext() {
  if (loading || loadedCount === 0) return;
  if (cvListState.totalElements && loadedCount >= cvListState.totalElements) return;
  const containers = obtenerContenedoresScroll().filter(esContenedorVisible);
  if (!containers.length) return;
  const needsMore = containers.some(container => (
    container.scrollHeight <= container.clientHeight + SCROLL_OFFSET_PX
  ));
  if (needsMore) {
    cargarComprobantes({ append: true });
  }
}

function construirAcciones(item, numero) {
  const estado = String(item.estado || "").toUpperCase();
  const accionesMain = [];
  const accionesDocs = [];
  const puedeVerSunat = ["EMITIDA", "EMITIDO", "APROBADO", "APROBADA"].includes(estado);
  const sunatBtn = puedeVerSunat
    ? `<button class="btn btn-sm btn-outline-dark" onclick="cvSunat(${item.id}, '${esc(numero)}')" title="SUNAT">SUNAT</button>`
    : "";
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
    const reenvioReciente = sunatEstado === "PENDIENTE" && esEnvioSunatReciente(item.fechaEnvioSunat);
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
    accionesMain.push(`
      <button class="btn btn-sm btn-outline-secondary" onclick="cvVer(${item.id})" title="Ver">
        <i class="bi bi-eye"></i>
      </button>
    `);
    if (sunatBtn) accionesMain.push(sunatBtn);
    if (sunatEstado !== "ACEPTADA") {
      const reenviarTitle = reenvioReciente
        ? "SUNAT pendiente reciente: espera unos minutos para reintentar"
        : "Reenviar a SUNAT";
      accionesMain.push(`
        <button class="btn btn-sm btn-outline-primary ${reenvioReciente ? "disabled" : ""}" ${reenvioReciente ? "disabled" : `onclick="cvReenviarSunat(${item.id})"`} title="${reenviarTitle}">
          <i class="bi bi-arrow-repeat"></i>
        </button>
      `);
    }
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
    if (sunatBtn) accionesMain.push(sunatBtn);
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

async function cvSunat(id, numero = "") {
  if (!id) return;
  ensureSunatModal();
  sunatContext = { id, numero };
  resetSunatModal();
  sunatModalInstance?.show();
  try {
    const resp = await window.http.get(`/api/comprobantes/${id}/sunat`);
    renderSunatModal(resp?.data || {});
  } catch (e) {
    console.error("Error cargando SUNAT", e?.response || e);
    renderSunatError(e?.response?.data?.message || "No se pudo cargar la informacion SUNAT");
  }
}

async function cvEmitir(id) {
  if (!id) return;
  ensureEmitirModal();
  emitirContext = { id };
  resetEmitirModal();
  emitirModalInstance?.show();
  try {
    const resp = await window.http.get(`/api/comprobante-venta/${id}`);
    renderEmitirModal(resp?.data || {});
  } catch (e) {
    console.error("Error cargando comprobante", e?.response || e);
    renderEmitirError(e?.response?.data?.message || "No se pudo cargar el comprobante");
  }
}

async function cvEmitirAprobar() {
  if (!emitirContext?.id) return;
  const aprobarBtn = document.getElementById("cvEmitirAprobarBtn");
  if (aprobarBtn) aprobarBtn.disabled = true;
  try {
    const resp = await window.http.post(`/api/comprobante-venta/${emitirContext.id}/emitir`);
    const numero = resp.data?.numero || `${resp.data?.serie || ""}-${String(resp.data?.correlativo || "").padStart(8, "0")}`;
    toastSuccess(`Comprobante emitido: ${numero}`);
    renderEmitirModal(resp?.data || {});
    cargarComprobantes();
  } catch (e) {
    console.error("Error emitiendo borrador", e?.response || e);
    toastError(e?.response?.data?.message || "No se pudo emitir el comprobante");
  } finally {
    if (aprobarBtn) aprobarBtn.disabled = false;
  }
}

async function cvEmitirEnviarSunat() {
  if (!emitirContext?.id) return;
  const enviarBtn = document.getElementById("cvEmitirSunatBtn");
  if (enviarBtn) enviarBtn.disabled = true;
  try {
    const resp = await window.http.post(`/api/comprobantes/${emitirContext.id}/enviar-sunat`);
    const estado = resp?.data?.sunatEstado || "";
    const mensaje = resp?.data?.sunatMensaje || "";
    const label = estado ? `SUNAT ${sunatLabel(estado)}` : "SUNAT enviado";
    toastSuccess(mensaje ? `${label}: ${mensaje}` : label);
    const refreshed = await window.http.get(`/api/comprobante-venta/${emitirContext.id}`);
    renderEmitirModal(refreshed?.data || {});
    emitirModalInstance?.hide();
    if (window.location?.pathname !== "/facturacion/borradores") {
      window.location.href = "/facturacion/borradores";
      return;
    }
    cargarComprobantes();
  } catch (e) {
    console.error("Error enviando a SUNAT", e?.response || e);
    toastError(e?.response?.data?.message || "No se pudo enviar a SUNAT");
  } finally {
    if (enviarBtn) enviarBtn.disabled = false;
  }
}

function cvEmitirEditar() {
  if (!emitirContext?.id) return;
  window.location.href = `/facturacion/borradores/editar?id=${emitirContext.id}`;
}

function ensureEmitirModal() {
  const modalEl = document.getElementById("cvEmitirModal");
  if (!modalEl) return;
  emitirModalInstance = bootstrap.Modal.getOrCreateInstance(modalEl);
  const aprobarBtn = document.getElementById("cvEmitirAprobarBtn");
  if (aprobarBtn && !aprobarBtn.dataset.bound) {
    aprobarBtn.dataset.bound = "true";
    aprobarBtn.addEventListener("click", cvEmitirAprobar);
  }
  const enviarBtn = document.getElementById("cvEmitirSunatBtn");
  if (enviarBtn && !enviarBtn.dataset.bound) {
    enviarBtn.dataset.bound = "true";
    enviarBtn.addEventListener("click", cvEmitirEnviarSunat);
  }
  const editarBtn = document.getElementById("cvEmitirEditarBtn");
  if (editarBtn && !editarBtn.dataset.bound) {
    editarBtn.dataset.bound = "true";
    editarBtn.addEventListener("click", cvEmitirEditar);
  }
}

function resetEmitirModal() {
  const loader = document.getElementById("cvEmitirLoader");
  const content = document.getElementById("cvEmitirContent");
  const error = document.getElementById("cvEmitirError");
  if (loader) loader.classList.remove("d-none");
  if (content) content.classList.add("d-none");
  if (error) {
    error.textContent = "";
    error.classList.add("d-none");
  }
  const aprobarBtn = document.getElementById("cvEmitirAprobarBtn");
  if (aprobarBtn) aprobarBtn.disabled = true;
  const enviarBtn = document.getElementById("cvEmitirSunatBtn");
  if (enviarBtn) {
    enviarBtn.disabled = true;
    enviarBtn.classList.add("d-none");
  }
}

function renderEmitirError(msg) {
  const loader = document.getElementById("cvEmitirLoader");
  const content = document.getElementById("cvEmitirContent");
  const error = document.getElementById("cvEmitirError");
  if (loader) loader.classList.add("d-none");
  if (content) content.classList.add("d-none");
  if (error) {
    error.textContent = msg;
    error.classList.remove("d-none");
  }
}

function renderEmitirModal(data) {
  const loader = document.getElementById("cvEmitirLoader");
  const content = document.getElementById("cvEmitirContent");
  const error = document.getElementById("cvEmitirError");
  if (loader) loader.classList.add("d-none");
  if (content) content.classList.remove("d-none");
  if (error) error.classList.add("d-none");

  const estadoRaw = data?.estado?.name || data?.estado || "";
  const estadoText = estadoLabel(estadoRaw);
  const estadoCls = estadoClase(estadoRaw);
  const numeroDisplay = obtenerNumeroDisplay(data);
  const titulo = document.getElementById("cvEmitirTitulo");
  const subtitulo = document.getElementById("cvEmitirSubtitulo");
  const badge = document.getElementById("cvEmitirEstadoBadge");
  if (titulo) titulo.textContent = `${data.tipo || "-"} ${numeroDisplay}`;
  if (subtitulo) subtitulo.textContent = estadoText;
  if (badge) {
    badge.textContent = estadoText;
    badge.className = `npn-listado-estado ${estadoCls}`.trim();
  }

  setEmitirValor("cvEmitirTipo", data.tipo || "-");
  setEmitirValor("cvEmitirNumero", numeroDisplay);
  setEmitirValor(
    "cvEmitirFechaEmision",
    formatearFechaInput(data.fechaEmisionReal || data.fechaEmision || data.fechaBorrador) || "-"
  );
  setEmitirValor("cvEmitirFormaPago", data.formaPago || "-");
  setEmitirValor("cvEmitirTipoPago", data.tipoPago || "-");

  const esCredito = String(data.formaPago || "").toUpperCase() === "CREDITO";
  document.querySelectorAll(".cv-emitir-credito").forEach(row => {
    row.classList.toggle("d-none", !esCredito);
  });
  setEmitirValor(
    "cvEmitirFechaVencimiento",
    esCredito ? (formatearFechaInput(data.fechaVencimiento) || "-") : "-"
  );
  setEmitirValor("cvEmitirCuotas", esCredito ? (data.cuotas ?? "-") : "-");
  setEmitirValor("cvEmitirFrecuencia", esCredito ? (data.frecuenciaDias ?? "-") : "-");
  setEmitirValor("cvEmitirObservaciones", data.observaciones || "");

  const aprobarBtn = document.getElementById("cvEmitirAprobarBtn");
  const enviarBtn = document.getElementById("cvEmitirSunatBtn");
  const estadoNormalizado = normalizarEstado(estadoRaw);
  const sunatEstado = normalizarEstado(data?.sunatEstado?.name || data?.sunatEstado);
  const esBorrador = estadoNormalizado === "BORRADOR";
  const esEmitida = estadoNormalizado === "EMITIDA";
  if (aprobarBtn) {
    aprobarBtn.disabled = !esBorrador;
    aprobarBtn.classList.toggle("d-none", !esBorrador);
  }
  if (enviarBtn) {
    const puedeEnviar = esEmitida && sunatEstado !== "ACEPTADA";
    enviarBtn.disabled = !puedeEnviar;
    enviarBtn.classList.toggle("d-none", !puedeEnviar);
  }

  document.getElementById("cvEmitirCliente").textContent = data.receptorNombre || "-";
  document.getElementById("cvEmitirClienteDoc").textContent = data.receptorNumDoc || "-";
  document.getElementById("cvEmitirVendedor").textContent = data.funcionarioNombre || "–";
  document.getElementById("cvEmitirNotaNumero").textContent = data.notaPedidoNumero || "-";

  renderEmitirAuditoria(data);
  renderEmitirAjusteResumen(data);
  renderEmitirDetalleTabla(data.detalles || []);

  document.getElementById("cvEmitirSubtotal").textContent = formatearMoneda(data.subtotal);
  document.getElementById("cvEmitirIgv").textContent = formatearMoneda(data.igv);
  document.getElementById("cvEmitirTotal").textContent = formatearMoneda(data.total);
}

function renderEmitirAuditoria(data) {
  const creadoEl = document.getElementById("cvEmitirCreadoPor");
  const aprobadoRow = document.getElementById("cvEmitirAprobadoPorRow");
  const aprobadoEl = document.getElementById("cvEmitirAprobadoPor");
  const creado = data?.creadoPorNombre || data?.usuarioNombre || "-";
  const aprobado = data?.aprobadoPorNombre || data?.emitidoPorNombre || "";
  if (creadoEl) creadoEl.textContent = creado || "-";
  if (aprobado && aprobadoRow && aprobadoEl) {
    aprobadoEl.textContent = aprobado;
    aprobadoRow.classList.remove("d-none");
  } else if (aprobadoRow) {
    if (aprobadoEl) aprobadoEl.textContent = "-";
    aprobadoRow.classList.add("d-none");
  }
}

function renderEmitirAjusteResumen(data) {
  const block = document.getElementById("cvEmitirAjusteBlock");
  if (!block) return;
  const monto = Number(data?.ajusteMonto || 0);
  if (!monto) {
    block.classList.add("d-none");
    return;
  }
  const tipo = String(data.ajusteTipo || "").toUpperCase();
  const forma = String(data.ajusteForma || "").toUpperCase();
  const valor = data.ajusteValor != null
    ? (forma === "PORCENTAJE"
      ? `${Number(data.ajusteValor).toFixed(0)}%`
      : formatearMoneda(data.ajusteValor))
    : "-";
  const montoFmt = `${monto >= 0 ? "+" : "-"}${formatearMoneda(Math.abs(monto))}`;
  document.getElementById("cvEmitirAjusteTipo").textContent = tipo || "-";
  document.getElementById("cvEmitirAjusteForma").textContent = forma || "-";
  document.getElementById("cvEmitirAjusteValor").textContent = valor;
  document.getElementById("cvEmitirAjusteMonto").textContent = montoFmt;
  block.classList.remove("d-none");
}

function renderEmitirDetalleTabla(detalles) {
  const tbody = document.getElementById("cvEmitirDetalleBody");
  if (!tbody) return;
  if (!detalles.length) {
    tbody.innerHTML = '<tr><td colspan="4" class="text-center text-muted py-3">Sin detalles</td></tr>';
    return;
  }
  tbody.innerHTML = detalles.map(d => {
    const codigo = (d.productoCodigoInventario || d.codigoInventario || d.productoCodigo || "").toString().trim();
    const nombre = (d.productoNombre || d.productoId || "-").toString().trim();
    const etiqueta = codigo ? `${codigo} - ${nombre || "-"}` : (nombre || "-");
    return `
      <tr>
        <td>${esc(etiqueta)}</td>
        <td class="text-center">${d.cantidad || 0}</td>
        <td class="text-end">${formatearMoneda(d.precioUnitario)}</td>
        <td class="text-end">${formatearMoneda(d.total)}</td>
      </tr>
    `;
  }).join("");
}

function setEmitirValor(id, valor) {
  const el = document.getElementById(id);
  if (!el) return;
  const safe = valor == null ? "" : valor;
  if (el.tagName === "INPUT" || el.tagName === "TEXTAREA") {
    el.value = safe;
  } else {
    el.textContent = safe;
  }
}

async function cvReenviarSunat(id) {
  if (!id) return;
  const ok = await uiConfirm({
    title: "Reenviar a SUNAT",
    message: "Se reenviará el comprobante a SUNAT. ¿Deseas continuar?",
    confirmText: "Reenviar",
    cancelText: "Cancelar",
    variant: "warning"
  });
  if (!ok) return;
  try {
    const resp = await window.http.post(`/api/comprobantes/${id}/enviar-sunat`);
    const estado = resp?.data?.sunatEstado || "";
    const mensaje = resp?.data?.sunatMensaje || "";
    const label = estado ? `SUNAT ${sunatLabel(estado)}` : "SUNAT enviado";
    toastSuccess(mensaje ? `${label}: ${mensaje}` : label);
    cargarComprobantes();
  } catch (e) {
    console.error("Error reenviando a SUNAT", e?.response || e);
    toastError(e?.response?.data?.message || "No se pudo reenviar a SUNAT");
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
  const normalized = normalizarEstado(estado);
  if (ESTADOS_POSITIVOS.has(normalized)) return "aprobados";
  if (ESTADOS_NEGATIVOS.has(normalized)) return "cancelados";
  if (ESTADOS_PROCESO.has(normalized)) return "pendientes";
  return "pendientes";
}

function estadoLabel(estado) {
  const normalized = normalizarEstado(estado);
  if (!normalized) return "-";
  if (ESTADO_LABELS[normalized]) return ESTADO_LABELS[normalized];
  return humanizarEstado(normalized);
}

function estadoClase(estado) {
  const normalized = normalizarEstado(estado);
  if (ESTADOS_POSITIVOS.has(normalized)) return "npn-listado-estado--success";
  if (ESTADOS_PROCESO.has(normalized)) return "npn-listado-estado--warning";
  if (ESTADOS_NEGATIVOS.has(normalized)) return "npn-listado-estado--danger";
  return "";
}

function sunatLabel(estado) {
  const normalized = normalizarEstado(estado);
  if (!normalized) return EMPTY_VALUE;
  if (SUNAT_LABELS[normalized]) return SUNAT_LABELS[normalized];
  return humanizarEstado(normalized);
}

function sunatClase(estado) {
  const normalized = normalizarEstado(estado);
  if (normalized === "ACEPTADA") return "npn-listado-estado--success";
  if (normalized === "PENDIENTE") return "npn-listado-estado--warning";
  if (normalized === "RECHAZADA") return "npn-listado-estado--danger";
  return "";
}

function normalizarEstado(estado) {
  if (!estado) return "";
  return String(estado)
    .trim()
    .toUpperCase()
    .replace(/[\s-]+/g, "_");
}

function humanizarEstado(estado) {
  return estado
    .toLowerCase()
    .replace(/_/g, " ")
    .replace(/\b\w/g, (match) => match.toUpperCase());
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

function formatearFechaInput(valor) {
  if (!valor) return "";
  const d = parseFecha(valor);
  if (!d || Number.isNaN(d.getTime())) return String(valor);
  return d.toISOString().substring(0, 10);
}

function formatearMoneda(valor) {
  const num = Number(valor || 0);
  return `S/ ${num.toFixed(2)}`;
}

function esEnvioSunatReciente(fechaEnvio) {
  if (!fechaEnvio) return false;
  const fecha = new Date(fechaEnvio);
  if (Number.isNaN(fecha.getTime())) return false;
  return Date.now() - fecha.getTime() < SUNAT_REENVIO_COOLDOWN_MS;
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

function parseFecha(valor) {
  if (!valor) return null;
  if (typeof valor === "string" && /^\d{2}\/\d{2}\/\d{4}/.test(valor)) {
    const [fecha, hora] = valor.split(" ");
    const [dd, mm, yyyy] = fecha.split("/");
    const time = hora || "00:00:00";
    return new Date(`${yyyy}-${mm}-${dd}T${time}`);
  }
  return new Date(valor);
}

let emitirModalInstance;
let emitirContext = null;
let guiaModalInstance;
let guiaContext = null;
let bajaModalInstance;
let bajaContext = null;
let sunatModalInstance;
let sunatContext = null;

function ensureSunatModal() {
  if (document.getElementById("sunatModal")) {
    sunatModalInstance = bootstrap.Modal.getOrCreateInstance(document.getElementById("sunatModal"));
    return;
  }
  const modalHtml = `
    <div class="modal fade" id="sunatModal" tabindex="-1" aria-hidden="true">
      <div class="modal-dialog modal-lg modal-dialog-scrollable">
        <div class="modal-content">
          <div class="modal-header">
            <h5 class="modal-title">SUNAT <span class="text-muted" id="sunatModalNumero"></span></h5>
            <button type="button" class="btn-close" data-bs-dismiss="modal" aria-label="Cerrar"></button>
          </div>
          <div class="modal-body">
            <div id="sunatModalLoader" class="text-center text-muted py-4">Cargando...</div>
            <div id="sunatModalError" class="text-center text-danger small d-none"></div>
            <div id="sunatModalContent" class="d-none">
              <div class="grid grid-cols-1 md:grid-cols-2 gap-4">
                <div class="rounded-2xl border border-slate-200 bg-white p-4 shadow-sm">
                  <div class="text-xs uppercase tracking-widest text-slate-500">Estado SUNAT</div>
                  <div class="mt-3 space-y-3 text-sm">
                    <div class="flex items-center justify-between gap-3">
                      <span class="text-slate-500">Estado</span>
                      <span id="sunatEstadoValue" class="text-slate-900 font-semibold">${EMPTY_VALUE}</span>
                    </div>
                    <div>
                      <div class="text-xs text-slate-500">Mensaje</div>
                      <div id="sunatMensajeValue" class="mt-1 text-slate-900 break-words">${EMPTY_VALUE}</div>
                    </div>
                  </div>
                </div>
                <div class="rounded-2xl border border-slate-200 bg-white p-4 shadow-sm">
                  <div class="text-xs uppercase tracking-widest text-slate-500">Envio</div>
                  <div class="mt-3 space-y-3 text-sm">
                    <div class="flex items-center justify-between gap-3">
                      <span class="text-slate-500">Fecha envio</span>
                      <span id="sunatFechaEnvioValue" class="text-slate-900 font-semibold">${EMPTY_VALUE}</span>
                    </div>
                    <div class="flex items-center justify-between gap-3">
                      <span class="text-slate-500">Fecha respuesta</span>
                      <span id="sunatFechaRespuestaValue" class="text-slate-900 font-semibold">${EMPTY_VALUE}</span>
                    </div>
                  </div>
                </div>
                <div class="rounded-2xl border border-slate-200 bg-white p-4 shadow-sm md:col-span-2">
                  <div class="text-xs uppercase tracking-widest text-slate-500">Identificadores</div>
                  <div class="mt-3 space-y-3 text-sm">
                    <div class="flex items-start justify-between gap-3">
                      <div class="flex-1">
                        <div class="text-xs text-slate-500">Hash</div>
                        <div id="sunatHashValue" class="mt-1 text-slate-900 font-mono break-all">${EMPTY_VALUE}</div>
                      </div>
                      <button type="button" class="btn btn-sm btn-outline-secondary" id="sunatHashCopyBtn" title="Copiar hash">
                        <i class="bi bi-clipboard"></i>
                      </button>
                    </div>
                    <div class="flex items-start justify-between gap-3">
                      <div class="flex-1">
                        <div class="text-xs text-slate-500">Ticket</div>
                        <div id="sunatTicketValue" class="mt-1 text-slate-900 font-mono break-all">${EMPTY_VALUE}</div>
                      </div>
                      <button type="button" class="btn btn-sm btn-outline-secondary" id="sunatTicketCopyBtn" title="Copiar ticket">
                        <i class="bi bi-clipboard"></i>
                      </button>
                    </div>
                  </div>
                </div>
              </div>
            </div>
          </div>
        </div>
      </div>
    </div>
  `;
  document.body.insertAdjacentHTML("beforeend", modalHtml);
  sunatModalInstance = bootstrap.Modal.getOrCreateInstance(document.getElementById("sunatModal"));
  document.getElementById("sunatHashCopyBtn")?.addEventListener("click", () => copiarSunatValor("sunatHashCopyBtn"));
  document.getElementById("sunatTicketCopyBtn")?.addEventListener("click", () => copiarSunatValor("sunatTicketCopyBtn"));
}

function resetSunatModal() {
  const numeroEl = document.getElementById("sunatModalNumero");
  if (numeroEl) {
    const numero = sunatContext?.numero ? sunatContext.numero : (sunatContext?.id ? `#${sunatContext.id}` : "");
    numeroEl.textContent = numero ? `(${numero})` : "";
  }
  const loader = document.getElementById("sunatModalLoader");
  const errorEl = document.getElementById("sunatModalError");
  const content = document.getElementById("sunatModalContent");
  if (loader) loader.classList.remove("d-none");
  if (errorEl) {
    errorEl.classList.add("d-none");
    errorEl.textContent = "";
  }
  if (content) content.classList.add("d-none");
  setSunatEstado(null);
  setSunatText("sunatMensajeValue", null);
  setSunatText("sunatFechaEnvioValue", null);
  setSunatText("sunatFechaRespuestaValue", null);
  setSunatText("sunatHashValue", null);
  setSunatText("sunatTicketValue", null);
  setSunatCopy("sunatHashCopyBtn", null);
  setSunatCopy("sunatTicketCopyBtn", null);
}

function renderSunatModal(data) {
  const loader = document.getElementById("sunatModalLoader");
  const errorEl = document.getElementById("sunatModalError");
  const content = document.getElementById("sunatModalContent");
  if (loader) loader.classList.add("d-none");
  if (errorEl) {
    errorEl.classList.add("d-none");
    errorEl.textContent = "";
  }
  if (content) content.classList.remove("d-none");
  setSunatEstado(data?.sunatEstado);
  setSunatText("sunatMensajeValue", data?.sunatMensaje);
  setSunatText("sunatFechaEnvioValue", formatSunatDate(data?.fechaEnvioSunat));
  setSunatText("sunatFechaRespuestaValue", formatSunatDate(data?.fechaRespuestaSunat));
  setSunatText("sunatHashValue", data?.sunatHash);
  setSunatText("sunatTicketValue", data?.sunatTicket);
  setSunatCopy("sunatHashCopyBtn", data?.sunatHash);
  setSunatCopy("sunatTicketCopyBtn", data?.sunatTicket);
}

function renderSunatError(msg) {
  const loader = document.getElementById("sunatModalLoader");
  const errorEl = document.getElementById("sunatModalError");
  const content = document.getElementById("sunatModalContent");
  if (loader) loader.classList.add("d-none");
  if (content) content.classList.add("d-none");
  if (errorEl) {
    errorEl.textContent = msg || "No se pudo cargar la informacion SUNAT";
    errorEl.classList.remove("d-none");
  }
}

function setSunatText(id, value) {
  const el = document.getElementById(id);
  if (!el) return;
  el.textContent = formatSunatValue(value);
}

function setSunatEstado(estado) {
  const el = document.getElementById("sunatEstadoValue");
  if (!el) return;
  const label = sunatLabel(estado);
  if (!estado) {
    el.className = "text-slate-400 font-semibold";
    el.textContent = EMPTY_VALUE;
    return;
  }
  const clase = sunatClase(estado);
  el.className = `npn-listado-estado ${clase}`;
  el.textContent = label;
}

function setSunatCopy(btnId, value) {
  const btn = document.getElementById(btnId);
  if (!btn) return;
  const texto = value != null && String(value).trim() !== "" ? String(value) : "";
  btn.dataset.copy = texto;
  if (texto) {
    btn.removeAttribute("disabled");
  } else {
    btn.setAttribute("disabled", "disabled");
  }
}

async function copiarSunatValor(btnId) {
  const btn = document.getElementById(btnId);
  const texto = btn?.dataset?.copy || "";
  if (!texto) {
    toastError("No hay valor para copiar");
    return;
  }
  try {
    if (navigator.clipboard && window.isSecureContext) {
      await navigator.clipboard.writeText(texto);
    } else {
      const input = document.createElement("textarea");
      input.value = texto;
      input.setAttribute("readonly", "");
      input.style.position = "absolute";
      input.style.left = "-9999px";
      document.body.appendChild(input);
      input.select();
      document.execCommand("copy");
      document.body.removeChild(input);
    }
    toastSuccess("Copiado");
  } catch (e) {
    console.error("Error copiando SUNAT", e);
    toastError("No se pudo copiar");
  }
}

function formatSunatValue(value) {
  if (value == null) return EMPTY_VALUE;
  const texto = String(value);
  return texto.trim() ? texto : EMPTY_VALUE;
}

function formatSunatDate(value) {
  if (!value) return EMPTY_VALUE;
  const formatted = formatearFechaHora(value);
  if (!formatted || formatted === "-" || formatted === EMPTY_VALUE) return EMPTY_VALUE;
  return formatted;
}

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
