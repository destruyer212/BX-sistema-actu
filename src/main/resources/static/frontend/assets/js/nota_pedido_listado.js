document.addEventListener("DOMContentLoaded", () => {
  cargarListado();
});

async function cargarListado() {
  const estadoTxt = document.getElementById("npnListadoEstado");
  const tbody = document.getElementById("npnListadoBody");
  if (!tbody) {
    console.error("npListadoBody no existe");
    return;
  }
  if (estadoTxt) {
    estadoTxt.textContent = "Cargando...";
    estadoTxt.classList.remove("d-none");
  }
  try {
    const resp = await window.http.get("/api/nota-pedido", { params: {} });
    console.log("GET /api/nota-pedido resp:", resp);
    console.log("resp.data:", resp.data);
    const data = Array.isArray(resp.data)
      ? resp.data
      : (Array.isArray(resp.data?.data) ? resp.data.data : (Array.isArray(resp.data?.content) ? resp.data.content : []));
    renderListado(data);
    if (estadoTxt) {
      estadoTxt.textContent = "";
      estadoTxt.classList.add("d-none");
    }
  } catch (e) {
    console.error("Error cargando notas", e?.response || e);
    tbody.innerHTML = '<tr><td colspan="7" class="text-center text-danger py-3">No se pudieron cargar las notas</td></tr>';
    if (estadoTxt) {
      estadoTxt.textContent = "Error al cargar notas";
      estadoTxt.classList.remove("d-none");
    }
    const msg = e?.response?.data?.message || e.message || "No se pudieron cargar las notas";
    toast(msg);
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
    const hasComp = Boolean(n.tieneComprobante);
    const acciones = [];
    acciones.push(`<button class="btn btn-sm btn-outline-primary me-1" title="Editar" aria-label="Editar" onclick="editarNota(${n.id})"><i class="bi bi-pencil"></i></button>`);
    if (esPendiente) {
      acciones.push(`<button class="btn btn-sm btn-success me-1" onclick="aprobarNota(${n.id})"><i class="bi bi-check2"></i></button>`);
    }
    if (esConfirmada && !hasComp) {
      acciones.push(`<button class="btn btn-sm btn-warning me-1" onclick="emitir(${n.id}, 'FACTURA')">Factura</button>`);
      acciones.push(`<button class="btn btn-sm btn-info text-white" onclick="emitir(${n.id}, 'BOLETA')">Boleta</button>`);
    }
    const vendedor = n.vendedorNombre || "–";
    return `
      <tr>
        <td>${esc(n.numero || "")}</td>
        <td>${n.fechaCreacion ? formatearFecha(n.fechaCreacion) : "-"}</td>
        <td>${esc(n.clienteNombre || "")}</td>
        <td>${esc(vendedor)}</td>
        <td>${esc(estado)}</td>
        <td class="text-end">S/ ${(n.total ?? 0).toFixed ? n.total.toFixed(2) : Number(n.total || 0).toFixed(2)}</td>
        <td class="text-center">${acciones.join("")}</td>
      </tr>
    `;
  }).join("");
  tbody.innerHTML = rows;
}

function formatearFecha(f) {
  try {
    const d = new Date(f);
    if (Number.isNaN(d.getTime())) return "-";
    return d.toISOString().substring(0, 10) + " " + d.toISOString().substring(11, 19);
  } catch {
    return "-";
  }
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

function toast(msg) {
  if (typeof window.showToast === "function") {
    window.showToast(msg, 3500);
  } else {
    alert(msg);
  }
}

function editarNota(id) {
  window.location.href = `/nota-pedido/nuevo?id=${id}`;
}

async function aprobarNota(id) {
  const ok = window.confirm("¿Aprobar esta Nota de Pedido?");
  if (!ok) return;
  try {
    await window.http.post(`/api/nota-pedido/${id}/aprobar`);
    toast("Nota aprobada");
    cargarListado();
  } catch (e) {
    console.error("Error aprobando nota", e?.response?.data || e);
    const msg = e?.response?.data?.message || "No se pudo aprobar la nota";
    toast(msg);
  }
}

async function emitir(id, tipo) {
  const ok = window.confirm(`¿Emitir ${tipo} para esta Nota?`);
  if (!ok) return;
  try {
    const resp = await window.http.post(`/api/nota-pedido/${id}/emitir-comprobante`, { tipo });
    const numero = resp.data?.numero || `${resp.data?.serie || ""}-${String(resp.data?.correlativo || "").padStart(8, "0")}`;
    toast(`Emitido: ${numero}`);
    cargarListado();
  } catch (e) {
    console.error("Error emitiendo comprobante", e?.response?.data || e);
    const msg = e?.response?.data?.message || "No se pudo emitir el comprobante";
    toast(msg);
  }
}
