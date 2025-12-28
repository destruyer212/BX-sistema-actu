const BAJAS_PAGE_SIZE = 30;
const bajasState = {
  texto: "",
  fechaInicio: "",
  fechaFin: "",
  page: 0,
  size: BAJAS_PAGE_SIZE,
  totalPages: 0,
  totalElements: 0,
  requestId: 0,
  abortController: null,
  debounceTimer: null
};

document.addEventListener("DOMContentLoaded", () => {
  initBajasFilters();
  loadBajas();
});

function initBajasFilters() {
  const buscarInput = document.getElementById("sunatBajasBuscar");
  const fechaInicioInput = document.getElementById("sunatBajasFechaInicio");
  const fechaFinInput = document.getElementById("sunatBajasFechaFin");
  const limpiarBtn = document.getElementById("sunatBajasLimpiar");

  buscarInput?.addEventListener("input", () => {
    if (bajasState.debounceTimer) clearTimeout(bajasState.debounceTimer);
    bajasState.debounceTimer = setTimeout(() => {
      bajasState.texto = (buscarInput.value || "").trim();
      bajasState.page = 0;
      loadBajas();
    }, 300);
  });

  fechaInicioInput?.addEventListener("change", () => {
    bajasState.fechaInicio = fechaInicioInput.value || "";
    bajasState.page = 0;
    loadBajas();
  });

  fechaFinInput?.addEventListener("change", () => {
    bajasState.fechaFin = fechaFinInput.value || "";
    bajasState.page = 0;
    loadBajas();
  });

  limpiarBtn?.addEventListener("click", () => limpiarBajasFiltros());
}

function limpiarBajasFiltros() {
  const buscarInput = document.getElementById("sunatBajasBuscar");
  const fechaInicioInput = document.getElementById("sunatBajasFechaInicio");
  const fechaFinInput = document.getElementById("sunatBajasFechaFin");
  if (buscarInput) buscarInput.value = "";
  if (fechaInicioInput) fechaInicioInput.value = "";
  if (fechaFinInput) fechaFinInput.value = "";
  bajasState.texto = "";
  bajasState.fechaInicio = "";
  bajasState.fechaFin = "";
  bajasState.page = 0;
  loadBajas();
}

async function loadBajas() {
  const estadoEl = document.getElementById("sunatBajasEstado");
  const tbody = document.getElementById("sunatBajasBody");
  if (!tbody) return;
  if (bajasState.abortController) {
    bajasState.abortController.abort();
  }
  const controller = new AbortController();
  bajasState.abortController = controller;
  const requestId = ++bajasState.requestId;

  if (estadoEl) {
    estadoEl.innerHTML = '<span class="spinner-border spinner-border-sm me-1"></span>Cargando...';
  }
  tbody.innerHTML = '<tr><td colspan="8" class="text-center text-muted py-4">Cargando...</td></tr>';

  try {
    await window.httpReady;
    const params = buildBajasParams();
    const resp = await window.http.get("/api/comprobantes/bajas", {
      params,
      signal: controller.signal
    });
    if (requestId !== bajasState.requestId) return;
    const payload = resp?.data || {};
    const datos = Array.isArray(payload.content) ? payload.content : [];
    bajasState.page = Number.isFinite(payload.page) ? payload.page : bajasState.page;
    bajasState.size = Number.isFinite(payload.size) ? payload.size : bajasState.size;
    bajasState.totalElements = Number.isFinite(payload.totalElements) ? payload.totalElements : 0;
    bajasState.totalPages = Number.isFinite(payload.totalPages) ? payload.totalPages : 0;
    renderBajas(datos);
    updateBajasResumen();
    if (estadoEl) {
      estadoEl.textContent = datos.length ? "" : "Sin comprobantes para los filtros.";
    }
  } catch (e) {
    if (e?.code === "ERR_CANCELED") {
      return;
    }
    console.error("Error cargando bajas", e?.response || e);
    if (estadoEl) {
      estadoEl.textContent = e?.response?.data || e?.response?.data?.message || "No se pudieron cargar los comprobantes";
    }
    tbody.innerHTML = '<tr><td colspan="8" class="text-center text-danger py-4">Error al cargar</td></tr>';
    bajasState.totalElements = 0;
    bajasState.totalPages = 0;
    updateBajasResumen();
    renderBajasPaginacion();
  } finally {
    if (bajasState.abortController === controller) {
      bajasState.abortController = null;
    }
  }
}

function buildBajasParams() {
  const params = {
    page: bajasState.page || 0,
    size: bajasState.size || BAJAS_PAGE_SIZE
  };
  if (bajasState.texto) {
    params.texto = bajasState.texto;
  }
  if (bajasState.fechaInicio) {
    params.fechaInicio = bajasState.fechaInicio;
  }
  if (bajasState.fechaFin) {
    params.fechaFin = bajasState.fechaFin;
  }
  return params;
}

function renderBajas(lista) {
  const tbody = document.getElementById("sunatBajasBody");
  if (!tbody) return;
  if (!lista.length) {
    tbody.innerHTML = '<tr><td colspan="8" class="text-center text-muted py-4">Sin comprobantes</td></tr>';
    renderBajasPaginacion();
    return;
  }
  tbody.innerHTML = lista.map(item => {
    const fecha = formatFecha(item.fechaRespuestaBaja);
    const estado = item.sunatBajaEstado || "-";
    return `
      <tr data-id="${item.id}">
        <td>${esc(item.numero) || "-"}</td>
        <td>${esc(item.tipo) || "-"}</td>
        <td>${esc(item.receptorNombre) || "-"}</td>
        <td>${esc(item.receptorNumDoc) || "-"}</td>
        <td>${fecha}</td>
        <td class="text-end">${formatMoneda(item.total)}</td>
        <td>${esc(estado)}</td>
        <td>
          <button class="btn btn-sm btn-outline-primary me-1" onclick="verXmlBaja(${item.id})">Ver XML</button>
          <button class="btn btn-sm btn-outline-secondary" onclick="verJsonBaja(${item.id})">Ver JSON</button>
        </td>
      </tr>
    `;
  }).join("");
  renderBajasPaginacion();
}

function updateBajasResumen() {
  const resumenEl = document.getElementById("sunatBajasResumen");
  if (!resumenEl) return;
  const total = Number(bajasState.totalElements || 0);
  if (total <= 0) {
    resumenEl.textContent = "Mostrando 0 de 0";
    return;
  }
  const start = bajasState.page * bajasState.size + 1;
  const end = Math.min(total, (bajasState.page + 1) * bajasState.size);
  resumenEl.textContent = `Mostrando ${start}-${end} de ${total}`;
}

function renderBajasPaginacion() {
  const pagination = document.getElementById("sunatBajasPagination");
  if (!pagination) return;
  const totalPages = bajasState.totalPages || 0;
  const current = bajasState.page || 0;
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
      if (Number.isNaN(page) || page === bajasState.page) return;
      if (page < 0 || page >= totalPages) return;
      bajasState.page = page;
      loadBajas();
    });
  });
}

function verXmlBaja(id) {
  if (!id && id !== 0) return;
  window.open(`/facturacion/bajas-sunat/${id}/xml`, "_blank");
}

function verJsonBaja(id) {
  if (!id && id !== 0) return;
  window.open(`/facturacion/bajas-sunat/${id}/json`, "_blank");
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
