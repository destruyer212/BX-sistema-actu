const npv2State = {
  cliente: null,
  cart: [],
  productos: new Map(),
  almacenes: [],
  next: null,
  seleccion: null
};

let npv2Modal;
let npv2CatalogModal;
let npv2PriceModal;
let clienteTimer = null;
let clienteHideTimer = null;
let clientesCache = [];
let clientesCachePromise = null;
const MAX_CLIENTE_RESULTADOS = 12;

document.addEventListener("DOMContentLoaded", async () => {
  if (window.httpReady) {
    await window.httpReady;
  }
  setupModals();
  bindEvents();
  setFechaHoy();
  await cargarClientesCache();
});

function setupModals() {
  npv2Modal = bootstrap.Modal.getOrCreateInstance(document.getElementById("npv2Modal"));
  npv2CatalogModal = bootstrap.Modal.getOrCreateInstance(document.getElementById("npv2CatalogModal"));
  npv2PriceModal = bootstrap.Modal.getOrCreateInstance(document.getElementById("npv2PriceModal"));

  document.getElementById("npv2Modal")?.addEventListener("show.bs.modal", prepareNuevaNota);
  document.getElementById("npv2CatalogModal")?.addEventListener("show.bs.modal", () => {
    // pequeño delay para esperar al backdrop de Bootstrap
    setTimeout(() => stackBackdrop("npv2-catalog-backdrop"), 10);
  });
  document.getElementById("npv2CatalogModal")?.addEventListener("shown.bs.modal", () => {
    stackBackdrop("npv2-catalog-backdrop");
    buscarProductos();
  });
  document.getElementById("npv2PriceModal")?.addEventListener("show.bs.modal", () => {
    setTimeout(() => stackBackdrop("npv2-price-backdrop"), 10);
  });
  document.getElementById("npv2PriceModal")?.addEventListener("shown.bs.modal", () => {
    stackBackdrop("npv2-price-backdrop");
  });
}

function bindEvents() {
  document.getElementById("npv2Trigger")?.addEventListener("click", () => npv2Modal.show());
  document.getElementById("npv2AbrirCatalogo")?.addEventListener("click", () => {
    npv2CatalogModal.show();
  });
  document.getElementById("npv2CatalogBuscar")?.addEventListener("click", buscarProductos);
  document.getElementById("npv2CatalogReset")?.addEventListener("click", resetCatalogo);
  document.getElementById("npv2CatalogSearch")?.addEventListener("keydown", (ev) => {
    if (ev.key === "Enter") {
      ev.preventDefault();
      buscarProductos();
    }
  });
  document.getElementById("npv2ClienteBuscar")?.addEventListener("input", programarBusquedaCliente);
  document.getElementById("npv2ClienteBuscar")?.addEventListener("focus", () => {
    if (clienteHideTimer) clearTimeout(clienteHideTimer);
    mostrarResultadosClientes(true);
    programarBusquedaCliente();
  });
  document.getElementById("npv2ClienteBuscar")?.addEventListener("blur", () => {
    clienteHideTimer = setTimeout(() => mostrarResultadosClientes(false), 160);
  });
  document.getElementById("npv2ConfirmarPrecio")?.addEventListener("click", confirmarSeleccionPrecio);
  document.getElementById("npv2PriceValor")?.addEventListener("input", recalcularPrecioModal);
  document.getElementById("npv2Guardar")?.addEventListener("click", () => guardarNota(false));
  document.getElementById("npv2Aprobar")?.addEventListener("click", () => guardarNota(true));
}

function prepareNuevaNota() {
  npv2State.cart = [];
  npv2State.cliente = null;
  npv2State.seleccion = null;
  document.getElementById("npv2ClienteBuscar").value = "";
  document.getElementById("npv2ClienteDocumento").value = "";
  document.getElementById("npv2ClienteNombre").value = "";
  document.getElementById("npv2Direccion").value = "";
  limpiarResultadosClientes();
  setFechaHoy();
  renderCarrito();
  loadNextNumber(true);
  ensureAlmacenes();
}

function setFechaHoy() {
  const hoy = new Date();
  const val = hoy.toISOString().substring(0, 10);
  const input = document.getElementById("npv2Fecha");
  if (input) {
    input.value = val;
  }
}

async function loadNextNumber(updateBadge) {
  const defaults = { serie: "C001", correlativo: null, numero: "Pendiente" };
  npv2State.next = defaults;
  const serieInput = document.getElementById("npv2Serie");
  const corInput = document.getElementById("npv2Correlativo");
  const badge = document.getElementById("npv2NumeroBadge");
  const hero = document.getElementById("npv2HeroNumero");
  if (serieInput) serieInput.value = npv2State.next?.serie || defaults.serie;
  if (corInput) corInput.value = npv2State.next?.correlativo ?? "";
  const numeroTxt = npv2State.next?.numero || defaults.numero;
  if (updateBadge && badge) badge.textContent = numeroTxt;
  if (hero) hero.textContent = numeroTxt;
}

function programarBusquedaCliente() {
  const termino = (document.getElementById("npv2ClienteBuscar").value || "").trim();
  if (clienteTimer) clearTimeout(clienteTimer);
  if (clienteHideTimer) clearTimeout(clienteHideTimer);
  if (!termino) {
    limpiarSeleccionCliente();
    limpiarResultadosClientes();
    return;
  }
  if (termino.length < 2) {
    limpiarResultadosClientes();
    return;
  }
  clienteTimer = setTimeout(() => buscarClientes(termino), 220);
}

async function buscarClientes(termino) {
  const cont = document.getElementById("npv2ClienteResultados");
  if (cont) {
    cont.innerHTML = '<div class="list-group-item text-muted small">Buscando...</div>';
    cont.classList.add("show");
  }
  try {
    await cargarClientesCache();
    const lista = filtrarClientes(termino);
    renderResultadosClientes(lista);
  } catch (e) {
    console.error("Error buscando clientes", e);
    renderResultadosClientes([]);
  }
}

function renderResultadosClientes(lista) {
  const cont = document.getElementById("npv2ClienteResultados");
  if (!cont) return;
  if (!lista.length) {
    cont.innerHTML = '<div class="list-group-item text-muted small">Sin resultados</div>';
    cont.classList.add("show");
    return;
  }
  cont.innerHTML = lista.map(c => {
    const nombre = resolverNombreCliente(c);
    const doc = c.ruc || c.numeroDocumento || "-";
    const direccion = c.direccion || "";
    return `<button type="button" class="list-group-item list-group-item-action"
              data-id="${escAttr(c.id)}"
              data-nombre="${escAttr(nombre)}"
              data-doc="${escAttr(doc)}"
              data-dir="${escAttr(direccion)}">
              ${esc(nombre)} <span class="text-muted small">(${esc(doc)})</span>
            </button>`;
  }).join("");
  cont.classList.add("show");
  cont.querySelectorAll("button").forEach(btn => {
    btn.addEventListener("mousedown", (ev) => {
      ev.preventDefault();
      seleccionarCliente(btn);
    });
  });
}

function seleccionarCliente(btn) {
  const id = Number(btn.getAttribute("data-id"));
  npv2State.cliente = {
    id,
    nombre: btn.getAttribute("data-nombre") || "",
    doc: btn.getAttribute("data-doc") || "",
    direccion: btn.getAttribute("data-dir") || ""
  };
  document.getElementById("npv2ClienteDocumento").value = npv2State.cliente.doc;
  document.getElementById("npv2ClienteNombre").value = npv2State.cliente.nombre;
  if (!document.getElementById("npv2Direccion").value) {
    document.getElementById("npv2Direccion").value = npv2State.cliente.direccion;
  }
  if (clienteHideTimer) clearTimeout(clienteHideTimer);
  limpiarResultadosClientes();
}

function limpiarSeleccionCliente() {
  npv2State.cliente = null;
  const buscarInput = document.getElementById("npv2ClienteBuscar");
  if (buscarInput && buscarInput.value) return;
  const docInput = document.getElementById("npv2ClienteDocumento");
  const nombreInput = document.getElementById("npv2ClienteNombre");
  if (docInput) docInput.value = "";
  if (nombreInput) nombreInput.value = "";
}

async function cargarClientesCache(force = false) {
  if (!force && clientesCachePromise) {
    return clientesCachePromise;
  }
  clientesCachePromise = window.http.get("/api/clientes")
    .then(resp => {
      clientesCache = Array.isArray(resp.data) ? resp.data : [];
      return clientesCache;
    })
    .catch(e => {
      console.error("No se pudieron cargar clientes", e);
      clientesCache = [];
      clientesCachePromise = null;
      return clientesCache;
    });
  return clientesCachePromise;
}

function filtrarClientes(termino) {
  const filtro = normalizarTexto(termino);
  if (!filtro) return [];
  const resultados = [];
  for (const c of clientesCache) {
    const search = normalizarTexto([
      c.razonSocial,
      c.nombres,
      c.apellidoPaterno,
      c.apellidoMaterno,
      c.numeroDocumento,
      c.ruc
    ].filter(Boolean).join(" "));
    if (search.includes(filtro)) {
      resultados.push(c);
      if (resultados.length >= MAX_CLIENTE_RESULTADOS) break;
    }
  }
  return resultados;
}

function resolverNombreCliente(c) {
  if (!c) return "Sin nombre";
  if (c.razonSocial) return c.razonSocial;
  const partes = [c.apellidoPaterno, c.apellidoMaterno, c.nombres].filter(Boolean);
  return partes.join(" ").trim() || c.nombres || "Sin nombre";
}

function limpiarResultadosClientes() {
  const cont = document.getElementById("npv2ClienteResultados");
  if (cont) {
    cont.innerHTML = "";
    cont.classList.remove("show");
  }
}

function mostrarResultadosClientes(show) {
  const cont = document.getElementById("npv2ClienteResultados");
  if (!cont) return;
  if (show && cont.innerHTML.trim()) {
    cont.classList.add("show");
  } else {
    cont.classList.remove("show");
  }
}

function resetCatalogo() {
  const input = document.getElementById("npv2CatalogSearch");
  if (input) input.value = "";
  buscarProductos();
}

async function buscarProductos() {
  const query = document.getElementById("npv2CatalogSearch").value || "";
  const tbody = document.getElementById("npv2CatalogTbody");
  if (tbody) {
    tbody.innerHTML = '<tr><td colspan="7" class="text-center text-muted py-3">Buscando...</td></tr>';
  }
  try {
    const resp = await window.http.get("/api/catalogo/productos", { params: { query } });
    const lista = Array.isArray(resp.data) ? resp.data : [];
    renderProductos(lista);
  } catch (e) {
    console.error("Error listando productos", e);
    if (tbody) {
      tbody.innerHTML = '<tr><td colspan="7" class="text-center text-danger py-3">No se pudo cargar el catálogo</td></tr>';
    }
  }
}

function renderProductos(lista) {
  const tbody = document.getElementById("npv2CatalogTbody");
  if (!tbody) return;
  if (!lista.length) {
    tbody.innerHTML = '<tr><td colspan="7" class="text-center text-muted py-3">Sin coincidencias.</td></tr>';
    return;
  }
  lista.forEach(p => npv2State.productos.set(p.id, p));
  tbody.innerHTML = lista.map(p => `
    <tr data-id="${p.id}">
      <td>${esc(p.codigoInventario || "")}</td>
      <td>
        <div class="fw-semibold">${esc(p.nombre || "")}</div>
      </td>
      <td class="text-center">${renderPrecioBtn(p, p.precioUnitario, "Unit")}</td>
      <td class="text-center">${renderPrecioBtn(p, p.precioMayor, "Mayor")}</td>
      <td class="text-center">${renderPrecioBtn(p, p.precioPreferencial, "Pref")}</td>
      <td class="text-center">${renderPrecioBtn(p, p.precioOferta, "Oferta")}</td>
      <td class="text-center">${renderStockPills(p)}</td>
    </tr>
  `).join("");

  tbody.querySelectorAll(".npv2-btn-price").forEach(btn => {
    btn.addEventListener("click", () => {
      const id = Number(btn.getAttribute("data-id"));
      const precio = parseFloat(btn.getAttribute("data-precio"));
      openPriceModal(id, precio);
    });
  });
}

function renderPrecioBtn(producto, precio, etiqueta) {
  if (precio == null) {
    return `<div class="npv2-price-label">-</div>`;
  }
  const valor = Number(precio).toFixed(2);
  return `<button type="button" class="npv2-btn-price" data-id="${producto.id}" data-precio="${valor}">
            S/. ${valor}<div class="npv2-price-label">${etiqueta}</div>
          </button>`;
}

function renderStockPills(producto) {
  const stock = producto.stockPorAlmacen || [];
  if (!stock.length) return '<span class="npv2-empty">Sin stock</span>';
  return stock.map(s => `<span class="npv2-stock-pill">${esc(s.almacen || "Almacén")} <strong>${s.stock ?? 0}</strong></span>`).join("");
}

async function ensureAlmacenes() {
  if (npv2State.almacenes.length) return;
  try {
    const resp = await window.http.get("/api/almacenes/activos");
    npv2State.almacenes = Array.isArray(resp.data) ? resp.data : [];
  } catch (e) {
    console.error("No se pudieron cargar almacenes", e);
    npv2State.almacenes = [];
  }
}

async function openPriceModal(productoId, precio, opts = {}) {
  const producto = npv2State.productos.get(productoId);
  if (!producto) {
    toast("Producto no disponible en el catálogo actual");
    return;
  }
  await ensureAlmacenes();
  npv2State.seleccion = { productoId, editar: Boolean(opts.editar) };
  document.getElementById("npv2PriceNombre").textContent = producto.nombre || "Producto";
  document.getElementById("npv2PriceValor").value = isFinite(precio) ? Number(precio).toFixed(2) : "";
  renderRetirosModal(producto, opts.retiros);
  recalcularPrecioModal();
  npv2PriceModal.show();
}

function renderRetirosModal(producto, retiros) {
  const tbody = document.getElementById("npv2PriceRetirosBody");
  if (!tbody) return;
  if (!npv2State.almacenes.length) {
    tbody.innerHTML = '<tr><td colspan="3" class="text-center text-muted py-3">No hay almacenes activos.</td></tr>';
    return;
  }
  const retirosMap = new Map();
  (retiros || []).forEach(r => retirosMap.set(Number(r.almacenId), Number(r.cantidad)));
  let seeded = false;
  const stockMap = new Map((producto.stockPorAlmacen || []).map(s => [Number(s.almacenId), Number(s.stock) || 0]));
  tbody.innerHTML = npv2State.almacenes.map((alm, idx) => {
    const stock = stockMap.get(Number(alm.id)) ?? 0;
    let valor = retirosMap.has(Number(alm.id)) ? retirosMap.get(Number(alm.id)) : 0;
    if (!retiros && !seeded && stock > 0) {
      valor = 1;
      seeded = true;
    }
    return `<tr data-almacen="${alm.id}">
      <td>${esc(alm.nombre || `Almacén ${alm.id}`)}</td>
      <td class="text-center">${stock}</td>
      <td class="text-center">
        <input type="number" class="form-control form-control-sm npv2-retiro" min="0" max="${stock}" value="${valor}" data-stock="${stock}">
      </td>
    </tr>`;
  }).join("");
  tbody.querySelectorAll(".npv2-retiro").forEach(input => {
    input.addEventListener("input", recalcularPrecioModal);
  });
}

function recalcularPrecioModal() {
  const precioInput = document.getElementById("npv2PriceValor");
  const retirosInputs = document.querySelectorAll(".npv2-retiro");
  const totalLabel = document.getElementById("npv2PriceCantidad");
  const subtotalLabel = document.getElementById("npv2PriceSubtotal");
  const mensaje = document.getElementById("npv2PriceMensaje");
  const btn = document.getElementById("npv2ConfirmarPrecio");
  const precio = parseFloat(precioInput.value);
  let total = 0;
  let error = false;
  retirosInputs.forEach(input => {
    const val = parseInt(input.value, 10) || 0;
    const stock = Number(input.dataset.stock) || 0;
    if (val < 0 || val > stock) {
      error = true;
      input.classList.add("is-invalid");
    } else {
      input.classList.remove("is-invalid");
    }
    total += val;
  });
  totalLabel.value = total;
  const subtotal = (isFinite(precio) ? precio : 0) * total;
  subtotalLabel.value = `S/ ${subtotal.toFixed(2)}`;
  if (!isFinite(precio) || precio <= 0) {
    mensaje.textContent = "Ingresa un precio válido.";
    error = true;
  } else if (total <= 0) {
    mensaje.textContent = "Define al menos una unidad a retirar.";
    error = true;
  } else {
    mensaje.textContent = "";
  }
  if (btn) btn.disabled = error;
}

function confirmarSeleccionPrecio() {
  const productoId = npv2State.seleccion?.productoId;
  if (!productoId) return;
  const producto = npv2State.productos.get(productoId);
  const precio = parseFloat(document.getElementById("npv2PriceValor").value);
  const retirosInputs = document.querySelectorAll(".npv2-retiro");
  const retiros = [];
  let total = 0;
  let error = false;
  retirosInputs.forEach(input => {
    const val = parseInt(input.value, 10) || 0;
    const stock = Number(input.dataset.stock) || 0;
    const almacenId = Number(input.closest("tr").dataset.almacen);
    if (val < 0 || val > stock) {
      error = true;
    }
    if (val > 0) {
      retiros.push({ almacenId, cantidad: val });
      total += val;
    }
  });
  if (!isFinite(precio) || precio <= 0 || total <= 0 || error) {
    toast("Revisa precio y retiros por almacén.");
    return;
  }

  const item = {
    productoId,
    nombre: producto?.nombre || "",
    sku: producto?.codigoInventario || "",
    precioUnitario: precio,
    cantidad: total,
    retiros
  };
  agregarAlCarrito(item, npv2State.seleccion?.editar);
  npv2State.seleccion = null;
  npv2PriceModal.hide();
}

function agregarAlCarrito(item, reemplazar) {
  const idx = npv2State.cart.findIndex(c => c.productoId === item.productoId);
  if (idx >= 0) {
    if (reemplazar) {
      npv2State.cart[idx] = item;
    } else {
      const prev = npv2State.cart[idx];
      const retiros = fusionarRetiros(prev.retiros, item.retiros);
      npv2State.cart[idx] = {
        ...prev,
        cantidad: prev.cantidad + item.cantidad,
        precioUnitario: item.precioUnitario,
        retiros
      };
    }
  } else {
    npv2State.cart.push(item);
  }
  renderCarrito();
}

function fusionarRetiros(a, b) {
  const mapa = new Map();
  (a || []).forEach(r => mapa.set(r.almacenId, (mapa.get(r.almacenId) || 0) + r.cantidad));
  (b || []).forEach(r => mapa.set(r.almacenId, (mapa.get(r.almacenId) || 0) + r.cantidad));
  return Array.from(mapa.entries()).map(([almacenId, cantidad]) => ({ almacenId, cantidad }));
}

function renderCarrito() {
  const tbody = document.getElementById("npv2CarritoBody");
  if (!tbody) return;
  if (!npv2State.cart.length) {
    tbody.innerHTML = '<tr><td colspan="5" class="text-center text-muted py-3">Aún no agregas productos.</td></tr>';
    actualizarTotales();
    return;
  }
  tbody.innerHTML = npv2State.cart.map(item => {
    const total = (item.cantidad * item.precioUnitario).toFixed(2);
    return `<tr data-id="${item.productoId}">
      <td>
        <div class="fw-bold">x${item.cantidad}</div>
        <div class="small text-muted">${renderResumenRetiros(item)}</div>
      </td>
      <td>
        <div class="fw-semibold">${esc(item.nombre || "")}</div>
        <div class="text-muted small">${esc(item.sku || "")}</div>
      </td>
      <td>S/. ${item.precioUnitario.toFixed(2)}</td>
      <td class="text-end fw-semibold">S/. ${total}</td>
      <td class="text-center">
        <div class="btn-group btn-group-sm">
          <button class="btn btn-outline-light npv2-cart-edit">Editar</button>
          <button class="btn btn-outline-danger npv2-cart-remove">✕</button>
        </div>
      </td>
    </tr>`;
  }).join("");

  tbody.querySelectorAll(".npv2-cart-remove").forEach(btn => {
    btn.addEventListener("click", (ev) => {
      const row = ev.target.closest("tr");
      const id = Number(row.dataset.id);
      npv2State.cart = npv2State.cart.filter(c => c.productoId !== id);
      renderCarrito();
    });
  });
  tbody.querySelectorAll(".npv2-cart-edit").forEach(btn => {
    btn.addEventListener("click", (ev) => {
      const row = ev.target.closest("tr");
      const id = Number(row.dataset.id);
      const item = npv2State.cart.find(c => c.productoId === id);
      if (!item) return;
      openPriceModal(id, item.precioUnitario, { editar: true, retiros: item.retiros });
    });
  });
  actualizarTotales();
}

function renderResumenRetiros(item) {
  if (!item.retiros?.length) return "Sin retiros asignados";
  return item.retiros.map(r => {
    const alm = npv2State.almacenes.find(a => Number(a.id) === Number(r.almacenId));
    const nombre = alm?.nombre || `Almacén ${r.almacenId}`;
    return `${nombre}: ${r.cantidad}`;
  }).join(" · ");
}

function actualizarTotales() {
  const totals = npv2State.cart.reduce((acc, item) => {
    acc.subtotal += item.cantidad * item.precioUnitario;
    return acc;
  }, { subtotal: 0 });
  totals.igv = totals.subtotal * 0.18;
  totals.total = totals.subtotal + totals.igv;
  document.getElementById("npv2Subtotal").textContent = formatMoney(totals.subtotal);
  document.getElementById("npv2Igv").textContent = formatMoney(totals.igv);
  document.getElementById("npv2Total").textContent = formatMoney(totals.total);
  return totals;
}

async function guardarNota(aprobar) {
  if (!npv2State.cliente?.id) {
    toast("Selecciona un cliente antes de continuar.");
    return;
  }
  if (!npv2State.cart.length) {
    toast("Agrega al menos un producto.");
    return;
  }
  const totales = actualizarTotales();
  const payload = {
    clienteId: npv2State.cliente.id,
    serie: npv2State.next?.serie,
    correlativo: npv2State.next?.correlativo,
    detalles: npv2State.cart.map(item => ({
      productoId: item.productoId,
      cantidad: item.cantidad,
      precioUnitario: item.precioUnitario,
      retiros: item.retiros
    })),
    subtotal: Number(totales.subtotal.toFixed(2)),
    igv: Number(totales.igv.toFixed(2)),
    total: Number(totales.total.toFixed(2)),
    aprobar: Boolean(aprobar),
    direccion: document.getElementById("npv2Direccion").value || null
  };
  try {
    const resp = await window.http.post("/api/nota-pedido", payload);
    const id = resp.data?.id;
    toast(aprobar ? "Nota aprobada" : "Nota guardada");
    if (aprobar && id) {
      await window.http.post(`/api/nota-pedido/${id}/aprobar`);
    }
    npv2Modal.hide();
  } catch (e) {
    console.error("Error guardando nota de pedido", e);
    const msg = e?.response?.data?.message || "No se pudo guardar la nota de pedido.";
    toast(msg);
  }
}

function formatMoney(num) {
  const val = isFinite(num) ? Number(num) : 0;
  return `S/ ${val.toFixed(2)}`;
}

function stackBackdrop(className) {
  const backdrops = document.querySelectorAll(".modal-backdrop");
  if (!backdrops.length) return;
  backdrops[backdrops.length - 1].classList.add(className);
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
  if (texto == null) return "";
  return String(texto)
    .replace(/&/g, "&amp;")
    .replace(/"/g, "&quot;")
    .replace(/</g, "&lt;")
    .replace(/>/g, "&gt;");
}

function normalizarTexto(valor) {
  return String(valor || "").toLowerCase().trim();
}

function toast(msg) {
  if (typeof window.showToast === "function") {
    window.showToast(msg, 3500);
  } else {
    alert(msg);
  }
}
