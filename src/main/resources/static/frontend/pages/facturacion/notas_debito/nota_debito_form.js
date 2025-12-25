const notaState = {
  notaId: null,
  modo: "ITEM",
  viewMode: false,
  comprobantes: [],
  comprobanteDetalles: new Map()
};

document.addEventListener("DOMContentLoaded", () => {
  inicializarFormulario();
});

function inicializarFormulario() {
  const params = new URLSearchParams(window.location.search);
  notaState.notaId = params.get("id") ? Number(params.get("id")) : null;
  notaState.viewMode = params.get("mode") === "view";

  document.getElementById("notaAgregarFila")?.addEventListener("click", () => agregarFilaGlobal());
  document.getElementById("notaCancelarBtn")?.addEventListener("click", () => {
    window.location.href = "/facturacion/notas-debito";
  });
  document.getElementById("notaGuardarBtn")?.addEventListener("click", () => guardarNota(false));
  document.getElementById("notaEmitirBtn")?.addEventListener("click", () => guardarNota(true));
  document.getElementById("notaComprobanteId")?.addEventListener("change", () => actualizarComprobanteInfo());
  document.getElementById("notaComprobanteFiltro")?.addEventListener("input", filtrarComprobantes);
  document.querySelectorAll("input[name='notaModo']")?.forEach(radio => {
    radio.addEventListener("change", () => {
      notaState.modo = obtenerModoSeleccionado();
      renderDetalle();
    });
  });

  cargarComprobantes().then(() => {
    if (notaState.notaId) {
      cargarNota(notaState.notaId);
    } else {
      mostrarFormulario();
      notaState.modo = obtenerModoSeleccionado();
      renderDetalle();
    }
  });
}

async function cargarComprobantes() {
  try {
    const resp = await window.http.get("/api/comprobantes?estado=EMITIDA");
    const lista = Array.isArray(resp.data) ? resp.data : [];
    notaState.comprobantes = lista.filter(item => item.tipo === "FACTURA" || item.tipo === "BOLETA");
    renderComprobantes(notaState.comprobantes);
  } catch (e) {
    console.error("Error cargando comprobantes", e?.response || e);
    mostrarError("No se pudieron cargar los comprobantes");
  }
}

function renderComprobantes(lista) {
  const select = document.getElementById("notaComprobanteId");
  if (!select) return;
  if (!lista.length) {
    select.innerHTML = '<option value="">Sin comprobantes emitidos</option>';
    return;
  }
  select.innerHTML = '<option value="">Seleccione comprobante</option>' + lista.map(comp => {
    const numero = comp.numero || formatearNumero(comp.serie, comp.correlativo);
    const label = `${numero} - ${comp.clienteNombre || ""}`.trim();
    return `<option value="${comp.id}">${esc(label)}</option>`;
  }).join("");
}

function filtrarComprobantes() {
  const filtro = document.getElementById("notaComprobanteFiltro").value.trim().toLowerCase();
  if (!filtro) {
    renderComprobantes(notaState.comprobantes);
    return;
  }
  const filtrados = notaState.comprobantes.filter(comp => {
    const numero = (comp.numero || formatearNumero(comp.serie, comp.correlativo)).toLowerCase();
    const cliente = (comp.clienteNombre || "").toLowerCase();
    return numero.includes(filtro) || cliente.includes(filtro);
  });
  renderComprobantes(filtrados);
}

async function actualizarComprobanteInfo(skipRender) {
  const select = document.getElementById("notaComprobanteId");
  const id = select?.value;
  const info = obtenerComprobanteSeleccionado(id);
  document.getElementById("notaCliente").value = info ? `${info.clienteDocumento || "-"} / ${info.clienteNombre || "-"}` : "";
  document.getElementById("notaFechaFactura").value = info ? formatearFecha(info.fechaEmisionReal || info.fechaEmision) : "";
  document.getElementById("notaTotalFactura").value = info ? formatearMonto(info.total) : "";

  if (id && !notaState.comprobanteDetalles.has(id)) {
    try {
      const resp = await window.http.get(`/api/comprobantes/${id}`);
      notaState.comprobanteDetalles.set(id, resp.data?.detalles || []);
    } catch (e) {
      console.error("Error obteniendo comprobante", e?.response || e);
    }
  }
  if (!skipRender) {
    renderDetalle();
  }
}

function obtenerComprobanteSeleccionado(id) {
  if (!id) return null;
  return notaState.comprobantes.find(comp => String(comp.id) === String(id)) || null;
}

async function cargarNota(id) {
  try {
    const resp = await window.http.get(`/api/notas-debito/${id}`);
    renderNota(resp.data || {});
    mostrarFormulario();
  } catch (e) {
    console.error("Error cargando nota", e?.response || e);
    mostrarError(e?.response?.data?.message || "No se pudo cargar la nota");
  }
}

function renderNota(nota) {
  if (!nota) return;
  notaState.modo = nota.modo || "ITEM";
  document.getElementById("notaComprobanteId").value = nota.comprobanteId || "";
  document.getElementById("notaMotivoCodigo").value = nota.motivoCodigo || "";
  document.getElementById("notaMotivoDescripcion").value = nota.motivoDescripcion || "";

  document.getElementById("notaModoItem").checked = notaState.modo === "ITEM";
  document.getElementById("notaModoGlobal").checked = notaState.modo === "GLOBAL";
  actualizarComprobanteInfo(true);
  renderDetalle(nota.detalles || []);
  actualizarTotalesDesdeNota(nota);
  mostrarEstado(nota.estado);

  if (notaState.viewMode || nota.estado !== "BORRADOR") {
    setSoloLectura();
  }
}

function mostrarEstado(estado) {
  const badge = document.getElementById("notaDebitoEstado");
  if (!badge) return;
  if (!estado) {
    badge.classList.add("d-none");
    return;
  }
  badge.textContent = estado;
  badge.classList.remove("d-none");
}

function obtenerModoSeleccionado() {
  return document.getElementById("notaModoGlobal")?.checked ? "GLOBAL" : "ITEM";
}

function renderDetalle(detalles = []) {
  const tbody = document.getElementById("notaDetalleBody");
  if (!tbody) return;
  tbody.innerHTML = "";

  const modo = obtenerModoSeleccionado();
  notaState.modo = modo;
  document.getElementById("notaAgregarFila").disabled = modo === "ITEM";

  if (modo === "GLOBAL") {
    if (!detalles.length) {
      agregarFilaGlobal();
    } else {
      detalles.forEach(det => agregarFilaGlobal(det));
    }
    return;
  }

  const compId = document.getElementById("notaComprobanteId").value;
  const items = notaState.comprobanteDetalles.get(compId) || [];
  if (!items.length && !detalles.length) {
    agregarFilaGlobal();
    return;
  }
  const source = detalles.length ? detalles : items.map(item => ({
    productoId: item.productoId,
    productoNombre: item.productoNombre,
    descripcion: item.productoNombre || "",
    cantidad: item.cantidad,
    precioUnitario: item.precioUnitario
  }));
  source.forEach(det => agregarFilaItem(det, modo === "ITEM"));
}

function agregarFilaItem(data = {}, disableRemove) {
  const tbody = document.getElementById("notaDetalleBody");
  if (!tbody) return;
  const tr = document.createElement("tr");
  tr.dataset.productoId = data.productoId || "";
  tr.innerHTML = `
    <td>
      <input type="text" class="form-control form-control-sm nota-desc-input" value="${escAttr(data.descripcion || data.productoNombre || "")}" placeholder="Descripción">
    </td>
    <td><input type="number" class="form-control form-control-sm nota-row-input" min="1" value="${data.cantidad || 1}"></td>
    <td><input type="number" class="form-control form-control-sm nota-row-input" min="0" step="0.01" value="${data.precioUnitario || 0}"></td>
    <td><input type="text" class="form-control form-control-sm nota-row-input" readonly></td>
    <td class="text-center">
      <button type="button" class="btn btn-sm btn-outline-primary" ${disableRemove ? "disabled" : ""}>X</button>
    </td>
  `;
  const [descInput, cantidadInput, precioInput, totalInput] = tr.querySelectorAll("input");
  const removeBtn = tr.querySelector("button");
  const onChange = () => {
    totalInput.value = formatearMonto(calcularImporte(cantidadInput.value, precioInput.value));
  };
  descInput.addEventListener("input", onChange);
  cantidadInput.addEventListener("input", onChange);
  precioInput.addEventListener("input", onChange);
  if (!disableRemove) {
    removeBtn.addEventListener("click", () => {
      tr.remove();
    });
  }
  tbody.appendChild(tr);
  onChange();
}

function agregarFilaGlobal(data = {}) {
  const tbody = document.getElementById("notaDetalleBody");
  if (!tbody) return;
  const tr = document.createElement("tr");
  tr.dataset.productoId = data.productoId || "";
  tr.innerHTML = `
    <td>
      <input type="text" class="form-control form-control-sm nota-desc-input" value="${escAttr(data.descripcion || "")}" placeholder="Descripción">
    </td>
    <td><input type="number" class="form-control form-control-sm nota-row-input" min="1" value="${data.cantidad || 1}"></td>
    <td><input type="number" class="form-control form-control-sm nota-row-input" min="0" step="0.01" value="${data.precioUnitario || 0}"></td>
    <td><input type="text" class="form-control form-control-sm nota-row-input" readonly></td>
    <td class="text-center"><button type="button" class="btn btn-sm btn-outline-primary">X</button></td>
  `;
  const [descInput, cantidadInput, precioInput, totalInput] = tr.querySelectorAll("input");
  const removeBtn = tr.querySelector("button");
  const onChange = () => {
    totalInput.value = formatearMonto(calcularImporte(cantidadInput.value, precioInput.value));
  };
  descInput.addEventListener("input", onChange);
  cantidadInput.addEventListener("input", onChange);
  precioInput.addEventListener("input", onChange);
  removeBtn.addEventListener("click", () => {
    tr.remove();
  });
  tbody.appendChild(tr);
  onChange();
}

function actualizarTotalesDesdeNota(nota) {
  if (!nota) return;
  document.getElementById("notaSubtotal").textContent = formatearMonto(nota.subtotal);
  document.getElementById("notaIgv").textContent = formatearMonto(nota.igv);
  document.getElementById("notaTotal").textContent = formatearMonto(nota.total);
}

function obtenerDetallesDesdeTabla() {
  return Array.from(document.querySelectorAll("#notaDetalleBody tr")).map(row => {
    const inputs = row.querySelectorAll("input");
    const descripcion = inputs[0].value || "";
    const cantidad = parseInt(inputs[1].value || "0", 10);
    const precioUnitario = parseFloat(inputs[2].value || "0");
    const productoId = row.dataset.productoId ? Number(row.dataset.productoId) : null;
    const importe = calcularImporte(cantidad, precioUnitario);
    return { productoId, descripcion, cantidad, precioUnitario, importe };
  }).filter(det => det.cantidad > 0 && det.precioUnitario > 0);
}

function calcularImporte(cantidad, precioUnitario) {
  const qty = Number(cantidad || 0);
  const precio = Number(precioUnitario || 0);
  if (!qty || !precio) return 0;
  return qty * precio;
}

async function guardarNota(emitir) {
  const comprobanteId = Number(document.getElementById("notaComprobanteId").value || 0);
  if (!comprobanteId) {
    toastError("Selecciona un comprobante afectado");
    return;
  }
  const motivoCodigo = document.getElementById("notaMotivoCodigo").value;
  if (!motivoCodigo) {
    toastError("Selecciona el motivo SUNAT");
    return;
  }
  const motivoDescripcion = document.getElementById("notaMotivoDescripcion").value.trim();
  if (!motivoDescripcion) {
    toastError("Ingresa la descripción del motivo");
    return;
  }
  const detalles = obtenerDetallesDesdeTabla();
  if (!detalles.length) {
    toastError("Agrega al menos un detalle válido");
    return;
  }

  const payload = {
    id: notaState.notaId,
    comprobanteId,
    motivoCodigo,
    motivoDescripcion,
    modo: obtenerModoSeleccionado(),
    afectaStock: false,
    detalles: detalles.map(det => ({
      productoId: det.productoId,
      descripcion: det.descripcion.trim(),
      cantidad: det.cantidad,
      precioUnitario: det.precioUnitario
    }))
  };

  const url = emitir ? "/api/notas-debito/emitir" : "/api/notas-debito/borrador";

  try {
    const resp = await window.http.post(url, payload);
    toastSuccess(emitir ? "Nota emitida (pendiente de envío a SUNAT)" : "Borrador guardado");
    notaState.notaId = resp.data?.id || notaState.notaId;
    actualizarTotalesDesdeNota(resp.data);
    mostrarEstado(resp.data?.estado);
    if (emitir) {
      window.location.href = "/facturacion/notas-debito";
      return;
    }
  } catch (e) {
    console.error("Error guardando nota", e?.response || e);
    toastError(e?.response?.data?.message || "No se pudo guardar la nota");
  }
}

function setSoloLectura() {
  document.getElementById("notaDebitoForm")?.classList.add("nota-disabled");
  document.getElementById("notaGuardarBtn")?.classList.add("d-none");
  document.getElementById("notaEmitirBtn")?.classList.add("d-none");
}

function mostrarFormulario() {
  document.getElementById("notaDebitoLoader")?.classList.add("d-none");
  document.getElementById("notaDebitoForm")?.classList.remove("d-none");
}

function mostrarError(msg) {
  const loader = document.getElementById("notaDebitoLoader");
  if (loader) loader.textContent = msg;
}

function formatearNumero(serie, correlativo) {
  if (!serie || !correlativo) return "";
  return `${serie}-${String(correlativo).padStart(8, "0")}`;
}

function formatearFecha(valor) {
  if (window.DateUtils?.formatDateTime) {
    return window.DateUtils.formatDateTime(valor);
  }
  if (!valor) return "";
  return String(valor).replace("T", " ").substring(0, 16);
}

function formatearMonto(valor) {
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

function escAttr(texto) {
  return esc(texto).replace(/"/g, "&quot;");
}

function toastSuccess(msg) {
  if (window.UIFeedback?.toastSuccess) {
    window.UIFeedback.toastSuccess(msg);
  } else {
    alert(msg);
  }
}

function toastError(msg) {
  if (window.UIFeedback?.toastError) {
    window.UIFeedback.toastError(msg);
  } else {
    alert(msg);
  }
}
