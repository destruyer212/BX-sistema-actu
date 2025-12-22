const grListState = {
  estado: "REGISTRADA",
  cache: {},
  filtro: ""
};

document.addEventListener("DOMContentLoaded", () => {
  configurarTabs();
  document.getElementById("grBuscarBtn")?.addEventListener("click", aplicarFiltro);
  document.getElementById("grLimpiarBtn")?.addEventListener("click", limpiarFiltro);
  document.getElementById("grBuscarInput")?.addEventListener("input", () => {
    grListState.filtro = getValue("grBuscarInput");
  });
  activarTab("REGISTRADA");
});

function configurarTabs() {
  document.querySelectorAll("[data-estado-tab]").forEach(btn => {
    btn.addEventListener("click", () => activarTab(btn.dataset.estadoTab));
  });
}

function activarTab(estado) {
  grListState.estado = estado;
  document.querySelectorAll("[data-estado-tab]").forEach(btn => {
    btn.classList.toggle("active", btn.dataset.estadoTab === estado);
  });
  cargarGuias(estado);
}

async function cargarGuias(estado) {
  const estadoEl = document.getElementById("grListadoEstado");
  const tbody = document.getElementById("grListadoBody");
  if (!tbody) return;
  if (estadoEl) estadoEl.textContent = `Cargando ${estadoTexto(estado)}...`;
  try {
    const resp = await window.http.get(`/api/guias-remision?estado=${estado}`);
    const datos = Array.isArray(resp.data) ? resp.data : [];
    grListState.cache[estado] = datos;
    renderListado(aplicarFiltroLocal(datos));
    if (estadoEl) estadoEl.textContent = datos.length ? "" : `Sin guías ${estadoTexto(estado)}.`;
  } catch (e) {
    console.error("Error cargando guías", e?.response || e);
    if (estadoEl) {
      estadoEl.textContent = e?.response?.data?.message || "No se pudieron cargar las guías";
    }
    tbody.innerHTML = '<tr><td colspan="9" class="text-center text-danger py-4">Error al cargar</td></tr>';
  }
}

function aplicarFiltro() {
  const estado = grListState.estado;
  const datos = grListState.cache[estado] || [];
  renderListado(aplicarFiltroLocal(datos));
}

function limpiarFiltro() {
  setValue("grBuscarInput", "");
  grListState.filtro = "";
  aplicarFiltro();
}

function aplicarFiltroLocal(lista) {
  const filtro = normalizarTexto(grListState.filtro || getValue("grBuscarInput"));
  if (!filtro) return lista;
  return lista.filter(item => normalizarTexto(textoBusqueda(item)).includes(filtro));
}

function textoBusqueda(item) {
  return [
    item.numeroDisplay || item.numero,
    item.clienteNombre,
    item.clienteDocumento,
    item.fechaInicioTraslado,
    item.motivoTraslado,
    item.modalidadTraslado,
    item.origenDescripcion,
    item.origenNumero,
    item.origenTipo
  ].filter(Boolean).join(" ");
}

function renderListado(lista) {
  const tbody = document.getElementById("grListadoBody");
  if (!tbody) return;
  if (!lista.length) {
    tbody.innerHTML = '<tr><td colspan="9" class="text-center text-muted py-4">Sin resultados</td></tr>';
    return;
  }
  tbody.innerHTML = lista.map(item => {
    const numero = item.numeroDisplay || item.numero || "Pendiente";
    const estado = item.estado || "";
    const badgeClass = estado === "ANULADA" ? "text-bg-secondary"
      : estado === "EMITIDA" ? "text-bg-success"
      : "text-bg-warning";
    const acciones = construirAcciones(item);
    const origen = [item.origenDescripcion, item.origenNumero].filter(Boolean).join(" ");
    return `
      <tr>
        <td>${esc(numero)}</td>
        <td>${esc(item.clienteNombre || "-")}</td>
        <td>${esc(item.clienteDocumento || "-")}</td>
        <td>${esc(formatearFecha(item.fechaInicioTraslado))}</td>
        <td>${esc(item.motivoTraslado || "-")}</td>
        <td>${esc(item.modalidadTraslado || "-")}</td>
        <td>${esc(origen || "-")}</td>
        <td><span class="badge ${badgeClass}">${esc(estado || "-")}</span></td>
        <td class="text-center">${acciones}</td>
      </tr>
    `;
  }).join("");
}

function construirAcciones(item) {
  const estado = item.estado;
  if (estado === "REGISTRADA") {
    return `
      <button class="btn btn-sm btn-outline-primary me-1" onclick="editarGuia(${item.id})" title="Editar">
        <i class="bi bi-pencil"></i>
      </button>
      <button class="btn btn-sm btn-outline-success me-1" onclick="emitirGuia(${item.id})" title="Emitir">
        <i class="bi bi-check2-circle"></i>
      </button>
      <button class="btn btn-sm btn-outline-danger" onclick="anularGuia(${item.id})" title="Anular">
        <i class="bi bi-x-circle"></i>
      </button>
    `;
  }
  if (estado === "EMITIDA") {
    return `
      <button class="btn btn-sm btn-outline-secondary me-1" onclick="verGuia(${item.id})" title="Ver">
        <i class="bi bi-eye"></i>
      </button>
      <button class="btn btn-sm btn-outline-danger me-1" onclick="anularGuia(${item.id})" title="Anular">
        <i class="bi bi-x-circle"></i>
      </button>
      <button class="btn btn-sm btn-outline-info" onclick="imprimirGuia(${item.id})" title="Imprimir">
        <i class="bi bi-printer"></i>
      </button>
    `;
  }
  return `
    <button class="btn btn-sm btn-outline-secondary" onclick="verGuia(${item.id})" title="Ver">
      <i class="bi bi-eye"></i>
    </button>
  `;
}

function editarGuia(id) {
  window.location.href = `/guia-remision/nueva?id=${id}`;
}

function verGuia(id) {
  window.location.href = `/guia-remision/nueva?id=${id}`;
}

async function emitirGuia(id) {
  const ok = await uiConfirm({
    title: "Emitir guía",
    message: "¿Emitir esta guía de remisión?",
    confirmText: "Emitir",
    cancelText: "Cancelar",
    variant: "warning"
  });
  if (!ok) return;
  try {
    await window.http.post(`/api/guias-remision/${id}/emitir`);
    toastSuccess("Guía emitida correctamente");
    cargarGuias(grListState.estado);
  } catch (e) {
    console.error("Error emitiendo guía", e?.response || e);
    toastError(e?.response?.data?.message || "No se pudo emitir la guía");
  }
}

async function anularGuia(id) {
  const ok = await uiConfirm({
    title: "Anular guía",
    message: "¿Anular esta guía de remisión?",
    confirmText: "Anular",
    cancelText: "Cancelar",
    variant: "danger"
  });
  if (!ok) return;
  try {
    await window.http.post(`/api/guias-remision/${id}/anular`);
    toastSuccess("Guía anulada correctamente");
    cargarGuias(grListState.estado);
  } catch (e) {
    console.error("Error anulando guía", e?.response || e);
    toastError(e?.response?.data?.message || "No se pudo anular la guía");
  }
}

function imprimirGuia(id) {
  toastError("Impresión no disponible por ahora.");
}

function estadoTexto(estado) {
  if (estado === "REGISTRADA") return "pendientes";
  if (estado === "EMITIDA") return "aprobadas";
  if (estado === "ANULADA") return "anuladas";
  return "guías";
}

function formatearFecha(valor) {
  if (!valor) return "-";
  if (typeof valor === "string" && /^\d{4}-\d{2}-\d{2}$/.test(valor)) {
    return valor;
  }
  try {
    const d = new Date(valor);
    if (Number.isNaN(d.getTime())) return valor;
    return d.toISOString().slice(0, 10);
  } catch {
    return valor;
  }
}

function normalizarTexto(texto) {
  return String(texto || "")
    .toLowerCase()
    .normalize("NFD")
    .replace(/[\u0300-\u036f]/g, "")
    .trim();
}

function getValue(id) {
  const el = document.getElementById(id);
  return el ? String(el.value || "") : "";
}

function setValue(id, value) {
  const el = document.getElementById(id);
  if (!el) return;
  el.value = value == null ? "" : value;
}

function esc(texto) {
  if (texto == null) return "";
  return String(texto)
    .replace(/&/g, "&amp;")
    .replace(/</g, "&lt;")
    .replace(/>/g, "&gt;")
    .replace(/\"/g, "&quot;")
    .replace(/'/g, "&#039;");
}

function uiConfirm(options) {
  if (window.UIFeedback?.confirm) {
    return window.UIFeedback.confirm(options);
  }
  return Promise.resolve(window.confirm(options?.message || "¿Confirmar accion?"));
}

function toastSuccess(msg) {
  if (window.UIFeedback?.toastSuccess) {
    window.UIFeedback.toastSuccess(msg);
    return;
  }
  if (typeof window.showToast === "function") {
    window.showToast(msg, 3500, "success");
  }
}

function toastError(msg) {
  if (window.UIFeedback?.toastError) {
    window.UIFeedback.toastError(msg);
    return;
  }
  if (typeof window.showToast === "function") {
    window.showToast(msg, 5500, "danger");
  }
}
