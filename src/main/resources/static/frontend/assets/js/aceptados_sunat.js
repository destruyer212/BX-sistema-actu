const ACEPTADOS_PAGE_SIZE = 30;
const aceptadosState = {
  texto: "",
  fechaInicio: "",
  fechaFin: "",
  page: 0,
  size: ACEPTADOS_PAGE_SIZE,
  totalPages: 0,
  totalElements: 0,
  requestId: 0,
  abortController: null,
  debounceTimer: null
};

document.addEventListener("DOMContentLoaded", () => {
  initAceptadosFilters();
  loadAceptados();
});

function initAceptadosFilters() {
  const buscarInput = document.getElementById("sunatAceptadosBuscar");
  const fechaInicioInput = document.getElementById("sunatAceptadosFechaInicio");
  const fechaFinInput = document.getElementById("sunatAceptadosFechaFin");
  const limpiarBtn = document.getElementById("sunatAceptadosLimpiar");

  buscarInput?.addEventListener("input", () => {
    if (aceptadosState.debounceTimer) clearTimeout(aceptadosState.debounceTimer);
    aceptadosState.debounceTimer = setTimeout(() => {
      aceptadosState.texto = (buscarInput.value || "").trim();
      aceptadosState.page = 0;
      loadAceptados();
    }, 300);
  });

  fechaInicioInput?.addEventListener("change", () => {
    aceptadosState.fechaInicio = fechaInicioInput.value || "";
    aceptadosState.page = 0;
    loadAceptados();
  });

  fechaFinInput?.addEventListener("change", () => {
    aceptadosState.fechaFin = fechaFinInput.value || "";
    aceptadosState.page = 0;
    loadAceptados();
  });

  limpiarBtn?.addEventListener("click", () => limpiarFiltros());
}

function limpiarFiltros() {
  const buscarInput = document.getElementById("sunatAceptadosBuscar");
  const fechaInicioInput = document.getElementById("sunatAceptadosFechaInicio");
  const fechaFinInput = document.getElementById("sunatAceptadosFechaFin");
  if (buscarInput) buscarInput.value = "";
  if (fechaInicioInput) fechaInicioInput.value = "";
  if (fechaFinInput) fechaFinInput.value = "";
  aceptadosState.texto = "";
  aceptadosState.fechaInicio = "";
  aceptadosState.fechaFin = "";
  aceptadosState.page = 0;
  loadAceptados();
}

async function loadAceptados() {
  const estadoEl = document.getElementById("sunatAceptadosEstado");
  const tbody = document.getElementById("sunatAceptadosBody");
  if (!tbody) return;
  if (aceptadosState.abortController) {
    aceptadosState.abortController.abort();
  }
  const controller = new AbortController();
  aceptadosState.abortController = controller;
  const requestId = ++aceptadosState.requestId;

  if (estadoEl) {
    estadoEl.innerHTML = '<span class="spinner-border spinner-border-sm me-1"></span>Cargando...';
  }
  tbody.innerHTML = '<tr><td colspan="7" class="text-center text-muted py-4">Cargando...</td></tr>';

  try {
    await window.httpReady;
    const params = buildAceptadosParams();
    const resp = await window.http.get("/api/comprobantes/aceptados", {
      params,
      signal: controller.signal
    });
    if (requestId !== aceptadosState.requestId) return;
    const payload = resp?.data || {};
    const datos = Array.isArray(payload.content) ? payload.content : [];
    aceptadosState.page = Number.isFinite(payload.page) ? payload.page : aceptadosState.page;
    aceptadosState.size = Number.isFinite(payload.size) ? payload.size : aceptadosState.size;
    aceptadosState.totalElements = Number.isFinite(payload.totalElements) ? payload.totalElements : 0;
    aceptadosState.totalPages = Number.isFinite(payload.totalPages) ? payload.totalPages : 0;
    renderAceptados(datos);
    updateAceptadosResumen();
    if (estadoEl) {
      estadoEl.textContent = datos.length ? "" : "Sin comprobantes para los filtros.";
    }
  } catch (e) {
    if (e?.code === "ERR_CANCELED") {
      return;
    }
    console.error("Error cargando aceptados", e?.response || e);
    if (estadoEl) {
      estadoEl.textContent = e?.response?.data || e?.response?.data?.message || "No se pudieron cargar los comprobantes";
    }
    tbody.innerHTML = '<tr><td colspan="7" class="text-center text-danger py-4">Error al cargar</td></tr>';
    aceptadosState.totalElements = 0;
    aceptadosState.totalPages = 0;
    updateAceptadosResumen();
    renderAceptadosPaginacion();
  } finally {
    if (aceptadosState.abortController === controller) {
      aceptadosState.abortController = null;
    }
  }
}

function buildAceptadosParams() {
  const params = {
    page: aceptadosState.page || 0,
    size: aceptadosState.size || ACEPTADOS_PAGE_SIZE
  };
  if (aceptadosState.texto) {
    params.texto = aceptadosState.texto;
  }
  if (aceptadosState.fechaInicio) {
    params.fechaInicio = aceptadosState.fechaInicio;
  }
  if (aceptadosState.fechaFin) {
    params.fechaFin = aceptadosState.fechaFin;
  }
  return params;
}

function renderAceptados(lista) {
  const tbody = document.getElementById("sunatAceptadosBody");
  if (!tbody) return;
  if (!lista.length) {
    tbody.innerHTML = '<tr><td colspan="7" class="text-center text-muted py-4">Sin comprobantes</td></tr>';
    renderAceptadosPaginacion();
    return;
  }
  tbody.innerHTML = lista.map(item => {
    const fecha = formatFecha(item.fechaRespuestaSunat);
    return `
      <tr data-id="${item.id}">
        <td>${esc(item.numero) || "-"}</td>
        <td>${esc(item.tipo) || "-"}</td>
        <td>${esc(item.receptorNombre) || "-"}</td>
        <td>${esc(item.receptorNumDoc) || "-"}</td>
        <td>${fecha}</td>
        <td class="text-end">${formatMoneda(item.total)}</td>
        <td>
          <button class="btn btn-sm btn-outline-primary me-1" onclick="verXml(${item.id})">Ver XML</button>
          <button class="btn btn-sm btn-outline-secondary" onclick="verJson(${item.id})">Ver JSON</button>
        </td>
      </tr>
    `;
  }).join("");
  renderAceptadosPaginacion();
}

function updateAceptadosResumen() {
  const resumenEl = document.getElementById("sunatAceptadosResumen");
  if (!resumenEl) return;
  const total = Number(aceptadosState.totalElements || 0);
  if (total <= 0) {
    resumenEl.textContent = "Mostrando 0 de 0";
    return;
  }
  const start = aceptadosState.page * aceptadosState.size + 1;
  const end = Math.min(total, (aceptadosState.page + 1) * aceptadosState.size);
  resumenEl.textContent = `Mostrando ${start}-${end} de ${total}`;
}

function renderAceptadosPaginacion() {
  const pagination = document.getElementById("sunatAceptadosPagination");
  if (!pagination) return;
  const totalPages = aceptadosState.totalPages || 0;
  const current = aceptadosState.page || 0;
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
      if (Number.isNaN(page) || page === aceptadosState.page) return;
      if (page < 0 || page >= totalPages) return;
      aceptadosState.page = page;
      loadAceptados();
    });
  });
}

function verXml(id) {
  if (!id && id !== 0) return;
  window.open(`/facturacion/aceptados-sunat/${id}/xml`, "_blank");
}

function verJson(id) {
  if (!id && id !== 0) return;
  window.open(`/facturacion/aceptados-sunat/${id}/json`, "_blank");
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

function esc(texto) {
  if (texto == null) return "";
  return String(texto)
    .replace(/&/g, "&amp;")
    .replace(/</g, "&lt;")
    .replace(/>/g, "&gt;")
    .replace(/"/g, "&quot;")
    .replace(/'/g, "&#039;");
}
