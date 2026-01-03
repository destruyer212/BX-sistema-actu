document.addEventListener("DOMContentLoaded", () => {
  const form = document.getElementById("notasDebitoFiltros");
  form?.addEventListener("submit", (e) => {
    e.preventDefault();
    cargarNotasDebito();
  });
  document.getElementById("filtroLimpiar")?.addEventListener("click", () => {
    limpiarFiltros();
    cargarNotasDebito();
  });
  cargarNotasDebito();
});

async function cargarNotasDebito() {
  const estado = document.getElementById("notasDebitoEstado");
  const tbody = document.getElementById("notasDebitoBody");
  if (!tbody) return;
  estado.textContent = "Cargando...";
  try {
    const params = construirFiltros();
    const query = params.toString();
    const url = query ? `/api/notas-debito?${query}` : "/api/notas-debito";
    const resp = await window.http.get(url);
    renderNotas(resp.data || []);
    estado.textContent = "";
  } catch (e) {
    console.error("Error cargando notas de débito", e?.response || e);
    tbody.innerHTML = '<tr><td colspan="10" class="text-center text-danger py-4">No se pudieron cargar las notas</td></tr>';
    estado.textContent = "Error al cargar notas";
  }
}

function construirFiltros() {
  const params = new URLSearchParams();
  const texto = document.getElementById("filtroTexto")?.value?.trim();
  const cliente = document.getElementById("filtroCliente")?.value?.trim();
  const fechaInicio = document.getElementById("filtroFechaInicio")?.value;
  const fechaFin = document.getElementById("filtroFechaFin")?.value;
  const motivoCodigo = document.getElementById("filtroMotivoCodigo")?.value;
  if (texto) params.append("texto", texto);
  if (cliente) params.append("cliente", cliente);
  if (fechaInicio) params.append("fechaInicio", fechaInicio);
  if (fechaFin) params.append("fechaFin", fechaFin);
  if (motivoCodigo) params.append("motivoCodigo", motivoCodigo);
  return params;
}

function limpiarFiltros() {
  document.getElementById("filtroTexto").value = "";
  document.getElementById("filtroCliente").value = "";
  document.getElementById("filtroFechaInicio").value = "";
  document.getElementById("filtroFechaFin").value = "";
  document.getElementById("filtroMotivoCodigo").value = "";
}

function renderNotas(lista) {
  const tbody = document.getElementById("notasDebitoBody");
  if (!tbody) return;
  if (!lista.length) {
    tbody.innerHTML = '<tr><td colspan="10" class="text-center text-muted py-4">Sin notas registradas</td></tr>';
    return;
  }
  tbody.innerHTML = lista.map((nota) => {
    const numero = nota.numero || formatearNumero(nota.serie, nota.correlativo);
    const cliente = `${nota.clienteDocumento || "-"} / ${nota.clienteNombre || "-"}`;
    const estadoBadge = renderEstado(nota.estado);
    const total = formatearMonto(nota.total);
    const motivo = `${nota.motivoCodigo || ""}${nota.motivoDescripcion ? ` - ${nota.motivoDescripcion}` : ""}`;
    return `
      <tr>
        <td>${esc(numero || "-")}</td>
        <td>${formatearFecha(nota.fechaEmision)}</td>
        <td>${esc(cliente)}</td>
        <td>${esc(nota.comprobanteNumero || "-")}</td>
        <td>${esc(motivo || "-")}</td>
        <td class="text-end nota-monto">${formatearMonto(nota.subtotal)}</td>
        <td class="text-end nota-monto">${formatearMonto(nota.igv)}</td>
        <td class="text-end nota-monto">${total}</td>
        <td>${estadoBadge}</td>
        <td class="text-nowrap">
          <button class="btn btn-sm btn-outline-secondary me-1" onclick="verDetalle(${nota.id})">
            Ver detalle
          </button>
          ${nota.estado === "BORRADOR" ? `
            <button class="btn btn-sm btn-outline-primary" onclick="editarNota(${nota.id})">
              Editar
            </button>
          ` : ""}
        </td>
      </tr>
    `;
  }).join("");
}

function verDetalle(id) {
  window.location.href = `/facturacion/notas-debito/nueva?id=${id}&mode=view`;
}

function editarNota(id) {
  window.location.href = `/facturacion/notas-debito/nueva?id=${id}`;
}

function renderEstado(estado) {
  const value = String(estado || "BORRADOR").toUpperCase();
  const clase = value === "EMITIDA" ? "emitida" : (value === "ANULADA" ? "anulada" : "borrador");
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

function truncarTexto(texto, max) {
  const raw = texto == null ? "" : String(texto);
  if (!raw) return { short: "-", full: "" };
  const trimmed = raw.trim();
  if (trimmed.length <= max) return { short: trimmed, full: trimmed };
  return { short: `${trimmed.slice(0, max)}...`, full: trimmed };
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
