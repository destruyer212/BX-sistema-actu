const SUNAT_LISTA_ESTADO = "EMITIDA";
const sunatCache = new Map();
let sunatDebugModal;
let sunatDebugState = { id: null, data: null };

document.addEventListener("DOMContentLoaded", () => {
  const refreshBtn = document.getElementById("sunatRefreshBtn");
  if (refreshBtn) {
    refreshBtn.addEventListener("click", cargarSunat);
  }
  const exportBtn = document.getElementById("sunatExportPdfBtn");
  if (exportBtn) {
    exportBtn.addEventListener("click", exportarSunatPdf);
  }
  const modalEl = document.getElementById("sunatDebugModal");
  if (modalEl && window.bootstrap?.Modal) {
    sunatDebugModal = new bootstrap.Modal(modalEl);
  }
  cargarSunat();
});

async function cargarSunat() {
  const estadoEl = document.getElementById("sunatEstado");
  const tbody = document.getElementById("sunatBody");
  if (!tbody) return;
  estadoEl.textContent = "Cargando documentos SUNAT...";
  try {
    const [compResult, ncResult, ndResult] = await Promise.allSettled([
      window.http.get("/api/comprobantes"),
      window.http.get("/api/notas-credito"),
      window.http.get("/api/notas-debito")
    ]);
    const comprobantes = extractList(compResult);
    const notasCredito = extractList(ncResult);
    const notasDebito = extractList(ndResult);
    console.info("[SUNAT] NC size", notasCredito.length, notasCredito[0]);
    console.info("[SUNAT] ND size", notasDebito.length, notasDebito[0]);
    const normalizados = [
      ...normalizarComprobantes(comprobantes),
      ...normalizarNotas(notasCredito, "NOTA_CREDITO"),
      ...normalizarNotas(notasDebito, "NOTA_DEBITO")
    ];
    normalizados.sort((a, b) => {
      const da = new Date(a.fechaEnvioSunat || a.fechaEmisionReal || a.fechaEmision || 0).getTime();
      const db = new Date(b.fechaEnvioSunat || b.fechaEmisionReal || b.fechaEmision || 0).getTime();
      if (da !== db) return db - da;
      return (b.id || 0) - (a.id || 0);
    });
    console.info("[SUNAT] rows final", normalizados.length);
    renderSunatTabla(normalizados);
    estadoEl.textContent = normalizados.length ? "" : "Sin documentos emitidos.";
  } catch (e) {
    console.error("Error cargando SUNAT", e?.response || e);
    estadoEl.textContent = e?.response?.data?.message || "No se pudieron cargar los documentos";
    tbody.innerHTML = '<tr><td colspan="9" class="text-center text-danger py-4">Error al cargar</td></tr>';
  }
}

function extractList(result) {
  if (result.status !== "fulfilled") return [];
  const data = result.value?.data;
  if (Array.isArray(data)) return data;
  if (Array.isArray(data?.content)) return data.content;
  if (Array.isArray(data?.data)) return data.data;
  console.warn("[SUNAT] payload shape inesperado:", data);
  return [];
}

function normalizarComprobantes(lista) {
  return lista
    .map(item => ({
      key: buildKey(item?.id, item?.tipo || "COMPROBANTE"),
      id: item?.id,
      tipoDocumento: item?.tipo || null,
      tipo: item?.tipo || null,
      numero: item?.numero,
      serie: item?.serie,
      correlativo: item?.correlativo,
      fechaEmision: item?.fechaEmisionReal || item?.fechaEmision,
      clienteNombre: item?.clienteNombre,
      clienteDocTipo: item?.clienteDocTipo,
      clienteDocNro: item?.clienteDocNro || item?.clienteDocumento,
      sunatEstado: item?.sunatEstado,
      sunatMensaje: item?.sunatMensaje,
      fechaEnvioSunat: item?.fechaEnvioSunat,
      fechaRespuestaSunat: item?.fechaRespuestaSunat,
      total: item?.total,
      estado: item?.estado
    }));
}

function normalizarNotas(lista, tipoDocumento) {
  return lista
    .map(item => ({
      key: buildKey(item?.id, tipoDocumento),
      id: item?.id,
      tipoDocumento,
      tipo: tipoDocumento,
      numero: item?.numero,
      serie: item?.serie,
      correlativo: item?.correlativo,
      fechaEmision: item?.fechaEmision,
      clienteNombre: item?.clienteNombre,
      clienteDocTipo: item?.clienteDocTipo,
      clienteDocNro: item?.clienteDocNro || item?.clienteDocumento,
      sunatEstado: item?.sunatEstado,
      sunatMensaje: item?.sunatMensaje,
      fechaEnvioSunat: item?.fechaEnvioSunat,
      fechaRespuestaSunat: item?.fechaRespuestaSunat,
      total: item?.total,
      estado: item?.estado
    }));
}

function buildKey(id, tipoDocumento) {
  if (id == null) return "";
  return `${tipoDocumento}:${id}`;
}

function renderSunatTabla(lista) {
  const tbody = document.getElementById("sunatBody");
  if (!tbody) return;
  if (!lista.length) {
    tbody.innerHTML = '<tr><td colspan="9" class="text-center text-muted py-4">Sin comprobantes</td></tr>';
    return;
  }
  sunatCache.clear();
  lista.forEach(item => {
    if (item?.key) {
      sunatCache.set(item.key, item);
    }
  });
  tbody.innerHTML = lista.map(item => {
    const numero = obtenerNumeroDisplay(item);
    const fechaEmision = formatearFechaHora(item.fechaEmisionReal || item.fechaEmision);
    const estado = renderSunatEstado(item.sunatEstado);
    const mensaje = truncarTexto(item.sunatMensaje, 40);
    const envio = formatearFechaHora(item.fechaEnvioSunat);
    const respuesta = formatearFechaHora(item.fechaRespuestaSunat);
    const accion = renderAccionSunat(item);
    const cliente = renderClienteSunat(item);
    return `
      <tr data-key="${item.key}">
        <td>${esc(numero)}</td>
        <td>${fechaEmision}</td>
        <td>${esc(item.tipoDocumento || item.tipo) || "-"}</td>
        <td>${cliente}</td>
        <td>${estado}</td>
        <td title="${esc(mensaje.full)}">${esc(mensaje.short)}</td>
        <td>${envio}</td>
        <td>${respuesta}</td>
        <td>${accion}</td>
      </tr>
    `;
  }).join("");
}

function renderAccionSunat(item) {
  const estado = (item.sunatEstado || "").toUpperCase();
  const numero = esc(obtenerNumeroDisplay(item));
  const tipoDocumento = item.tipoDocumento || item.tipo;
  const esNota = tipoDocumento === "NOTA_CREDITO" || tipoDocumento === "NOTA_DEBITO";
  const estadoDoc = String(item.estado || "").toUpperCase();
  const esAnulado = estadoDoc.startsWith("ANULAD");
  if (estadoDoc && estadoDoc !== SUNAT_LISTA_ESTADO) {
    const msg = esAnulado ? "Documento anulado" : "Primero emite";
    return `<span class="text-muted" title="${msg}">-</span>`;
  }
  if (!estadoDoc && estadoDoc !== "") {
    return `<span class="text-muted" title="Primero emite">-</span>`;
  }
  const enviarBtn = `
    <button class="btn btn-sm btn-outline-warning me-1" onclick="enviarSunat('${item.key}', '${tipoDocumento}', ${item.id}, this)" data-numero="${numero}">
      <span class="sunat-btn-text">${estado === "RECHAZADA" || estado === "ERROR" ? "Reintentar" : "Enviar a SUNAT"}</span>
    </button>
  `;
  const verBtn = `
    <button class="btn btn-sm btn-outline-primary" onclick="verSunat(${item.id})" title="Ver SUNAT">
      <i class="bi bi-eye"></i>
    </button>
  `;
  if (!estado || estado === "PENDIENTE") {
    return enviarBtn;
  }
  if (estado === "ERROR" || estado === "RECHAZADA") {
    return esNota ? enviarBtn : `${verBtn}${enviarBtn}`;
  }
  return esNota ? "-" : verBtn;
}

function resolveSunatEndpoint(tipoDocumento, id) {
  if (tipoDocumento === "NOTA_CREDITO") {
    return `/api/notas-credito/${id}/enviar-sunat`;
  }
  if (tipoDocumento === "NOTA_DEBITO") {
    return `/api/notas-debito/${id}/enviar-sunat`;
  }
  return `/api/comprobantes/${id}/enviar-sunat`;
}

function normalizarRespuestaSunat(data, tipoDocumento) {
  return {
    tipoDocumento,
    tipo: tipoDocumento,
    numero: data?.numero,
    serie: data?.serie,
    correlativo: data?.correlativo,
    sunatEstado: data?.sunatEstado,
    sunatMensaje: data?.sunatMensaje,
    fechaEnvioSunat: data?.fechaEnvioSunat,
    fechaRespuestaSunat: data?.fechaRespuestaSunat
  };
}

async function enviarSunat(key, tipoDocumento, id, btn) {
  const numero = btn?.dataset?.numero || id;
  const ok = await uiConfirm({
    title: "Enviar a SUNAT",
    message: `¿Enviar a SUNAT el comprobante ${numero}?`,
    confirmText: "Enviar",
    cancelText: "Cancelar",
    variant: "warning"
  });
  if (!ok) return;
  if (btn) {
    btn.disabled = true;
    btn.innerHTML = '<span class="spinner-border spinner-border-sm me-1"></span>Enviando';
  }
  try {
    const token = window.AuthGuard?.getToken ? AuthGuard.getToken() : localStorage.getItem("AUTH_TOKEN");
    const config = token ? { headers: { Authorization: `Bearer ${token}` } } : undefined;
    const endpoint = resolveSunatEndpoint(tipoDocumento, id);
    const resp = await window.http.post(endpoint, null, config);
    const data = resp.data || {};
    if (data.sunatEstado === "ACEPTADA") {
      toastSuccess("Enviado y ACEPTADO por SUNAT");
    } else {
      toastError(`SUNAT rechazó: ${data.sunatMensaje || "Error"}`);
    }
    actualizarFilaSunat(key, normalizarRespuestaSunat(data, tipoDocumento));
  } catch (e) {
    console.error("Error enviando SUNAT", e?.response || e);
    const msg = e?.response?.data?.message
      || "Error al enviar a SUNAT (500). Revisa el log del servidor.";
    toastError(msg);
  } finally {
    if (btn) {
      btn.disabled = false;
      btn.innerHTML = '<span class="sunat-btn-text">Enviar a SUNAT</span>';
    }
  }
}

function actualizarFilaSunat(key, data) {
  const row = document.querySelector(`tr[data-key="${key}"]`);
  if (!row) {
    cargarSunat();
    return;
  }
  const existente = sunatCache.get(key) || {};
  const merged = { ...existente, ...data, key };
  sunatCache.set(key, merged);
  const estadoCell = row.children[4];
  const mensajeCell = row.children[5];
  const envioCell = row.children[6];
  const respuestaCell = row.children[7];
  const accionCell = row.children[8];

  if (estadoCell) estadoCell.innerHTML = renderSunatEstado(merged.sunatEstado);
  if (mensajeCell) {
    const mensaje = truncarTexto(merged.sunatMensaje, 40);
    mensajeCell.textContent = mensaje.short;
    mensajeCell.title = mensaje.full;
  }
  if (envioCell) envioCell.textContent = formatearFechaHora(merged.fechaEnvioSunat);
  if (respuestaCell) respuestaCell.textContent = formatearFechaHora(merged.fechaRespuestaSunat);
  if (accionCell) accionCell.innerHTML = renderAccionSunat(merged);
}

async function verSunat(id) {
  const loader = document.getElementById("sunatDebugLoader");
  const content = document.getElementById("sunatDebugContent");
  const errorBox = document.getElementById("sunatDebugError");
  if (loader) loader.classList.remove("d-none");
  if (content) content.classList.add("d-none");
  if (errorBox) {
    errorBox.classList.add("d-none");
    errorBox.textContent = "";
  }
  sunatDebugState = { id, data: null };
  if (sunatDebugModal) {
    sunatDebugModal.show();
  }
  let ok = false;
  try {
    const config = getAuthConfig();
    const resp = await window.http.get(`/api/comprobantes/${id}/sunat-debug`, config);
    sunatDebugState = { id, data: resp.data || {} };
    renderSunatDebugModal(resp.data || {});
    ok = true;
  } catch (e) {
    const status = e?.response?.status;
    if (errorBox) {
      errorBox.classList.remove("d-none");
      if (status === 403) {
        errorBox.textContent = "SUNAT debug disabled";
      } else if (status === 409) {
        errorBox.textContent = e?.response?.data?.message || "No hay UBL guardado para este comprobante";
      } else {
        errorBox.textContent = "No se pudo cargar el detalle SUNAT";
      }
    }
  } finally {
    if (loader) loader.classList.add("d-none");
    if (content) content.classList.toggle("d-none", !ok);
  }
}

function renderSunatDebugModal(data) {
  const ubl = data.ubl || {};
  const header = ubl.header || {};
  const supplier = header.supplier || {};
  const customer = header.customer || {};
  const totals = ubl.totals || {};
  const paymentTerms = Array.isArray(ubl.paymentTerms) ? ubl.paymentTerms : [];

  setText("sunatTipoValue", header.invoiceTypeCode || "-");
  setText("sunatSerieCorrelativoValue", header.id || "-");
  setText("sunatFechaEmisionValue", header.issueDate || "-");
  setText("sunatHoraEmisionValue", header.issueTime || "-");
  setText("sunatMonedaValue", header.currency || "-");
  setText("sunatRucEmisorValue", formatDoc(supplier.docType, supplier.docNumber));
  setText("sunatClienteValue", formatDoc(customer.docType, customer.docNumber));
  setText("sunatClienteNombreValue", customer.name || "-");
  setText("sunatClienteDireccionValue", formatAddress(customer.address));

  setText("sunatSubtotalValue", formatearMonto(totals.lineExtensionAmount));
  setText("sunatIgvValue", formatearMonto(totals.taxAmount));
  setText("sunatTotalValue", formatearMonto(totals.payableAmount));

  renderPaymentTerms(paymentTerms);
  renderItems(Array.isArray(ubl.items) ? ubl.items : []);

}

function renderPaymentTerms(terms) {
  const section = document.getElementById("sunatCuotasSection");
  const tbody = document.getElementById("sunatCuotasBody");
  if (!section || !tbody) return;
  if (!Array.isArray(terms) || !terms.length) {
    section.classList.add("d-none");
    tbody.innerHTML = "";
    return;
  }
  section.classList.remove("d-none");
  tbody.innerHTML = terms.map(t => `
    <tr>
      <td>${esc(t.id || "-")}</td>
      <td>${esc(t.paymentMeansId || "-")}</td>
      <td>${formatearMonto(t.amount)}</td>
      <td>${esc(t.dueDate || "-")}</td>
    </tr>
  `).join("");
}

function renderItems(items) {
  const tbody = document.getElementById("sunatItemsBody");
  const skuHeader = document.getElementById("sunatSkuHeader");
  if (!tbody) return;
  if (!Array.isArray(items) || !items.length) {
    if (skuHeader) {
      skuHeader.classList.add("d-none");
    }
    tbody.innerHTML = '<tr><td colspan="5" class="text-center text-muted">Sin items</td></tr>';
    return;
  }
  const hasSku = items.some(it => Boolean(it.itemId));
  if (skuHeader) {
    skuHeader.classList.toggle("d-none", !hasSku);
  }
  const skuCell = (value) => hasSku ? `<td class="sunat-sku-col">${esc(value || "-")}</td>` : "";
  tbody.innerHTML = items.map(it => `
    <tr>
      <td>${esc(it.lineId || "-")}</td>
      ${skuCell(it.itemId)}
      <td>${esc(it.description || "-")}</td>
      <td>${esc(it.quantity || 0)}</td>
      <td>${formatearMonto(it.lineExtensionAmount)}</td>
      <td>${formatearMonto(it.taxAmount)}</td>
    </tr>
  `).join("");
  if (!hasSku) {
    const rows = tbody.querySelectorAll(".sunat-sku-col");
    rows.forEach(el => el.classList.add("d-none"));
  }
}

function exportarSunatPdf() {
  if (!window.jspdf?.jsPDF) {
    toastError("No se pudo cargar jsPDF");
    return;
  }
  const data = sunatDebugState.data || {};
  const ubl = data.ubl || {};
  if (!ubl || !Object.keys(ubl).length) {
    toastError("No hay datos para exportar");
    return;
  }
  const header = ubl.header || {};
  const totals = ubl.totals || {};
  const doc = new window.jspdf.jsPDF();
  let y = 12;
  const addLine = (text) => {
    const lines = doc.splitTextToSize(text, 180);
    lines.forEach(line => {
      doc.text(line, 14, y);
      y += 6;
      if (y > 280) {
        doc.addPage();
        y = 12;
      }
    });
  };
  addLine("SUNAT - Detalle de comprobante");
  addLine(`Tipo: ${header.invoiceTypeCode || "-"}`);
  addLine(`ID: ${header.id || "-"}`);
  addLine(`Fecha emision: ${header.issueDate || "-"}`);
  addLine(`Hora emision: ${header.issueTime || "-"}`);
  addLine(`Moneda: ${header.currency || "-"}`);
  addLine(`RUC emisor: ${formatDoc(header.supplier?.docType, header.supplier?.docNumber)}`);
  addLine(`Receptor: ${formatDoc(header.customer?.docType, header.customer?.docNumber)}`);
  addLine(`Razon social receptor: ${header.customer?.name || "-"}`);
  addLine(`Direccion receptor: ${formatAddress(header.customer?.address)}`);
  addLine(`Totales: Subtotal ${formatearMonto(totals.lineExtensionAmount)} | IGV ${formatearMonto(totals.taxAmount)} | Total ${formatearMonto(totals.payableAmount)}`);

  if (Array.isArray(ubl.paymentTerms) && ubl.paymentTerms.length) {
    addLine("PaymentTerms:");
    ubl.paymentTerms.forEach(t => {
      addLine(`- ${t.id || "-"} | ${t.paymentMeansId || "-"} | ${formatearMonto(t.amount)} | ${t.dueDate || "-"}`);
    });
  }

  if (Array.isArray(ubl.items) && ubl.items.length) {
    addLine("Items:");
    ubl.items.forEach(it => {
      const sku = it.itemId ? ` | SKU ${it.itemId}` : "";
      addLine(`- Linea ${it.lineId || "-"}${sku} | ${it.description || "-"} | Cant ${it.quantity || 0} | Subtotal ${formatearMonto(it.lineExtensionAmount)} | IGV ${formatearMonto(it.taxAmount)}`);
    });
  }

  const nombre = header.id ? `sunat_${header.id.replace("-", "_")}.pdf` : "sunat_debug.pdf";
  doc.save(nombre);
}

function formatDoc(docType, docNumber) {
  if (!docType && !docNumber) return "-";
  if (!docType) return docNumber || "-";
  if (!docNumber) return docType;
  return `${docType}-${docNumber}`;
}

function formatAddress(address) {
  if (!address) return "-";
  const parts = [
    address.street,
    address.district,
    address.city,
    address.region,
    address.country,
    address.ubigeo ? `UBIGEO ${address.ubigeo}` : null
  ].filter(Boolean);
  return parts.length ? parts.join(", ") : "-";
}

function renderSunatEstado(estado) {
  const value = (estado || "PENDIENTE").toUpperCase();
  if (value === "ACEPTADA") {
    return `<span class="badge bg-success">ACEPTADA</span>`;
  }
  if (value === "RECHAZADA") {
    return `<span class="badge bg-danger">RECHAZADA</span>`;
  }
  if (value === "OBSERVADA") {
    return `<span class="badge bg-warning text-dark">OBSERVADA</span>`;
  }
  if (value === "ERROR") {
    return `<span class="badge bg-danger-subtle text-danger">ERROR</span>`;
  }
  return `<span class="badge bg-secondary">PENDIENTE</span>`;
}

function formatearFechaHora(valor) {
  if (window.DateUtils?.formatDateTime) {
    return window.DateUtils.formatDateTime(valor, true) || "-";
  }
  if (!valor) return "-";
  return String(valor);
}

function truncarTexto(texto, max) {
  const full = texto || "-";
  if (full.length <= max) return { full, short: full };
  return { full, short: `${full.slice(0, max)}...` };
}

function obtenerNumeroDisplay(item) {
  const numero = (item?.numero || "").trim();
  if (numero && numero !== "-" && numero !== "—") {
    return numero;
  }
  const serie = item?.serie || "";
  const corr = item?.correlativo;
  if (!serie || !corr) return "Pendiente";
  return `${serie}-${String(corr).padStart(8, "0")}`;
}

function renderClienteSunat(item) {
  const nombre = (item?.clienteNombre || "").trim();
  const docTipo = (item?.clienteDocTipo || "").trim();
  const docNro = (item?.clienteDocNro || item?.clienteDocumento || "").trim();
  const docLabel = [docTipo, docNro].filter(Boolean).join(" ");
  const base = nombre || docLabel || "-";
  const docLine = nombre && docLabel ? `<div class="small text-muted">${esc(docLabel)}</div>` : "";
  return `<div>${esc(base)}</div>${docLine}`;
}

function esc(value) {
  if (value === null || value === undefined) return "";
  return String(value)
    .replace(/&/g, "&amp;")
    .replace(/</g, "&lt;")
    .replace(/>/g, "&gt;")
    .replace(/\"/g, "&quot;")
    .replace(/'/g, "&#39;");
}

function setText(id, value) {
  const el = document.getElementById(id);
  if (el) el.textContent = value == null || value === "" ? "-" : value;
}

function formatearMonto(valor) {
  if (valor == null || valor === "") return "-";
  const num = Number(valor);
  if (Number.isNaN(num)) return valor;
  return `S/ ${num.toFixed(2)}`;
}

function getAuthConfig() {
  const token = window.AuthGuard?.getToken ? AuthGuard.getToken() : localStorage.getItem("AUTH_TOKEN");
  return token ? { headers: { Authorization: `Bearer ${token}` } } : undefined;
}

function uiConfirm(options) {
  const { title, message, confirmText, cancelText, variant } = options || {};
  if (!window.bootstrap?.Modal) {
    return Promise.resolve(window.confirm(message || "¿Confirmar?"));
  }
  return new Promise((resolve) => {
    const modal = ensureConfirmModal();
    const titleEl = modal.querySelector(".bx-confirm-title");
    const messageEl = modal.querySelector(".bx-confirm-message");
    const cancelBtn = modal.querySelector(".bx-confirm-cancel");
    const confirmBtn = modal.querySelector(".bx-confirm-accept");

    titleEl.textContent = title || "Confirmar";
    messageEl.textContent = message || "¿Confirmar?";
    cancelBtn.textContent = cancelText || "Cancelar";
    confirmBtn.textContent = confirmText || "Aceptar";

    confirmBtn.classList.remove("btn-primary", "btn-warning", "btn-danger");
    if (variant === "warning") {
      confirmBtn.classList.add("btn-warning");
    } else if (variant === "danger") {
      confirmBtn.classList.add("btn-danger");
    } else {
      confirmBtn.classList.add("btn-primary");
    }

    const instance = window.bootstrap.Modal.getOrCreateInstance(modal);
    let resolved = false;

    const cleanup = () => {
      confirmBtn.removeEventListener("click", onConfirm);
      cancelBtn.removeEventListener("click", onCancel);
      modal.removeEventListener("hidden.bs.modal", onHidden);
    };

    const resolveOnce = (value) => {
      if (resolved) return;
      resolved = true;
      cleanup();
      resolve(value);
    };

    const onConfirm = () => {
      instance.hide();
      resolveOnce(true);
    };
    const onCancel = () => {
      instance.hide();
      resolveOnce(false);
    };
    const onHidden = () => resolveOnce(false);

    confirmBtn.addEventListener("click", onConfirm);
    cancelBtn.addEventListener("click", onCancel);
    modal.addEventListener("hidden.bs.modal", onHidden, { once: true });

    instance.show();
  });
}

function ensureConfirmModal() {
  let modal = document.getElementById("bxConfirmModal");
  if (modal) return modal;

  modal = document.createElement("div");
  modal.className = "modal fade";
  modal.id = "bxConfirmModal";
  modal.tabIndex = -1;
  modal.setAttribute("aria-hidden", "true");
  modal.innerHTML = `
    <div class="modal-dialog modal-dialog-centered">
      <div class="modal-content">
        <div class="modal-header">
          <h5 class="modal-title bx-confirm-title">Confirmar</h5>
          <button type="button" class="btn-close" data-bs-dismiss="modal" aria-label="Cerrar"></button>
        </div>
        <div class="modal-body">
          <p class="mb-0 bx-confirm-message"></p>
        </div>
        <div class="modal-footer">
          <button type="button" class="btn btn-outline-secondary bx-confirm-cancel" data-bs-dismiss="modal">Cancelar</button>
          <button type="button" class="btn btn-primary bx-confirm-accept">Aceptar</button>
        </div>
      </div>
    </div>
  `;
  document.body.appendChild(modal);
  return modal;
}

function toastSuccess(message) {
  const texto = message || "Operación exitosa";
  if (typeof window.showToast === "function") {
    window.showToast(texto, "success");
    return;
  }
  if (typeof window.toast === "function") {
    window.toast(texto, "success");
    return;
  }
  if (typeof window.toastSuccess === "function" && window.toastSuccess !== toastSuccess) {
    window.toastSuccess(texto);
    return;
  }
  alert(texto);
}

function toastError(message) {
  const texto = message || "Ocurrió un error";
  if (typeof window.showToast === "function") {
    window.showToast(texto, "error");
    return;
  }
  if (typeof window.toast === "function") {
    window.toast(texto, "error");
    return;
  }
  if (typeof window.toastError === "function" && window.toastError !== toastError) {
    window.toastError(texto);
    return;
  }
  alert(texto);
}
