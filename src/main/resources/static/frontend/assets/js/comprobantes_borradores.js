const cvListState = {
  estado: "BORRADOR",
  cache: {}
};

document.addEventListener("DOMContentLoaded", () => {
  configurarTabs();
  activarTab("BORRADOR");
});

function configurarTabs() {
  document.querySelectorAll("[data-estado-tab]").forEach(btn => {
    btn.addEventListener("click", () => activarTab(btn.dataset.estadoTab));
  });
}

function activarTab(estado) {
  cvListState.estado = estado;
  document.querySelectorAll("[data-estado-tab]").forEach(btn => {
    btn.classList.toggle("active", btn.dataset.estadoTab === estado);
  });
  cargarComprobantes(estado);
}

async function cargarComprobantes(estado) {
  const estadoEl = document.getElementById("cvBorradoresEstado");
  const tbody = document.getElementById("cvBorradoresBody");
  if (!tbody) return;
  estadoEl.textContent = `Cargando ${estadoTexto(estado)}...`;
  try {
    const resp = await window.http.get(`/api/comprobantes?estado=${estado}`);
    const datos = Array.isArray(resp.data) ? resp.data : [];
    cvListState.cache[estado] = datos;
    renderBorradores(datos, estado);
    estadoEl.textContent = datos.length ? "" : `Sin comprobantes ${estadoTexto(estado)}.`;
  } catch (e) {
    console.error("Error cargando comprobantes", e?.response || e);
    estadoEl.textContent = e?.response?.data?.message || "No se pudieron cargar los comprobantes";
    tbody.innerHTML = '<tr><td colspan="16" class="text-center text-danger py-4">Error al cargar</td></tr>';
  }
}

function renderBorradores(lista, estadoActual) {
  const tbody = document.getElementById("cvBorradoresBody");
  if (!tbody) return;
  if (!lista.length) {
    tbody.innerHTML = '<tr><td colspan="16" class="text-center text-muted py-4">Sin comprobantes</td></tr>';
    return;
  }
  tbody.innerHTML = lista.map(item => {
    const fecha = formatearFecha(item.fechaEmisionReal || item.fechaEmision || item.fechaBorrador || item.fechaAnulacion);
    const venc = formatearFecha(item.fechaVencimiento);
    const numero = obtenerNumeroDisplay(item);
    const formaTipo = `${item.formaPago || "-"} / ${item.tipoPago || "-"}`;
    const acciones = construirAcciones(item, estadoActual);
    const sunatBadge = renderSunatEstado(item.sunatEstado);
    const sunatMsg = truncarTexto(item.sunatMensaje, 40);
    const envio = formatearFechaHora(item.fechaEnvioSunat);
    const respuesta = formatearFechaHora(item.fechaRespuestaSunat);
    return `
      <tr data-id="${item.id}">
        <td>${esc(item.tipo) || "-"}</td>
        <td>${esc(numero)}</td>
        <td>${fecha}</td>
        <td>${esc(item.clienteNombre) || "-"}</td>
        <td>${esc(item.funcionarioNombre) || "–"}</td>
        <td>${esc(formaTipo)}</td>
        <td>${venc}</td>
        <td class="text-center">${item.cuotas ?? "-"}</td>
        <td class="text-end">${formatearMoneda(item.total)}</td>
        <td>${estadoLabel(item.estado)}</td>
        <td>${esc(item.notaPedidoNumero) || "-"}</td>
        <td>${sunatBadge}</td>
        <td title="${esc(sunatMsg.full)}">${esc(sunatMsg.short)}</td>
        <td>${envio}</td>
        <td>${respuesta}</td>
        <td>${acciones}</td>
      </tr>
    `;
  }).join("");
}

function construirAcciones(item, estadoActual) {
  if (estadoActual === "BORRADOR") {
    return `
      <button class="btn btn-sm btn-outline-primary me-1" onclick="cvEditar(${item.id})" title="Editar">
        <i class="bi bi-pencil"></i>
      </button>
      <button class="btn btn-sm btn-success" onclick="cvEmitir(${item.id})" title="Emitir">
        <i class="bi bi-receipt"></i>
      </button>
    `;
  }
  if (estadoActual === "EMITIDA") {
    const imprimir = item.imprimirUrl
      ? `<button class="btn btn-sm btn-outline-success" onclick="cvImprimir('${esc(item.imprimirUrl)}')" title="Imprimir">
          <i class="bi bi-printer"></i>
        </button>`
      : "";
    const guiaId = item.guiaRemisionId || item.guiaId || null;
    const guiaNumero = item.guiaRemisionNumero || item.guiaNumero || "";
    const guiaBtn = guiaId
      ? `<button class="btn btn-sm btn-outline-info ms-1" onclick="verGuiaRemision(${guiaId})" title="Ver guía de remisión">
          <i class="bi bi-truck"></i>${guiaNumero ? ` ${esc(guiaNumero)}` : ""}
        </button>`
      : `<button class="btn btn-sm btn-outline-info ms-1" onclick="abrirGuiaDesdeComprobante(${item.id})" title="Crear guía de remisión">
          <i class="bi bi-truck"></i> Guía
        </button>`;
    const sunatBtn = `
      <button class="btn btn-sm btn-outline-warning ms-1" onclick="cvEnviarSunat(${item.id}, this)" title="Enviar a SUNAT" data-numero="${esc(obtenerNumeroDisplay(item))}">
        <span class="sunat-btn-text">SUNAT</span>
      </button>
    `;
    return `
      <button class="btn btn-sm btn-outline-secondary me-1" onclick="cvVer(${item.id})" title="Ver">
        <i class="bi bi-eye"></i>
      </button>
      <button class="btn btn-sm btn-outline-danger me-1" onclick="cvCancelar(${item.id})" title="Cancelar">
        <i class="bi bi-x-circle"></i>
      </button>
      ${imprimir}
      ${guiaBtn}
      ${sunatBtn}
    `;
  }
  return `
    <button class="btn btn-sm btn-outline-secondary" onclick="cvVer(${item.id})" title="Ver">
      <i class="bi bi-eye"></i>
    </button>
  `;
}

function cvEditar(id) {
  window.location.href = `/facturacion/borradores/editar?id=${id}`;
}

function cvVer(id) {
  window.location.href = `/facturacion/borradores/editar?id=${id}`;
}

async function cvEmitir(id) {
  // Antes: window.confirm(...) para emitir comprobante.
  const ok = await uiConfirm({
    title: "Emitir comprobante",
    message: "¿Emitir este comprobante?",
    confirmText: "Emitir",
    cancelText: "Cancelar",
    variant: "warning"
  });
  if (!ok) return;
  try {
    const resp = await window.http.post(`/api/comprobante-venta/${id}/emitir`);
    const numero = resp.data?.numero || `${resp.data?.serie || ""}-${String(resp.data?.correlativo || "").padStart(8, "0")}`;
    toastSuccess(`Comprobante emitido: ${numero}`);
    activarTab("BORRADOR");
  } catch (e) {
    console.error("Error emitiendo borrador", e?.response || e);
    toastError(e?.response?.data?.message || "No se pudo emitir el comprobante");
  }
}

async function cvCancelar(id) {
  // Antes: window.confirm(...) para anular comprobante.
  const ok = await uiConfirm({
    title: "Anular comprobante",
    message: "¿Seguro que deseas anular este comprobante?",
    confirmText: "Anular",
    cancelText: "Cancelar",
    variant: "danger"
  });
  if (!ok) return;
  try {
    const resp = await window.http.post(`/api/comprobante-venta/${id}/anular`);
    const numero = resp.data?.numero || `${resp.data?.serie || ""}-${String(resp.data?.correlativo || "").padStart(8, "0")}`;
    toastSuccess(`Comprobante anulado: ${numero}`);
    activarTab("EMITIDA");
  } catch (e) {
    console.error("Error anulando comprobante", e?.response || e);
    toastError(e?.response?.data?.message || "No se pudo anular el comprobante");
  }
}

async function cvEnviarSunat(id, btn) {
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
    const msg = e?.response?.data?.message || "No se pudo enviar a SUNAT.";
    toastError(msg);
  } finally {
    if (btn) {
      btn.disabled = false;
      btn.innerHTML = '<span class="sunat-btn-text">SUNAT</span>';
    }
  }
}

function actualizarFilaSunat(id, data) {
  const estado = cvListState.estado;
  const lista = cvListState.cache[estado];
  if (!Array.isArray(lista)) {
    cargarComprobantes(estado);
    return;
  }
  const idx = lista.findIndex(item => item.id === id);
  if (idx === -1) {
    cargarComprobantes(estado);
    return;
  }
  lista[idx] = { ...lista[idx], ...data };
  renderBorradores(lista, estado);
}

function cvImprimir(url) {
  if (!url) return;
  const safeUrl = esc(url);
  const ventana = window.open("", "_blank");
  if (!ventana) return;
  ventana.document.write(`
    <html>
      <head><title>Imprimir comprobante</title></head>
      <body style="margin:0;text-align:center;">
        <img src="${safeUrl}" style="max-width:100%;max-height:100vh;" onload="window.focus(); window.print();" />
      </body>
    </html>
  `);
  ventana.document.close();
}

function construirNumero(serie, correlativo) {
  if (!serie || !correlativo) return "Pendiente";
  return `${serie}-${String(correlativo).padStart(8, "0")}`;
}

function obtenerNumeroDisplay(item) {
  const numero = (item?.numero || "").trim();
  if (numero && numero !== "-" && numero !== "—") {
    return numero;
  }
  if (!item?.serie || !item?.correlativo) return "Pendiente";
  return `${item.serie}-${String(item.correlativo).padStart(8, "0")}`;
}

function estadoTexto(estado) {
  if (estado === "BORRADOR") return "pendientes";
  if (estado === "EMITIDA") return "aprobados";
  if (estado === "ANULADA") return "cancelados";
  return "pendientes";
}

function estadoLabel(estado) {
  if (estado === "BORRADOR") return "Pendiente";
  if (estado === "EMITIDA") return "Aprobado";
  if (estado === "ANULADA") return "Cancelado";
  return estado || "-";
}

function formatearFecha(valor) {
  if (!valor) return "-";
  if (typeof valor === "string" && /^\d{2}\/\d{2}\/\d{4}/.test(valor)) {
    return valor;
  }
  const d = new Date(valor);
  if (Number.isNaN(d.getTime())) return valor;
  return d.toISOString().substring(0, 10);
}

function formatearFechaHora(valor) {
  if (!valor) return "-";
  const d = new Date(valor);
  if (Number.isNaN(d.getTime())) return valor;
  const pad = (n) => String(n).padStart(2, "0");
  return `${pad(d.getDate())}/${pad(d.getMonth() + 1)}/${d.getFullYear()} ${pad(d.getHours())}:${pad(d.getMinutes())}`;
}

function formatearMoneda(valor) {
  const num = Number(valor || 0);
  return `S/ ${num.toFixed(2)}`;
}

function renderSunatEstado(estado) {
  if (!estado) return '<span class="badge bg-secondary">-</span>';
  const clase = estado === "ACEPTADA" ? "bg-success"
    : estado === "RECHAZADA" ? "bg-danger"
      : "bg-secondary";
  return `<span class="badge ${clase}">${esc(estado)}</span>`;
}

function truncarTexto(texto, maxLen) {
  if (!texto) return { short: "-", full: "" };
  const limpio = String(texto);
  if (limpio.length <= maxLen) return { short: limpio, full: limpio };
  return { short: `${limpio.slice(0, maxLen)}...`, full: limpio };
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

let guiaModalInstance;
let guiaContext = null;

function ensureGuiaModal() {
  if (document.getElementById("guiaRemisionModal")) {
    guiaModalInstance = bootstrap.Modal.getOrCreateInstance(document.getElementById("guiaRemisionModal"));
    return;
  }
  const modalHtml = `
    <div class="modal fade" id="guiaRemisionModal" tabindex="-1" aria-hidden="true">
      <div class="modal-dialog modal-lg modal-dialog-scrollable">
        <div class="modal-content">
          <div class="modal-header">
            <h5 class="modal-title">Guía de Remisión</h5>
            <button type="button" class="btn-close" data-bs-dismiss="modal" aria-label="Cerrar"></button>
          </div>
          <div class="modal-body">
            <form id="guiaRemisionForm">
              <div class="row g-3">
                <div class="col-md-6">
                  <label class="form-label small fw-semibold">Modalidad de traslado</label>
                  <select class="form-select form-select-sm" id="guiaModalidad" required>
                    <option value="">Seleccione</option>
                    <option value="PRIVADA">Privada</option>
                    <option value="PUBLICA">Pública</option>
                  </select>
                </div>
                <div class="col-md-6">
                  <label class="form-label small fw-semibold">Motivo de traslado</label>
                  <select class="form-select form-select-sm" id="guiaMotivo" required>
                    <option value="">Seleccione</option>
                    <option value="VENTA">VENTA</option>
                    <option value="CONSIGNACION">CONSIGNACION</option>
                  </select>
                </div>
                <div class="col-md-6">
                  <label class="form-label small fw-semibold">Fecha inicio traslado</label>
                  <input type="date" class="form-control form-control-sm" id="guiaFechaInicio">
                </div>
                <div class="col-md-6">
                  <label class="form-label small fw-semibold">Peso bruto total (KGM)</label>
                  <input type="number" step="0.01" min="0" class="form-control form-control-sm" id="guiaPesoBruto" required>
                </div>
                <div class="col-12">
                  <label class="form-label small fw-semibold">Descripción de motivo</label>
                  <input type="text" class="form-control form-control-sm" id="guiaDescripcionMotivo">
                </div>
              </div>

              <div class="mt-3 p-3 border rounded" id="guiaPrivadaBlock">
                <div class="row g-3">
                  <div class="col-md-6">
                    <label class="form-label small fw-semibold">Conductor ID</label>
                    <input type="number" class="form-control form-control-sm" id="guiaConductorId">
                  </div>
                  <div class="col-md-6">
                    <label class="form-label small fw-semibold">Placa vehículo</label>
                    <input type="text" class="form-control form-control-sm" id="guiaPlacaVehiculo">
                  </div>
                </div>
              </div>

              <div class="mt-3 p-3 border rounded d-none" id="guiaPublicaBlock">
                <div class="row g-3">
                  <div class="col-md-6">
                    <label class="form-label small fw-semibold">Empresa transporte</label>
                    <input type="text" class="form-control form-control-sm" id="guiaEmpresaTransporte">
                  </div>
                  <div class="col-md-6">
                    <label class="form-label small fw-semibold">RUC transporte</label>
                    <input type="text" class="form-control form-control-sm" id="guiaEmpresaRuc">
                  </div>
                  <div class="col-12">
                    <label class="form-label small fw-semibold">Dirección transporte</label>
                    <input type="text" class="form-control form-control-sm" id="guiaEmpresaDireccion">
                  </div>
                </div>
              </div>
            </form>
          </div>
          <div class="modal-footer">
            <button type="button" class="btn btn-secondary" data-bs-dismiss="modal">Cancelar</button>
            <button type="button" class="btn btn-primary" id="guiaGuardarBtn">Crear guía</button>
          </div>
        </div>
      </div>
    </div>
  `;
  document.body.insertAdjacentHTML("beforeend", modalHtml);
  const modalEl = document.getElementById("guiaRemisionModal");
  guiaModalInstance = bootstrap.Modal.getOrCreateInstance(modalEl);
  document.getElementById("guiaModalidad")?.addEventListener("change", actualizarModalidadGuia);
  document.getElementById("guiaGuardarBtn")?.addEventListener("click", enviarGuiaDesdeModal);
}

function actualizarModalidadGuia() {
  const modalidad = document.getElementById("guiaModalidad")?.value || "";
  const privada = document.getElementById("guiaPrivadaBlock");
  const publica = document.getElementById("guiaPublicaBlock");
  if (!privada || !publica) return;
  if (modalidad === "PUBLICA") {
    privada.classList.add("d-none");
    publica.classList.remove("d-none");
  } else {
    privada.classList.remove("d-none");
    publica.classList.add("d-none");
  }
}

function abrirGuiaDesdeComprobante(id) {
  if (!id) return;
  window.location.href = `/guia-remision/nueva?comprobanteVentaId=${id}`;
}

function verGuiaRemision(id) {
  if (!id) {
    toastError("No se encontró la guía");
    return;
  }
  window.location.href = `/guias-remision/ver?id=${id}`;
}

function limpiarGuiaModal() {
  document.getElementById("guiaModalidad").value = "";
  document.getElementById("guiaMotivo").value = "";
  document.getElementById("guiaFechaInicio").value = "";
  document.getElementById("guiaPesoBruto").value = "";
  document.getElementById("guiaDescripcionMotivo").value = "";
  document.getElementById("guiaConductorId").value = "";
  document.getElementById("guiaPlacaVehiculo").value = "";
  document.getElementById("guiaEmpresaTransporte").value = "";
  document.getElementById("guiaEmpresaRuc").value = "";
  document.getElementById("guiaEmpresaDireccion").value = "";
  actualizarModalidadGuia();
}

function construirPayloadGuia() {
  const modalidad = document.getElementById("guiaModalidad").value;
  const motivo = document.getElementById("guiaMotivo").value;
  const fecha = document.getElementById("guiaFechaInicio").value || null;
  const peso = Number(document.getElementById("guiaPesoBruto").value || 0);
  const descripcion = document.getElementById("guiaDescripcionMotivo").value?.trim() || null;
  const conductorId = Number(document.getElementById("guiaConductorId").value || 0) || null;
  const placa = document.getElementById("guiaPlacaVehiculo").value?.trim() || null;
  const empresa = document.getElementById("guiaEmpresaTransporte").value?.trim() || null;
  const ruc = document.getElementById("guiaEmpresaRuc").value?.trim() || null;
  const direccion = document.getElementById("guiaEmpresaDireccion").value?.trim() || null;

  const errors = [];
  if (!modalidad) errors.push("Modalidad es obligatoria");
  if (!motivo) errors.push("Motivo es obligatorio");
  if (!peso || peso <= 0) errors.push("Peso bruto total es obligatorio");
  if (modalidad === "PRIVADA") {
    if (!conductorId) errors.push("Conductor es obligatorio");
    if (!placa) errors.push("Placa es obligatoria");
  }
  if (modalidad === "PUBLICA") {
    if (!empresa) errors.push("Empresa transporte es obligatoria");
    if (!ruc || !/^\d{11}$/.test(ruc)) errors.push("RUC transporte inválido");
    if (!direccion) errors.push("Dirección transporte es obligatoria");
  }
  return {
    errors,
    payload: {
      modalidadTraslado: modalidad || null,
      conductorId,
      placaVehiculo: placa,
      empresaTransporte: empresa,
      empresaTransporteRuc: ruc,
      empresaTransporteDireccion: direccion,
      fechaInicioTraslado: fecha,
      pesoBrutoTotal: peso || null,
      motivoTraslado: motivo || null,
      descripcionMotivo: descripcion
    }
  };
}

async function enviarGuiaDesdeModal() {
  if (!guiaContext?.id) return;
  const { errors, payload } = construirPayloadGuia();
  if (errors.length) {
    toastError(errors[0]);
    return;
  }
  const btn = document.getElementById("guiaGuardarBtn");
  btn?.setAttribute("disabled", "disabled");
  try {
    const url = `/api/comprobante-venta/${guiaContext.id}/guia-remision`;
    const resp = await window.http.post(url, payload);
    const serie = resp.data?.serie || "T001";
    const correlativo = resp.data?.correlativo || "";
    const numero = resp.data?.numero || `${serie}-${String(correlativo).padStart(8, "0")}`;
    toastSuccess(`Guía creada correctamente: ${numero}`);
    guiaModalInstance?.hide();
    activarTab("EMITIDA");
  } catch (e) {
    const msg = e?.response?.data?.message || "No se pudo crear la guía";
    toastError(`No se pudo crear guía: ${msg}`);
  } finally {
    btn?.removeAttribute("disabled");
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
