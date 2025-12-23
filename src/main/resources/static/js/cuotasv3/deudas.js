let deudasState = {
  clientes: [],
  clienteSeleccionado: null,
  comprobantes: [],
  comprobanteSeleccionado: null,
  cuotas: [],
  pagos: [],
  seleccionCuotas: new Map(),
};

document.addEventListener("DOMContentLoaded", () => {
  const searchInput = document.getElementById("clienteSearch");
  const filterSelect = document.getElementById("clienteFilter");
  const abrirPagoBtn = document.getElementById("abrirPagoBtn");
  const agregarEvidenciaBtn = document.getElementById("agregarEvidenciaBtn");
  const guardarPagoBtn = document.getElementById("guardarPagoBtn");

  searchInput?.addEventListener("input", renderClientes);
  filterSelect?.addEventListener("change", renderClientes);
  abrirPagoBtn?.addEventListener("click", abrirModalPago);
  agregarEvidenciaBtn?.addEventListener("click", agregarEvidencia);
  guardarPagoBtn?.addEventListener("click", registrarPago);

  cargarClientes();
});

async function getHttp() {
  if (window.httpReady) {
    return window.httpReady;
  }
  return null;
}

async function cargarClientes() {
  const list = document.getElementById("clientesList");
  if (list) {
    list.innerHTML = '<div class="deudas-empty">Cargando clientes...</div>';
  }
  try {
    const http = await getHttp();
    const response = http ? await http.get("/api/deudas/clientes") : await fetchJson("/api/deudas/clientes");
    deudasState.clientes = response?.data || response || [];
    renderClientes();
  } catch (error) {
    showError(error, "No se pudieron cargar los clientes");
    if (list) {
      list.innerHTML = '<div class="deudas-empty">Error al cargar clientes</div>';
    }
  }
}

function renderClientes() {
  const list = document.getElementById("clientesList");
  const count = document.getElementById("clientesCount");
  if (!list || !count) return;

  const term = (document.getElementById("clienteSearch")?.value || "").toLowerCase();
  const filtro = document.getElementById("clienteFilter")?.value || "todos";
  let clientes = deudasState.clientes || [];

  clientes = clientes.filter((cliente) => {
    const hayVencidas = (cliente.cantCuotasVencidas || 0) > 0;
    const hayPendientes = (cliente.cantCuotasPendientes || 0) > 0;
    if (filtro === "vencidos" && !hayVencidas) return false;
    if (filtro === "pendientes" && !hayPendientes) return false;
    if (!term) return true;
    const doc = (cliente.documento || "").toLowerCase();
    const nombre = (cliente.nombre || "").toLowerCase();
    return doc.includes(term) || nombre.includes(term);
  });

  count.textContent = clientes.length;
  if (!clientes.length) {
    list.innerHTML = '<div class="deudas-empty">Sin clientes con deuda</div>';
    return;
  }

  list.innerHTML = "";
  clientes.forEach((cliente) => {
    const card = document.createElement("div");
    card.className = "deudas-card";
    if (deudasState.clienteSeleccionado?.clienteId === cliente.clienteId) {
      card.classList.add("active");
    }
    card.innerHTML = `
      <h6>${escapeHtml(cliente.nombre || "")}</h6>
      <small>${escapeHtml(cliente.documento || "")}</small>
      <div class="deudas-meta mt-2">
        <span>Deuda: ${formatMoney(cliente.totalDeudaPendiente)}</span>
        <span>Vencidas: ${cliente.cantCuotasVencidas || 0}</span>
      </div>
      <div class="deudas-meta mt-1">
        <span>Pendientes: ${cliente.cantCuotasPendientes || 0}</span>
        <span>Ult. venc.: ${formatDate(cliente.ultimoVencimiento)}</span>
      </div>
      <div class="deudas-meta mt-1">
        <span>Prox. venc.: ${formatDate(cliente.proximoVencimiento)}</span>
      </div>
    `;
    card.addEventListener("click", () => seleccionarCliente(cliente));
    list.appendChild(card);
  });
}

async function seleccionarCliente(cliente) {
  deudasState.clienteSeleccionado = cliente;
  deudasState.comprobanteSeleccionado = null;
  deudasState.cuotas = [];
  deudasState.pagos = [];
  deudasState.seleccionCuotas.clear();
  renderClientes();
  renderComprobantes();
  renderCuotas();
  renderPagos();
  await cargarComprobantes(cliente.clienteId);
}

async function cargarComprobantes(clienteId) {
  const list = document.getElementById("comprobantesList");
  if (list) {
    list.innerHTML = '<div class="deudas-empty">Cargando comprobantes...</div>';
  }
  try {
    const http = await getHttp();
    const response = http ? await http.get(`/api/deudas/clientes/${clienteId}/comprobantes`)
      : await fetchJson(`/api/deudas/clientes/${clienteId}/comprobantes`);
    deudasState.comprobantes = response?.data || response || [];
    renderComprobantes();
  } catch (error) {
    showError(error, "No se pudieron cargar los comprobantes");
    if (list) {
      list.innerHTML = '<div class="deudas-empty">Error al cargar comprobantes</div>';
    }
  }
}

function renderComprobantes() {
  const list = document.getElementById("comprobantesList");
  const count = document.getElementById("comprobantesCount");
  const label = document.getElementById("clienteSeleccionadoLabel");
  if (!list || !count || !label) return;

  const cliente = deudasState.clienteSeleccionado;
  if (!cliente) {
    label.textContent = "Selecciona un cliente";
    list.innerHTML = '<div class="deudas-empty">Sin cliente seleccionado</div>';
    count.textContent = "0";
    return;
  }

  label.textContent = cliente.nombre || "Cliente seleccionado";
  const comprobantes = deudasState.comprobantes || [];
  count.textContent = comprobantes.length;

  if (!comprobantes.length) {
    list.innerHTML = '<div class="deudas-empty">Sin comprobantes de credito</div>';
    return;
  }

  list.innerHTML = "";
  comprobantes.forEach((comp) => {
    const card = document.createElement("div");
    card.className = "deudas-card";
    if (deudasState.comprobanteSeleccionado?.comprobanteId === comp.comprobanteId) {
      card.classList.add("active");
    }
    card.innerHTML = `
      <h6>${escapeHtml(comp.numero || "")}</h6>
      <small>Emision: ${formatDateTime(comp.fechaEmisionReal)}</small>
      <div class="deudas-meta mt-2">
        <span>Total: ${formatMoney(comp.total)}</span>
        <span>Pagado: ${formatMoney(comp.totalPagado)}</span>
      </div>
      <div class="deudas-meta mt-1">
        <span>Saldo: ${formatMoney(comp.saldo)}</span>
        <span>${renderEstado(comp.estado)}</span>
      </div>
    `;
    card.addEventListener("click", () => seleccionarComprobante(comp));
    list.appendChild(card);
  });
}

async function seleccionarComprobante(comprobante) {
  deudasState.comprobanteSeleccionado = comprobante;
  deudasState.seleccionCuotas.clear();
  renderComprobantes();
  renderCuotas();
  renderPagos();
  await Promise.all([
    cargarCuotas(comprobante.comprobanteId),
    cargarPagos(comprobante.comprobanteId)
  ]);
}

async function cargarCuotas(comprobanteId) {
  const tbody = document.getElementById("cuotasTable");
  if (tbody) {
    tbody.innerHTML = '<tr><td colspan="7" class="text-center text-muted">Cargando cuotas...</td></tr>';
  }
  try {
    const http = await getHttp();
    const response = http ? await http.get(`/api/deudas/comprobantes/${comprobanteId}/cuotas`)
      : await fetchJson(`/api/deudas/comprobantes/${comprobanteId}/cuotas`);
    const data = response?.data || response || {};
    deudasState.cuotas = data.cuotas || [];
    deudasState.resumen = data.resumen || null;
    renderCuotas();
  } catch (error) {
    showError(error, "No se pudieron cargar las cuotas");
    if (tbody) {
      tbody.innerHTML = '<tr><td colspan="7" class="text-center text-muted">Error al cargar cuotas</td></tr>';
    }
  }
}

function renderCuotas() {
  const tbody = document.getElementById("cuotasTable");
  const label = document.getElementById("comprobanteSeleccionadoLabel");
  const resumenTotal = document.getElementById("resumenTotal");
  const resumenPagado = document.getElementById("resumenPagado");
  const resumenSaldo = document.getElementById("resumenSaldo");
  const abrirPagoBtn = document.getElementById("abrirPagoBtn");

  if (!tbody || !label) return;

  const comprobante = deudasState.comprobanteSeleccionado;
  if (!comprobante) {
    label.textContent = "Selecciona un comprobante";
    tbody.innerHTML = '<tr><td colspan="7" class="text-center text-muted">Sin comprobante seleccionado</td></tr>';
    if (abrirPagoBtn) abrirPagoBtn.disabled = true;
    actualizarResumen(null);
    return;
  }

  label.textContent = comprobante.numero || "Comprobante seleccionado";
  const cuotas = deudasState.cuotas || [];

  actualizarResumen(deudasState.resumen);

  if (!cuotas.length) {
    tbody.innerHTML = '<tr><td colspan="7" class="text-center text-muted">Sin cuotas registradas</td></tr>';
    if (abrirPagoBtn) abrirPagoBtn.disabled = true;
    return;
  }

  tbody.innerHTML = "";
  cuotas.forEach((cuota) => {
    const tr = document.createElement("tr");
    const saldo = Number(cuota.saldo || 0);
    const estaSeleccionada = deudasState.seleccionCuotas.has(cuota.cuotaId);
    if (estaSeleccionada) {
      tr.classList.add("is-selected");
    }
    const puedeSeleccionar = saldo > 0 && cuota.estado !== "ANULADA";
    tr.innerHTML = `
      <td>
        <input type="checkbox" class="form-check-input" ${estaSeleccionada ? "checked" : ""} ${puedeSeleccionar ? "" : "disabled"}>
      </td>
      <td>${cuota.nroCuota}</td>
      <td>${formatDate(cuota.fechaVencimiento)}</td>
      <td>${formatMoney(cuota.monto)}</td>
      <td>${formatMoney(cuota.montoPagado)}</td>
      <td>${formatMoney(cuota.saldo)}</td>
      <td>${estadoPill(cuota.estado)}</td>
    `;
    const checkbox = tr.querySelector("input");
    if (checkbox) {
      checkbox.addEventListener("change", (event) => {
        if (event.target.checked) {
          deudasState.seleccionCuotas.set(cuota.cuotaId, cuota);
        } else {
          deudasState.seleccionCuotas.delete(cuota.cuotaId);
        }
        renderCuotas();
      });
    }
    tbody.appendChild(tr);
  });

  if (abrirPagoBtn) {
    abrirPagoBtn.disabled = deudasState.seleccionCuotas.size === 0;
  }
}

function actualizarResumen(resumen) {
  const resumenTotal = document.getElementById("resumenTotal");
  const resumenPagado = document.getElementById("resumenPagado");
  const resumenSaldo = document.getElementById("resumenSaldo");
  if (!resumenTotal || !resumenPagado || !resumenSaldo) return;

  if (!resumen) {
    resumenTotal.textContent = "-";
    resumenPagado.textContent = "-";
    resumenSaldo.textContent = "-";
    return;
  }
  resumenTotal.textContent = formatMoney(resumen.total);
  resumenPagado.textContent = formatMoney(resumen.totalPagado);
  resumenSaldo.textContent = formatMoney(resumen.totalSaldo);
}

async function cargarPagos(comprobanteId) {
  const list = document.getElementById("pagosList");
  if (list) {
    list.innerHTML = '<div class="deudas-empty">Cargando pagos...</div>';
  }
  try {
    const http = await getHttp();
    const response = http ? await http.get(`/api/deudas/comprobantes/${comprobanteId}/pagos`)
      : await fetchJson(`/api/deudas/comprobantes/${comprobanteId}/pagos`);
    deudasState.pagos = response?.data || response || [];
    renderPagos();
  } catch (error) {
    showError(error, "No se pudieron cargar los pagos");
    if (list) {
      list.innerHTML = '<div class="deudas-empty">Error al cargar pagos</div>';
    }
  }
}

function renderPagos() {
  const list = document.getElementById("pagosList");
  if (!list) return;

  const comprobante = deudasState.comprobanteSeleccionado;
  if (!comprobante) {
    list.innerHTML = '<div class="deudas-empty">Selecciona un comprobante</div>';
    return;
  }

  const pagos = deudasState.pagos || [];
  if (!pagos.length) {
    list.innerHTML = '<div class="deudas-empty">Sin pagos registrados</div>';
    return;
  }

  list.innerHTML = "";
  pagos.forEach((pago) => {
    const card = document.createElement("div");
    card.className = "pago-card";
    const evidenciasHtml = renderEvidencias(pago.evidencias || []);
    const detalleHtml = (pago.detalle || []).map((det) => {
      return `<li>Cuota ${det.nroCuota}: ${formatMoney(det.montoAplicado)}</li>`;
    }).join("");

    card.innerHTML = `
      <div class="d-flex justify-content-between align-items-start">
        <div>
          <h6 class="mb-1">${formatDateTime(pago.fechaPago)}</h6>
          <small class="text-muted">${escapeHtml(pago.banco || "-")} - Ref: ${escapeHtml(pago.referenciaBanco || "-")}</small>
        </div>
        <strong>${formatMoney(pago.montoTotal)}</strong>
      </div>
      <div class="mt-2">
        <small class="text-muted">Usuario: ${escapeHtml(pago.usuarioNombre || "-")}</small>
      </div>
      ${pago.observacion ? `<div class="mt-1"><small class="text-muted">Obs: ${escapeHtml(pago.observacion)}</small></div>` : ""}
      <div class="mt-2">
        <div class="pago-evidencias">${evidenciasHtml || '<span class="text-muted">Sin evidencias</span>'}</div>
      </div>
      <div class="mt-2">
        <ul class="mb-0">${detalleHtml}</ul>
      </div>
    `;
    list.appendChild(card);
  });
}

function abrirModalPago() {
  const modalEl = document.getElementById("pagoModal");
  if (!modalEl || !window.bootstrap?.Modal) return;

  const comprobante = deudasState.comprobanteSeleccionado;
  if (!comprobante) return;

  const detalle = document.getElementById("pagoDetalle");
  detalle.innerHTML = "";

  deudasState.seleccionCuotas.forEach((cuota) => {
    const tr = document.createElement("tr");
    tr.dataset.cuotaId = cuota.cuotaId;
    tr.innerHTML = `
      <td>${cuota.nroCuota}</td>
      <td>${formatMoney(cuota.saldo)}</td>
      <td>
        <input type="number" class="form-control form-control-sm" min="0" step="0.01" value="${formatNumber(cuota.saldo)}">
      </td>
    `;
    const input = tr.querySelector("input");
    input.addEventListener("input", actualizarMontoTotal);
    detalle.appendChild(tr);
  });

  document.getElementById("pagoModalComprobante").textContent = comprobante.numero || "";
  document.getElementById("pagoFecha").value = toDatetimeLocal(new Date());
  document.getElementById("pagoBanco").value = "";
  document.getElementById("pagoReferencia").value = "";
  document.getElementById("pagoObservacion").value = "";

  const evidenciasList = document.getElementById("evidenciasList");
  evidenciasList.innerHTML = "";
  agregarEvidencia();

  actualizarMontoTotal();
  const modal = bootstrap.Modal.getOrCreateInstance(modalEl);
  modal.show();
}

function agregarEvidencia() {
  const container = document.getElementById("evidenciasList");
  if (!container) return;

  const row = document.createElement("div");
  row.className = "row g-2 align-items-end evid-row mb-2";
  row.innerHTML = `
    <div class="col-md-5">
      <label class="form-label">URL</label>
      <input type="text" class="form-control form-control-sm" placeholder="https://...">
    </div>
    <div class="col-md-4">
      <label class="form-label">Nombre</label>
      <input type="text" class="form-control form-control-sm" placeholder="voucher.png">
    </div>
    <div class="col-md-2">
      <label class="form-label">Mime</label>
      <input type="text" class="form-control form-control-sm" placeholder="image/png">
    </div>
    <div class="col-md-1 d-flex">
      <button class="btn btn-outline-danger btn-sm mt-auto" type="button">
        <i class="bi bi-trash"></i>
      </button>
    </div>
  `;
  row.querySelector("button").addEventListener("click", () => row.remove());
  container.appendChild(row);
}

function actualizarMontoTotal() {
  const rows = document.querySelectorAll("#pagoDetalle tr");
  let total = 0;
  rows.forEach((row) => {
    const input = row.querySelector("input");
    const value = parseFloat(input?.value || "0");
    if (!Number.isNaN(value)) {
      total += value;
    }
  });
  document.getElementById("pagoMonto").value = formatNumber(total);
}

async function registrarPago() {
  const comprobante = deudasState.comprobanteSeleccionado;
  if (!comprobante) return;

  const detalleRows = Array.from(document.querySelectorAll("#pagoDetalle tr"));
  const detalle = detalleRows.map((row) => {
    const cuotaId = Number(row.dataset.cuotaId);
    const input = row.querySelector("input");
    const montoAplicado = parseFloat(input?.value || "0");
    return { cuotaId, montoAplicado };
  }).filter((item) => item.montoAplicado > 0);

  if (!detalle.length) {
    showToast("Selecciona al menos una cuota con monto valido", "warning");
    return;
  }

  const evidencias = Array.from(document.querySelectorAll("#evidenciasList .evid-row")).map((row) => {
    const inputs = row.querySelectorAll("input");
    return {
      url: inputs[0]?.value?.trim() || "",
      nombre: inputs[1]?.value?.trim() || "",
      mime: inputs[2]?.value?.trim() || ""
    };
  }).filter((item) => item.url || item.nombre || item.mime);

  const payload = {
    comprobanteId: comprobante.comprobanteId,
    fechaPago: document.getElementById("pagoFecha").value || null,
    moneda: document.getElementById("pagoMoneda").value,
    montoTotal: parseFloat(document.getElementById("pagoMonto").value || "0"),
    banco: document.getElementById("pagoBanco").value.trim(),
    referenciaBanco: document.getElementById("pagoReferencia").value.trim(),
    observacion: document.getElementById("pagoObservacion").value.trim(),
    evidencias,
    detalle
  };

  if (!payload.referenciaBanco) {
    showToast("Referencia bancaria requerida", "warning");
    return;
  }

  try {
    const http = await getHttp();
    const response = http ? await http.post("/api/deudas/pagos", payload)
      : await fetchJson("/api/deudas/pagos", "POST", payload);
    const data = response?.data || response || {};
    const cuotasAplicadas = data.cuotas || [];
    const totalAplicado = payload.montoTotal || 0;
    const mensaje = `Se registro S/ ${formatNumber(totalAplicado)} aplicado a ${detalle.length} cuotas`;
    showToast(mensaje, "success");

    const modalEl = document.getElementById("pagoModal");
    if (modalEl && window.bootstrap?.Modal) {
      bootstrap.Modal.getOrCreateInstance(modalEl).hide();
    }

    deudasState.seleccionCuotas.clear();
    await cargarClientes();
    if (deudasState.clienteSeleccionado) {
      await cargarComprobantes(deudasState.clienteSeleccionado.clienteId);
    }
    if (comprobante) {
      await Promise.all([
        cargarCuotas(comprobante.comprobanteId),
        cargarPagos(comprobante.comprobanteId)
      ]);
    }
  } catch (error) {
    showError(error, "No se pudo registrar el pago");
  }
}

function renderEvidencias(evidencias) {
  if (!evidencias || evidencias.length === 0) {
    return "";
  }
  return evidencias.map((ev) => {
    const label = ev.nombre || ev.url || "Evidencia";
    const url = ev.url || "#";
    const meta = [ev.mime, formatDateTime(ev.fecha)].filter(Boolean).join(" | ");
    const metaHtml = meta ? `<small class="text-muted ms-1">${escapeHtml(meta)}</small>` : "";
    return `<a href="${escapeAttr(url)}" target="_blank" rel="noopener">` +
      `<i class="bi bi-paperclip"></i>${escapeHtml(label)}</a>${metaHtml}`;
  }).join(" ");
}

function estadoPill(estado) {
  const clase = {
    PAGADA: "estado-pagada",
    PENDIENTE: "estado-pendiente",
    VENCIDA: "estado-vencida",
    ANULADA: "estado-anulada"
  }[estado] || "estado-anulada";
  return `<span class="estado-pill ${clase}">${estado || "-"}</span>`;
}

function renderEstado(estado) {
  if (!estado) return "-";
  return estado.replace("_", " ");
}

function formatMoney(value) {
  const num = Number(value || 0);
  return `S/ ${num.toFixed(2)}`;
}

function formatNumber(value) {
  const num = Number(value || 0);
  return num.toFixed(2);
}

function formatDate(value) {
  if (!value) return "-";
  return value;
}

function formatDateTime(value) {
  if (!value) return "-";
  return value.replace("T", " ").substring(0, 16);
}

function toDatetimeLocal(date) {
  const pad = (n) => String(n).padStart(2, "0");
  return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())}T${pad(date.getHours())}:${pad(date.getMinutes())}`;
}

async function fetchJson(url, method = "GET", body = null) {
  const options = {
    method,
    headers: { "Content-Type": "application/json", "X-Requested-With": "XMLHttpRequest" },
    credentials: "include"
  };
  if (body) {
    options.body = JSON.stringify(body);
  }
  const res = await fetch(url, options);
  if (!res.ok) {
    const err = await res.json().catch(() => ({}));
    throw { response: { data: err, status: res.status } };
  }
  return res.json();
}

function showError(error, fallback) {
  const message = error?.response?.data?.message || error?.response?.data?.detail || fallback;
  showToast(message || fallback, "danger");
}

function showToast(message, type) {
  if (window.showToast) {
    window.showToast(message, 4000, type || "info");
  } else {
    alert(message);
  }
}

function escapeHtml(value) {
  return String(value || "").replace(/[&<>"']/g, (m) => ({
    "&": "&amp;",
    "<": "&lt;",
    ">": "&gt;",
    '"': "&quot;",
    "'": "&#39;",
  }[m]));
}

function escapeAttr(value) {
  return escapeHtml(value).replace(/"/g, "&quot;");
}
