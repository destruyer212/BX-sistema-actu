document.addEventListener("DOMContentLoaded", () => {
  const form = document.getElementById("notasCreditoFiltros");
  form?.addEventListener("submit", (e) => {
    e.preventDefault();
    cargarNotasCredito();
  });
  document.getElementById("filtroLimpiar")?.addEventListener("click", () => {
    limpiarFiltros();
    cargarNotasCredito();
  });
  cargarNotasCredito();
});

async function cargarNotasCredito() {
  const estado = document.getElementById("notasCreditoEstado");
  const grid = document.getElementById("notasCreditoCardGrid");
  if (!grid) return;
  estado.textContent = "Cargando...";
  grid.innerHTML = '<div class="notas-credito-item-card notas-credito-item-card--empty text-muted text-center">Cargando...</div>';
  try {
    const params = construirFiltros();
    const query = params.toString();
    const url = query ? `/api/notas-credito?${query}` : "/api/notas-credito";
    const resp = await window.http.get(url);
    renderNotas(resp.data || []);
    estado.textContent = "";
  } catch (e) {
    console.error("Error cargando notas de crédito", e?.response || e);
    grid.innerHTML = '<div class="notas-credito-item-card notas-credito-item-card--empty text-danger text-center">No se pudieron cargar las notas</div>';
    estado.textContent = "Error al cargar notas";
  }
}

function construirFiltros() {
  const params = new URLSearchParams();
  const texto = document.getElementById("filtroTexto")?.value?.trim();
  const cliente = document.getElementById("filtroCliente")?.value?.trim();
  const fechaInicio = document.getElementById("filtroFechaInicio")?.value;
  const fechaFin = document.getElementById("filtroFechaFin")?.value;
  const sunatEstado = document.getElementById("filtroSunatEstado")?.value;
  const estadoEnvio = document.getElementById("filtroEstadoEnvio")?.value;
  const motivoCodigo = document.getElementById("filtroMotivoCodigo")?.value;
  if (texto) params.append("texto", texto);
  if (cliente) params.append("cliente", cliente);
  if (fechaInicio) params.append("fechaInicio", fechaInicio);
  if (fechaFin) params.append("fechaFin", fechaFin);
  if (sunatEstado) params.append("sunatEstado", sunatEstado);
  if (estadoEnvio) params.append("estadoEnvio", estadoEnvio);
  if (motivoCodigo) params.append("motivoCodigo", motivoCodigo);
  return params;
}

function limpiarFiltros() {
  document.getElementById("filtroTexto").value = "";
  document.getElementById("filtroCliente").value = "";
  document.getElementById("filtroFechaInicio").value = "";
  document.getElementById("filtroFechaFin").value = "";
  document.getElementById("filtroSunatEstado").value = "";
  document.getElementById("filtroEstadoEnvio").value = "";
  document.getElementById("filtroMotivoCodigo").value = "";
}

function renderNotas(lista) {
  const grid = document.getElementById("notasCreditoCardGrid");
  if (!grid) return;
  if (!lista.length) {
    grid.innerHTML = '<div class="notas-credito-item-card notas-credito-item-card--empty text-muted text-center">Sin notas registradas</div>';
    return;
  }
  grid.innerHTML = lista.map((nota) => {
    const numero = nota.numero || formatearNumero(nota.serie, nota.correlativo);
    const cliente = `${nota.clienteDocumento || "-"} / ${nota.clienteNombre || "-"}`;
    const estadoBadge = renderEstado(nota.estado);
    const sunatBadge = renderSunat(nota.sunatEstado);
    const envioBadge = renderEstadoEnvio(nota);
    const total = formatearMonto(nota.total);
    const motivo = `${nota.motivoCodigo || ""}${nota.motivoDescripcion ? ` - ${nota.motivoDescripcion}` : ""}`;
    const motivoText = motivo || "-";
    const fechaEmision = formatearFecha(nota.fechaEmision);
    const comprobante = nota.comprobanteNumero || "-";
    return `
      <div class="notas-credito-item-card">
        <div class="notas-credito-item-header">
          <div class="notas-credito-item-heading">
            <div class="notas-credito-item-number">${esc(numero || "-")}</div>
            <div class="notas-credito-item-subtitle">${esc(fechaEmision)}</div>
          </div>
          <div class="notas-credito-item-badges">
            ${estadoBadge}
            ${envioBadge}
            ${sunatBadge}
          </div>
        </div>
        <div class="notas-credito-item-meta">
          <div class="notas-credito-meta-row notas-credito-meta-row--full">
            <span class="notas-credito-meta-label">Cliente</span>
            <div class="notas-credito-meta-value" title="${esc(cliente)}">${esc(cliente)}</div>
          </div>
          <div class="notas-credito-meta-row notas-credito-meta-row--full">
            <span class="notas-credito-meta-label">Motivo</span>
            <div class="notas-credito-meta-value" title="${esc(motivoText)}">${esc(motivoText)}</div>
          </div>
          <div class="notas-credito-meta-row">
            <span class="notas-credito-meta-label">Comprobante</span>
            <div class="notas-credito-meta-value">${esc(comprobante)}</div>
          </div>
          <div class="notas-credito-meta-row">
            <span class="notas-credito-meta-label">Subtotal</span>
            <div class="notas-credito-meta-value nota-monto">${formatearMonto(nota.subtotal)}</div>
          </div>
          <div class="notas-credito-meta-row">
            <span class="notas-credito-meta-label">IGV</span>
            <div class="notas-credito-meta-value nota-monto">${formatearMonto(nota.igv)}</div>
          </div>
          <div class="notas-credito-meta-row">
            <span class="notas-credito-meta-label">Total</span>
            <div class="notas-credito-meta-value nota-monto">${total}</div>
          </div>
        </div>
        <div class="notas-credito-item-actions">
          <button class="btn btn-sm btn-outline-secondary notas-credito-action-btn" onclick="verDetalle(${nota.id})">
            Ver detalle
          </button>
          ${nota.estado === "BORRADOR" ? `
            <button class="btn btn-sm btn-outline-danger notas-credito-action-btn" onclick="editarNota(${nota.id})">
              Editar
            </button>
          ` : ""}
        </div>
      </div>
    `;
  }).join("");
}

function verDetalle(id) {
  window.location.href = `/facturacion/notas-credito/nueva?id=${id}&mode=view`;
}

function editarNota(id) {
  window.location.href = `/facturacion/notas-credito/nueva?id=${id}`;
}

function renderEstado(estado) {
  const value = String(estado || "BORRADOR").toUpperCase();
  const clase = value === "EMITIDA" ? "emitida" : (value === "ANULADA" ? "anulada" : "borrador");
  return `<span class="nota-estado ${clase}">${esc(value)}</span>`;
}

function renderEstadoEnvio(nota) {
  const value = resolveEstadoEnvio(nota);
  const clase = value === "ACEPTADA"
    ? "aceptada"
    : (value === "RECHAZADA"
      ? "rechazada"
      : (value === "ENVIADA"
        ? "pendiente"
        : (value === "LISTA_PARA_ENVIAR"
          ? "lista"
          : (value === "ANULADA" ? "anulada" : "borrador"))));
  const label = value.replace(/_/g, " ");
  return `<span class="nota-estado ${clase}">${esc(label)}</span>`;
}

function resolveEstadoEnvio(nota) {
  const estado = String(nota?.estado || "").toUpperCase();
  const sunatEstado = String(nota?.sunatEstado || "").toUpperCase();
  const envio = nota?.fechaEnvioSunat;
  if (estado === "ANULADA") return "ANULADA";
  if (estado === "BORRADOR") return "BORRADOR";
  if (sunatEstado === "ACEPTADA") return "ACEPTADA";
  if (sunatEstado === "RECHAZADA") return "RECHAZADA";
  if (estado === "EMITIDA" && envio && sunatEstado === "PENDIENTE") return "ENVIADA";
  if (estado === "EMITIDA" && !envio) return "LISTA_PARA_ENVIAR";
  return sunatEstado || estado || "BORRADOR";
}

function renderSunat(estado) {
  const value = String(estado || "PENDIENTE").toUpperCase();
  const clase = value === "ACEPTADA" ? "emitida" : (value === "RECHAZADA" ? "anulada" : "borrador");
  return `<span class="nota-estado ${clase}">${esc(value)}</span>`;
}

function formatearNumero(serie, correlativo) {
  if (!serie || !correlativo) return "";
  return `${serie}-${String(correlativo).padStart(8, "0")}`;
}

function formatearFecha(valor) {
  if (window.DateUtils?.formatDateTime) {
    const formatted = window.DateUtils.formatDateTime(valor);
    return formatted || "-";
  }
  if (!valor) return "-";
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
