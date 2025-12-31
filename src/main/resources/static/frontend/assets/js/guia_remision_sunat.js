const GRE_PAGE_SIZE = 30;
const greState = {
  texto: "",
  fechaInicio: "",
  fechaFin: "",
  page: 0,
  size: GRE_PAGE_SIZE,
  totalPages: 0,
  totalElements: 0,
  requestId: 0,
  abortController: null,
  debounceTimer: null
};

document.addEventListener("DOMContentLoaded", () => {
  initGreFilters();
  loadGre();
});

function initGreFilters() {
  const buscarInput = document.getElementById("sunatGreBuscar");
  const fechaInicioInput = document.getElementById("sunatGreFechaInicio");
  const fechaFinInput = document.getElementById("sunatGreFechaFin");
  const limpiarBtn = document.getElementById("sunatGreLimpiar");

  buscarInput?.addEventListener("input", () => {
    if (greState.debounceTimer) clearTimeout(greState.debounceTimer);
    greState.debounceTimer = setTimeout(() => {
      greState.texto = (buscarInput.value || "").trim();
      greState.page = 0;
      loadGre();
    }, 300);
  });

  fechaInicioInput?.addEventListener("change", () => {
    greState.fechaInicio = fechaInicioInput.value || "";
    greState.page = 0;
    loadGre();
  });

  fechaFinInput?.addEventListener("change", () => {
    greState.fechaFin = fechaFinInput.value || "";
    greState.page = 0;
    loadGre();
  });

  limpiarBtn?.addEventListener("click", () => limpiarGreFiltros());
}

function limpiarGreFiltros() {
  const buscarInput = document.getElementById("sunatGreBuscar");
  const fechaInicioInput = document.getElementById("sunatGreFechaInicio");
  const fechaFinInput = document.getElementById("sunatGreFechaFin");
  if (buscarInput) buscarInput.value = "";
  if (fechaInicioInput) fechaInicioInput.value = "";
  if (fechaFinInput) fechaFinInput.value = "";
  greState.texto = "";
  greState.fechaInicio = "";
  greState.fechaFin = "";
  greState.page = 0;
  loadGre();
}

async function loadGre() {
  const estadoEl = document.getElementById("sunatGreEstadoTxt");
  const tbody = document.getElementById("sunatGreBody");
  if (!tbody) return;
  if (greState.abortController) {
    greState.abortController.abort();
  }
  const controller = new AbortController();
  greState.abortController = controller;
  const requestId = ++greState.requestId;

  if (estadoEl) {
    estadoEl.innerHTML = '<span class="spinner-border spinner-border-sm me-1"></span>Cargando...';
  }
  tbody.innerHTML = '<tr><td colspan="7" class="text-center text-muted py-4">Cargando...</td></tr>';

  try {
    await window.httpReady;
    const params = buildGreParams();
    const resp = await window.http.get("/api/guias-remision/sunat-test", {
      params,
      signal: controller.signal
    });
    if (requestId !== greState.requestId) return;
    const payload = resp?.data || {};
    const datos = Array.isArray(payload.content) ? payload.content : [];
    greState.page = Number.isFinite(payload.page) ? payload.page : greState.page;
    greState.size = Number.isFinite(payload.size) ? payload.size : greState.size;
    greState.totalElements = Number.isFinite(payload.totalElements) ? payload.totalElements : 0;
    greState.totalPages = Number.isFinite(payload.totalPages) ? payload.totalPages : 0;
    renderGre(datos);
    updateGreResumen();
    if (estadoEl) {
      estadoEl.textContent = datos.length ? "" : "Sin guías para los filtros.";
    }
  } catch (e) {
    if (e?.code === "ERR_CANCELED") {
      return;
    }
    console.error("Error cargando GRE", e?.response || e);
    if (estadoEl) {
      estadoEl.textContent = e?.response?.data || e?.response?.data?.message || "No se pudieron cargar las guías";
    }
    tbody.innerHTML = '<tr><td colspan="7" class="text-center text-danger py-4">Error al cargar</td></tr>';
    greState.totalElements = 0;
    greState.totalPages = 0;
    updateGreResumen();
    renderGrePaginacion();
  } finally {
    if (greState.abortController === controller) {
      greState.abortController = null;
    }
  }
}

function buildGreParams() {
  const params = {
    page: greState.page || 0,
    size: greState.size || GRE_PAGE_SIZE
  };
  if (greState.texto) {
    params.texto = greState.texto;
  }
  if (greState.fechaInicio) {
    params.fechaInicio = greState.fechaInicio;
  }
  if (greState.fechaFin) {
    params.fechaFin = greState.fechaFin;
  }
  return params;
}

function renderGre(lista) {
  const tbody = document.getElementById("sunatGreBody");
  if (!tbody) return;
  if (!lista.length) {
    tbody.innerHTML = '<tr><td colspan="7" class="text-center text-muted py-4">Sin guías</td></tr>';
    renderGrePaginacion();
    return;
  }
  tbody.innerHTML = lista.map(item => {
    const numero = item.numero || "-";
    const estado = item.estado || "-";
    const sunatEstado = item.sunatEstado || "-";
    const mensaje = item.sunatMensaje || "";
    const mensajeCorto = truncarTexto(mensaje, 42);
    const fechaEnvio = formatFecha(item.sunatFechaEnvio);
    const fechaRespuesta = formatFecha(item.sunatFechaRespuesta);
    const mensajeCell = mensaje
      ? `<span title="${escAttr(mensaje)}">${esc(mensajeCorto)}</span>`
      : "-";
    return `
      <tr data-id="${item.id}">
        <td>${esc(numero)}</td>
        <td>${esc(estado)}</td>
        <td>${esc(sunatEstado)}</td>
        <td>${mensajeCell}</td>
        <td>${fechaEnvio}</td>
        <td>${fechaRespuesta}</td>
        <td>
          <button class="btn btn-sm btn-outline-primary me-1" onclick="verGreXml(${item.id})">Ver XML</button>
          <button class="btn btn-sm btn-outline-secondary" onclick="verGreJson(${item.id})">Ver JSON</button>
        </td>
      </tr>
    `;
  }).join("");
  renderGrePaginacion();
}

function updateGreResumen() {
  const resumenEl = document.getElementById("sunatGreResumen");
  if (!resumenEl) return;
  const total = Number(greState.totalElements || 0);
  if (total <= 0) {
    resumenEl.textContent = "Mostrando 0 de 0";
    return;
  }
  const start = greState.page * greState.size + 1;
  const end = Math.min(total, (greState.page + 1) * greState.size);
  resumenEl.textContent = `Mostrando ${start}-${end} de ${total}`;
}

function renderGrePaginacion() {
  const pagination = document.getElementById("sunatGrePagination");
  if (!pagination) return;
  const totalPages = greState.totalPages || 0;
  const current = greState.page || 0;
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
      if (Number.isNaN(page) || page === greState.page) return;
      if (page < 0 || page >= totalPages) return;
      greState.page = page;
      loadGre();
    });
  });
}

function verGreXml(id) {
  if (!id && id !== 0) return;
  window.open(`/facturacion/guias-remision-sunat/${id}/xml`, "_blank");
}

function verGreJson(id) {
  if (!id && id !== 0) return;
  window.open(`/facturacion/guias-remision-sunat/${id}/json`, "_blank");
}

function truncarTexto(texto, maxLen) {
  const valor = String(texto || "");
  if (valor.length <= maxLen) return valor;
  return `${valor.slice(0, maxLen - 3)}...`;
}

function formatFecha(valor) {
  if (window.DateUtils?.formatDateTime) {
    const formatted = window.DateUtils.formatDateTime(valor);
    return formatted || "-";
  }
  if (!valor) return "-";
  return String(valor);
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

function escAttr(valor) {
  if (valor == null) return "";
  return String(valor)
    .replace(/&/g, "&amp;")
    .replace(/"/g, "&quot;")
    .replace(/</g, "&lt;")
    .replace(/>/g, "&gt;");
}
