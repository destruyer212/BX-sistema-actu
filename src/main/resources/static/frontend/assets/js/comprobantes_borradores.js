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
    renderBorradores(datos, estado);
    estadoEl.textContent = datos.length ? "" : `Sin comprobantes ${estadoTexto(estado)}.`;
  } catch (e) {
    console.error("Error cargando comprobantes", e?.response || e);
    estadoEl.textContent = e?.response?.data?.message || "No se pudieron cargar los comprobantes";
    tbody.innerHTML = '<tr><td colspan="12" class="text-center text-danger py-4">Error al cargar</td></tr>';
  }
}

function renderBorradores(lista, estadoActual) {
  const tbody = document.getElementById("cvBorradoresBody");
  if (!tbody) return;
  if (!lista.length) {
    tbody.innerHTML = '<tr><td colspan="12" class="text-center text-muted py-4">Sin comprobantes</td></tr>';
    return;
  }
  tbody.innerHTML = lista.map(item => {
    const fecha = formatearFecha(item.fechaEmisionReal || item.fechaEmision || item.fechaBorrador || item.fechaAnulacion);
    const venc = formatearFecha(item.fechaVencimiento);
    const numero = item.numero || construirNumero(item.serie, item.correlativo) || "—";
    const formaTipo = `${item.formaPago || "-"} / ${item.tipoPago || "-"}`;
    const acciones = construirAcciones(item, estadoActual);
    return `
      <tr>
        <td>${esc(item.tipo) || "-"}</td>
        <td>${esc(numero)}</td>
        <td>${fecha}</td>
        <td>${esc(item.clienteNombre) || "-"}</td>
        <td>${esc(item.vendedorNombre) || "–"}</td>
        <td>${esc(formaTipo)}</td>
        <td>${venc}</td>
        <td class="text-center">${item.cuotas ?? "-"}</td>
        <td class="text-end">${formatearMoneda(item.total)}</td>
        <td>${estadoLabel(item.estado)}</td>
        <td>${esc(item.notaPedidoNumero) || "-"}</td>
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
    return `
      <button class="btn btn-sm btn-outline-secondary me-1" onclick="cvVer(${item.id})" title="Ver">
        <i class="bi bi-eye"></i>
      </button>
      <button class="btn btn-sm btn-outline-danger me-1" onclick="cvCancelar(${item.id})" title="Cancelar">
        <i class="bi bi-x-circle"></i>
      </button>
      ${imprimir}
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
  if (!serie || !correlativo) return "";
  return `${serie}-${String(correlativo).padStart(8, "0")}`;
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
