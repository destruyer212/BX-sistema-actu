const GR_PAGE_SIZE = 24;
const GR_SCROLL_MARGIN = 240;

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
  const acciones = [];
  const esEmitida = ["EMITIDA", "APROBADA"].includes(estado);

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

function construirNumero(serie, correlativo) {
  if (!serie || correlativo == null) return "";
  return `${serie}-${String(correlativo).padStart(8, "0")}`;
}

function normalizarEstado(valor) {
  return String(valor || "").trim().toUpperCase();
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
