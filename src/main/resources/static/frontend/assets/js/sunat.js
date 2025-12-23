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
  estadoEl.textContent = "Cargando comprobantes emitidos...";
  try {
    const resp = await window.http.get(`/api/comprobantes?estado=${SUNAT_LISTA_ESTADO}`);
    const datos = Array.isArray(resp.data) ? resp.data : [];
    const filtrados = datos.filter(item => Number(item?.correlativo || 0) >= 4);
    renderSunatTabla(filtrados);
    estadoEl.textContent = filtrados.length ? "" : "Sin comprobantes emitidos.";
  } catch (e) {
    console.error("Error cargando SUNAT", e?.response || e);
    estadoEl.textContent = e?.response?.data?.message || "No se pudieron cargar los comprobantes";
    tbody.innerHTML = '<tr><td colspan="9" class="text-center text-danger py-4">Error al cargar</td></tr>';
  }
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
    if (item?.id != null) {
      sunatCache.set(item.id, item);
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
      <tr data-id="${item.id}">
        <td>${esc(numero)}</td>
        <td>${fechaEmision}</td>
        <td>${esc(item.tipo) || "-"}</td>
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
  const enviarBtn = `
    <button class="btn btn-sm btn-outline-warning me-1" onclick="enviarSunat(${item.id}, this)" data-numero="${numero}">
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
    return `${verBtn}${enviarBtn}`;
  }
  return verBtn;
}

async function enviarSunat(id, btn) {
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
    const token = localStorage.getItem("AUTH_TOKEN");
    const config = token ? { headers: { Authorization: `Bearer ${token}` } } : undefined;
    const resp = await window.http.post(`/api/comprobantes/${id}/enviar-sunat`, null, config);
    const data = resp.data || {};
    if (data.sunatEstado === "ACEPTADA") {
      toastSuccess("Enviado y ACEPTADO por SUNAT");
    } else {
      toastError(`SUNAT rechazó: ${data.sunatMensaje || "Error"}`);
    }
    actualizarFilaSunat(id, data);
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

function actualizarFilaSunat(id, data) {
  const row = document.querySelector(`tr[data-id="${id}"]`);
  if (!row) {
    cargarSunat();
    return;
  }
  const estadoCell = row.children[4];
  const mensajeCell = row.children[5];
  const envioCell = row.children[6];
  const respuestaCell = row.children[7];
  const accionCell = row.children[8];

  if (estadoCell) estadoCell.innerHTML = renderSunatEstado(data.sunatEstado);
  if (mensajeCell) {
    const mensaje = truncarTexto(data.sunatMensaje, 40);
    mensajeCell.textContent = mensaje.short;
    mensajeCell.title = mensaje.full;
  }
  if (envioCell) envioCell.textContent = formatearFechaHora(data.fechaEnvioSunat);
  if (respuestaCell) respuestaCell.textContent = formatearFechaHora(data.fechaRespuestaSunat);
  if (accionCell) accionCell.innerHTML = renderAccionSunat({ ...data, id });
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
  const fallback = sunatCache.get(id) || {};
  try {
    const config = getAuthConfig();
    const resp = await window.http.get(`/api/comprobantes/${id}/sunat-debug`, config);
    sunatDebugState = { id, data: resp.data || {} };
    renderSunatDebugModal(resp.data || {}, fallback, true);
  } catch (e) {
    const status = e?.response?.status;
    if (errorBox) {
      errorBox.classList.remove("d-none");
      errorBox.textContent = status === 403
        ? "SUNAT debug disabled"
        : "No se pudo cargar el detalle SUNAT";
    }
    renderSunatDebugModal({}, fallback, false);
  } finally {
    if (loader) loader.classList.add("d-none");
    if (content) content.classList.remove("d-none");
  }
}

function renderSunatDebugModal(data, fallback, debugEnabled) {
  const payload = data.payloadResumen || {};
  const estado = data.estadoSunat || fallback.sunatEstado || "PENDIENTE";
  setText("sunatEstadoValue", estado);
  setText("sunatCodigoValue", data.codigoRespuesta || "-");
  setText("sunatMensajeValue", data.mensajeRespuesta || fallback.sunatMensaje || "-");
  setText("sunatFechaEnvioValue", formatearFechaHora(data.fechaEnvioSunat || fallback.fechaEnvioSunat));
  setText("sunatFechaRespuestaValue", formatearFechaHora(data.fechaRespuestaSunat || fallback.fechaRespuestaSunat));
  setText("sunatTicketValue", data.ticket || "-");

  const serie = payload.serie || fallback.serie || "";
  const corr = payload.correlativo != null ? String(payload.correlativo).padStart(8, "0") : "";
  setText("sunatTipoValue", payload.tipoComprobante || payload.tipo || fallback.tipo || "-");
  setText("sunatSerieCorrelativoValue", serie && corr ? `${serie}-${corr}` : fallback.numero || "-");
  setText("sunatRucEmisorValue", payload.rucEmisor || "-");
  const cliente = payload.clienteDocTipo && payload.clienteDocNro
    ? `${payload.clienteDocTipo}-${payload.clienteDocNro}`
    : "-";
  setText("sunatClienteValue", cliente);
  setText("sunatMonedaValue", payload.moneda || "-");
  const totales = `Gravada: ${formatearMonto(payload.totalGravada)} | IGV: ${formatearMonto(payload.totalIgv)} | Total: ${formatearMonto(payload.totalTotal)}`;
  setText("sunatTotalesValue", totales);
  setText("sunatFormaPagoValue", payload.formaPago || "-");

  renderCuotas(payload.cuotas || [], payload.formaPago);
  renderItems(payload.detalleItems || []);

  const signedBtn = document.getElementById("sunatSignedXmlBtn");
  const zipBtn = document.getElementById("sunatZipBtn");
  const cdrBtn = document.getElementById("sunatCdrBtn");
  if (signedBtn) {
    signedBtn.href = `/api/comprobantes/${fallback.id || sunatDebugState.id}/sunat-evidence/signed-xml`;
    signedBtn.classList.toggle("disabled", !data.archivosDisponibles?.signedXmlPath || !debugEnabled);
  }
  if (zipBtn) {
    zipBtn.href = `/api/comprobantes/${fallback.id || sunatDebugState.id}/sunat-evidence/zip`;
    zipBtn.classList.toggle("disabled", !data.archivosDisponibles?.zipPath || !debugEnabled);
  }
  if (cdrBtn) {
    const hasCdr = Boolean(data.archivosDisponibles?.cdrZipPath);
    cdrBtn.href = `/api/comprobantes/${fallback.id || sunatDebugState.id}/sunat-evidence/cdr`;
    cdrBtn.classList.toggle("d-none", !hasCdr || !debugEnabled);
  }

  const evidenceRow = document.getElementById("sunatEvidenceDirRow");
  if (evidenceRow) {
    if (debugEnabled && data.evidenceDir) {
      evidenceRow.classList.remove("d-none");
      setText("sunatEvidenceDirValue", data.evidenceDir);
    } else {
      evidenceRow.classList.add("d-none");
    }
  }
}

function renderCuotas(cuotas, formaPago) {
  const section = document.getElementById("sunatCuotasSection");
  const tbody = document.getElementById("sunatCuotasBody");
  if (!section || !tbody) return;
  if (!Array.isArray(cuotas) || !cuotas.length || String(formaPago || "").toUpperCase() !== "CREDITO") {
    section.classList.add("d-none");
    tbody.innerHTML = "";
    return;
  }
  section.classList.remove("d-none");
  tbody.innerHTML = cuotas.map(c => `
    <tr>
      <td>${esc(c.nro)}</td>
      <td>${esc(c.fechaVencimiento || "-")}</td>
      <td>${formatearMonto(c.monto)}</td>
    </tr>
  `).join("");
}

function renderItems(items) {
  const tbody = document.getElementById("sunatItemsBody");
  if (!tbody) return;
  if (!Array.isArray(items) || !items.length) {
    tbody.innerHTML = '<tr><td colspan="6" class="text-center text-muted">Sin items</td></tr>';
    return;
  }
  tbody.innerHTML = items.map(it => `
    <tr>
      <td>${esc(it.sku || "-")}</td>
      <td>${esc(it.descripcion || "-")}</td>
      <td>${esc(it.cantidad || 0)}</td>
      <td>${formatearMonto(it.precioUnit)}</td>
      <td>${formatearMonto(it.igvItem)}</td>
      <td>${formatearMonto(it.totalItem)}</td>
    </tr>
  `).join("");
}

function exportarSunatPdf() {
  if (!window.jspdf?.jsPDF) {
    toastError("No se pudo cargar jsPDF");
    return;
  }
  const data = sunatDebugState.data || {};
  const payload = data.payloadResumen || {};
  if (!payload || !Object.keys(payload).length) {
    toastError("No hay datos para exportar");
    return;
  }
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
  addLine(`Estado: ${data.estadoSunat || "-"}`);
  addLine(`Codigo respuesta: ${data.codigoRespuesta || "-"}`);
  addLine(`Mensaje: ${data.mensajeRespuesta || "-"}`);
  addLine(`Fecha envio: ${formatearFechaHora(data.fechaEnvioSunat)}`);
  addLine(`Fecha respuesta: ${formatearFechaHora(data.fechaRespuestaSunat)}`);
  addLine(`Ticket: ${data.ticket || "-"}`);
  addLine(`Tipo: ${payload.tipoComprobante || "-"}`);
  addLine(`Serie-Correlativo: ${payload.serie || ""}-${String(payload.correlativo || "").padStart(8, "0")}`);
  addLine(`RUC emisor: ${payload.rucEmisor || "-"}`);
  addLine(`Cliente: ${payload.clienteDocTipo || "-"}-${payload.clienteDocNro || "-"}`);
  addLine(`Moneda: ${payload.moneda || "-"}`);
  addLine(`Totales: Gravada ${formatearMonto(payload.totalGravada)} | IGV ${formatearMonto(payload.totalIgv)} | Total ${formatearMonto(payload.totalTotal)}`);
  addLine(`Forma pago: ${payload.formaPago || "-"}`);

  if (Array.isArray(payload.cuotas) && payload.cuotas.length) {
    addLine("Cuotas:");
    payload.cuotas.forEach(c => {
      addLine(`- ${c.nro} | ${c.fechaVencimiento || "-"} | ${formatearMonto(c.monto)}`);
    });
  }

  if (Array.isArray(payload.detalleItems) && payload.detalleItems.length) {
    addLine("Items:");
    payload.detalleItems.forEach(it => {
      addLine(`- ${it.sku || "-"} | ${it.descripcion || "-"} | Cant ${it.cantidad || 0} | PU ${formatearMonto(it.precioUnit)} | IGV ${formatearMonto(it.igvItem)} | Total ${formatearMonto(it.totalItem)}`);
    });
  }

  const nombre = payload.serie ? `sunat_${payload.serie}_${payload.correlativo || ""}.pdf` : "sunat_debug.pdf";
  doc.save(nombre);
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
  if (!valor) return "-";
  const date = new Date(valor);
  if (Number.isNaN(date.getTime())) return "-";
  const dia = String(date.getDate()).padStart(2, "0");
  const mes = String(date.getMonth() + 1).padStart(2, "0");
  const anio = date.getFullYear();
  const hora = String(date.getHours()).padStart(2, "0");
  const minutos = String(date.getMinutes()).padStart(2, "0");
  const segundos = String(date.getSeconds()).padStart(2, "0");
  return `${dia}/${mes}/${anio} ${hora}:${minutos}:${segundos}`;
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
  const token = localStorage.getItem("AUTH_TOKEN");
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
