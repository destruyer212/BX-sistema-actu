const INVENTARIO_MATRIX_ENDPOINT = "/api/inventariov3/stock-matriz";
const INVENTARIO_PENDIENTES_ENDPOINT = "/api/inventariov3/pendientes";
const PRODUCTO_FOTO_ENDPOINT = "/api/productos";
const INVENTARIO_EDITS_STORAGE_KEY = "inventarioV3Edits";
const SEARCH_DEBOUNCE_MS = 200;
const FOTO_MAX_BYTES = 5 * 1024 * 1024;
const FOTO_ALLOWED_TYPES = new Set(["image/jpeg", "image/jpg", "image/png", "image/webp"]);
let searchTimer;
let permisosUsuario = new Set();

const inventarioState = {
  productos: [],
  almacenes: [],
  metadata: {},
  edits: new Map(),
  pendientes: new Map(),
  errors: new Map(),
  fotosPendientes: new Map(),
  locked: false,
  restoredEdits: false,
  hiddenCount: 0,
  hiddenProductos: [],
};

document.addEventListener("DOMContentLoaded", () => {
  document.getElementById("inventarioSearch")?.addEventListener("input", onSearchInput);
  document.getElementById("editarTablaBtn")?.addEventListener("click", desbloquearEdicion);
  document.getElementById("guardarPendientesBtn")?.addEventListener("click", guardarPendientes);
  document.getElementById("inventarioBody")?.addEventListener("click", onFotoActionClick);
  document.getElementById("inventarioBody")?.addEventListener("change", onFotoInputChange);
  cargarPermisosUsuario().finally(() => {
    cargarInventario();
  });
});

async function cargarInventario() {
  const tbody = document.getElementById("inventarioBody");
  if (tbody) {
    tbody.innerHTML = `<tr><td colspan="${calcularColspan()}" class="text-center text-muted">Cargando inventario...</td></tr>`;
  }
  inventarioState.fotosPendientes.forEach((pending) => {
    if (pending?.previewUrl) {
      URL.revokeObjectURL(pending.previewUrl);
    }
  });
  inventarioState.fotosPendientes.clear();
  try {
    const data = await fetchJson(INVENTARIO_MATRIX_ENDPOINT);
    inventarioState.productos = Array.isArray(data.items) ? data.items : [];
    inventarioState.almacenes = Array.isArray(data.almacenes) ? data.almacenes : [];
    inventarioState.metadata = data.metadata || {};
    inventarioState.hiddenCount = Number(data.hiddenCount || 0);
    inventarioState.hiddenProductos = Array.isArray(data.hiddenProductos) ? data.hiddenProductos : [];
    inventarioState.errors.clear();
    reconstruirPendientes();
    cargarEditsDesdeStorage();
    inventarioState.locked = inventarioState.restoredEdits;
    renderEditarButton();
    renderVentanaInfo();
    renderHiddenNotice();
    renderWarning();
    setGuardarError("");
    renderTabla();
  } catch (error) {
    showError(error, "No se pudo cargar inventario");
    if (tbody) {
      tbody.innerHTML = `<tr><td colspan="${calcularColspan()}" class="text-center text-danger">Error cargando inventario</td></tr>`;
    }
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

function renderHiddenNotice() {
  const el = document.getElementById("inventarioHiddenNotice");
  if (!el) return;
  const count = Number(inventarioState.hiddenCount || 0);
  if (count > 0) {
    el.textContent = `${count} productos estan en pendiente de inventario y fueron ocultados.`;
    el.classList.remove("d-none");
  } else {
    el.classList.add("d-none");
  }
}

function renderEditarButton() {
  const btn = document.getElementById("editarTablaBtn");
  if (!btn) return;
  const visible = inventarioState.restoredEdits && inventarioState.locked;
  btn.classList.toggle("d-none", !visible);
  btn.disabled = !visible;
  btn.innerHTML = `<i class="bi bi-pencil me-1"></i>Editar`;
}

function setGuardarError(message) {
  const el = getGuardarErrorEl();
  if (!el) return;
  if (message) {
    el.textContent = message;
    el.classList.remove("d-none");
  } else {
    el.textContent = "";
    el.classList.add("d-none");
  }
}

function getGuardarErrorEl() {
  let el = document.getElementById("inventarioGuardarError");
  if (el) return el;
  const anchor = document.getElementById("inventarioHiddenNotice") || document.getElementById("inventarioWarning");
  el = document.createElement("div");
  el.id = "inventarioGuardarError";
  el.className = "alert alert-danger d-none";
  if (anchor && anchor.parentNode) {
    anchor.parentNode.insertBefore(el, anchor.nextSibling);
  } else {
    document.body.insertAdjacentElement("afterbegin", el);
  }
  return el;
}

function renderHeader() {
  const head = document.getElementById("inventarioHead");
  if (!head) return;
  const almacenHeaders = inventarioState.almacenes
    .map((alm) => `<th class="inventario-col-almacen">${escapeHtml(alm.nombre || "-")}</th>`)
    .join("");

  head.innerHTML = `
    <tr>
      <th class="inventario-col-codigo">SKU</th>
      <th class="inventario-col-producto">Nombre</th>
      ${almacenHeaders}
      <th class="inventario-col-acciones text-center">Acciones</th>
    </tr>
  `;
}

function calcularColspan() {
  const almacenes = inventarioState.almacenes.length;
  return 3 + almacenes;
}

function reconstruirPendientes() {
  inventarioState.pendientes.clear();
  inventarioState.productos.forEach((producto) => {
    const celdas = Array.isArray(producto.celdas) ? producto.celdas : [];
    celdas.forEach((celda) => {
      if (!celda || !celda.estado) return;
      const key = buildEditKey(producto.productoId, celda.almacenId);
      inventarioState.pendientes.set(key, {
        nuevoStock: celda.nuevoStock,
        estado: celda.estado,
        fueraVentana: !!celda.fueraVentana,
      });
    });
  });
}

function cargarEditsDesdeStorage() {
  inventarioState.edits.clear();
  inventarioState.restoredEdits = false;
  const raw = sessionStorage.getItem(INVENTARIO_EDITS_STORAGE_KEY);
  if (!raw) return;
  let parsed;
  try {
    parsed = JSON.parse(raw);
  } catch (error) {
    sessionStorage.removeItem(INVENTARIO_EDITS_STORAGE_KEY);
    return;
  }
  if (!parsed || typeof parsed !== "object") return;

  const productoIds = new Set(inventarioState.productos.map((p) => Number(p.productoId)));
  const almacenIds = new Set(inventarioState.almacenes.map((a) => Number(a.id)));
  const hiddenProductos = new Set((inventarioState.hiddenProductos || []).map((id) => Number(id)));
  const cleaned = {};

  Object.entries(parsed).forEach(([key, value]) => {
    if (!value) return;
    const isEmpty = value.empty === true || value.nuevoStock === "";
    if (!isEmpty && value.nuevoStock == null) return;
    const [productoIdStr, almacenIdStr] = key.split("-");
    const productoId = Number(productoIdStr);
    const almacenId = Number(almacenIdStr);
    if (!productoIds.has(productoId) || !almacenIds.has(almacenId)) return;
    if (hiddenProductos.has(productoId)) return;
    const nuevoStock = Number(isEmpty ? 0 : value.nuevoStock);
    if (Number.isNaN(nuevoStock)) return;
    const stockActual = obtenerStockPorIds(productoId, almacenId);
    if (isEmpty && stockActual === 0) return;
    inventarioState.edits.set(key, {
      nuevoStock,
      empty: isEmpty,
      estado: "EDITADO",
    });
    cleaned[key] = isEmpty ? { nuevoStock, empty: true } : { nuevoStock };
  });

  const cleanedKeys = Object.keys(cleaned);
  const originalKeys = Object.keys(parsed);
  if (!cleanedKeys.length) {
    sessionStorage.removeItem(INVENTARIO_EDITS_STORAGE_KEY);
  } else if (cleanedKeys.length !== originalKeys.length) {
    sessionStorage.setItem(INVENTARIO_EDITS_STORAGE_KEY, JSON.stringify(cleaned));
  }
  inventarioState.restoredEdits = inventarioState.edits.size > 0;
}

function guardarEditsEnStorage() {
  const payload = {};
  const hiddenProductos = new Set((inventarioState.hiddenProductos || []).map((id) => Number(id)));
  inventarioState.edits.forEach((edit, key) => {
    if (!edit) return;
    const [productoIdStr, almacenIdStr] = key.split("-");
    const productoId = Number(productoIdStr);
    const almacenId = Number(almacenIdStr);
    if (hiddenProductos.has(productoId)) return;
    const isEmpty = !!edit.empty;
    const nuevoStock = isEmpty ? 0 : edit.nuevoStock;
    if (nuevoStock == null || Number.isNaN(Number(nuevoStock))) return;
    if (isEmpty && obtenerStockPorIds(productoId, almacenId) === 0) return;
    payload[key] = isEmpty ? { nuevoStock, empty: true } : { nuevoStock };
  });
  if (!Object.keys(payload).length) {
    sessionStorage.removeItem(INVENTARIO_EDITS_STORAGE_KEY);
    return;
  }
  sessionStorage.setItem(INVENTARIO_EDITS_STORAGE_KEY, JSON.stringify(payload));
}

function recalcularPendientesFueraVentana() {
  if (inventarioState.metadata && Number.isFinite(inventarioState.metadata.pendientesFueraVentana)) {
    renderWarning();
    return;
  }
  let count = 0;
  inventarioState.pendientes.forEach((item) => {
    if (item && item.fueraVentana) {
      count += 1;
    }
  });
  if (!inventarioState.metadata) {
    inventarioState.metadata = {};
  }
  inventarioState.metadata.pendientesFueraVentana = count;
  renderWarning();
}

function renderTabla() {
  const tbody = document.getElementById("inventarioBody");
  if (!tbody) return;

  renderHeader();

  if (!inventarioState.almacenes.length) {
    tbody.innerHTML = `<tr><td colspan="${calcularColspan()}" class="text-center text-muted">Sin almacenes activos</td></tr>`;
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
    tbody.innerHTML = `<tr><td colspan="${calcularColspan()}" class="text-center text-muted">Sin productos</td></tr>`;
    return;
  }

  tbody.innerHTML = productos
    .map((producto) => {
      const productoId = Number(producto.productoId);
      const rowEdited = hasEditsForProducto(productoId);
      const rowClass = rowEdited ? "inventario-row-edited" : "";
      const columnas = inventarioState.almacenes.map((almacen) => {
        const key = buildEditKey(productoId, almacen.id);
      const edit = inventarioState.edits.get(key) || {};
      const pendiente = inventarioState.pendientes.get(key) || {};
      const stockActual = obtenerStock(producto, almacen.id);
      const nuevoStock = edit.empty
        ? ""
        : (edit.nuevoStock != null ? edit.nuevoStock
          : (pendiente.nuevoStock != null ? pendiente.nuevoStock : ""));
      const estado = edit.estado || pendiente.estado || "";
      const fueraVentana = !!pendiente.fueraVentana;
      const estadoLabel = formatEstado(estado, fueraVentana);
      const estadoClass = estadoToClass(estado, fueraVentana);
        const inputDisabled = inventarioState.locked;
        const errorMsg = inventarioState.errors.get(key);
        const cellClass = [
          "inventario-cell",
          inputDisabled ? "inventario-cell-disabled" : "",
          errorMsg ? "inventario-cell-error" : "",
        ].filter(Boolean).join(" ");
        return `
          <td class="inventario-col-almacen">
            <div class="${cellClass}" ${errorMsg ? `title="${escAttr(errorMsg)}"` : ""}>
              <div class="inventario-cell-row d-flex align-items-center justify-content-between">
                <span class="inventario-cell-label">Actual</span>
                <span class="inventario-cell-value">${formatNumber(stockActual)}</span>
              </div>
              <div class="inventario-cell-row d-flex align-items-center gap-2">
                <span class="inventario-cell-label">Nuevo</span>
                <input type="number" min="0" class="form-control form-control-sm inventario-input" value="${escAttr(nuevoStock)}"
                  data-producto-id="${escAttr(productoId)}" data-almacen-id="${escAttr(almacen.id)}"
                  ${inputDisabled ? "disabled" : ""}>
              </div>
              <div class="inventario-cell-row d-flex align-items-center justify-content-between gap-2">
                <span class="inventario-cell-label">Estado</span>
                <span class="inventario-status ${estadoClass}">${estadoLabel}</span>
              </div>
            </div>
          </td>
        `;
      }).join("");

      return `
        <tr class="${rowClass}" data-producto-id="${escAttr(productoId)}">
          <td class="inventario-col-codigo">${escapeHtml(producto.codigo || "-")}</td>
          <td class="inventario-col-producto">${escapeHtml(producto.nombre || "-")}</td>
          ${columnas}
          <td class="inventario-col-acciones text-center">
            ${renderAccionesFoto(producto)}
          </td>
        </tr>`;
    })
    .join("");

  tbody.querySelectorAll("input[data-producto-id]").forEach((input) => {
    input.addEventListener("input", onNuevoStockChange);
  });
}

async function cargarPermisosUsuario() {
  try {
    const res = await authFetch("/api/usuarios/me/permisos", {
      headers: { "X-Requested-With": "XMLHttpRequest" },
      credentials: "include",
    });
    if (!res.ok) {
      permisosUsuario = new Set();
      return;
    }
    const data = await res.json();
    const lista = Array.isArray(data) ? data : (data?.permisos || []);
    permisosUsuario = new Set(
      lista
        .map((p) => (p?.codigo ?? p ?? "").toString().toUpperCase())
        .filter(Boolean)
    );
  } catch (_) {
    permisosUsuario = new Set();
  }
}

function hasPermiso(codigo) {
  if (!codigo) return false;
  return permisosUsuario.has(String(codigo).toUpperCase());
}

function onFotoActionClick(event) {
  const btn = event.target.closest("button[data-foto-action]");
  if (!btn) return;
  const action = btn.dataset.fotoAction;
  const productoId = Number(btn.dataset.productoId);
  if (!productoId || !action) return;
  if (action === "select") {
    abrirSelectorFoto(productoId);
  } else if (action === "preview") {
    verFotoProducto(productoId);
  } else if (action === "upload") {
    subirFotoProducto(productoId);
  }
}

function onFotoInputChange(event) {
  const input = event.target;
  if (!input || !input.dataset?.fotoInput) return;
  const productoId = Number(input.dataset.productoId);
  if (!productoId) return;
  const file = input.files && input.files[0];
  if (!file) {
    limpiarFotoPendiente(productoId);
    actualizarFotoFila(productoId);
    return;
  }
  const error = validarFotoArchivo(file);
  if (error) {
    showToast(error, "danger");
    input.value = "";
    limpiarFotoPendiente(productoId);
    actualizarFotoFila(productoId);
    return;
  }
  guardarFotoPendiente(productoId, file);
  actualizarFotoFila(productoId);
}

function abrirSelectorFoto(productoId) {
  const row = document.querySelector(`tr[data-producto-id="${cssEscape(productoId)}"]`);
  const input = row?.querySelector("input[data-foto-input]");
  input?.click();
}

function validarFotoArchivo(file) {
  if (!file) return "No se seleccionó archivo";
  if (file.size > FOTO_MAX_BYTES) {
    return "La imagen supera el límite de 5MB";
  }
  const type = (file.type || "").toLowerCase();
  if (type && !FOTO_ALLOWED_TYPES.has(type)) {
    return "Formato inválido. Usa JPG, PNG o WEBP";
  }
  const nombre = (file.name || "").toLowerCase();
  if (nombre && !/\.(jpg|jpeg|png|webp)$/.test(nombre)) {
    return "Formato inválido. Usa JPG, PNG o WEBP";
  }
  return "";
}

function guardarFotoPendiente(productoId, file) {
  const prev = inventarioState.fotosPendientes.get(productoId);
  if (prev?.previewUrl) {
    URL.revokeObjectURL(prev.previewUrl);
  }
  const previewUrl = URL.createObjectURL(file);
  inventarioState.fotosPendientes.set(productoId, { file, previewUrl, uploading: false });
}

function limpiarFotoPendiente(productoId) {
  const prev = inventarioState.fotosPendientes.get(productoId);
  if (prev?.previewUrl) {
    URL.revokeObjectURL(prev.previewUrl);
  }
  inventarioState.fotosPendientes.delete(productoId);
}

function obtenerFotoParaPreview(productoId) {
  const pending = inventarioState.fotosPendientes.get(productoId);
  if (pending?.previewUrl) return pending.previewUrl;
  const producto = inventarioState.productos.find((p) => Number(p.productoId) === Number(productoId));
  return producto?.foto || "";
}

function verFotoProducto(productoId) {
  const url = obtenerFotoParaPreview(productoId);
  if (!url) {
    showToast("No hay foto para mostrar", "warning");
    return;
  }
  mostrarFotoEnModal(url);
}

function mostrarFotoEnModal(url) {
  const modalEl = document.getElementById("inventarioFotoModal");
  const imgEl = document.getElementById("inventarioFotoModalImg");
  const emptyEl = document.getElementById("inventarioFotoModalEmpty");
  if (!modalEl || !imgEl || !emptyEl) {
    window.open(url, "_blank");
    return;
  }
  imgEl.onerror = () => {
    imgEl.src = "";
    imgEl.classList.add("d-none");
    emptyEl.textContent = "No se pudo cargar la imagen.";
    emptyEl.classList.remove("d-none");
  };
  imgEl.src = url;
  imgEl.classList.remove("d-none");
  emptyEl.classList.add("d-none");
  const bsModal = bootstrap.Modal.getOrCreateInstance(modalEl);
  bsModal.show();
}

function setFotoUploading(productoId, uploading) {
  const pending = inventarioState.fotosPendientes.get(productoId);
  if (pending) {
    pending.uploading = uploading;
  } else if (uploading) {
    inventarioState.fotosPendientes.set(productoId, { file: null, previewUrl: "", uploading: true });
  }
  actualizarFotoFila(productoId);
}

async function subirFotoProducto(productoId) {
  if (!hasPermiso("PRODUCTO_EDITAR") && !hasPermiso("PRODUCTO_CREAR")) {
    showToast("No tienes permisos para subir fotos.", "warning");
    return;
  }
  const pending = inventarioState.fotosPendientes.get(productoId);
  if (!pending?.file || pending.uploading) {
    showToast("Selecciona una imagen antes de subir", "warning");
    return;
  }
  setFotoUploading(productoId, true);
  const formData = new FormData();
  formData.append("file", pending.file);
  try {
    const resp = await authFetch(`${PRODUCTO_FOTO_ENDPOINT}/${productoId}/foto`, {
      method: "POST",
      headers: { "X-Requested-With": "XMLHttpRequest" },
      body: formData,
      credentials: "include",
    });
    if (!resp.ok) {
      const detail = await resp.json().catch(() => ({}));
      throw new Error(detail?.message || "No se pudo subir la foto");
    }
    const data = await resp.json();
    const url = data?.url || "";
    const producto = inventarioState.productos.find((p) => Number(p.productoId) === Number(productoId));
    if (producto) {
      producto.foto = url;
      producto.tieneFoto = true;
    }
    limpiarFotoPendiente(productoId);
    const nombreProducto = producto?.nombre || "";
    const mensaje = nombreProducto ? `Foto guardada para ${nombreProducto}` : "Foto guardada";
    showToast(mensaje, "success");
    actualizarFotoFila(productoId);
  } catch (error) {
    showToast(error?.message || "No se pudo subir la foto", "danger");
    setFotoUploading(productoId, false);
  }
}

function actualizarFotoFila(productoId) {
  const row = document.querySelector(`tr[data-producto-id="${cssEscape(productoId)}"]`);
  if (!row) return;
  const cell = row.querySelector(".inventario-col-acciones");
  if (!cell) return;
  const producto = inventarioState.productos.find((p) => Number(p.productoId) === Number(productoId));
  if (!producto) return;
  cell.innerHTML = renderAccionesFoto(producto);
}

function cssEscape(value) {
  if (window.CSS && typeof window.CSS.escape === "function") {
    return window.CSS.escape(String(value));
  }
  return String(value).replace(/[^a-zA-Z0-9_-]/g, "\\$&");
}

function renderAccionesFoto(producto) {
  const productoId = Number(producto.productoId);
  const pending = inventarioState.fotosPendientes.get(productoId);
  const hasPending = !!pending?.file;
  const uploading = !!pending?.uploading;
  const fotoUrl = producto?.foto || "";
  const hasFoto = !!fotoUrl;
  const puedeSubir = hasPermiso("PRODUCTO_EDITAR") || hasPermiso("PRODUCTO_CREAR");
  const puedeVer = hasPermiso("PRODUCTO_VER") || puedeSubir;
  const previewVisible = (hasPending && puedeSubir) || (hasFoto && puedeVer);
  const selectLabel = hasFoto || hasPending ? "Cambiar" : "Agregar foto";
  const status = uploading
    ? '<span class="text-muted"><span class="spinner-border spinner-border-sm me-1"></span>Subiendo...</span>'
    : hasPending
      ? '<span class="badge bg-warning text-dark">Listo para subir</span>'
      : hasFoto
        ? '<span class="badge bg-success">Con foto</span>'
        : '<span class="text-muted">Sin foto</span>';
  return `
    <div class="inventario-foto-actions">
      <div class="d-flex flex-wrap gap-1 justify-content-center">
        <button class="btn btn-outline-secondary btn-sm" data-foto-action="select" data-producto-id="${escAttr(productoId)}"
          ${uploading || !puedeSubir ? "disabled" : ""} title="${puedeSubir ? selectLabel : "Sin permisos"}">
          <i class="bi bi-camera me-1"></i>${selectLabel}
        </button>
        <button class="btn btn-outline-primary btn-sm ${previewVisible ? "" : "d-none"}" data-foto-action="preview"
          data-producto-id="${escAttr(productoId)}" ${uploading ? "disabled" : ""}>
          Ver foto
        </button>
        <button class="btn btn-outline-success btn-sm ${hasPending && puedeSubir ? "" : "d-none"}" data-foto-action="upload"
          data-producto-id="${escAttr(productoId)}" ${uploading || !puedeSubir ? "disabled" : ""}>
          ${uploading ? '<span class="spinner-border spinner-border-sm me-1"></span>Subiendo' : "Subir"}
        </button>
      </div>
      <input type="file" class="d-none inventario-foto-input"
        data-foto-input="true" data-producto-id="${escAttr(productoId)}"
        accept="image/jpeg,image/jpg,image/png,image/webp">
      <div class="inventario-foto-indicator">${status}</div>
    </div>
  `;
}

function onSearchInput() {
  if (searchTimer) {
    clearTimeout(searchTimer);
  }
  searchTimer = setTimeout(() => {
    renderTabla();
  }, SEARCH_DEBOUNCE_MS);
}

function obtenerStock(producto, almacenId) {
  const celdas = Array.isArray(producto.celdas) ? producto.celdas : [];
  const match = celdas.find((c) => Number(c.almacenId) === Number(almacenId));
  return match && match.stock != null ? Number(match.stock) : 0;
}

function obtenerStockPorIds(productoId, almacenId) {
  const producto = inventarioState.productos.find((p) => Number(p.productoId) === Number(productoId));
  return producto ? obtenerStock(producto, almacenId) : 0;
}

function onNuevoStockChange(event) {
  const input = event.target;
  const productoId = Number(input.dataset.productoId);
  const almacenId = Number(input.dataset.almacenId);
  const key = buildEditKey(productoId, almacenId);
  const rawValue = input.value;
  const value = rawValue === "" ? null : Number(rawValue);
  const stockActual = obtenerStockPorIds(productoId, almacenId);
  inventarioState.errors.delete(key);
  setGuardarError("");
  if (rawValue === "") {
    if (stockActual === 0) {
      inventarioState.edits.delete(key);
    } else {
      const prev = inventarioState.edits.get(key) || {};
      inventarioState.edits.set(key, {
        ...prev,
        nuevoStock: 0,
        empty: true,
        estado: "EDITADO",
      });
    }
  } else if (Number.isNaN(value)) {
    inventarioState.edits.delete(key);
  } else {
    const prev = inventarioState.edits.get(key) || {};
    inventarioState.edits.set(key, {
      ...prev,
      nuevoStock: value,
      empty: false,
      estado: "EDITADO",
    });
  }
  guardarEditsEnStorage();
  actualizarCeldaUi(input, key, productoId, almacenId);
}

function actualizarCeldaUi(input, key, productoId, almacenId) {
  const edit = inventarioState.edits.get(key);
  const pendiente = inventarioState.pendientes.get(key) || {};
  const estado = edit?.estado || pendiente.estado || "";
  const fueraVentana = !!pendiente.fueraVentana;
  const estadoLabel = formatEstado(estado, fueraVentana);
  const estadoClass = estadoToClass(estado, fueraVentana);

  const td = input.closest("td");
  const cell = td ? td.querySelector(".inventario-cell") : null;
  const statusEl = td ? td.querySelector(".inventario-status") : null;
  if (statusEl) {
    statusEl.textContent = estadoLabel;
    statusEl.className = `inventario-status ${estadoClass}`.trim();
  }
  if (cell) {
    cell.classList.remove("inventario-cell-error");
    cell.removeAttribute("title");
  }
  const row = input.closest("tr");
  if (row) {
    row.classList.toggle("inventario-row-edited", hasEditsForProducto(productoId));
  }
}

function desbloquearEdicion() {
  if (!inventarioState.locked) return;
  inventarioState.locked = false;
  renderEditarButton();
  renderTabla();
}

function hasEditsForProducto(productoId) {
  if (!productoId) return false;
  const prefix = `${productoId}-`;
  for (const key of inventarioState.edits.keys()) {
    if (key.startsWith(prefix)) {
      return true;
    }
  }
  return false;
}

async function guardarPendientes() {
  const items = [];
  inventarioState.edits.forEach((edit, key) => {
    const [productoIdStr, almacenIdStr] = key.split("-");
    if (!edit) return;
    const nuevoStock = edit.empty ? 0 : edit.nuevoStock;
    if (nuevoStock == null || Number.isNaN(Number(nuevoStock))) return;
    items.push({
      productoId: Number(productoIdStr),
      almacenId: Number(almacenIdStr),
      nuevoStock: Number(nuevoStock),
    });
  });

  if (!items.length) {
    showToast("No hay cambios para guardar", "warning");
    return;
  }

  inventarioState.errors.clear();
  setGuardarError("");
  renderTabla();

  const btn = document.getElementById("guardarPendientesBtn");
  const originalText = btn ? btn.innerHTML : "";
  if (btn) {
    btn.disabled = true;
    btn.innerHTML = '<span class="spinner-border spinner-border-sm me-1"></span>Guardando...';
  }

  try {
    const response = await fetchJson(INVENTARIO_PENDIENTES_ENDPOINT, "POST", items);
    const guardados = Array.isArray(response.items) ? response.items : [];
    const errores = Array.isArray(response.errores) ? response.errores : [];

    if (errores.length) {
      errores.forEach((err) => {
        if (err && err.productoId != null && err.almacenId != null) {
          const key = buildEditKey(err.productoId, err.almacenId);
          inventarioState.errors.set(key, err.mensaje || "Error");
        }
      });
      setGuardarError(`Se detectaron ${errores.length} errores. Revisa las celdas marcadas.`);
      renderTabla();
      return;
    }
    showToast(`Inventarios guardados: ${guardados.length}`, "success");
    inventarioState.edits.clear();
    sessionStorage.removeItem(INVENTARIO_EDITS_STORAGE_KEY);
    setGuardarError("");
    await cargarInventario();
  } catch (error) {
    showError(error, "No se pudo guardar inventario");
  } finally {
    if (btn) {
      btn.disabled = false;
      btn.innerHTML = originalText;
    }
  }
}

function buildEditKey(productoId, almacenId) {
  return `${productoId}-${almacenId}`;
}

function formatEstado(estado, fueraVentana = false) {
  if (fueraVentana) return "Fuera ventana";
  if (!estado) return "Cargado";
  const normalized = estado.toUpperCase();
  if (normalized === "EDITADO") return "Editado";
  if (normalized === "PENDIENTE") return "Pendiente";
  if (normalized === "CANCELADO" || normalized === "SIN_CAMBIO") return "Sin cambio";
  return estado;
}

function estadoToClass(estado, fueraVentana = false) {
  if (fueraVentana) return "warn";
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
  const toastFn = window.showToast;
  if (toastFn && toastFn !== showToast) {
    toastFn(message, 4000, type || "info");
    return;
  }
  alert(message);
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
