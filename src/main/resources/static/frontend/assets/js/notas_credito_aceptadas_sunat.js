const NC_ACEPTADAS_PAGE_SIZE = 30;
const ncAceptadasState = {
  texto: "",
  estadoSunat: "ACEPTADA",
  serie: "",
  correlativo: "",
  numero: "",
  receptorNumDoc: "",
  receptorNombre: "",
  fechaInicio: "",
  fechaFin: "",
  page: 0,
  size: NC_ACEPTADAS_PAGE_SIZE,
  totalPages: 0,
  totalElements: 0,
  requestId: 0,
  abortController: null,
  debounceTimer: null
};

document.addEventListener("DOMContentLoaded", () => {
  initNcAceptadasFilters();
  loadNcAceptadas();
});

function initNcAceptadasFilters() {
  bindDebouncedInput("sunatNcAceptadasBuscar", "texto");
  bindDebouncedInput("sunatNcAceptadasSerie", "serie");
  bindDebouncedInput("sunatNcAceptadasCorrelativo", "correlativo");
  bindDebouncedInput("sunatNcAceptadasNumero", "numero");
  bindDebouncedInput("sunatNcAceptadasReceptorDoc", "receptorNumDoc");
  bindDebouncedInput("sunatNcAceptadasReceptorNombre", "receptorNombre");

  const estadoSelect = document.getElementById("sunatNcAceptadasEstado");
  estadoSelect?.addEventListener("change", () => {
    ncAceptadasState.estadoSunat = estadoSelect.value || "ACEPTADA";
    ncAceptadasState.page = 0;
    loadNcAceptadas();
  });

  const fechaInicioInput = document.getElementById("sunatNcAceptadasFechaInicio");
  fechaInicioInput?.addEventListener("change", () => {
    ncAceptadasState.fechaInicio = fechaInicioInput.value || "";
    ncAceptadasState.page = 0;
    loadNcAceptadas();
  });

  const fechaFinInput = document.getElementById("sunatNcAceptadasFechaFin");
  fechaFinInput?.addEventListener("change", () => {
    ncAceptadasState.fechaFin = fechaFinInput.value || "";
    ncAceptadasState.page = 0;
    loadNcAceptadas();
  });

  document.getElementById("sunatNcAceptadasLimpiar")?.addEventListener("click", () => limpiarNcAceptadas());
}

function bindDebouncedInput(id, key) {
  const input = document.getElementById(id);
  input?.addEventListener("input", () => {
    if (ncAceptadasState.debounceTimer) clearTimeout(ncAceptadasState.debounceTimer);
    ncAceptadasState.debounceTimer = setTimeout(() => {
      ncAceptadasState[key] = (input.value || "").trim();
      ncAceptadasState.page = 0;
      loadNcAceptadas();
    }, 300);
  });
}

function limpiarNcAceptadas() {
  const reset = [
    "sunatNcAceptadasBuscar",
    "sunatNcAceptadasSerie",
    "sunatNcAceptadasCorrelativo",
    "sunatNcAceptadasNumero",
    "sunatNcAceptadasReceptorDoc",
    "sunatNcAceptadasReceptorNombre",
    "sunatNcAceptadasFechaInicio",
    "sunatNcAceptadasFechaFin"
  ];
  reset.forEach(id => {
    const el = document.getElementById(id);
    if (el) el.value = "";
  });
  const estadoSelect = document.getElementById("sunatNcAceptadasEstado");
  if (estadoSelect) estadoSelect.value = "ACEPTADA";
  ncAceptadasState.texto = "";
  ncAceptadasState.serie = "";
  ncAceptadasState.correlativo = "";
  ncAceptadasState.numero = "";
  ncAceptadasState.receptorNumDoc = "";
  ncAceptadasState.receptorNombre = "";
  ncAceptadasState.fechaInicio = "";
  ncAceptadasState.fechaFin = "";
  ncAceptadasState.estadoSunat = "ACEPTADA";
  ncAceptadasState.page = 0;
  loadNcAceptadas();
}

async function loadNcAceptadas() {
  const estadoEl = document.getElementById("sunatNcAceptadasEstadoTxt");
  const tbody = document.getElementById("sunatNcAceptadasBody");
  if (!tbody) return;
  if (ncAceptadasState.abortController) {
    ncAceptadasState.abortController.abort();
  }
  const controller = new AbortController();
  ncAceptadasState.abortController = controller;
  const requestId = ++ncAceptadasState.requestId;

  if (estadoEl) {
    estadoEl.innerHTML = '<span class="spinner-border spinner-border-sm me-1"></span>Cargando...';
  }
  tbody.innerHTML = '<tr><td colspan="7" class="text-center text-muted py-4">Cargando...</td></tr>';

  try {
    await window.httpReady;
    const params = buildNcAceptadasParams();
    const resp = await window.http.get("/api/notas-credito/aceptadas-sunat", {
      params,
      signal: controller.signal
    });
    if (requestId !== ncAceptadasState.requestId) return;
    const payload = resp?.data || {};
    const datos = Array.isArray(payload.content) ? payload.content : [];
    ncAceptadasState.page = Number.isFinite(payload.page) ? payload.page : ncAceptadasState.page;
    ncAceptadasState.size = Number.isFinite(payload.size) ? payload.size : ncAceptadasState.size;
    ncAceptadasState.totalElements = Number.isFinite(payload.totalElements) ? payload.totalElements : 0;
    ncAceptadasState.totalPages = Number.isFinite(payload.totalPages) ? payload.totalPages : 0;
    renderNcAceptadas(datos);
    updateNcAceptadasResumen();
    if (estadoEl) {
      estadoEl.textContent = datos.length ? "" : "Sin notas para los filtros.";
    }
  } catch (e) {
    if (e?.code === "ERR_CANCELED") {
      return;
    }
    console.error("Error cargando notas de crédito aceptadas", e?.response || e);
    if (estadoEl) {
      estadoEl.textContent = e?.response?.data || e?.response?.data?.message || "No se pudieron cargar las notas";
    }
    tbody.innerHTML = '<tr><td colspan="7" class="text-center text-danger py-4">Error al cargar</td></tr>';
    ncAceptadasState.totalElements = 0;
    ncAceptadasState.totalPages = 0;
    updateNcAceptadasResumen();
    renderNcAceptadasPaginacion();
  } finally {
    if (ncAceptadasState.abortController === controller) {
      ncAceptadasState.abortController = null;
    }
  }
}

function buildNcAceptadasParams() {
  const params = {
    page: ncAceptadasState.page || 0,
    size: ncAceptadasState.size || NC_ACEPTADAS_PAGE_SIZE
  };
  if (ncAceptadasState.texto) {
    params.texto = ncAceptadasState.texto;
  }
  if (ncAceptadasState.estadoSunat) {
    params.estadoSunat = ncAceptadasState.estadoSunat;
  }
  if (ncAceptadasState.serie) {
    params.serie = ncAceptadasState.serie;
  }
  if (ncAceptadasState.correlativo) {
    params.correlativo = ncAceptadasState.correlativo;
  }
  if (ncAceptadasState.numero) {
    params.numero = ncAceptadasState.numero;
  }
  if (ncAceptadasState.receptorNumDoc) {
    params.receptorNumDoc = ncAceptadasState.receptorNumDoc;
  }
  if (ncAceptadasState.receptorNombre) {
    params.receptorNombre = ncAceptadasState.receptorNombre;
  }
  if (ncAceptadasState.fechaInicio) {
    params.fechaInicio = ncAceptadasState.fechaInicio;
  }
  if (ncAceptadasState.fechaFin) {
    params.fechaFin = ncAceptadasState.fechaFin;
  }
  return params;
}

function renderNcAceptadas(lista) {
  const tbody = document.getElementById("sunatNcAceptadasBody");
  if (!tbody) return;
  if (!lista.length) {
    tbody.innerHTML = '<tr><td colspan="7" class="text-center text-muted py-4">Sin notas</td></tr>';
    renderNcAceptadasPaginacion();
    return;
  }
  tbody.innerHTML = lista.map(item => {
    const fecha = formatFecha(item.fechaRespuestaSunat || item.fechaEnvioSunat);
    const tipo = mapTipo(item.tipo);
    return `
      <tr data-id="${item.id}">
        <td>${esc(item.numero) || "-"}</td>
        <td>${tipo}</td>
        <td>${esc(item.receptorNombre) || "-"}</td>
        <td>${esc(item.receptorNumDoc) || "-"}</td>
        <td>${fecha}</td>
        <td class="text-end">${formatMoneda(item.total)}</td>
        <td>
          <button class="btn btn-sm btn-outline-primary me-1" onclick="verNcXml(${item.id})">Ver XML</button>
          <button class="btn btn-sm btn-outline-secondary" onclick="verNcJson(${item.id})">Ver JSON</button>
        </td>
      </tr>
    `;
  }).join("");
  renderNcAceptadasPaginacion();
}

function updateNcAceptadasResumen() {
  const resumenEl = document.getElementById("sunatNcAceptadasResumen");
  if (!resumenEl) return;
  const total = Number(ncAceptadasState.totalElements || 0);
  if (total <= 0) {
    resumenEl.textContent = "Mostrando 0 de 0";
    return;
  }
  const start = ncAceptadasState.page * ncAceptadasState.size + 1;
  const end = Math.min(total, (ncAceptadasState.page + 1) * ncAceptadasState.size);
  resumenEl.textContent = `Mostrando ${start}-${end} de ${total}`;
}

function renderNcAceptadasPaginacion() {
  const pagination = document.getElementById("sunatNcAceptadasPagination");
  if (!pagination) return;
  const totalPages = ncAceptadasState.totalPages || 0;
  const current = ncAceptadasState.page || 0;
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
      if (Number.isNaN(page) || page === ncAceptadasState.page) return;
      if (page < 0 || page >= totalPages) return;
      ncAceptadasState.page = page;
      loadNcAceptadas();
    });
  });
}

function verNcXml(id) {
  if (!id && id !== 0) return;
  window.open(`/facturacion/notas-credito-aceptadas-sunat/${id}/xml`, "_blank");
}

function verNcJson(id) {
  if (!id && id !== 0) return;
  window.open(`/facturacion/notas-credito-aceptadas-sunat/${id}/json`, "_blank");
}

function formatFecha(valor) {
  if (window.DateUtils?.formatDateTime) {
    const formatted = window.DateUtils.formatDateTime(valor);
    return formatted || "-";
  }
  if (!valor) return "-";
  return String(valor);
}

function formatMoneda(valor) {
  const num = Number(valor || 0);
  return `S/ ${num.toFixed(2)}`;
}

function mapTipo(tipo) {
  if (!tipo) return "-";
  if (tipo === "NOTA_CREDITO") return "NOTA CREDITO";
  return String(tipo);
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
