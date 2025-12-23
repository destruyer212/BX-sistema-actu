const API_MOVIMIENTOS = "/api/movimientos";
let comprobantesModal;
let movSeleccionadoId = null;
let movimientos = [];
let cliente = null;
const comprobantesCache = new Map(); // id -> lista de urls
let comprobantesActuales = [];

document.addEventListener("DOMContentLoaded", async () => {
  comprobantesModal = new bootstrap.Modal(document.getElementById("compComprobantesModal"));
  const btnImprimir = document.getElementById("compBtnImprimir");
  btnImprimir?.addEventListener("click", () => imprimirComprobantes(comprobantesActuales));
  await prepararCliente();
  inicializarFiltros();
  await cargarMovimientos();
});

async function prepararCliente() {
  try {
    await (window.httpReady || Promise.resolve());
  } catch (e) {
    // ignorar, se usará axios directo
  }
  cliente = window.http || window.axios || axios;
}

function inicializarFiltros() {
  const filtroTexto = document.getElementById("compFiltroTexto");
  const filtroEstado = document.getElementById("compFiltroEstado");
  const fechaInicio = document.getElementById("compFechaInicio");
  const fechaFin = document.getElementById("compFechaFin");
  const btnLimpiar = document.getElementById("compBtnLimpiar");

  filtroTexto?.addEventListener("input", renderTabla);
  filtroEstado?.addEventListener("change", renderTabla);
  fechaInicio?.addEventListener("change", renderTabla);
  fechaFin?.addEventListener("change", renderTabla);
  btnLimpiar?.addEventListener("click", () => {
    if (filtroTexto) filtroTexto.value = "";
    if (filtroEstado) filtroEstado.value = "todos";
    if (fechaInicio) fechaInicio.value = "";
    if (fechaFin) fechaFin.value = "";
    renderTabla();
  });
}

async function cargarMovimientos() {
  const tbody = document.getElementById("compTableBody");
  if (tbody) {
    tbody.innerHTML = '<tr><td colspan="11" class="text-center text-muted py-4">Cargando comprobantes...</td></tr>';
  }
  try {
    const [aprobados, cancelados] = await Promise.all([
      cliente.get(API_MOVIMIENTOS, { params: { estado: "APROBADO" } }),
      cliente.get(API_MOVIMIENTOS, { params: { estado: "CANCELADO" } }),
    ]);
    movimientos = [
      ...normalizaRespuesta(aprobados),
      ...normalizaRespuesta(cancelados),
    ];
    renderTabla();
  } catch (err) {
    if (tbody) {
      tbody.innerHTML = '<tr><td colspan="11" class="text-center text-danger py-4">No se pudieron cargar los comprobantes.</td></tr>';
    }
  }
}

function normalizaRespuesta(resp) {
  if (!resp) return [];
  if (Array.isArray(resp.data)) return resp.data;
  if (Array.isArray(resp.data?.content)) return resp.data.content;
  return [];
}

function renderTabla() {
  const tbody = document.getElementById("compTableBody");
  if (!tbody) return;
  const filtroTexto = (document.getElementById("compFiltroTexto")?.value || "").toLowerCase().trim();
  const filtroEstado = document.getElementById("compFiltroEstado")?.value || "todos";
  const fechaInicio = document.getElementById("compFechaInicio")?.value || "";
  const fechaFin = document.getElementById("compFechaFin")?.value || "";

  const lista = movimientos.filter((mov) => {
    const estadoOk = filtroEstado === "todos" ? true : normalize(mov.estado) === normalize(filtroEstado);
    const texto = [
      mov.producto,
      mov.proveedorNombre,
      mov.creadoPor,
      mov.aprobadoPor,
      mov.codigoInventario,
    ].map(v => (v || "").toString().toLowerCase()).join(" ");
    const textoOk = !filtroTexto || texto.includes(filtroTexto);
    const fecha = mov.fechaMovimiento || mov.fechaCreacion;
    const fechaVal = fecha ? new Date(fecha) : null;
    let fechaOk = true;
    if (fechaInicio) {
      const ini = new Date(fechaInicio);
      fechaOk = fechaOk && fechaVal && fechaVal >= ini;
    }
    if (fechaFin) {
      const fin = new Date(fechaFin);
      fin.setHours(23, 59, 59, 999);
      fechaOk = fechaOk && fechaVal && fechaVal <= fin;
    }
    return estadoOk && textoOk && fechaOk;
  });

  if (!lista.length) {
    tbody.innerHTML = '<tr><td colspan="11" class="text-center text-muted py-4">Sin comprobantes para los filtros.</td></tr>';
    return;
  }

  tbody.innerHTML = lista.map(mov => renderFila(mov)).join("");
  tbody.querySelectorAll("[data-action='comprobantes']").forEach(btn => {
    btn.addEventListener("click", () => abrirModalComprobantes(btn.dataset.id));
  });
}

function renderFila(mov) {
  const estadoBadge = renderEstadoBadge(mov.estado);
  const fechas = `
    <div class="small text-muted">Creación: ${fmtFecha(mov.fechaMovimiento || mov.fechaCreacion)}</div>
    <div class="small text-muted">Aprob./Canc.: ${fmtFecha(mov.fechaAprobacion || mov.fechaCancelacion)}</div>
  `;
  const proveedor = mov.proveedorNombre || "-";
  const producto = mov.producto || "-";
  const cantidad = mov.cantidad != null ? mov.cantidad.toLocaleString("es-PE") : "-";
  const precioCompra = mov.costoUnitario != null ? Number(mov.costoUnitario).toLocaleString("es-PE", { minimumFractionDigits: 2, maximumFractionDigits: 2 }) : "-";
  const motivo = mov.motivoCancelacion || mov.motivoAprobacion || mov.motivo || mov.detalle || "-";
  const creadoPor = mov.creadoPor || "-";
  const aprobadoPor = mov.aprobadoPor || mov.canceladoPor || "-";

  const acciones = esMovimientoCompra(mov)
    ? `
        <button class="btn btn-sm btn-outline-secondary" data-action="comprobantes" data-id="${mov.id}">
          <i class="bi bi-card-image"></i> Ver
        </button>
      `
    : "";

  return `
    <tr>
      <td>
        <div class="fw-semibold">${esc(producto)}</div>
        <div class="small text-muted">${esc(mov.codigoInventario || "-")}</div>
      </td>
      <td>${esc(proveedor)}</td>
      <td class="text-end">${cantidad}</td>
      <td class="text-end">${precioCompra}</td>
      <td>${estadoBadge}</td>
      <td>${esc(motivo)}</td>
      <td>${esc(creadoPor)}</td>
      <td>${esc(aprobadoPor)}</td>
      <td>${fechas}</td>
      <td>${acciones}</td>
    </tr>
  `;
}

function renderEstadoBadge(estado) {
  const val = normalize(estado);
  if (val === "aprobado") return '<span class="badge bg-success">Aprobado</span>';
  if (val === "cancelado") return '<span class="badge bg-danger">Cancelado</span>';
  return `<span class="badge bg-secondary">${esc(estado || "-")}</span>`;
}

function esMovimientoCompra(mov) {
  if (!mov) return false;
  const tipoId = mov.tipoMovimientoId ?? mov.tipoMovimiento?.id;
  if (String(tipoId || "") === "1") return true;
  const nombre = mov.tipoMovimiento?.nombre || mov.tipoMovimiento || mov.tipo || "";
  const upper = (nombre || "").toString().trim().toUpperCase();
  return upper === "COMPRA" || upper === "ENTRADA";
}

function abrirModalComprobantes(id) {
  movSeleccionadoId = id;
  comprobantesModal.show();
  const loader = document.getElementById("compModalLoader");
  const gallery = document.getElementById("compModalGallery");
  const empty = document.getElementById("compModalEmpty");
  const btnImprimir = document.getElementById("compBtnImprimir");
  comprobantesActuales = [];
  if (btnImprimir) btnImprimir.disabled = true;
  if (loader) loader.classList.remove("d-none");
  if (gallery) gallery.innerHTML = "";
  if (empty) empty.classList.add("d-none");

  // Usa cache si ya se cargó antes
  if (comprobantesCache.has(id)) {
    const lista = comprobantesCache.get(id);
    comprobantesActuales = Array.isArray(lista) ? lista : [];
    renderGaleriaComprobantes(comprobantesActuales);
    if (loader) loader.classList.add("d-none");
    return;
  }

  cliente.get(`${API_MOVIMIENTOS}/${id}/comprobantes`)
    .then(r => {
      const lista = Array.isArray(r?.data) ? r.data : [];
      comprobantesCache.set(id, lista);
      comprobantesActuales = lista;
      renderGaleriaComprobantes(lista);
      if (!lista.length && empty) empty.classList.remove("d-none");
    })
    .catch(() => {
      if (empty) {
        empty.textContent = "No se pudieron cargar los comprobantes.";
        empty.classList.remove("d-none");
      }
    })
    .finally(() => {
      if (loader) loader.classList.add("d-none");
    });
}

function normalize(value) {
  return (value || "").toString().trim().toLowerCase();
}

function esc(value) {
  const str = value == null ? "" : String(value);
  return str
    .replace(/&/g, "&amp;")
    .replace(/</g, "&lt;")
    .replace(/>/g, "&gt;")
    .replace(/"/g, "&quot;")
    .replace(/'/g, "&#39;");
}

function fmtFecha(value) {
  if (!value) return "-";
  const date = new Date(value);
  if (Number.isNaN(date.getTime())) return value;
  return date.toLocaleDateString("es-PE") + " " + date.toLocaleTimeString("es-PE", { hour: "2-digit", minute: "2-digit" });
}

function renderGaleriaComprobantes(lista) {
  const gallery = document.getElementById("compModalGallery");
  const empty = document.getElementById("compModalEmpty");
  const btnImprimir = document.getElementById("compBtnImprimir");
  if (!gallery) return;
  gallery.innerHTML = (lista || []).map(url => `
    <div class="ratio ratio-4x3 mb-2">
      <img src="${esc(url)}" alt="Comprobante" class="img-fluid rounded" loading="lazy">
    </div>
    <div class="d-flex justify-content-between align-items-center gap-2">
      <small class="text-muted text-truncate">${esc(url)}</small>
      <div class="d-flex gap-2">
        <a href="${esc(url)}" target="_blank" class="small text-primary">Abrir</a>
      </div>
    </div>
  `).join("");
  if (btnImprimir) {
    btnImprimir.disabled = !(lista && lista.length);
  }
  if (empty) {
    empty.classList.toggle("d-none", !!(lista && lista.length));
  }
}

function imprimirComprobantes(lista) {
  if (!Array.isArray(lista) || !lista.length) return;
  const win = window.open("", "_blank");
  if (!win) return;
  const paginas = lista.map(url => {
    const safeUrl = esc(url);
    return `
      <div class="comprobante-page">
        <img src="${safeUrl}" alt="Comprobante" class="comprobante-img">
      </div>
    `;
  }).join("");
  win.document.write(`
    <html>
      <head>
        <title>Imprimir comprobantes</title>
        <style>
          body { margin: 0; background: #f8f9fa; }
          .comprobante-page {
            min-height: 100vh;
            display: flex;
            align-items: center;
            justify-content: center;
            padding: 12px;
            box-sizing: border-box;
          }
          .comprobante-img {
            max-width: 100%;
            max-height: 95vh;
            object-fit: contain;
          }
          @media print {
            .comprobante-page { break-after: page; page-break-after: always; }
            .comprobante-page:last-child { break-after: auto; page-break-after: auto; }
          }
        </style>
      </head>
      <body>
        ${paginas}
        <script>
          window.onload = function() {
            window.focus();
            window.print();
          };
        </script>
      </body>
    </html>
  `);
  win.document.close();
}
