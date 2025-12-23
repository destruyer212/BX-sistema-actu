const INVENTARIO_ENDPOINT = "/api/inventario/pendiente";
const INVENTARIO_APROBAR_ENDPOINT = "/api/inventario/aprobar";

const inventarioState = {
  productos: [],
  almacenes: [],
  metadata: {},
  selectedAlmacenId: null,
  edits: new Map(),
};

document.addEventListener("DOMContentLoaded", () => {
  document.getElementById("inventarioSearch")?.addEventListener("input", renderTabla);
  document.getElementById("inventarioAlmacenSelect")?.addEventListener("change", (event) => {
    inventarioState.selectedAlmacenId = event.target.value ? Number(event.target.value) : null;
    renderTabla();
  });
  document.getElementById("guardarPendientesBtn")?.addEventListener("click", guardarPendientes);
  document.getElementById("aprobarPendientesBtn")?.addEventListener("click", aprobarPendientes);
  cargarInventario();
});

async function cargarInventario() {
  const tbody = document.getElementById("inventarioBody");
  if (tbody) {
    tbody.innerHTML = '<tr><td colspan="6" class="text-center text-muted">Cargando inventario...</td></tr>';
  }
  try {
    const data = await fetchJson(INVENTARIO_ENDPOINT);
    inventarioState.productos = Array.isArray(data.productos) ? data.productos : [];
    inventarioState.almacenes = Array.isArray(data.almacenesActivos) ? data.almacenesActivos : [];
    inventarioState.metadata = data.metadata || {};
    if (!inventarioState.selectedAlmacenId && inventarioState.almacenes.length) {
      inventarioState.selectedAlmacenId = inventarioState.almacenes[0].id;
    }
    renderAlmacenesSelect();
    renderVentanaInfo();
    renderWarning();
    renderTabla();
  } catch (error) {
    showError(error, "No se pudo cargar inventario");
    if (tbody) {
      tbody.innerHTML = '<tr><td colspan="6" class="text-center text-danger">Error cargando inventario</td></tr>';
    }
  }
}

function renderAlmacenesSelect() {
  const select = document.getElementById("inventarioAlmacenSelect");
  if (!select) return;
  if (!inventarioState.almacenes.length) {
    select.innerHTML = '<option value="">Sin almacenes</option>';
    select.disabled = true;
    return;
  }
  select.disabled = false;
  select.innerHTML = inventarioState.almacenes
    .map((alm) => `<option value="${escAttr(alm.id)}">${escapeHtml(alm.nombre || "-")}</option>`)
    .join("");
  if (inventarioState.selectedAlmacenId) {
    select.value = String(inventarioState.selectedAlmacenId);
  }
}

function renderVentanaInfo() {
  const el = document.getElementById("inventarioVentanaInfo");
  if (!el) return;
  const dias = Number(inventarioState.metadata.diasHabilesVentana || 0);
  el.textContent = dias > 0 ? `Ventana: ${dias} dias habiles` : "Ventana: -";
}

function renderWarning() {
  const el = document.getElementById("inventarioWarning");
  if (!el) return;
  const fuera = Number(inventarioState.metadata.pendientesFueraVentana || 0);
  if (fuera > 0) {
    el.textContent = `Hay ${fuera} inventarios fuera de la ventana de aprobacion.`;
    el.classList.remove("d-none");
  } else {
    el.classList.add("d-none");
  }
}

function renderTabla() {
  const tbody = document.getElementById("inventarioBody");
  if (!tbody) return;

  const almacenId = inventarioState.selectedAlmacenId;
  if (!almacenId) {
    tbody.innerHTML = '<tr><td colspan="6" class="text-center text-muted">Selecciona un almacen</td></tr>';
    return;
  }

  const search = normalize(document.getElementById("inventarioSearch")?.value);
  const productos = inventarioState.productos.filter((p) => {
    if (!search) return true;
    const codigo = normalize(p.codigo);
    const nombre = normalize(p.nombre);
    return codigo.includes(search) || nombre.includes(search);
  });

  if (!productos.length) {
    tbody.innerHTML = '<tr><td colspan="6" class="text-center text-muted">Sin productos</td></tr>';
    return;
  }

  tbody.innerHTML = productos
    .map((producto) => {
      const stockActual = obtenerStock(producto, almacenId);
      const key = buildEditKey(producto.productoId, almacenId);
      const edit = inventarioState.edits.get(key) || {};
      const nuevoStock = edit.nuevoStock != null && edit.nuevoStock !== "" ? edit.nuevoStock : "";
      const confirmado = !!edit.confirmado;
      const estado = edit.estado || "";
      const estadoLabel = formatEstado(estado);
      const estadoClass = estadoToClass(estado);
      const rowClass = confirmado ? "inventario-row-disabled" : "";
      return `
        <tr class="${rowClass}">
          <td>${escapeHtml(producto.codigo || "-")}</td>
          <td>${escapeHtml(producto.nombre || "-")}</td>
          <td class="text-end">${formatNumber(stockActual)}</td>
          <td>
            <input type="number" min="0" class="form-control form-control-sm" value="${escAttr(nuevoStock)}"
              data-producto-id="${escAttr(producto.productoId)}" data-almacen-id="${escAttr(almacenId)}"
              ${confirmado ? "disabled" : ""}>
          </td>
          <td class="text-center">
            <input type="checkbox" class="form-check-input" data-confirmar-id="${escAttr(producto.productoId)}"
              data-almacen-id="${escAttr(almacenId)}" ${confirmado ? "checked" : ""}>
          </td>
          <td><span class="inventario-status ${estadoClass}">${estadoLabel}</span></td>
        </tr>`;
    })
    .join("");

  tbody.querySelectorAll("input[data-producto-id]").forEach((input) => {
    input.addEventListener("input", onNuevoStockChange);
  });
  tbody.querySelectorAll("input[data-confirmar-id]").forEach((checkbox) => {
    checkbox.addEventListener("change", onConfirmarChange);
  });
}

function obtenerStock(producto, almacenId) {
  const stocks = Array.isArray(producto.stocks) ? producto.stocks : [];
  const match = stocks.find((s) => Number(s.almacenId) === Number(almacenId));
  return match && match.stock != null ? Number(match.stock) : 0;
}

function onNuevoStockChange(event) {
  const input = event.target;
  const productoId = Number(input.dataset.productoId);
  const almacenId = Number(input.dataset.almacenId);
  const value = input.value === "" ? "" : Number(input.value);
  const key = buildEditKey(productoId, almacenId);
  const prev = inventarioState.edits.get(key) || {};
  inventarioState.edits.set(key, {
    ...prev,
    nuevoStock: value,
    estado: "EDITADO",
  });
  renderTabla();
}

function onConfirmarChange(event) {
  const checkbox = event.target;
  const productoId = Number(checkbox.dataset.confirmarId);
  const almacenId = Number(checkbox.dataset.almacenId);
  const key = buildEditKey(productoId, almacenId);
  const prev = inventarioState.edits.get(key) || {};
  inventarioState.edits.set(key, {
    ...prev,
    confirmado: checkbox.checked,
  });
  renderTabla();
}

async function guardarPendientes() {
  const almacenId = inventarioState.selectedAlmacenId;
  if (!almacenId) {
    showToast("Selecciona un almacen", "warning");
    return;
  }
  const items = [];
  inventarioState.edits.forEach((edit, key) => {
    if (!edit || !edit.confirmado) return;
    const [productoIdStr, almacenIdStr] = key.split(":");
    const editAlmacenId = Number(almacenIdStr);
    if (editAlmacenId !== Number(almacenId)) return;
    if (edit.nuevoStock === "" || edit.nuevoStock == null || Number.isNaN(Number(edit.nuevoStock))) {
      return;
    }
    items.push({
      productoId: Number(productoIdStr),
      almacenId: editAlmacenId,
      nuevoStock: Number(edit.nuevoStock),
    });
  });

  if (!items.length) {
    showToast("No hay filas confirmadas para guardar", "warning");
    return;
  }

  const btn = document.getElementById("guardarPendientesBtn");
  const originalText = btn ? btn.innerHTML : "";
  if (btn) {
    btn.disabled = true;
    btn.innerHTML = '<span class="spinner-border spinner-border-sm me-1"></span>Guardando...';
  }

  try {
    const payload = { items };
    const response = await fetchJson(INVENTARIO_ENDPOINT, "POST", payload);
    const guardados = Array.isArray(response.items) ? response.items : [];
    guardados.forEach((item) => {
      const key = buildEditKey(item.productoId, item.almacenId);
      const prev = inventarioState.edits.get(key) || {};
      inventarioState.edits.set(key, {
        ...prev,
        estado: item.estado || "PENDIENTE",
        confirmado: true,
      });
    });
    showToast(`Inventarios guardados: ${guardados.length}`, "success");
    renderTabla();
  } catch (error) {
    showError(error, "No se pudo guardar inventario");
  } finally {
    if (btn) {
      btn.disabled = false;
      btn.innerHTML = originalText;
    }
  }
}

async function aprobarPendientes() {
  const btn = document.getElementById("aprobarPendientesBtn");
  const originalText = btn ? btn.innerHTML : "";
  if (btn) {
    btn.disabled = true;
    btn.innerHTML = '<span class="spinner-border spinner-border-sm me-1"></span>Aprobando...';
  }
  try {
    const response = await fetchJson(INVENTARIO_APROBAR_ENDPOINT, "POST", {});
    const total = Number(response.totalAprobados || 0);
    inventarioState.edits.clear();
    showToast(`Inventarios aprobados: ${total}`, "success");
    await cargarInventario();
  } catch (error) {
    if (error?.response?.status === 409) {
      const rechazados = error.response?.data?.rechazados || [];
      showToast(`Inventarios fuera de ventana: ${rechazados.length}`, "warning");
    } else {
      showError(error, "No se pudo aprobar inventarios");
    }
  } finally {
    if (btn) {
      btn.disabled = false;
      btn.innerHTML = originalText;
    }
  }
}

function buildEditKey(productoId, almacenId) {
  return `${productoId}:${almacenId}`;
}

function formatEstado(estado) {
  if (!estado) return "-";
  const normalized = estado.toUpperCase();
  if (normalized === "EDITADO") return "Editado";
  if (normalized === "PENDIENTE") return "Guardado";
  if (normalized === "CANCELADO" || normalized === "SIN_CAMBIO") return "Sin cambio";
  return estado;
}

function estadoToClass(estado) {
  if (!estado) return "";
  const normalized = estado.toUpperCase();
  if (normalized === "PENDIENTE") return "saved";
  if (normalized === "EDITADO") return "warn";
  if (normalized === "CANCELADO" || normalized === "SIN_CAMBIO") return "warn";
  return "pending";
}

function formatNumber(value) {
  const num = Number(value);
  return Number.isNaN(num) ? "0" : num.toLocaleString("es-PE");
}

async function fetchJson(url, method = "GET", body = null) {
  const options = {
    method,
    headers: { "Content-Type": "application/json", "X-Requested-With": "XMLHttpRequest" },
    credentials: "include",
  };
  if (body) {
    options.body = JSON.stringify(body);
  }
  const res = await authFetch(url, options);
  if (!res.ok) {
    const err = await res.json().catch(() => ({}));
    throw { response: { data: err, status: res.status } };
  }
  return res.json();
}

function showError(error, fallback) {
  const message = error?.response?.data?.message || error?.response?.data?.detail || fallback;
  showToast(message || fallback, "danger");
}

function showToast(message, type) {
  if (window.showToast) {
    window.showToast(message, 4000, type || "info");
  } else {
    alert(message);
  }
}

function normalize(value) {
  return (value || "").toString().toLowerCase();
}

function escapeHtml(value) {
  return String(value || "").replace(/[&<>"']/g, (m) => ({
    "&": "&amp;",
    "<": "&lt;",
    ">": "&gt;",
    '"': "&quot;",
    "'": "&#39;",
  }[m]));
}

function escAttr(value) {
  return escapeHtml(value).replace(/"/g, "&quot;");
}
