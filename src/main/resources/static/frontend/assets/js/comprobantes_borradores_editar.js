const CV_TIPO_PAGO_OPCIONES = {
  CONTADO: ["EFECTIVO", "TRANSFERENCIA", "YAPE", "PLIN", "DEPOSITO"],
  CREDITO: ["LETRAS", "ABONOS"]
};

const cvState = {
  id: null,
  detalle: null,
  fechaVencimientoManual: false
};
let cvIsDirty = false;

document.addEventListener("DOMContentLoaded", () => {
  const params = new URLSearchParams(window.location.search);
  const id = Number(params.get("id"));
  if (!id) {
    mostrarError("Identificador inválido");
    return;
  }
  cvState.id = id;
  document.getElementById("cvFormaPago")?.addEventListener("change", () => {
    actualizarTipoPago();
    actualizarCamposCredito();
    recalcularFechaVencimiento();
  });
  document.getElementById("cvFechaEmision")?.addEventListener("change", () => {
    cvState.fechaVencimientoManual = false;
    recalcularFechaVencimiento();
  });
  document.getElementById("cvFrecuencia")?.addEventListener("input", () => {
    cvState.fechaVencimientoManual = false;
    recalcularFechaVencimiento();
  });
  document.getElementById("cvFechaVencimiento")?.addEventListener("input", () => {
    cvState.fechaVencimientoManual = true;
  });
  document.getElementById("cvGuardarBtn")?.addEventListener("click", confirmarGuardar);
  document.getElementById("cvVolverBtn")?.addEventListener("click", confirmarVolver);
  cargarDetalle();
});

function mostrarError(msg) {
  document.getElementById("cvEditLoader").textContent = msg;
  document.getElementById("cvEditarForm").classList.add("d-none");
  document.getElementById("cvGuardarBtn")?.setAttribute("disabled", "disabled");
  document.getElementById("cvEmitirBtn")?.setAttribute("disabled", "disabled");
}

async function cargarDetalle() {
  try {
    const resp = await window.http.get(`/api/comprobante-venta/${cvState.id}`);
    cvState.detalle = resp.data;
    renderDetalle(resp.data);
  } catch (e) {
    console.error("Error obteniendo borrador", e?.response || e);
    mostrarError(e?.response?.data?.message || "No se pudo cargar el comprobante");
  }
}

function renderDetalle(data) {
  const loader = document.getElementById("cvEditLoader");
  const form = document.getElementById("cvEditarForm");
  loader.classList.add("d-none");
  form.classList.remove("d-none");
  const estado = String(data?.estado?.name || data?.estado || "").toUpperCase();
  const esBorrador = estado === "BORRADOR";
  const numeroDisplay = obtenerNumeroDisplay(data);
  document.getElementById("cvEditTitulo").textContent = `${data.tipo || ""} ${numeroDisplay} - ${estado || "-"}`;
  const paginaTitulo = document.getElementById("cvDetalleTitulo");
  if (paginaTitulo) {
    paginaTitulo.textContent = esBorrador ? "Editar comprobante" : "Detalle de Comprobante";
  }
  setCampo("cvTipo", data.tipo || "-");
  setCampo("cvNumero", numeroDisplay);
  document.getElementById("cvFechaEmision").value = formatearFechaInput(data.fechaEmision) || new Date().toISOString().substring(0, 10);
  document.getElementById("cvFormaPago").value = data.formaPago || "CONTADO";
  actualizarTipoPago(data.tipoPago);
  document.getElementById("cvFechaVencimiento").value = data.fechaVencimiento || "";
  cvState.fechaVencimientoManual = Boolean(data.fechaVencimiento);
  document.getElementById("cvCuotas").value = data.cuotas ?? "";
  document.getElementById("cvFrecuencia").value = data.frecuenciaDias ?? "";
  document.getElementById("cvObservaciones").value = data.observaciones || "";
  actualizarCamposCredito();
  recalcularFechaVencimiento();

  document.getElementById("cvCliente").textContent = data.receptorNombre || "-";
  document.getElementById("cvClienteDoc").textContent = data.receptorNumDoc || "-";
  document.getElementById("cvVendedor").textContent = data.funcionarioNombre || "–";
  document.getElementById("cvNotaNumero").textContent = data.notaPedidoNumero || "-";
  renderAuditoria(data);
  document.getElementById("cvSubtotal").textContent = formatearMoneda(data.subtotal);
  document.getElementById("cvIgv").textContent = formatearMoneda(data.igv);
  document.getElementById("cvTotal").textContent = formatearMoneda(data.total);
  renderAjusteResumen(data);
  renderDetalleTabla(data.detalles || []);
  const guardarBtn = document.getElementById("cvGuardarBtn");
  if (guardarBtn) guardarBtn.disabled = !esBorrador;
  document.querySelectorAll("#cvEditarForm input, #cvEditarForm select, #cvEditarForm textarea").forEach(el => {
    if (["cvTipo", "cvNumero"].includes(el.id)) return;
    if (el.id === "cvFechaEmision") {
      el.disabled = true;
      return;
    }
    if (["cvFormaPago", "cvTipoPago", "cvFechaVencimiento", "cvCuotas", "cvFrecuencia", "cvObservaciones"].includes(el.id)) {
      el.disabled = !esBorrador;
    }
  });
  bindDirtyEvents();
  resetDirty();
}

function renderAuditoria(data) {
  const creadoEl = document.getElementById("cvCreadoPor");
  const aprobadoRow = document.getElementById("cvAprobadoPorRow");
  const aprobadoEl = document.getElementById("cvAprobadoPor");
  const creado = data?.creadoPorNombre || data?.usuarioNombre || "-";
  const aprobado = data?.aprobadoPorNombre || data?.emitidoPorNombre || "";
  if (creadoEl) creadoEl.textContent = creado || "-";
  if (aprobado && aprobadoRow && aprobadoEl) {
    aprobadoEl.textContent = aprobado;
    aprobadoRow.classList.remove("d-none");
  } else if (aprobadoRow) {
    if (aprobadoEl) aprobadoEl.textContent = "-";
    aprobadoRow.classList.add("d-none");
  }
}

function renderAjusteResumen(data) {
  const block = document.getElementById("cvAjusteBlock");
  if (!block) return;
  const monto = Number(data?.ajusteMonto || 0);
  if (!monto) {
    block.classList.add("d-none");
    return;
  }
  const tipo = String(data.ajusteTipo || "").toUpperCase();
  const forma = String(data.ajusteForma || "").toUpperCase();
  const valor = data.ajusteValor != null
    ? (forma === "PORCENTAJE"
      ? `${Number(data.ajusteValor).toFixed(0)}%`
      : formatearMoneda(data.ajusteValor))
    : "-";
  const montoFmt = `${monto >= 0 ? "+" : "-"}${formatearMoneda(Math.abs(monto))}`;
  document.getElementById("cvAjusteTipo").textContent = tipo || "-";
  document.getElementById("cvAjusteForma").textContent = forma || "-";
  document.getElementById("cvAjusteValor").textContent = valor;
  document.getElementById("cvAjusteMonto").textContent = montoFmt;
  block.classList.remove("d-none");
}

function renderDetalleTabla(detalles) {
  const tbody = document.getElementById("cvDetalleBody");
  if (!tbody) return;
  if (!detalles.length) {
    tbody.innerHTML = '<tr><td colspan="4" class="text-center text-muted py-3">Sin detalles</td></tr>';
    return;
  }
  tbody.innerHTML = detalles.map(d => {
    const codigo = (d.productoCodigoInventario || d.codigoInventario || d.productoCodigo || "").toString().trim();
    const nombre = (d.productoNombre || d.productoId || "-").toString().trim();
    const etiqueta = codigo ? `${codigo} - ${nombre || "-"}` : (nombre || "-");
    return `
      <tr>
        <td>${esc(etiqueta)}</td>
        <td class="text-center">${d.cantidad || 0}</td>
        <td class="text-end">${formatearMoneda(d.precioUnitario)}</td>
        <td class="text-end">${formatearMoneda(d.total)}</td>
      </tr>
    `;
  }).join("");
}

function setCampo(id, valor) {
  const el = document.getElementById(id);
  if (el) el.value = valor;
}

function actualizarTipoPago(pref = null) {
  const forma = document.getElementById("cvFormaPago")?.value || "CONTADO";
  const select = document.getElementById("cvTipoPago");
  if (!select) return;
  const opciones = CV_TIPO_PAGO_OPCIONES[forma] || [];
  select.innerHTML = opciones.map(op => `<option value="${op}">${op}</option>`).join("");
  const normalizedPref = normalizarTipoPago(pref);
  if (normalizedPref && opciones.includes(normalizedPref)) {
    select.value = normalizedPref;
  }
}

function normalizarTipoPago(valor) {
  if (!valor) return null;
  const upper = String(valor).trim().toUpperCase();
  return upper === "CUOTAS" ? "ABONOS" : upper;
}

function actualizarCamposCredito() {
  const forma = document.getElementById("cvFormaPago")?.value || "CONTADO";
  document.querySelectorAll(".cv-credito").forEach(div => {
    div.classList.toggle("d-none", forma !== "CREDITO");
  });
}

function recalcularFechaVencimiento() {
  const forma = document.getElementById("cvFormaPago")?.value || "CONTADO";
  if (forma !== "CREDITO") return;
  if (cvState.fechaVencimientoManual) return;
  const frecuenciaRaw = document.getElementById("cvFrecuencia")?.value || "";
  const frecuencia = parseInt(frecuenciaRaw, 10);
  if (!frecuencia || frecuencia < 1) return;
  const fechaBase = obtenerFechaBaseEmision();
  if (!fechaBase) return;
  const nuevaFecha = new Date(fechaBase);
  nuevaFecha.setDate(nuevaFecha.getDate() + frecuencia);
  document.getElementById("cvFechaVencimiento").value = formatearFechaInputLocal(nuevaFecha);
}

function obtenerFechaBaseEmision() {
  const fechaEmision = document.getElementById("cvFechaEmision")?.value || "";
  if (!fechaEmision) {
    return inicioDiaLocal(new Date());
  }
  const fecha = new Date(`${fechaEmision}T00:00:00`);
  return Number.isNaN(fecha.getTime()) ? inicioDiaLocal(new Date()) : fecha;
}

function formatearFechaInputLocal(fecha) {
  if (!(fecha instanceof Date) || Number.isNaN(fecha.getTime())) return "";
  const pad = (n) => String(n).padStart(2, "0");
  return `${fecha.getFullYear()}-${pad(fecha.getMonth() + 1)}-${pad(fecha.getDate())}`;
}

function inicioDiaLocal(fecha) {
  return new Date(fecha.getFullYear(), fecha.getMonth(), fecha.getDate());
}

function obtenerPayload() {
  return {
    fechaEmision: document.getElementById("cvFechaEmision").value,
    formaPago: document.getElementById("cvFormaPago").value,
    tipoPago: document.getElementById("cvTipoPago").value,
    fechaVencimiento: document.getElementById("cvFechaVencimiento").value || null,
    cuotas: Number(document.getElementById("cvCuotas").value) || null,
    frecuenciaDias: Number(document.getElementById("cvFrecuencia").value) || null,
    observaciones: document.getElementById("cvObservaciones").value?.trim() || null
  };
}

async function guardarBorrador() {
  if (!cvState.id) return;
  const payload = obtenerPayload();
  try {
    await window.http.put(`/api/comprobante-venta/${cvState.id}`, payload);
    toastSuccess("Guardado correctamente");
    resetDirty();
    window.location.href = "/facturacion/borradores";
  } catch (e) {
    console.error("Error actualizando borrador", e?.response || e);
    toastError(e?.response?.data?.message || "No se pudo actualizar el borrador");
  }
}

async function emitirBorrador() {
  if (!cvState.id) return;
  try {
    const resp = await window.http.post(`/api/comprobante-venta/${cvState.id}/emitir`);
    const numero = resp.data?.numero || `${resp.data?.serie || ""}-${String(resp.data?.correlativo || "").padStart(8, "0")}`;
    toastSuccess("Emitido correctamente");
    window.location.href = "/facturacion/borradores";
  } catch (e) {
    console.error("Error emitiendo borrador", e?.response || e);
    toastError(e?.response?.data?.message || "No se pudo emitir el comprobante");
  }
}

function formatearFechaInput(valor) {
  if (!valor) return "";
  const d = parseFecha(valor);
  if (!d || Number.isNaN(d.getTime())) return valor;
  return d.toISOString().substring(0, 10);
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

function obtenerNumeroDisplay(data) {
  const numero = (data?.numero || "").trim();
  if (numero && numero !== "-" && numero !== "—") return numero;
  if (!data?.serie || !data?.correlativo) return "Pendiente";
  return `${data.serie}-${String(data.correlativo).padStart(8, "0")}`;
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

async function confirmarVolver(ev) {
  if (!cvIsDirty) return;
  ev.preventDefault();
  const ok = await uiConfirm({
    title: "Salir sin guardar",
    message: "Tienes cambios sin guardar. ¿Deseas volver y perder los cambios?",
    confirmText: "Si, salir",
    cancelText: "No",
    variant: "warning"
  });
  if (ok) {
    window.location.href = "/facturacion/borradores";
  }
}

async function confirmarGuardar() {
  const ok = await uiConfirm({
    title: "Guardar cambios",
    message: "¿Deseas guardar los cambios del borrador?",
    confirmText: "Guardar",
    cancelText: "Cancelar",
    variant: "info"
  });
  if (!ok) return;
  await guardarBorrador();
}

async function confirmarEmitir() {
  const ok = await uiConfirm({
    title: "Emitir comprobante",
    message: "Al emitir, el comprobante pasara a EMITIDA y se registrara el movimiento de stock. ¿Deseas continuar?",
    confirmText: "Si, emitir",
    cancelText: "Cancelar",
    variant: "warning"
  });
  if (!ok) return;
  await emitirBorrador();
}

function bindDirtyEvents() {
  const form = document.getElementById("cvEditarForm");
  if (!form || form.dataset.dirtyBound) return;
  form.dataset.dirtyBound = "true";
  document.querySelectorAll("#cvEditarForm input, #cvEditarForm select, #cvEditarForm textarea").forEach(el => {
    if (["cvTipo", "cvNumero"].includes(el.id)) return;
    el.addEventListener("input", markDirty);
    el.addEventListener("change", markDirty);
  });
}

function markDirty() {
  cvIsDirty = true;
}

function resetDirty() {
  cvIsDirty = false;
}

function parseFecha(valor) {
  if (!valor) return null;
  if (typeof valor === "string" && /^\d{2}\/\d{2}\/\d{4}/.test(valor)) {
    const [fecha, hora] = valor.split(" ");
    const [dd, mm, yyyy] = fecha.split("/");
    const time = hora || "00:00:00";
    return new Date(`${yyyy}-${mm}-${dd}T${time}`);
  }
  return new Date(valor);
}
