const GR_PAGE_SIZE = 24;
const GR_SCROLL_MARGIN = 240;
const SUNAT_ESTADOS_FINALES = ["ACEPTADO", "RECHAZADO", "OBSERVADO", "ERROR"];
const SUNAT_ESTADOS_ERROR = ["RECHAZADO", "OBSERVADO", "ERROR"];

let grSunatModalInstance = null;
let grSunatContext = null;

const grListState = {
  estado: "REGISTRADA",
  filtro: "",
  data: [],
  filtered: [],
  offset: 0,
  hasMore: false,
  loading: false,
  observer: null,
  requestId: 0,
  debounceTimer: null
};

document.addEventListener("DOMContentLoaded", () => {
  bindFiltros();
  bindSunatModal();
  activarEstado("REGISTRADA");
});

function bindFiltros() {
  document.querySelectorAll("#grEstadoButtons [data-estado]").forEach(btn => {
    btn.addEventListener("click", () => activarEstado(btn.dataset.estado));
  });

  const buscarInput = document.getElementById("grBuscarInput");
  buscarInput?.addEventListener("input", () => {
    if (grListState.debounceTimer) clearTimeout(grListState.debounceTimer);
    grListState.debounceTimer = setTimeout(() => {
      grListState.filtro = getValue("grBuscarInput");
      aplicarFiltro();
    }, 300);
  });

  document.getElementById("grLimpiarBtn")?.addEventListener("click", () => {
    setValue("grBuscarInput", "");
    grListState.filtro = "";
    aplicarFiltro();
  });
}

function bindSunatModal() {
  document.getElementById("grSunatXmlDownloadBtn")?.addEventListener("click", (e) => descargarSunatArchivo("xml", e.currentTarget));
  document.getElementById("grSunatZipDownloadBtn")?.addEventListener("click", (e) => descargarSunatArchivo("zip", e.currentTarget));
  document.getElementById("grSunatCdrDownloadBtn")?.addEventListener("click", (e) => descargarSunatArchivo("cdr", e.currentTarget));
}

function activarEstado(estado) {
  grListState.estado = estado;
  document.querySelectorAll("#grEstadoButtons [data-estado]").forEach(btn => {
    btn.classList.toggle("active", btn.dataset.estado === estado);
  });
  cargarGuias();
}

async function cargarGuias() {
  const estadoEl = document.getElementById("grListadoEstado");
  const cards = document.getElementById("grListadoCards");
  if (!cards) return;
  limpiarAlerta();
  grListState.loading = true;
  const requestId = ++grListState.requestId;
  if (estadoEl) estadoEl.textContent = `Cargando guías ${estadoTexto(grListState.estado)}...`;
  cards.innerHTML = renderSkeletonCards(6) + renderSentinel();
  setupObserver();
  try {
    const resp = await window.http.get(`/api/guias-remision?estado=${grListState.estado}`);
    if (requestId !== grListState.requestId) return;
    grListState.data = Array.isArray(resp.data) ? resp.data : [];
    aplicarFiltro();
    if (estadoEl) {
      estadoEl.textContent = grListState.filtered.length
        ? ""
        : `Sin guías ${estadoTexto(grListState.estado)}.`;
    }
  } catch (e) {
    console.error("Error cargando guías", e?.response || e);
    if (estadoEl) {
      estadoEl.textContent = e?.response?.data?.message || "No se pudieron cargar las guías";
    }
    cards.innerHTML = `<div class="npn-listado-card npn-listado-card--empty text-danger text-center">Error al cargar</div>${renderSentinel()}`;
  } finally {
    if (requestId === grListState.requestId) {
      grListState.loading = false;
    }
  }
}

function aplicarFiltro() {
  grListState.filtered = filtrarListado(grListState.data);
  grListState.offset = 0;
  grListState.hasMore = grListState.filtered.length > 0;
  renderListado(false);
  actualizarResumen();
  maybeAutoLoadMore();
}

function renderListado(append) {
  const cards = document.getElementById("grListadoCards");
  if (!cards) return;
  const sentinel = cards.querySelector("#grListadoSentinel");
  if (!append) {
    cards.innerHTML = "";
  } else {
    cards.querySelectorAll(".gr-skeleton-card").forEach(el => el.remove());
  }

  const slice = grListState.filtered.slice(grListState.offset, grListState.offset + GR_PAGE_SIZE);
  if (!slice.length && !append) {
    cards.innerHTML = `<div class="npn-listado-card npn-listado-card--empty text-muted text-center">Sin resultados</div>${renderSentinel()}`;
    setupObserver();
    grListState.hasMore = false;
    return;
  }

  if (slice.length) {
    const html = slice.map(renderCard).join("");
    if (append && sentinel) {
      sentinel.insertAdjacentHTML("beforebegin", html);
    } else {
      cards.innerHTML = html + renderSentinel();
    }
    grListState.offset += slice.length;
    grListState.hasMore = grListState.offset < grListState.filtered.length;
  }

  if (!cards.querySelector("#grListadoSentinel")) {
    cards.insertAdjacentHTML("beforeend", renderSentinel());
  }
  setupObserver();
}

function renderCard(item) {
  const numero = item.numeroDisplay || item.numero || "Pendiente";
  const estado = (item.estado || "").toUpperCase();
  const estadoClass = estadoBadgeClass(estado);
  const estadoLabel = estadoTextoLabel(estado);
  const fecha = formatearFecha(item.fechaInicioTraslado);
  const cliente = item.clienteNombre || "-";
  const documento = item.clienteDocumento || "-";
  const origen = construirOrigen(item);
  const modalidad = item.modalidadTraslado || "-";
  const motivo = item.motivoTraslado || "-";
  const acciones = construirAcciones(item);

  return `
    <article class="npn-listado-card" data-guia-id="${item.id}">
      <div class="npn-listado-card-header">
        <div>
          <div class="npn-listado-title">${esc(numero)}</div>
          <div class="npn-listado-status ${estadoClass}">${esc(estadoLabel)}</div>
        </div>
        <div class="npn-listado-total">${esc(fecha)}</div>
      </div>
      <div class="npn-listado-card-body">
        <div class="npn-listado-field">
          <span class="npn-listado-field-label">Cliente</span>
          <span class="npn-listado-field-value">${esc(cliente)}</span>
        </div>
        <div class="npn-listado-field">
          <span class="npn-listado-field-label">Documento</span>
          <span class="npn-listado-field-value">${esc(documento)}</span>
        </div>
        <div class="npn-listado-field">
          <span class="npn-listado-field-label">Motivo</span>
          <span class="npn-listado-field-value">${esc(motivo)}</span>
        </div>
        <div class="npn-listado-field">
          <span class="npn-listado-field-label">Modalidad</span>
          <span class="npn-listado-field-value">${esc(modalidad)}</span>
        </div>
        <div class="npn-listado-field">
          <span class="npn-listado-field-label">Origen</span>
          <span class="npn-listado-field-value">${esc(origen)}</span>
        </div>
      </div>
      ${acciones}
    </article>
  `;
}

function construirOrigen(item) {
  const origenParts = [item.origenDescripcion, item.origenNumero, item.origenTipo].filter(Boolean);
  return origenParts.length ? origenParts.join(" ") : "-";
}

function construirAcciones(item) {
  const estado = normalizarEstado(item.estado);
  const sunatEstado = normalizarEstado(item.sunatEstado || "PENDIENTE");
  const acciones = [];
  const esEmitida = ["EMITIDA", "APROBADA"].includes(estado);
  const tieneInfoSunat = tieneEvidenciaSunat(item);
  const mostrarEnviarSunat = esEmitida && sunatEstado === "PENDIENTE";
  const mostrarReenviar = esEmitida && SUNAT_ESTADOS_ERROR.includes(sunatEstado);
  let mostrarSunat = false;
  if (SUNAT_ESTADOS_FINALES.includes(sunatEstado) || sunatEstado === "ENVIADO") {
    mostrarSunat = true;
  } else if (["ANULADA", "REGISTRADA"].includes(estado) && tieneInfoSunat) {
    mostrarSunat = true;
  }

  if (estado === "REGISTRADA") {
    acciones.push(`
      <button class="btn btn-sm btn-outline-primary" onclick="editarGuia(${item.id})" title="Editar">
        <i class="bi bi-pencil"></i>
      </button>
    `);
    acciones.push(`
      <button class="btn btn-sm btn-success" onclick="emitirGuia(${item.id})" title="Emitir">
        <i class="bi bi-check2-circle"></i>
      </button>
    `);
    acciones.push(`
      <button class="btn btn-sm btn-outline-danger" onclick="anularGuia(${item.id})" title="Anular">
        <i class="bi bi-x-circle"></i>
      </button>
    `);
  } else if (esEmitida) {
    acciones.push(`
      <button class="btn btn-sm btn-outline-secondary" onclick="verGuia(${item.id})" title="Ver">
        <i class="bi bi-eye"></i>
      </button>
    `);
    acciones.push(`
      <button class="btn btn-sm btn-outline-danger" onclick="anularGuia(${item.id})" title="Anular">
        <i class="bi bi-x-circle"></i>
      </button>
    `);
    acciones.push(`
      <button class="btn btn-sm btn-outline-info" onclick="imprimirGuia(${item.id})" title="PDF">
        <i class="bi bi-file-earmark-pdf"></i>
      </button>
    `);
  } else {
    acciones.push(`
      <button class="btn btn-sm btn-outline-secondary" onclick="verGuia(${item.id})" title="Ver">
        <i class="bi bi-eye"></i>
      </button>
    `);
  }

  if (mostrarEnviarSunat) {
    acciones.push(`
      <button class="btn btn-sm btn-primary" id="grEnviarSunatBtn-${item.id}" onclick="enviarSunat(${item.id}, false)" title="Enviar a SUNAT">
        <i class="bi bi-cloud-arrow-up"></i> Enviar SUNAT
      </button>
    `);
  }

  if (mostrarSunat) {
    acciones.push(`
      <button class="btn btn-sm btn-outline-dark" onclick="verSunat(${item.id})" title="SUNAT">SUNAT</button>
    `);
  }

  if (mostrarReenviar) {
    acciones.push(`
      <button class="btn btn-sm btn-outline-primary" id="grReenviarSunatBtn-${item.id}" onclick="enviarSunat(${item.id}, true)" title="Reenviar a SUNAT">
        <i class="bi bi-arrow-repeat"></i>
      </button>
    `);
  }

  return `
    <div class="npn-acciones">
      <div class="npn-acciones-row">${acciones.join("")}</div>
    </div>
  `;
}

function renderSkeletonCards(count) {
  return Array.from({ length: count }).map(() => `
    <div class="npn-listado-card npn-listado-card--skeleton gr-skeleton-card">
      <div class="placeholder-glow">
        <div class="placeholder col-7 mb-2"></div>
        <div class="placeholder col-4 mb-2"></div>
        <div class="placeholder col-10"></div>
      </div>
    </div>
  `).join("");
}

function renderSentinel() {
  return '<div id="grListadoSentinel" class="gr-listado-sentinel"></div>';
}

function setupObserver() {
  const cards = document.getElementById("grListadoCards");
  const sentinel = document.getElementById("grListadoSentinel");
  if (!cards || !sentinel) return;
  if (grListState.observer) grListState.observer.disconnect();
  grListState.observer = new IntersectionObserver(entries => {
    if (entries.some(entry => entry.isIntersecting)) {
      cargarMas();
    }
  }, {
    root: cards,
    rootMargin: `${GR_SCROLL_MARGIN}px`
  });
  grListState.observer.observe(sentinel);
}

function cargarMas() {
  if (grListState.loading || !grListState.hasMore) return;
  grListState.loading = true;
  const cards = document.getElementById("grListadoCards");
  const sentinel = document.getElementById("grListadoSentinel");
  if (cards && sentinel) {
    sentinel.insertAdjacentHTML("beforebegin", renderSkeletonCards(2));
  }
  setTimeout(() => {
    renderListado(true);
    actualizarResumen();
    grListState.loading = false;
    maybeAutoLoadMore();
  }, 200);
}

function maybeAutoLoadMore() {
  const cards = document.getElementById("grListadoCards");
  if (!cards || !grListState.hasMore || grListState.loading) return;
  if (cards.scrollHeight <= cards.clientHeight + 8) {
    cargarMas();
  }
}

function actualizarResumen() {
  const resumenEl = document.getElementById("grListadoResumen");
  if (!resumenEl) return;
  const total = grListState.filtered.length;
  const loaded = Math.min(grListState.offset, total);
  resumenEl.textContent = `Mostrando ${loaded} guías de ${total}`;
}

function filtrarListado(lista) {
  const filtro = normalizarTexto(grListState.filtro || getValue("grBuscarInput"));
  if (!filtro) return lista;
  return lista.filter(item => normalizarTexto(textoBusqueda(item)).includes(filtro));
}

function textoBusqueda(item) {
  return [
    item.numeroDisplay || item.numero,
    item.clienteNombre,
    item.clienteDocumento,
    item.fechaInicioTraslado,
    item.motivoTraslado,
    item.modalidadTraslado,
    item.origenDescripcion,
    item.origenNumero,
    item.origenTipo
  ].filter(Boolean).join(" ");
}

function editarGuia(id) {
  window.location.href = `/guia-remision/nueva?id=${id}`;
}

function verGuia(id) {
  window.location.href = `/guia-remision/nueva?id=${id}`;
}

function verSunat(id) {
  const item = obtenerGuiaPorId(id);
  if (!item) {
    toastError("No se encontro informacion SUNAT para la guia");
    return;
  }
  grSunatContext = item;
  ensureSunatModal();
  resetSunatModal(item);
  renderSunatModal(item);
  grSunatModalInstance?.show();
}

async function enviarSunat(id, reenviar) {
  const item = obtenerGuiaPorId(id);
  if (!item) {
    toastError("No se encontro la guia para enviar a SUNAT");
    return;
  }
  if (reenviar) {
    const ok = await uiConfirm({
      title: "Reenviar a SUNAT",
      message: "Se reenviara la guia a SUNAT. ¿Deseas continuar?",
      confirmText: "Reenviar",
      cancelText: "Cancelar",
      variant: "warning"
    });
    if (!ok) return;
  }
  limpiarAlerta();
  const btnId = reenviar ? `grReenviarSunatBtn-${id}` : `grEnviarSunatBtn-${id}`;
  const btn = document.getElementById(btnId);
  const originalHtml = btn?.innerHTML || "";
  if (btn) {
    btn.disabled = true;
    btn.innerHTML = '<span class="spinner-border spinner-border-sm me-1"></span>Enviando';
  }
  setRowLoading(id, true);
  try {
    const resp = await window.http.post(`/api/guias-remision/${id}/enviar-sunat?reenviar=${reenviar ? "true" : "false"}`);
    const estado = normalizarEstado(resp?.data?.sunatEstado);
    const mensaje = resp?.data?.sunatMensaje || "";
    const numero = resp?.data?.numero || item.numeroDisplay || item.numero || construirNumero(item.serie, item.correlativo);
    if (estado === "ACEPTADO") {
      toastSuccess(`SUNAT acepto la guia ${numero || ""}`.trim());
    } else if (SUNAT_ESTADOS_ERROR.includes(estado)) {
      toastError(mensaje ? `SUNAT ${sunatLabel(estado)}: ${mensaje}` : `SUNAT ${sunatLabel(estado)}`);
    } else {
      toastSuccess(mensaje ? `SUNAT ${sunatLabel(estado)}: ${mensaje}` : `SUNAT ${sunatLabel(estado)}`);
    }
    cargarGuias();
  } catch (e) {
    console.error("Error enviando a SUNAT", e?.response || e);
    const msg = e?.response?.data?.message || "No se pudo enviar a SUNAT";
    mostrarAlerta(msg);
    toastError(msg);
  } finally {
    setRowLoading(id, false);
    if (btn) {
      btn.disabled = false;
      btn.innerHTML = originalHtml || "Enviar SUNAT";
    }
  }
}

async function emitirGuia(id) {
  const ok = await uiConfirm({
    title: "Emitir guía",
    message: "¿Emitir esta guía de remisión?",
    confirmText: "Emitir",
    cancelText: "Cancelar",
    variant: "warning"
  });
  if (!ok) return;
  limpiarAlerta();
  try {
    await window.http.post(`/api/guias-remision/${id}/emitir`);
    toastSuccess("Guía emitida correctamente");
    cargarGuias();
  } catch (e) {
    console.error("Error emitiendo guía", e?.response || e);
    const msg = e?.response?.data?.message || "No se pudo emitir la guía";
    mostrarAlerta(msg);
    toastError(msg);
  }
}

async function anularGuia(id) {
  const ok = await uiConfirm({
    title: "Anular guía",
    message: "¿Anular esta guía de remisión?",
    confirmText: "Anular",
    cancelText: "Cancelar",
    variant: "danger"
  });
  if (!ok) return;
  limpiarAlerta();
  try {
    await window.http.post(`/api/guias-remision/${id}/anular`);
    toastSuccess("Guía anulada correctamente");
    cargarGuias();
  } catch (e) {
    console.error("Error anulando guía", e?.response || e);
    const msg = e?.response?.data?.message || "No se pudo anular la guía";
    mostrarAlerta(msg);
    toastError(msg);
  }
}

function imprimirGuia(id) {
  limpiarAlerta();
  mostrarAlerta("PDF no disponible para la guía. Si necesitas la impresión, consulta al administrador.");
}

function estadoTexto(estado) {
  if (estado === "REGISTRADA") return "pendientes";
  if (estado === "EMITIDA") return "emitidas";
  if (estado === "ANULADA") return "anuladas";
  return "guías";
}

function estadoTextoLabel(estado) {
  if (estado === "REGISTRADA") return "Pendiente";
  if (estado === "EMITIDA") return "Emitida";
  if (estado === "ANULADA") return "Anulada";
  return estado ? estado.toLowerCase() : "-";
}

function estadoBadgeClass(estado) {
  if (estado === "EMITIDA" || estado === "CONFIRMADA") return "npn-listado-estado--success";
  if (estado === "ANULADA" || estado === "CANCELADA") return "npn-listado-estado--danger";
  return "npn-listado-estado--warning";
}

function formatearFecha(valor) {
  if (window.DateUtils?.formatDateTime) {
    const formatted = window.DateUtils.formatDateTime(valor);
    return formatted || "-";
  }
  if (!valor) return "-";
  return String(valor);
}

function formatSunatDate(valor) {
  if (!valor) return "-";
  if (window.DateUtils?.formatDateTime) {
    const formatted = window.DateUtils.formatDateTime(valor);
    return formatted || "-";
  }
  return String(valor);
}

function construirNumero(serie, correlativo) {
  if (!serie || correlativo == null) return "";
  return `${serie}-${String(correlativo).padStart(8, "0")}`;
}

function normalizarEstado(valor) {
  return String(valor || "").trim().toUpperCase();
}

function sunatLabel(estado) {
  const labels = {
    PENDIENTE: "PENDIENTE",
    ENVIADO: "ENVIADO",
    ACEPTADO: "ACEPTADO",
    OBSERVADO: "OBSERVADO",
    RECHAZADO: "RECHAZADO",
    ERROR: "ERROR"
  };
  return labels[estado] || (estado ? estado : "-");
}

function sunatClase(estado) {
  if (estado === "ACEPTADO") return "npn-listado-estado--success";
  if (estado === "RECHAZADO" || estado === "ERROR") return "npn-listado-estado--danger";
  return "npn-listado-estado--warning";
}

function tieneEvidenciaSunat(item) {
  return Boolean(
    item?.sunatXmlPath
      || item?.sunatZipPath
      || item?.sunatCdrPath
      || item?.sunatFechaEnvio
      || item?.sunatFechaRespuesta
      || item?.sunatMensaje
  );
}

function obtenerGuiaPorId(id) {
  if (!id) return null;
  return grListState.data.find(item => item.id === id)
    || grListState.filtered.find(item => item.id === id)
    || null;
}

function setRowLoading(id, loading) {
  const card = document.querySelector(`[data-guia-id="${id}"]`);
  if (!card) return;
  card.querySelectorAll("button").forEach(btn => {
    btn.disabled = loading;
  });
}

function ensureSunatModal() {
  const modalEl = document.getElementById("grSunatModal");
  if (!modalEl || !window.bootstrap?.Modal) return null;
  grSunatModalInstance = bootstrap.Modal.getOrCreateInstance(modalEl);
  return grSunatModalInstance;
}

function resetSunatModal(item) {
  const numero = item?.numeroDisplay || item?.numero || construirNumero(item?.serie, item?.correlativo);
  setText("grSunatModalNumero", numero ? `(${numero})` : (item?.id ? `(#${item.id})` : ""));
  const loader = document.getElementById("grSunatModalLoader");
  const errorEl = document.getElementById("grSunatModalError");
  const content = document.getElementById("grSunatModalContent");
  if (loader) loader.classList.remove("d-none");
  if (errorEl) {
    errorEl.textContent = "";
    errorEl.classList.add("d-none");
  }
  if (content) content.classList.add("d-none");
}

function renderSunatModal(item) {
  const loader = document.getElementById("grSunatModalLoader");
  const errorEl = document.getElementById("grSunatModalError");
  const content = document.getElementById("grSunatModalContent");
  if (loader) loader.classList.add("d-none");
  if (errorEl) {
    errorEl.textContent = "";
    errorEl.classList.add("d-none");
  }
  if (content) content.classList.remove("d-none");

  const numero = item?.numeroDisplay || item?.numero || construirNumero(item?.serie, item?.correlativo);
  setSunatText("grSunatNumeroValue", numero);
  setSunatText("grSunatSerieValue", item?.serie);
  setSunatText("grSunatCorrelativoValue", item?.correlativo != null ? String(item.correlativo).padStart(8, "0") : null);
  setSunatEstadoValue(item?.sunatEstado);
  setSunatText("grSunatMensajeValue", item?.sunatMensaje);
  setSunatText("grSunatTicketValue", item?.sunatTicket);
  setSunatText("grSunatHashValue", item?.sunatHash);
  setSunatText("grSunatFechaEnvioValue", formatSunatDate(item?.sunatFechaEnvio));
  setSunatText("grSunatFechaRespuestaValue", formatSunatDate(item?.sunatFechaRespuesta));
  setSunatText("grSunatXmlPathValue", item?.sunatXmlPath);
  setSunatText("grSunatZipPathValue", item?.sunatZipPath);
  setSunatText("grSunatCdrNombreValue", item?.sunatCdrNombre);
  setSunatText("grSunatCdrPathValue", item?.sunatCdrPath);

  toggleCdrRow("grSunatCdrCodigoRow", "grSunatCdrCodigoValue", item?.cdrCodigo);
  toggleCdrRow("grSunatCdrDescripcionRow", "grSunatCdrDescripcionValue", item?.cdrDescripcion);

  toggleDownloadButton("grSunatXmlDownloadBtn", Boolean(item?.sunatXmlPath));
  toggleDownloadButton("grSunatZipDownloadBtn", Boolean(item?.sunatZipPath));
  toggleDownloadButton("grSunatCdrDownloadBtn", Boolean(item?.sunatCdrPath || item?.sunatCdrNombre));
}

function setSunatText(id, value) {
  const el = document.getElementById(id);
  if (!el) return;
  el.textContent = value == null || String(value).trim() === "" ? "-" : String(value);
}

function setSunatEstadoValue(value) {
  const el = document.getElementById("grSunatEstadoValue");
  if (!el) return;
  const estado = normalizarEstado(value);
  if (!estado) {
    el.className = "text-muted fw-semibold";
    el.textContent = "-";
    return;
  }
  el.className = `npn-listado-estado ${sunatClase(estado)}`;
  el.textContent = sunatLabel(estado);
}

function toggleCdrRow(rowId, valueId, value) {
  const row = document.getElementById(rowId);
  const hasValue = value != null && String(value).trim() !== "";
  if (row) row.classList.toggle("d-none", !hasValue);
  setSunatText(valueId, value);
}

function toggleDownloadButton(btnId, enabled) {
  const btn = document.getElementById(btnId);
  if (!btn) return;
  btn.disabled = !enabled;
}

async function descargarSunatArchivo(tipo, btn) {
  if (!grSunatContext?.id) return;
  const rutas = {
    xml: "signed-xml",
    zip: "zip",
    cdr: "cdr"
  };
  const endpoint = rutas[tipo];
  if (!endpoint) return;
  const originalHtml = btn?.innerHTML || "";
  if (btn) {
    btn.disabled = true;
    btn.innerHTML = '<span class="spinner-border spinner-border-sm me-1"></span>Descargando';
  }
  try {
    const resp = await window.http.get(`/api/guias-remision/${grSunatContext.id}/sunat-evidence/${endpoint}`, {
      responseType: "blob"
    });
    const contentType = tipo === "xml" ? "application/xml" : "application/zip";
    const blob = new Blob([resp.data], { type: contentType });
    const url = URL.createObjectURL(blob);
    const link = document.createElement("a");
    const fallbackName = resolveSunatFileName(tipo, grSunatContext);
    link.href = url;
    link.download = resolveFileName(resp.headers, fallbackName);
    document.body.appendChild(link);
    link.click();
    link.remove();
    URL.revokeObjectURL(url);
  } catch (e) {
    console.error("Error descargando evidencia SUNAT", e?.response || e);
    const msg = e?.response?.data?.message || "No se pudo descargar evidencia SUNAT";
    toastError(msg);
  } finally {
    if (btn) {
      btn.disabled = false;
      btn.innerHTML = originalHtml || "Descargar";
    }
  }
}

function resolveSunatFileName(tipo, item) {
  if (tipo === "xml") {
    return filenameFromPath(item?.sunatXmlPath, "gre.xml");
  }
  if (tipo === "zip") {
    return filenameFromPath(item?.sunatZipPath, "gre.zip");
  }
  if (tipo === "cdr") {
    const fallback = item?.sunatCdrNombre || "cdr.zip";
    return filenameFromPath(item?.sunatCdrPath, fallback);
  }
  return "evidencia.zip";
}

function resolveFileName(headers, fallback) {
  const disposition = headers?.["content-disposition"] || headers?.["Content-Disposition"];
  if (disposition) {
    const match = /filename=\"?([^\";]+)\"?/i.exec(disposition);
    if (match && match[1]) {
      return match[1];
    }
  }
  return fallback;
}

function filenameFromPath(path, fallback) {
  if (!path) return fallback;
  const idx = path.lastIndexOf("/");
  if (idx >= 0 && idx + 1 < path.length) {
    return path.slice(idx + 1);
  }
  return path;
}

function normalizarTexto(texto) {
  return String(texto || "")
    .toLowerCase()
    .normalize("NFD")
    .replace(/[\u0300-\u036f]/g, "")
    .trim();
}

function getValue(id) {
  const el = document.getElementById(id);
  return el ? String(el.value || "") : "";
}

function setValue(id, value) {
  const el = document.getElementById(id);
  if (!el) return;
  el.value = value == null ? "" : value;
}

function setText(id, value) {
  const el = document.getElementById(id);
  if (!el) return;
  el.textContent = value == null ? "" : value;
}

function esc(texto) {
  if (texto == null) return "";
  return String(texto)
    .replace(/&/g, "&amp;")
    .replace(/</g, "&lt;")
    .replace(/>/g, "&gt;")
    .replace(/\"/g, "&quot;")
    .replace(/'/g, "&#039;");
}

function mostrarAlerta(msg) {
  const alertEl = document.getElementById("grListadoAlert");
  if (!alertEl) return;
  alertEl.textContent = msg || "Ocurrió un error";
  alertEl.classList.remove("d-none");
}

function limpiarAlerta() {
  const alertEl = document.getElementById("grListadoAlert");
  if (!alertEl) return;
  alertEl.textContent = "";
  alertEl.classList.add("d-none");
}

function uiConfirm(options) {
  if (window.UIFeedback?.confirm) {
    return window.UIFeedback.confirm(options);
  }
  return Promise.resolve(window.confirm(options?.message || "¿Confirmar accion?"));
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
