const DashboardState = {
  filters: {
    fechaInicio: "",
    fechaFin: "",
    vendedorId: "",
    almacenId: ""
  },
  summary: null,
  activities: {
    items: [],
    offset: 0,
    limit: 20,
    loading: false,
    hasMore: true
  },
  charts: {
    timeseries: null,
    ranking: null,
    distribution: null
  },
  controllers: {
    summary: null,
    timeseries: null,
    ranking: null,
    distribution: null,
    activities: null
  },
  debounceTimer: null
};

document.addEventListener("DOMContentLoaded", () => {
  initFilters();
  initKpiCards();
  initCharts();
  initActivities();
  loadFilterOptions();
  refreshAll();
});

function initFilters() {
  const fechaInicio = document.getElementById("dashboardFechaInicio");
  const fechaFin = document.getElementById("dashboardFechaFin");
  const vendedor = document.getElementById("dashboardVendedor");
  const almacen = document.getElementById("dashboardAlmacen");
  const aplicar = document.getElementById("dashboardAplicar");
  const limpiar = document.getElementById("dashboardLimpiar");

  const today = new Date();
  const start = new Date();
  start.setDate(today.getDate() - 30);
  if (fechaInicio) fechaInicio.value = formatDateInput(start);
  if (fechaFin) fechaFin.value = formatDateInput(today);

  fechaInicio?.addEventListener("change", scheduleRefresh);
  fechaFin?.addEventListener("change", scheduleRefresh);
  vendedor?.addEventListener("change", scheduleRefresh);
  almacen?.addEventListener("change", scheduleRefresh);

  aplicar?.addEventListener("click", () => refreshAll());
  limpiar?.addEventListener("click", () => resetFilters());
}

function initKpiCards() {
  document.querySelectorAll(".dashboard-kpi").forEach(card => {
    const select = card.querySelector("[data-kpi-select]");
    const defaultMetric = card.dataset.metric || "totalVentas";
    if (select) {
      select.value = defaultMetric;
      select.addEventListener("change", () => renderKpiCard(card));
    }
  });
}

function initCharts() {
  const tsCanvas = document.getElementById("timeseriesChart");
  const rankingCanvas = document.getElementById("rankingChart");
  const distCanvas = document.getElementById("distributionChart");
  const gridStyle = {
    color: "rgba(148, 163, 184, 0.25)",
    drawBorder: false
  };
  const tickStyle = {
    color: "#64748b",
    font: { size: 11 }
  };

  if (tsCanvas) {
    DashboardState.charts.timeseries = new Chart(tsCanvas, {
      type: "line",
      data: { labels: [], datasets: [{ label: "Ventas (S/)", data: [], borderColor: "#0d6efd", tension: 0.3, fill: true, backgroundColor: "rgba(13, 110, 253, 0.15)" }] },
      options: {
        responsive: true,
        maintainAspectRatio: false,
        plugins: { legend: { display: false } },
        scales: {
          x: { grid: gridStyle, ticks: tickStyle },
          y: { grid: gridStyle, ticks: tickStyle }
        }
      }
    });
  }
  if (rankingCanvas) {
    DashboardState.charts.ranking = new Chart(rankingCanvas, {
      type: "bar",
      data: { labels: [], datasets: [{ label: "Ventas (S/)", data: [], backgroundColor: "#198754" }] },
      options: {
        responsive: true,
        maintainAspectRatio: false,
        indexAxis: "y",
        plugins: { legend: { display: false } },
        scales: {
          x: { grid: gridStyle, ticks: tickStyle },
          y: { grid: { display: false }, ticks: tickStyle }
        }
      }
    });
  }
  if (distCanvas) {
    DashboardState.charts.distribution = new Chart(distCanvas, {
      type: "doughnut",
      data: { labels: [], datasets: [{ data: [], backgroundColor: ["#0d6efd", "#20c997", "#ffc107", "#dc3545", "#6f42c1"] }] },
      options: {
        responsive: true,
        maintainAspectRatio: false,
        cutout: "62%",
        plugins: { legend: { position: "bottom", labels: { color: "#64748b", boxWidth: 12 } } }
      }
    });
  }

  document.getElementById("timeseriesMetric")?.addEventListener("change", () => loadTimeSeries());
  document.getElementById("timeseriesGroup")?.addEventListener("change", () => loadTimeSeries());
  document.getElementById("rankingDimension")?.addEventListener("change", () => loadRanking());
  document.getElementById("rankingMetric")?.addEventListener("change", () => loadRanking());
  document.getElementById("rankingTop")?.addEventListener("change", () => loadRanking());
  document.getElementById("distributionType")?.addEventListener("change", () => loadDistribution());
}

function initActivities() {
  document.querySelectorAll('input[name="dashboardActivityType"]').forEach((input) => {
    input.addEventListener("change", () => loadActivities(true));
  });
  document.getElementById("dashboardActivitiesMore")?.addEventListener("click", () => {
    loadActivities(false);
  });
}

async function loadFilterOptions() {
  await window.httpReady;
  loadVendedores();
  loadAlmacenes();
}

async function loadVendedores() {
  const select = document.getElementById("dashboardVendedor");
  if (!select) return;
  try {
    const resp = await window.http.get("/api/funcionarios/vendedores");
    const data = Array.isArray(resp?.data) ? resp.data : [];
    data.forEach(item => {
      const opt = document.createElement("option");
      opt.value = item.id;
      opt.textContent = item.nombreCompleto || `Vendedor ${item.id}`;
      select.appendChild(opt);
    });
  } catch (e) {
    console.warn("No se pudieron cargar vendedores", e?.response || e);
  }
}

async function loadAlmacenes() {
  const select = document.getElementById("dashboardAlmacen");
  if (!select) return;
  try {
    const resp = await window.http.get("/api/almacenes/activos");
    const data = Array.isArray(resp?.data) ? resp.data : [];
    data.forEach(item => {
      const opt = document.createElement("option");
      opt.value = item.id;
      const nombre = item.nombre || "Almacen";
      const numero = item.numero ? ` #${item.numero}` : "";
      opt.textContent = `${nombre}${numero}`.trim();
      select.appendChild(opt);
    });
  } catch (e) {
    console.warn("No se pudieron cargar almacenes", e?.response || e);
  }
}

function scheduleRefresh() {
  if (DashboardState.debounceTimer) {
    clearTimeout(DashboardState.debounceTimer);
  }
  DashboardState.debounceTimer = setTimeout(() => {
    refreshAll();
  }, 300);
}

function refreshAll() {
  syncFilters();
  loadSummary();
  loadTimeSeries();
  loadRanking();
  loadDistribution();
  loadActivities(true);
}

function resetFilters() {
  const fechaInicio = document.getElementById("dashboardFechaInicio");
  const fechaFin = document.getElementById("dashboardFechaFin");
  const vendedor = document.getElementById("dashboardVendedor");
  const almacen = document.getElementById("dashboardAlmacen");
  const today = new Date();
  const start = new Date();
  start.setDate(today.getDate() - 30);
  if (fechaInicio) fechaInicio.value = formatDateInput(start);
  if (fechaFin) fechaFin.value = formatDateInput(today);
  if (vendedor) vendedor.value = "";
  if (almacen) almacen.value = "";
  refreshAll();
}

function syncFilters() {
  const fechaInicio = document.getElementById("dashboardFechaInicio");
  const fechaFin = document.getElementById("dashboardFechaFin");
  const vendedor = document.getElementById("dashboardVendedor");
  const almacen = document.getElementById("dashboardAlmacen");
  DashboardState.filters.fechaInicio = fechaInicio?.value || "";
  DashboardState.filters.fechaFin = fechaFin?.value || "";
  DashboardState.filters.vendedorId = vendedor?.value || "";
  DashboardState.filters.almacenId = almacen?.value || "";
}

function buildParams(extra = {}) {
  const params = { ...extra };
  if (DashboardState.filters.fechaInicio) params.fechaInicio = DashboardState.filters.fechaInicio;
  if (DashboardState.filters.fechaFin) params.fechaFin = DashboardState.filters.fechaFin;
  if (DashboardState.filters.vendedorId) params.vendedorId = DashboardState.filters.vendedorId;
  if (DashboardState.filters.almacenId) params.almacenId = DashboardState.filters.almacenId;
  return params;
}

async function loadSummary() {
  const status = document.getElementById("dashboardLastUpdated");
  abortRequest("summary");
  const controller = new AbortController();
  DashboardState.controllers.summary = controller;

  try {
    if (status) status.textContent = "Actualizando...";
    await window.httpReady;
    const resp = await window.http.get("/api/dashboard/summary", {
      params: buildParams(),
      signal: controller.signal
    });
    DashboardState.summary = resp?.data || null;
    renderAllKpis();
    if (status) status.textContent = `Actualizado ${new Date().toLocaleTimeString()}`;
  } catch (e) {
    if (e?.code === "ERR_CANCELED") return;
    console.error("Error cargando resumen", e?.response || e);
    if (status) status.textContent = "No se pudo actualizar";
    DashboardState.summary = null;
    renderAllKpis();
  }
}

function renderAllKpis() {
  document.querySelectorAll(".dashboard-kpi").forEach(card => renderKpiCard(card));
}

function renderKpiCard(card) {
  if (!card) return;
  const select = card.querySelector("[data-kpi-select]");
  const valueEl = card.querySelector("[data-kpi-value]");
  const subEl = card.querySelector("[data-kpi-subtext]");
  const titleEl = card.querySelector(".kpi-title");
  const metric = select?.value || card.dataset.metric || "totalVentas";
  const kpis = DashboardState.summary?.kpis;

  if (!kpis) {
    if (valueEl) valueEl.textContent = "--";
    if (subEl) subEl.textContent = "Sin datos";
    if (titleEl) titleEl.textContent = labelForMetric(metric);
    return;
  }

  if (metric === "totalVentas") {
    if (titleEl) titleEl.textContent = "Ventas (S/)";
    if (valueEl) valueEl.textContent = formatCurrency(kpis.totalVentas);
    if (subEl) subEl.textContent = `${kpis.cantidadNotas || 0} notas confirmadas`;
    return;
  }
  if (metric === "cantidadNotas") {
    if (titleEl) titleEl.textContent = "# Notas";
    if (valueEl) valueEl.textContent = formatNumber(kpis.cantidadNotas);
    if (subEl) subEl.textContent = "Notas confirmadas";
    return;
  }
  if (metric === "ticketPromedio") {
    if (titleEl) titleEl.textContent = "Ticket Promedio";
    if (valueEl) valueEl.textContent = formatCurrency(kpis.ticketPromedio);
    if (subEl) subEl.textContent = "Promedio por nota";
    return;
  }
  if (metric === "topVendedor") {
    if (titleEl) titleEl.textContent = "Top Vendedor";
    if (valueEl) valueEl.textContent = formatCurrency(kpis.topVendedor?.total);
    if (subEl) subEl.textContent = kpis.topVendedor?.nombre || "-";
    return;
  }
  if (metric === "topCliente") {
    if (titleEl) titleEl.textContent = "Top Cliente";
    if (valueEl) valueEl.textContent = formatCurrency(kpis.topCliente?.total);
    if (subEl) subEl.textContent = kpis.topCliente?.nombre || "-";
    return;
  }
  if (metric === "crecimientoPct") {
    if (titleEl) titleEl.textContent = "% Crecimiento";
    const pct = Number(kpis.crecimientoPct || 0);
    const sign = pct > 0 ? "+" : "";
    if (valueEl) valueEl.textContent = `${sign}${pct.toFixed(2)}%`;
    if (subEl) subEl.textContent = "vs periodo anterior";
  }
}

async function loadTimeSeries() {
  const status = document.getElementById("timeseriesStatus");
  const metric = document.getElementById("timeseriesMetric")?.value || "totalVentas";
  const group = document.getElementById("timeseriesGroup")?.value || "day";
  abortRequest("timeseries");
  const controller = new AbortController();
  DashboardState.controllers.timeseries = controller;

  try {
    if (status) status.textContent = "Cargando...";
    await window.httpReady;
    const resp = await window.http.get("/api/dashboard/timeseries", {
      params: buildParams({ metrica: metric, agrupacion: group }),
      signal: controller.signal
    });
    const payload = resp?.data || {};
    updateChart(DashboardState.charts.timeseries, payload.labels || [], payload.values || []);
    const label = metric === "cantidadNotas" ? "# Notas" : "Ventas (S/)";
    if (DashboardState.charts.timeseries) {
      DashboardState.charts.timeseries.data.datasets[0].label = label;
      DashboardState.charts.timeseries.update();
    }
    if (status) status.textContent = payload.message || "";
  } catch (e) {
    if (e?.code === "ERR_CANCELED") return;
    console.error("Error cargando serie temporal", e?.response || e);
    updateChart(DashboardState.charts.timeseries, [], []);
    if (status) status.textContent = "No se pudo cargar";
  }
}

async function loadRanking() {
  const status = document.getElementById("rankingStatus");
  const dimension = document.getElementById("rankingDimension")?.value || "vendedores";
  const metric = document.getElementById("rankingMetric")?.value || "totalVentas";
  const top = document.getElementById("rankingTop")?.value || "10";
  abortRequest("ranking");
  const controller = new AbortController();
  DashboardState.controllers.ranking = controller;

  try {
    if (status) status.textContent = "Cargando...";
    await window.httpReady;
    const resp = await window.http.get("/api/dashboard/ranking", {
      params: buildParams({ dimension, metrica: metric, top }),
      signal: controller.signal
    });
    const payload = resp?.data || {};
    updateChart(DashboardState.charts.ranking, payload.labels || [], payload.values || []);
    const label = metric === "cantidad" ? "Cantidad" : "Ventas (S/)";
    if (DashboardState.charts.ranking) {
      DashboardState.charts.ranking.data.datasets[0].label = label;
      DashboardState.charts.ranking.update();
    }
    if (status) status.textContent = payload.message || "";
  } catch (e) {
    if (e?.code === "ERR_CANCELED") return;
    console.error("Error cargando ranking", e?.response || e);
    updateChart(DashboardState.charts.ranking, [], []);
    if (status) status.textContent = "No se pudo cargar";
  }
}

async function loadDistribution() {
  const status = document.getElementById("distributionStatus");
  const tipo = document.getElementById("distributionType")?.value || "estado_nota";
  abortRequest("distribution");
  const controller = new AbortController();
  DashboardState.controllers.distribution = controller;

  try {
    if (status) status.textContent = "Cargando...";
    await window.httpReady;
    const resp = await window.http.get("/api/dashboard/distribution", {
      params: buildParams({ tipo }),
      signal: controller.signal
    });
    const payload = resp?.data || {};
    updateChart(DashboardState.charts.distribution, payload.labels || [], payload.values || []);
    if (status) status.textContent = payload.message || "";
  } catch (e) {
    if (e?.code === "ERR_CANCELED") return;
    console.error("Error cargando distribucion", e?.response || e);
    updateChart(DashboardState.charts.distribution, [], []);
    if (status) status.textContent = "No se pudo cargar";
  }
}

async function loadActivities(reset = false) {
  const tbody = document.getElementById("dashboardActivitiesBody");
  if (!tbody) return;
  syncFilters();
  const tipos = getSelectedActivityTypes();
  if (!tipos.length) {
    DashboardState.activities.items = [];
    DashboardState.activities.hasMore = false;
    DashboardState.activities.loading = false;
    renderActivities("Selecciona al menos un tipo.");
    return;
  }

  if (reset) {
    DashboardState.activities.items = [];
    DashboardState.activities.offset = 0;
    DashboardState.activities.hasMore = true;
  }
  if (!DashboardState.activities.hasMore && !reset) {
    return;
  }

  abortRequest("activities");
  const controller = new AbortController();
  DashboardState.controllers.activities = controller;
  DashboardState.activities.loading = true;
  renderActivities();

  try {
    await window.httpReady;
    const params = buildParams();
    if (params.fechaInicio) {
      params.desde = params.fechaInicio;
      delete params.fechaInicio;
    }
    if (params.fechaFin) {
      params.hasta = params.fechaFin;
      delete params.fechaFin;
    }
    params.tipos = tipos.join(",");
    params.offset = DashboardState.activities.offset;
    params.limit = DashboardState.activities.limit;

    const resp = await window.http.get("/api/dashboard/actividades-recientes", {
      params,
      signal: controller.signal
    });
    const data = Array.isArray(resp?.data) ? resp.data : [];
    if (reset) {
      DashboardState.activities.items = data;
    } else {
      DashboardState.activities.items = DashboardState.activities.items.concat(data);
    }
    DashboardState.activities.offset = DashboardState.activities.items.length;
    DashboardState.activities.hasMore = data.length >= DashboardState.activities.limit;
    DashboardState.activities.loading = false;
    renderActivities();
  } catch (e) {
    if (e?.code === "ERR_CANCELED") return;
    console.error("Error cargando actividades", e?.response || e);
    DashboardState.activities.loading = false;
    renderActivities("No se pudieron cargar actividades.");
  }
}

function renderActivities(emptyMessage) {
  const tbody = document.getElementById("dashboardActivitiesBody");
  const moreBtn = document.getElementById("dashboardActivitiesMore");
  if (!tbody) return;
  const { items, loading, hasMore } = DashboardState.activities;

  if (loading && !items.length && !emptyMessage) {
    tbody.innerHTML = '<tr><td colspan="6" class="px-3 py-6 text-center text-sm text-slate-400">Cargando actividades...</td></tr>';
  } else if (!items.length) {
    const mensaje = emptyMessage || "Sin actividades recientes.";
    tbody.innerHTML = `<tr><td colspan="6" class="px-3 py-6 text-center text-sm text-slate-400">${escapeHtml(mensaje)}</td></tr>`;
  } else {
    tbody.innerHTML = items.map((item) => {
      const fecha = formatActividadFecha(item.fecha);
      const tipoBadge = renderActivityTypeBadge(item.tipo);
      const referencia = escapeHtml(item.referencia || "-");
      const usuario = escapeHtml(item.usuarioNombre || "-");
      const estado = item.estado
        ? `<span class="inline-flex items-center rounded-full bg-slate-100 px-2 py-0.5 text-xs font-semibold text-slate-600 ring-1 ring-slate-200">${escapeHtml(item.estado)}</span>`
        : "-";
      const url = item.urlDetalle || "";
      const action = url
        ? `<a class="inline-flex items-center justify-center rounded-full border border-slate-200 bg-white px-3 py-1 text-xs font-semibold text-slate-600 shadow-sm transition hover:border-slate-300 hover:text-slate-800" href="${escapeHtml(url)}" target="_blank" rel="noopener noreferrer">Ver</a>`
        : "-";
      return `
        <tr class="transition hover:bg-slate-50">
          <td class="px-3 py-3 text-slate-700">${escapeHtml(fecha)}</td>
          <td class="px-3 py-3">${tipoBadge}</td>
          <td class="px-3 py-3 text-slate-700">${referencia}</td>
          <td class="px-3 py-3 text-slate-600">${usuario}</td>
          <td class="px-3 py-3 text-slate-600">${estado}</td>
          <td class="px-3 py-3 text-right">${action}</td>
        </tr>
      `;
    }).join("");
  }

  if (moreBtn) {
    if (hasMore && !emptyMessage) {
      moreBtn.classList.remove("hidden");
      moreBtn.disabled = loading;
      moreBtn.textContent = loading ? "Cargando..." : "Ver mas";
    } else {
      moreBtn.classList.add("hidden");
    }
  }
}

function getSelectedActivityTypes() {
  const inputs = document.querySelectorAll('input[name="dashboardActivityType"]:checked');
  return Array.from(inputs).map((input) => String(input.value || "").trim()).filter(Boolean);
}

function labelForActivityType(value) {
  switch (String(value || "").toLowerCase()) {
    case "nota_pedido":
      return "Nota pedido";
    case "comprobantes":
      return "Comprobante";
    case "guia_remision":
      return "Guia remision";
    case "kardex":
      return "Kardex";
    default:
      return value || "-";
  }
}

function renderActivityTypeBadge(value) {
  const label = labelForActivityType(value);
  const normalized = String(value || "").toLowerCase();
  let classes = "bg-slate-100 text-slate-600 ring-slate-200";
  if (normalized === "nota_pedido") {
    classes = "bg-sky-50 text-sky-700 ring-sky-200";
  } else if (normalized === "comprobantes") {
    classes = "bg-emerald-50 text-emerald-700 ring-emerald-200";
  } else if (normalized === "guia_remision") {
    classes = "bg-amber-100 text-amber-700 ring-amber-200";
  } else if (normalized === "kardex") {
    classes = "bg-slate-100 text-slate-600 ring-slate-200";
  }
  return `<span class="inline-flex items-center rounded-full px-2 py-0.5 text-xs font-semibold ring-1 ${classes}">${escapeHtml(label)}</span>`;
}

function formatActividadFecha(value) {
  if (!value) return "-";
  if (typeof value === "string") {
    if (value.includes("T")) {
      return value.replace("T", " ").slice(0, 16);
    }
    return value;
  }
  try {
    return new Date(value).toLocaleString("es-PE");
  } catch (e) {
    return "-";
  }
}

function updateChart(chart, labels, values) {
  if (!chart) return;
  chart.data.labels = labels;
  chart.data.datasets[0].data = values;
  chart.update();
}

function abortRequest(key) {
  const controller = DashboardState.controllers[key];
  if (controller) {
    controller.abort();
    DashboardState.controllers[key] = null;
  }
}

function formatCurrency(valor) {
  const num = Number(valor || 0);
  return `S/ ${num.toFixed(2)}`;
}

function formatNumber(valor) {
  if (valor == null) return "0";
  return Number(valor).toLocaleString("es-PE");
}

function formatDateInput(date) {
  const year = date.getFullYear();
  const month = String(date.getMonth() + 1).padStart(2, "0");
  const day = String(date.getDate()).padStart(2, "0");
  return `${year}-${month}-${day}`;
}

function labelForMetric(metric) {
  switch (metric) {
    case "cantidadNotas":
      return "# Notas";
    case "ticketPromedio":
      return "Ticket Promedio";
    case "topVendedor":
      return "Top Vendedor";
    case "topCliente":
      return "Top Cliente";
    case "crecimientoPct":
      return "% Crecimiento";
    default:
      return "Ventas (S/)";
  }
}

function escapeHtml(value) {
  const str = value == null ? "" : String(value);
  return str
    .replace(/&/g, "&amp;")
    .replace(/</g, "&lt;")
    .replace(/>/g, "&gt;")
    .replace(/\"/g, "&quot;")
    .replace(/'/g, "&#39;");
}
