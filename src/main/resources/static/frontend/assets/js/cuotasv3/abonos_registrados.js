let abonosState = {
  pagos: [],
  comprobanteId: null,
  comprobanteNumero: "",
  origen: ""
};

const EVIDENCIA_PRESIGN_ENDPOINT = "/api/deudas/pagos";

document.addEventListener("DOMContentLoaded", () => {
  const pagoSearch = document.getElementById("pagoSearch");
  pagoSearch?.addEventListener("input", renderPagos);
  document.addEventListener("click", manejarClickEvidencia);

  cargarContexto();
});

async function cargarContexto() {
  const params = new URLSearchParams(window.location.search);
  const comprobanteId = params.get("comprobanteId");
  const numero = params.get("numero") || "";
  const origen = params.get("origen") || "";

  const parsedId = comprobanteId ? Number(comprobanteId) : NaN;
  abonosState.comprobanteId = Number.isNaN(parsedId) ? null : parsedId;
  abonosState.comprobanteNumero = numero;
  abonosState.origen = origen;

  actualizarHeader();
  if (!abonosState.comprobanteId) {
    renderPagos();
    return;
  }
  await cargarPagos(abonosState.comprobanteId);
}

function actualizarHeader() {
  const copy = resolvePagoCopy();
  const title = document.getElementById("abonosTitle");
  const panelTitle = document.getElementById("abonosPanelTitle");
  const info = document.getElementById("abonosComprobanteInfo");
  const titulo = `${copy.capitalPlural} registrados`;
  if (title) title.textContent = titulo;
  if (panelTitle) panelTitle.textContent = titulo;
  if (info) {
    if (abonosState.comprobanteNumero) {
      info.textContent = `Comprobante ${abonosState.comprobanteNumero}`;
    } else if (abonosState.comprobanteId) {
      info.textContent = `Comprobante ${abonosState.comprobanteId}`;
    } else {
      info.textContent = "Comprobante";
    }
  }
}

async function getHttp() {
  if (window.httpReady) {
    return window.httpReady;
  }
  return null;
}

async function cargarPagos(comprobanteId) {
  const list = document.getElementById("pagosList");
  const copy = resolvePagoCopy();
  if (list) {
    list.innerHTML = renderEmptyState("bi-hourglass-split", `Cargando ${copy.plural}...`);
  }
  try {
    const http = await getHttp();
    const response = http ? await http.get(`/api/deudas/comprobantes/${comprobanteId}/pagos`)
      : await fetchJson(`/api/deudas/comprobantes/${comprobanteId}/pagos`);
    abonosState.pagos = response?.data || response || [];
    renderPagos();
  } catch (error) {
    showError(error, `No se pudieron cargar los ${copy.plural}`);
    if (list) {
      list.innerHTML = renderEmptyState("bi-exclamation-triangle", `Error al cargar ${copy.plural}`);
    }
  }
}

function renderPagos() {
  const list = document.getElementById("pagosList");
  const count = document.getElementById("pagosCount");
  if (!list) return;

  const copy = resolvePagoCopy();
  if (!abonosState.comprobanteId) {
    if (count) count.textContent = "0";
    list.innerHTML = renderEmptyState("bi-receipt", "Seleccione un comprobante");
    return;
  }

  const term = getSearchValue("pagoSearch");
  let pagos = abonosState.pagos || [];
  if (term) {
    pagos = pagos.filter((pago) => buildPagoSearchText(pago).includes(term));
  }
  if (count) count.textContent = String(pagos.length);

  if (!pagos.length) {
    list.innerHTML = renderEmptyState(
      "bi-cash-coin",
      term ? "Sin resultados" : `Sin ${copy.plural} registrados`
    );
    return;
  }

  list.innerHTML = "";
  pagos.forEach((pago) => {
    const card = document.createElement("div");
    card.className = "pago-card";
    const evidenciasHtml = renderEvidencias(pago.evidencias || [], pago.pagoId);
    const detalleHtml = (pago.detalle || []).map((det) => {
      const nro = det.nroCuota != null ? det.nroCuota : "-";
      return `<li>${copy.capital} ${nro}: ${formatMoney(det.montoAplicado)}</li>`;
    }).join("");
    const refLabel = copy.capital === "Abono" ? "Cuenta" : "Ref";
    card.innerHTML = `
      <div class="pago-card-header">
        <div class="min-w-0">
          <h6>${formatDateTime(pago.fechaPago)}</h6>
          <small>${escapeHtml(pago.banco || "-")} - ${refLabel}: ${escapeHtml(pago.referenciaBanco || "-")}</small>
        </div>
        <div class="pago-card-actions">
          <span class="pago-card-amount">${formatMoney(pago.montoTotal)}</span>
        </div>
      </div>
      <div class="pago-card-meta">Usuario: ${escapeHtml(pago.usuarioNombre || "-")}</div>
      ${pago.observacion ? `<div class="pago-card-meta">Obs: ${escapeHtml(pago.observacion)}</div>` : ""}
      <div class="pago-card-evidencias">
        <div class="d-flex flex-wrap gap-2">${evidenciasHtml || '<span class="text-muted small">Sin evidencias</span>'}</div>
      </div>
      <ul class="pago-card-detalle">${detalleHtml}</ul>
    `;
    list.appendChild(card);
  });
}

function resolvePagoCopy() {
  const esLetras = String(abonosState.origen || "").toUpperCase() === "LETRAS";
  return {
    singular: esLetras ? "letra" : "abono",
    plural: esLetras ? "letras" : "abonos",
    capital: esLetras ? "Letra" : "Abono",
    capitalPlural: esLetras ? "Letras" : "Abonos"
  };
}

function buildPagoSearchText(pago) {
  const parts = [
    pago?.banco,
    pago?.referenciaBanco,
    formatDateTime(pago?.fechaPago),
    pago?.usuarioNombre,
    pago?.observacion
  ];
  return parts
    .map((value) => String(value || ""))
    .filter((value) => value && value !== "-")
    .join(" ")
    .toLowerCase();
}

function getSearchValue(id) {
  return (document.getElementById(id)?.value || "").trim().toLowerCase();
}

function renderEmptyState(icon, text) {
  const safeText = escapeHtml(text || "");
  return `
    <div class="deudas-empty">
      <i class="bi ${icon}"></i>
      <span>${safeText}</span>
    </div>
  `;
}

function renderEvidencias(evidencias, pagoId) {
  if (!evidencias || evidencias.length === 0) {
    return "";
  }
  return evidencias.map((ev) => {
    const label = ev.nombre || ev.url || "Evidencia";
    const indice = ev.indice != null ? ev.indice : "";
    const url = ev.url || "";
    const meta = [ev.mime, formatDateTime(ev.fecha)].filter(Boolean).join(" | ");
    const metaHtml = meta ? `<span class="deudas-evidencia-meta">${escapeHtml(meta)}</span>` : "";
    const safePagoId = pagoId != null ? String(pagoId) : "";
    const indiceAttr = indice !== "" ? String(indice) : "";
    const dataAttrs = `data-pago-id="${escapeAttr(safePagoId)}" data-evidencia-index="${escapeAttr(indiceAttr)}" data-evidencia-url="${escapeAttr(url)}"`;
    return `<a href="#" class="pago-evidencia-link deudas-chip deudas-chip--muted" ${dataAttrs}>` +
      `<i class="bi bi-paperclip"></i>${escapeHtml(label)}</a>${metaHtml}`;
  }).join(" ");
}

async function manejarClickEvidencia(event) {
  const link = event.target.closest(".pago-evidencia-link");
  if (!link) return;
  event.preventDefault();
  event.stopPropagation();
  const pagoId = link.dataset.pagoId;
  const indice = link.dataset.evidenciaIndex;
  const rawUrl = link.dataset.evidenciaUrl;
  if (!pagoId || indice === "" || indice == null) {
    if (rawUrl) {
      const win = window.open(rawUrl, "_blank");
      if (win) win.opener = null;
    }
    return;
  }
  try {
    const presigned = await fetchEvidenciaPresign(pagoId, indice);
    const win = window.open(presigned, "_blank");
    if (win) win.opener = null;
  } catch (error) {
    showToastLocal(error?.message || "No se pudo abrir la evidencia", "danger");
  }
}

async function fetchEvidenciaPresign(pagoId, indice) {
  const fetchFn = window.authFetch || fetch;
  const resp = await fetchFn(`${EVIDENCIA_PRESIGN_ENDPOINT}/${pagoId}/evidencias/${indice}/presign`, {
    headers: { "X-Requested-With": "XMLHttpRequest" },
    credentials: "include"
  });
  if (!resp.ok) {
    const detail = await resp.json().catch(() => ({}));
    const msg = detail?.message || "No se pudo obtener la evidencia";
    throw new Error(msg);
  }
  const data = await resp.json();
  const url = data?.url || data?.presignedUrl || data?.presigned;
  if (!url) {
    throw new Error("No se obtuvo URL de evidencia");
  }
  return url;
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
  const fetchFn = window.authFetch || fetch;
  const res = await fetchFn(url, options);
  if (!res.ok) {
    const err = await res.json().catch(() => ({}));
    throw { response: { data: err, status: res.status } };
  }
  if (res.status === 204) {
    return null;
  }
  const contentType = res.headers.get("content-type") || "";
  if (!contentType.includes("application/json")) {
    return null;
  }
  return res.json();
}

function showError(error, fallback) {
  const message = error?.response?.data?.message || error?.response?.data?.detail || fallback;
  showToastLocal(message || fallback, "danger");
}

function showToastLocal(message, type) {
  if (window.UIFeedback?.toast) {
    window.UIFeedback.toast(message, { type: type || "info" });
    return;
  }
  if (typeof window.showToast === "function") {
    window.showToast(message, 4000, type || "info");
    return;
  }
  alert(message);
}

function formatMoney(value) {
  const num = Number(value || 0);
  return `S/ ${num.toFixed(2)}`;
}

function formatDateTime(value) {
  if (!value) return "-";
  return value.replace("T", " ").substring(0, 16);
}

function escapeHtml(value) {
  return String(value || "").replace(/[&<>"']/g, (m) => ({
    "&": "&amp;",
    "<": "&lt;",
    ">": "&gt;",
    '"': "&quot;",
    "'": "&#39;"
  }[m]));
}

function escapeAttr(value) {
  return escapeHtml(value).replace(/"/g, "&quot;");
}
