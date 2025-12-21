const SERIES_MAP = { FACTURA: "F001", BOLETA: "B001" };
const TIPO_PAGO_OPTIONS = {
  CONTADO: ["EFECTIVO", "TRANSFERENCIA", "YAPE", "PLIN", "DEPOSITO"],
  CREDITO: ["LETRAS", "CUOTAS"]
};
const facturacionState = {
  notaId: null,
  nota: null,
  borrador: null
};
let facturacionModal;

document.addEventListener("DOMContentLoaded", () => {
  inicializarFacturacionModal();
  cargarListado();
});

function inicializarFacturacionModal() {
  const modalEl = document.getElementById("facturacionModal");
  if (!modalEl) return;
  facturacionModal = new bootstrap.Modal(modalEl);
  document.getElementById("factTipo")?.addEventListener("change", actualizarSeriePreview);
  document.getElementById("factFormaPago")?.addEventListener("change", () => {
    actualizarOpcionesTipoPago();
    actualizarCamposCredito();
  });
  document.getElementById("factGuardarBtn")?.addEventListener("click", () => guardarBorrador());
  document.getElementById("factEmitirBtn")?.addEventListener("click", () => emitirComprobante());
  modalEl.addEventListener("hidden.bs.modal", limpiarModalFacturacion);
  actualizarOpcionesTipoPago();
}

async function cargarListado() {
  const estadoTxt = document.getElementById("npnListadoEstado");
  const tbody = document.getElementById("npnListadoBody");
  if (!tbody) return;
  estadoTxt?.classList.remove("d-none");
  if (estadoTxt) estadoTxt.textContent = "Cargando...";
  try {
    const resp = await window.http.get("/api/nota-pedido");
    const data = Array.isArray(resp.data)
      ? resp.data
      : (Array.isArray(resp.data?.data) ? resp.data.data : (Array.isArray(resp.data?.content) ? resp.data.content : []));
    renderListado(data);
    if (estadoTxt) estadoTxt.textContent = "";
    estadoTxt?.classList.add("d-none");
  } catch (e) {
    console.error("Error cargando notas", e?.response || e);
    tbody.innerHTML = '<tr><td colspan="7" class="text-center text-danger py-3">No se pudieron cargar las notas</td></tr>';
    if (estadoTxt) {
      estadoTxt.textContent = "Error al cargar notas";
      estadoTxt.classList.remove("d-none");
    }
    toastError(e?.response?.data?.message || e.message || "No se pudieron cargar las notas");
  }
}

function renderListado(lista) {
  const tbody = document.getElementById("npnListadoBody");
  if (!tbody) return;
  if (!lista.length) {
    tbody.innerHTML = '<tr><td colspan="7" class="text-center text-muted py-3">Sin notas registradas</td></tr>';
    return;
  }
  const rows = lista.map(n => {
    const estado = n.estado || "";
    const esPendiente = estado === "PENDIENTE";
    const esConfirmada = estado === "CONFIRMADA";
    const tieneEmitido = Boolean(n.tieneComprobante);
    const acciones = [];
    acciones.push(`<button class="btn btn-sm btn-outline-primary me-1" title="Editar" aria-label="Editar" onclick="editarNota(${n.id})"><i class="bi bi-pencil"></i></button>`);
    if (esPendiente) {
      acciones.push(`<button class="btn btn-sm btn-success me-1" onclick="aprobarNota(${n.id})" title="Aprobar"><i class="bi bi-check2"></i></button>`);
    }
    if (esConfirmada && !tieneEmitido) {
      const borradorBadge = n.comprobanteBorradorId ? '<span class="badge text-bg-warning ms-2">Borrador</span>' : "";
      acciones.push(`<button class="btn btn-sm btn-warning" onclick="abrirFacturacion(${n.id})">Facturar</button>${borradorBadge}`);
    }
    return `
      <tr>
        <td>${esc(n.numero || "")}</td>
        <td>${n.fechaCreacion ? formatearFecha(n.fechaCreacion) : "-"}</td>
        <td>${esc(n.clienteNombre || "")}</td>
        <td>${esc(n.vendedorNombre || "–")}</td>
        <td>${esc(estado)}</td>
        <td class="text-end">${formatearMoneda(n.total)}</td>
        <td class="text-center">${acciones.join("")}</td>
      </tr>
    `;
  }).join("");
  tbody.innerHTML = rows;
}

function formatearFecha(f) {
  if (!f) return "-";
  if (typeof f === "string" && /^\d{2}\/\d{2}\/\d{4}/.test(f)) {
    return f;
  }
  try {
    const d = new Date(f);
    if (Number.isNaN(d.getTime())) return f;
    return `${d.toISOString().substring(0, 10)} ${d.toISOString().substring(11, 19)}`;
  } catch {
    return f;
  }
}

function formatearMoneda(valor) {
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

function toastInfo(msg) {
  if (window.UIFeedback?.toastInfo) {
    window.UIFeedback.toastInfo(msg);
    return;
  }
  if (typeof window.showToast === "function") {
    window.showToast(msg, 3500);
  } else {
    alert(msg);
  }
}

function toastSuccess(msg) {
  if (window.UIFeedback?.toastSuccess) {
    window.UIFeedback.toastSuccess(msg);
    return;
  }
  if (typeof window.showToast === "function") {
    window.showToast(msg, 3500, "success");
  } else {
    alert(msg);
  }
}

function toastError(msg) {
  if (window.UIFeedback?.toastError) {
    window.UIFeedback.toastError(msg);
    return;
  }
  if (typeof window.showToast === "function") {
    window.showToast(msg, 5500, "danger");
  } else {
    alert(msg);
  }
}

function uiConfirm(options) {
  if (window.UIFeedback?.confirm) {
    return window.UIFeedback.confirm(options);
  }
  return Promise.resolve(window.confirm(options?.message || "¿Confirmar accion?"));
}

function editarNota(id) {
  window.location.href = `/nota-pedido/nuevo?id=${id}`;
}

async function aprobarNota(id) {
  // Antes: window.confirm(...) para aprobar nota.
  const ok = await uiConfirm({
    title: "Aprobar nota",
    message: "¿Aprobar esta Nota de Pedido?",
    confirmText: "Aprobar",
    cancelText: "Cancelar",
    variant: "warning"
  });
  if (!ok) return;
  try {
    await window.http.post(`/api/nota-pedido/${id}/aprobar`);
    toastSuccess("Nota aprobada");
    cargarListado();
  } catch (e) {
    console.error("Error aprobando nota", e?.response?.data || e);
    toastError(e?.response?.data?.message || "No se pudo aprobar la nota");
  }
}

async function abrirFacturacion(id) {
  if (!facturacionModal) return;
  facturacionState.notaId = id;
  facturacionState.nota = null;
  facturacionState.borrador = null;
  setFacturacionLoading(true);
  facturacionModal.show();
  try {
    const resp = await window.http.get(`/api/nota-pedido/${id}`);
    facturacionState.nota = resp.data;
    facturacionState.borrador = resp.data?.comprobanteBorrador || null;
    renderModalFacturacion();
    setFacturacionLoading(false);
  } catch (e) {
    console.error("Error cargando nota para facturación", e?.response || e);
    toastError(e?.response?.data?.message || "No se pudo obtener la nota");
    facturacionModal.hide();
  }
}

function renderModalFacturacion() {
  const nota = facturacionState.nota;
  if (!nota) return;
  const borrador = facturacionState.borrador;
  document.getElementById("factCliente").textContent = nota.clienteNombre || "-";
  document.getElementById("factDocumento").textContent = nota.clienteDocumento || "-";
  document.getElementById("factDireccion").textContent = nota.clienteDireccion || "-";
  document.getElementById("factNotaNumero").textContent = nota.numero || "-";
  document.getElementById("factVendedor").textContent = nota.vendedorNombre || "-";
  document.getElementById("factSubtotal").textContent = formatearMoneda(nota.subtotal);
  document.getElementById("factIgv").textContent = formatearMoneda(nota.igv);
  document.getElementById("factTotal").textContent = formatearMoneda(nota.total);
  renderFacturacionDetalles(nota.detalles || []);

  const tipoSelect = document.getElementById("factTipo");
  tipoSelect.value = borrador?.tipo || "FACTURA";
  actualizarSeriePreview();
  const formaSelect = document.getElementById("factFormaPago");
  formaSelect.value = borrador?.formaPago || "CONTADO";
  actualizarOpcionesTipoPago(borrador?.tipoPago);
  actualizarCamposCredito();

  const fechaEmision = document.getElementById("factFechaEmision");
  fechaEmision.value = (borrador?.fechaEmision ? (borrador.fechaEmision.substring(0, 10)) : new Date().toISOString().substring(0, 10));
  document.getElementById("factFechaVencimiento").value = borrador?.fechaVencimiento || "";
  document.getElementById("factCuotas").value = borrador?.cuotas ?? "";
  document.getElementById("factFrecuencia").value = borrador?.frecuenciaDias ?? "";
  document.getElementById("factObservaciones").value = borrador?.observaciones || "";

  const badge = document.getElementById("factBorradorEstado");
  if (borrador?.estado === "BORRADOR") {
    badge.classList.remove("d-none");
    badge.textContent = `Borrador #${borrador.id}`;
  } else {
    badge.classList.add("d-none");
  }
}

function renderFacturacionDetalles(detalles) {
  const tbody = document.getElementById("factDetalleBody");
  if (!tbody) return;
  if (!detalles.length) {
    tbody.innerHTML = '<tr><td colspan="4" class="text-center text-muted">Sin productos</td></tr>';
    return;
  }
  tbody.innerHTML = detalles.map(det => `
    <tr>
      <td>${esc(det.productoNombre || det.productoId || "-")}</td>
      <td class="text-center">${det.cantidad || 0}</td>
      <td class="text-end">${formatearMoneda(det.precioUnitario)}</td>
      <td class="text-end">${formatearMoneda(det.total)}</td>
    </tr>
  `).join("");
}

function actualizarSeriePreview() {
  const tipo = document.getElementById("factTipo")?.value || "FACTURA";
  const serie = SERIES_MAP[tipo] || "";
  document.getElementById("factSerieLbl").textContent = serie || "—";
}

function actualizarOpcionesTipoPago(prefValue) {
  const forma = document.getElementById("factFormaPago")?.value || "CONTADO";
  const select = document.getElementById("factTipoPago");
  if (!select) return;
  const opciones = TIPO_PAGO_OPTIONS[forma] || [];
  select.innerHTML = opciones.map(op => `<option value="${op}">${op}</option>`).join("");
  if (prefValue && opciones.includes(prefValue)) {
    select.value = prefValue;
  }
}

function actualizarCamposCredito() {
  const forma = document.getElementById("factFormaPago")?.value || "CONTADO";
  const creditGroup = document.querySelectorAll(".fact-credito");
  creditGroup.forEach(el => {
    if (forma === "CREDITO") {
      el.classList.remove("d-none");
    } else {
      el.classList.add("d-none");
    }
  });
}

function setFacturacionLoading(show) {
  const loader = document.getElementById("factModalLoader");
  const content = document.getElementById("factModalContent");
  loader?.classList.toggle("d-none", !show);
  content?.classList.toggle("d-none", show);
  const guardar = document.getElementById("factGuardarBtn");
  const emitir = document.getElementById("factEmitirBtn");
  if (show) {
    guardar?.setAttribute("disabled", "disabled");
    emitir?.setAttribute("disabled", "disabled");
  } else {
    guardar?.removeAttribute("disabled");
    emitir?.removeAttribute("disabled");
  }
}

function limpiarModalFacturacion() {
  setFacturacionLoading(false);
  facturacionState.nota = null;
  facturacionState.borrador = null;
  document.getElementById("factDetalleBody").innerHTML = "";
  document.getElementById("factObservaciones").value = "";
  document.getElementById("factFechaEmision").value = "";
  document.getElementById("factFechaVencimiento").value = "";
  document.getElementById("factCuotas").value = "";
  document.getElementById("factFrecuencia").value = "";
  document.getElementById("factBorradorEstado").classList.add("d-none");
}

function obtenerFacturacionPayload() {
  return {
    tipo: document.getElementById("factTipo").value,
    fechaEmision: document.getElementById("factFechaEmision").value || null,
    formaPago: document.getElementById("factFormaPago").value,
    tipoPago: document.getElementById("factTipoPago").value,
    fechaVencimiento: document.getElementById("factFechaVencimiento").value || null,
    cuotas: Number(document.getElementById("factCuotas").value) || null,
    frecuenciaDias: Number(document.getElementById("factFrecuencia").value) || null,
    observaciones: document.getElementById("factObservaciones").value?.trim() || null
  };
}

async function guardarBorrador(silencioso = false) {
  if (!facturacionState.notaId) return null;
  const btn = document.getElementById("factGuardarBtn");
  btn?.setAttribute("disabled", "disabled");
  try {
    const payload = obtenerFacturacionPayload();
    const resp = await window.http.post(`/api/nota-pedido/${facturacionState.notaId}/facturar/borrador`, payload);
    facturacionState.borrador = resp.data;
    if (!silencioso) {
      toastSuccess("Borrador guardado");
    }
    renderModalFacturacion();
    return resp.data;
  } catch (e) {
    console.error("Error guardando borrador", e?.response || e);
    toastError(e?.response?.data?.message || "No se pudo guardar el borrador");
    return null;
  } finally {
    btn?.removeAttribute("disabled");
  }
}

async function emitirComprobante() {
  const borradorResp = await guardarBorrador(true);
  const borradorId = borradorResp?.id || facturacionState.borrador?.id;
  if (!borradorId) {
    toastError("No se pudo preparar el borrador para emitir");
    return;
  }
  const btn = document.getElementById("factEmitirBtn");
  btn?.setAttribute("disabled", "disabled");
  try {
    const resp = await window.http.post(`/api/comprobante-venta/${borradorId}/emitir`);
    const numero = resp.data?.numero || `${resp.data?.serie || ""}-${String(resp.data?.correlativo || "").padStart(8, "0")}`;
    toastSuccess(`Comprobante emitido: ${numero}`);
    facturacionModal.hide();
    cargarListado();
  } catch (e) {
    console.error("Error emitiendo comprobante", e?.response || e);
    toastError(e?.response?.data?.message || "No se pudo emitir el comprobante");
  } finally {
    btn?.removeAttribute("disabled");
  }
}
