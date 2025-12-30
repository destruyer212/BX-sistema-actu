const npnState = {
  cliente: null,
  next: null,
  notaId: null,
  notaEstado: null,
  readOnly: false,
  vendedorId: null,
  cart: [],
  totalesPrecargaCalculados: false,
  totalesFromBackend: false,
  productos: new Map(),
  almacenes: [],
  catalogLista: [],
  seleccion: null,
  traslado: null,
  ajuste: {
    tipo: null, // DESCUENTO / INCREMENTO
    forma: "PORCENTAJE", // PORCENTAJE / MONTO
    valor: null,
    monto: 0
  }
};

let npnIsDirty = false;
let npnCatalogModal;
let npnPriceModal;
let npnTrasladoModal;
let npnAjusteModal;
let npnCatalogSearchTimer = null;
let clienteTimer = null;
let clienteHideTimer = null;
let vendedoresCache = [];
let vendedoresCachePromise = null;
let clientesCache = [];
let clientesCachePromise = null;
let almacenesCachePromise = null;
const MAX_CLIENTE_RESULTADOS = 12;
let npnPageLoadToken = 0;
let npnPageActive = true;
let npnPageLoading = false;
let npnActionInProgress = false;
let npnRedirecting = false;
const CATALOGO_PAGE_SIZE = 30;
const NPN_CART_VISIBLE_ROWS = 3;
let npnCarritoHeightRaf = null;
let npnCatalogScrollBound = false;
const MAX_NP_PRODUCTOS = 38;
const npnCatalogState = {
  page: 0,
  size: CATALOGO_PAGE_SIZE,
  query: "",
  loading: false,
  hasMore: true,
  error: "",
  abortController: null,
  requestToken: 0,
  loadedIds: new Set()
};

document.addEventListener("DOMContentLoaded", async () => {
  if (window.httpReady) {
    await window.httpReady;
  }
  npnCatalogModal = bootstrap.Modal.getOrCreateInstance(document.getElementById("npnCatalogModal"), { backdrop: "static" });
  npnPriceModal = bootstrap.Modal.getOrCreateInstance(document.getElementById("npnPriceModal"), { backdrop: "static" });
  npnTrasladoModal = bootstrap.Modal.getOrCreateInstance(document.getElementById("npnTrasladoModal"), { backdrop: "static" });
  npnAjusteModal = bootstrap.Modal.getOrCreateInstance(document.getElementById("npnAjusteModal"), { backdrop: "static" });
  bindEvents();
  setFechaHoy();
  window.addEventListener("pagehide", () => {
    npnPageActive = false;
  });
  const retryBtn = document.getElementById("npnPageRetryBtn");
  retryBtn?.addEventListener("click", () => inicializarPaginaNotaPedido(true));
  await inicializarPaginaNotaPedido(false);
});

function bindEvents() {
  document.getElementById("npnAgregarProductos")?.addEventListener("click", () => {
    if (npnState.readOnly) return;
    abrirCatalogoModal();
  });
  document.getElementById("npnCatalogBuscar")?.addEventListener("click", () => buscarProductos(true));
  document.getElementById("npnCatalogReset")?.addEventListener("click", resetCatalogo);
  document.getElementById("npnCatalogSearch")?.addEventListener("keydown", (ev) => {
    if (ev.key === "Enter") {
      ev.preventDefault();
      buscarProductos(true);
    }
  });
  document.getElementById("npnCatalogSearch")?.addEventListener("input", () => {
    if (npnCatalogSearchTimer) clearTimeout(npnCatalogSearchTimer);
    npnCatalogSearchTimer = setTimeout(() => buscarProductos(), 300);
  });
  bindCatalogScroll();
  document.getElementById("npnCatalogModal")?.addEventListener("hidden.bs.modal", () => {
    abortCatalogRequest();
  });
  window.addEventListener("resize", scheduleCarritoHeightUpdate);
  document.getElementById("npnClienteBuscar")?.addEventListener("input", programarBusquedaCliente);
  document.getElementById("npnClienteBuscar")?.addEventListener("focus", () => {
    if (clienteHideTimer) clearTimeout(clienteHideTimer);
    mostrarResultadosClientes(true);
    programarBusquedaCliente();
  });
  document.getElementById("npnClienteBuscar")?.addEventListener("input", markDirty);
  document.getElementById("npnClienteBuscar")?.addEventListener("blur", () => {
    clienteHideTimer = setTimeout(() => mostrarResultadosClientes(false), 160);
  });
  document.getElementById("npnClienteDocumento")?.addEventListener("change", (ev) => {
    if (npnState.readOnly) return;
    aplicarDocumentoSeleccion(ev?.target?.value || "");
    markDirty();
  });
  document.getElementById("npnConfirmarPrecio")?.addEventListener("click", confirmarSeleccionPrecio);
  document.getElementById("npnPriceValor")?.addEventListener("input", recalcularPrecioModal);
  document.getElementById("npnGuardar")?.addEventListener("click", () => confirmarAccion("GUARDAR"));
  document.getElementById("npnAprobar")?.addEventListener("click", () => confirmarAccion("APROBAR"));
  document.getElementById("npnCrearOtraNota")?.addEventListener("click", crearOtraNotaPedido);
  document.getElementById("npnCancelar")?.addEventListener("click", (ev) => {
    ev.preventDefault();
    confirmarAccion("CANCELAR");
  });
  document.querySelectorAll("[data-npn-exit]").forEach(link => {
    link.addEventListener("click", async (ev) => {
      if (!npnIsDirty) return;
      ev.preventDefault();
      // Antes: confirmación nativa al salir sin guardar.
      const ok = await uiConfirm({
        title: "Salir sin guardar",
        message: "¿Deseas salir sin guardar los cambios?",
        confirmText: "Salir",
        cancelText: "Volver",
        variant: "warning"
      });
      if (ok) {
        window.location.href = link.href;
      }
    });
  });
  document.getElementById("npnDescuentoBtn")?.addEventListener("click", () => abrirAjusteModal("DESCUENTO"));
  document.getElementById("npnIncrementoBtn")?.addEventListener("click", () => abrirAjusteModal("INCREMENTO"));
  document.getElementById("npnQuitarAjuste")?.addEventListener("click", limpiarAjuste);
  document.getElementById("npnAjusteAplicar")?.addEventListener("click", aplicarAjusteDesdeModal);
  document.getElementById("npnAjusteForma")?.addEventListener("change", () => {
    const err = document.getElementById("npnAjusteError");
    if (err) err.textContent = "";
    markDirty();
  });
  document.getElementById("npnVendedor")?.addEventListener("change", () => {
    npnState.vendedorId = Number(document.getElementById("npnVendedor").value) || null;
    validarBotonesAccion();
    markDirty();
  });
  document.getElementById("npnDireccion")?.addEventListener("input", markDirty);
  document.getElementById("npnTrasladoOrigen")?.addEventListener("change", () => {
    ajustarDestinoTraslado();
    actualizarPreviewTraslado();
  });
  document.getElementById("npnTrasladoDestino")?.addEventListener("change", actualizarPreviewTraslado);
  document.getElementById("npnTrasladoCantidad")?.addEventListener("input", actualizarPreviewTraslado);
  document.getElementById("npnConfirmarTraslado")?.addEventListener("click", confirmarTraslado);
}

async function inicializarPaginaNotaPedido(force) {
  const loadToken = ++npnPageLoadToken;
  const idParam = new URLSearchParams(window.location.search).get("id");
  if (idParam && !Number.isNaN(Number(idParam))) {
    npnState.notaId = Number(idParam);
  }
  const needsData = force
    || !clientesCache.length
    || !vendedoresCache.length
    || !npnState.almacenes.length
    || Boolean(npnState.notaId);
  if (needsData) {
    setNotaPedidoLoadingState(true, false, "");
  }
  const errores = [];
  const pendientes = [
    cargarClientesCache(force).catch(() => errores.push("clientes")),
    cargarVendedores(force).catch(() => errores.push("vendedores")),
    ensureAlmacenes(force).catch(() => errores.push("almacenes"))
  ];
  try {
    await Promise.all(pendientes);
  } catch (_) {
    // errores ya capturados
  }
  if (!isNotaPedidoActive(loadToken)) return;
  if (!npnState.notaId) {
    loadNextNumber(true);
  } else {
    await cargarNotaExistente(npnState.notaId, loadToken);
  }
  if (!isNotaPedidoActive(loadToken)) return;
  if (errores.length) {
    setNotaPedidoLoadingState(true, true, "No se pudieron cargar datos iniciales. Reintenta.");
    return;
  }
  setNotaPedidoLoadingState(false, false, "");
  toggleCrearOtraNota(false);
  resetDirty();
}

function isNotaPedidoActive(loadToken) {
  return npnPageActive && loadToken === npnPageLoadToken;
}

function setNotaPedidoLoadingState(loading, showRetry, errorMessage) {
  npnPageLoading = loading;
  const overlay = document.getElementById("npnPageLoader");
  if (overlay) {
    overlay.classList.toggle("d-none", !loading);
  }
  const errorEl = document.getElementById("npnPageLoaderError");
  if (errorEl) {
    if (errorMessage) {
      errorEl.textContent = errorMessage;
      errorEl.classList.remove("d-none");
    } else {
      errorEl.textContent = "";
      errorEl.classList.add("d-none");
    }
  }
  const retryBtn = document.getElementById("npnPageRetryBtn");
  if (retryBtn) {
    retryBtn.classList.toggle("d-none", !showRetry);
    retryBtn.disabled = !showRetry;
  }
  const panel = document.querySelector(".npn-panel");
  if (panel) {
    panel.querySelectorAll("input, select, textarea, button").forEach(el => {
      if (el.hasAttribute("data-keep-enabled")) return;
      if (loading) {
        el.setAttribute("disabled", "disabled");
      } else {
        el.removeAttribute("disabled");
      }
    });
  }
}

function setActionLoadingState(isLoading, options = {}) {
  npnActionInProgress = isLoading;
  const setButtonLoading = (btn, label) => {
    if (!btn) return;
    if (btn.dataset.npnOriginalLabel == null) {
      btn.dataset.npnOriginalLabel = btn.innerHTML;
    }
    btn.dataset.npnLoading = "1";
    btn.innerHTML = `<span class="spinner-border spinner-border-sm me-2" role="status" aria-hidden="true"></span>${label}`;
  };
  if (isLoading && options.buttonId) {
    setButtonLoading(document.getElementById(options.buttonId), options.label || "Procesando...");
  }
  if (!isLoading) {
    document.querySelectorAll("[data-npn-loading='1']").forEach(btn => {
      btn.innerHTML = btn.dataset.npnOriginalLabel || btn.innerHTML;
      btn.removeAttribute("data-npn-loading");
    });
  }

  document.querySelectorAll(".npn-panel button, .npn-panel a").forEach(el => {
    if (isLoading) {
      if (el.tagName === "BUTTON") {
        el.setAttribute("disabled", "disabled");
      } else {
        el.setAttribute("aria-disabled", "true");
        el.classList.add("disabled");
      }
    } else {
      if (el.tagName === "BUTTON") {
        el.removeAttribute("disabled");
      } else {
        el.removeAttribute("aria-disabled");
        el.classList.remove("disabled");
      }
    }
  });
}

function formatDateInputLima(value) {
  const d = window.DateUtils && window.DateUtils._parseToDate
    ? window.DateUtils._parseToDate(value)
    : (value instanceof Date ? value : new Date(value));

  if (!d || Number.isNaN(d.getTime())) return "";

  return new Intl.DateTimeFormat("en-CA", {
    timeZone: "America/Lima",
    year: "numeric",
    month: "2-digit",
    day: "2-digit",
  }).format(d);
}

function setFechaHoy() {
  const input = document.getElementById("npnFecha");
  if (input) input.value = formatDateInputLima(new Date());
}

function formatFechaInput(valor) {
  return formatDateInputLima(valor);
}

async function loadNextNumber(updateBadge) {
  const defaults = { serie: "C001", correlativo: null, numero: "Pendiente" };
  npnState.next = defaults;
  const serieInput = document.getElementById("npnSerie");
  const numInput = document.getElementById("npnNumero");
  if (serieInput) serieInput.value = npnState.next?.serie || defaults.serie;
  if (numInput && updateBadge) numInput.value = npnState.next?.numero || defaults.numero;
  validarBotonesAccion();
}

async function cargarNotaExistente(id, loadToken) {
  try {
    const resp = await window.http.get(`/api/nota-pedido/${id}`);
    if (loadToken && !isNotaPedidoActive(loadToken)) return;
    const nota = normalizarNotaPedido(resp.data);
    // DEBUG: activar temporalmente para inspeccionar payloads reales.
    const DEBUG = false;
    if (DEBUG) {
      console.group("DEBUG NotaPedido");
      console.log("raw", resp.data);
      console.log("normalizada", nota);
    }
    if (!nota || !nota.id) {
      toastInfo("Nota de pedido no encontrada.");
      return;
    }
    npnState.notaId = nota.id;
    npnState.notaEstado = nota.estado || null;
    npnState.next = { serie: nota.serie, correlativo: nota.correlativo, numero: nota.numero };
    const serieInput = document.getElementById("npnSerie");
    if (serieInput) serieInput.value = nota.serie || "C001";
    const numInput = document.getElementById("npnNumero");
    if (numInput) {
      const numeroReal = construirNumeroNota(nota);
      numInput.value = numeroReal || "Pendiente";
    }
    const fechaInput = document.getElementById("npnFecha");
    if (fechaInput && nota.fechaCreacion) {
      const fechaFormateada = formatFechaInput(nota.fechaCreacion);
      if (fechaFormateada) fechaInput.value = fechaFormateada;
    }
    const clienteCache = clientesCache.find(c => Number(c.id) === Number(nota.clienteId));
    const personaCodigo = nota.clienteTipoPersonaCodigo || clienteCache?.tipoPersonaCodigo || "";
    const docNumero = clienteCache?.numeroDocumento || nota.clienteDocumento || "";
    const docTipoNombre = clienteCache?.tipoDocumentoNombre || "Documento";
    const rucCliente = nota.clienteRuc || clienteCache?.ruc || "";
    const docInicial = resolveDocumentoInicial({
      tipoPersonaCodigo: personaCodigo,
      numeroDocumento: docNumero,
      docTipoNombre,
      ruc: rucCliente
    });
    npnState.cliente = {
      id: nota.clienteId,
      nombre: nota.clienteNombre || "",
      doc: docInicial.numero,
      docTipo: docInicial.tipo,
      docTipoNombre,
      numeroDocumento: docNumero,
      direccion: nota.clienteDireccion || "",
      tipoClienteId: nota.clienteTipoId != null ? Number(nota.clienteTipoId) : null,
      tipoPersonaCodigo: personaCodigo || "",
      ruc: rucCliente
    };
    const buscarInput = document.getElementById("npnClienteBuscar");
    if (buscarInput) buscarInput.value = npnState.cliente.nombre || "";
    renderDocumentoClienteSelect();
    const nombreInput = document.getElementById("npnClienteNombre");
    if (nombreInput) nombreInput.value = npnState.cliente.nombre || "";
    const dirInput = document.getElementById("npnDireccion");
    if (dirInput) dirInput.value = nota.clienteDireccion || dirInput.value || "";
    limpiarResultadosClientes();
    renderProductos(npnState.catalogLista || []);

    npnState.vendedorId = nota.funcionarioId ? Number(nota.funcionarioId) : null;
    const vendedorSel = document.getElementById("npnVendedor");
    if (vendedorSel) vendedorSel.value = npnState.vendedorId || "";
    renderAuditoriaNota(nota);

    npnState.ajuste = {
      tipo: nota.ajusteTipo || null,
      forma: nota.ajusteForma || "PORCENTAJE",
      valor: nota.ajusteValor != null ? Number(nota.ajusteValor) : null,
      monto: Number(nota.ajusteMonto || 0)
    };
    const totalFinal = Number(nota.total || 0);
    const ajusteMonto = Number(nota.ajusteMonto || 0);
    const totalBruto = roundTo(totalFinal - ajusteMonto, 2);
    npnState.totalesCache = {
      subtotal: Number(nota.subtotal || 0),
      igv: Number(nota.igv || 0),
      total: totalFinal,
      ajusteMonto,
      totalBruto
    };
    npnState.totalesFromBackend = true;
    npnState.totalesPrecargaCalculados = true;
    const ajusteFormaSel = document.getElementById("npnAjusteForma");
    if (ajusteFormaSel && npnState.ajuste.forma) {
      ajusteFormaSel.value = npnState.ajuste.forma;
    }

    const { lista: detalles, fuente } = normalizarDetallesNota(nota);
    if (DEBUG) {
      console.log("detallesFuente", fuente);
      console.log("detallesCount", detalles.length);
      console.log("precarga_detalles_count", detalles.length);
    }
    if (!detalles.length) {
      mostrarMensajeSinDetalles();
    }
    npnState.cart = detalles.map(det => {
      const item = normalizarDetalleItem(det);
      const productoId = item.productoId;
      const retiros = Array.isArray(det.retiros)
        ? det.retiros.map(r => ({
          almacenId: Number(r.almacenId),
          cantidad: Number(r.cantidad)
        }))
        : [];
      if (productoId && !npnState.productos.has(productoId)) {
        const placeholder = {
          id: productoId,
          nombre: item.productoNombre || "",
          codigoInventario: item.productoSku || "",
          stockPorAlmacen: item.stockPorAlmacen || []
        };
        const tipoPrecio = (item.precioTipo || "").toUpperCase();
        const base = item.precioBase != null ? Number(item.precioBase) : null;
        if (base != null) {
          if (tipoPrecio === "MAYOR") {
            placeholder.precioMayor = base;
          } else if (tipoPrecio === "PREFERENCIAL") {
            placeholder.precioPreferencial = base;
          } else if (tipoPrecio === "R") {
            placeholder.precioR = base;
          } else if (tipoPrecio === "OFERTA") {
            placeholder.precioOferta = base;
          } else {
            placeholder.precioUnitario = base;
          }
        }
        npnState.productos.set(productoId, {
          ...placeholder
        });
      }
      return {
        productoId,
        nombre: item.productoNombre || "",
        sku: item.productoSku || "",
        precioUnitario: Number(item.precioUnitario || 0),
        cantidad: Number(item.cantidad || 0),
        retiros,
        precioTipo: item.precioTipo || "UNITARIO",
        precioBase: item.precioBase != null ? Number(item.precioBase) : null,
        ajusteMonto: item.ajusteMonto != null ? Number(item.ajusteMonto) : null,
        totalAjustado: item.totalAjustado != null ? Number(item.totalAjustado) : null
      };
    });
    if (DEBUG) {
      console.log("carrito_count", npnState.cart.length);
      console.groupEnd();
    }
    renderCarrito();
    npnState.totalesPrecargaCalculados = false;
    recalcularTotales();
    renderTotales();
    const comprobanteEstado = (nota.comprobanteEstado || "").toUpperCase();
    const cerrada = comprobanteEstado === "EMITIDA"
      || comprobanteEstado === "ANULADO_POR_BAJA"
      || comprobanteEstado === "ANULADO_POR_NC";
    const esEditable = nota.estado === "PENDIENTE" && !cerrada;
    aplicarModoLectura(!esEditable);
    if (cerrada) {
      toastInfo(`NP cerrada: comprobante ${comprobanteEstado}`);
    }
    validarBotonesAccion();
    resetDirty();
  } catch (e) {
    console.error("Error cargando nota existente", e?.response?.data || e);
    const msg = e?.response?.data?.message || "No se pudo cargar la nota de pedido.";
    toastError(msg);
    setTimeout(() => window.location.href = "/nota-pedido", 1800);
  }
}

function normalizarNotaPedido(payload) {
  if (!payload) return null;
  if (payload.id) return payload;
  if (payload.data && payload.data.id) return payload.data;
  if (payload.content && payload.content.id) return payload.content;
  return payload;
}

function renderAuditoriaNota(nota) {
  const creadoEl = document.getElementById("npnCreadoPor");
  const aprobadoRow = document.getElementById("npnAprobadoPorRow");
  const aprobadoEl = document.getElementById("npnAprobadoPor");
  const creado = nota?.creadoPorNombre || "-";
  const aprobado = nota?.aprobadoPorNombre || "";
  if (creadoEl) creadoEl.textContent = creado || "-";
  if (aprobado && aprobadoRow && aprobadoEl) {
    aprobadoEl.textContent = aprobado;
    aprobadoRow.classList.remove("d-none");
  } else if (aprobadoRow) {
    if (aprobadoEl) aprobadoEl.textContent = "-";
    aprobadoRow.classList.add("d-none");
  }
}

function normalizarDetallesNota(nota) {
  const candidatos = [
    { nombre: "detalles", valor: nota?.detalles },
    { nombre: "detalleProductos", valor: nota?.detalleProductos },
    { nombre: "detalle", valor: nota?.detalle },
    { nombre: "items", valor: nota?.items }
  ];
  const item = candidatos.find(c => Array.isArray(c.valor));
  if (item) return { lista: item.valor, fuente: item.nombre };
  const posibleObjeto = candidatos.find(c => c.valor && typeof c.valor === "object");
  return posibleObjeto
    ? { lista: Object.values(posibleObjeto.valor), fuente: posibleObjeto.nombre }
    : { lista: [], fuente: "none" };
}

function normalizarDetalleItem(det) {
  const producto = det?.producto || det?.itemProducto || null;
  return {
    productoId: det?.productoId || producto?.id || null,
    productoNombre: det?.productoNombre || producto?.nombre || det?.nombre || "",
    productoSku: det?.productoSku || producto?.codigoInventario || det?.sku || "",
    cantidad: det?.cantidad ?? det?.qty ?? 0,
    precioUnitario: det?.precioUnitario ?? det?.precio_unitario ?? det?.precio ?? 0,
    precioTipo: det?.precioTipo || det?.precio_tipo || det?.tipoPrecio || "UNITARIO",
    precioBase: det?.precioBase ?? det?.precio_base ?? null,
    subtotalItem: det?.subtotalItem ?? det?.subtotal_item ?? null,
    igvItem: det?.igvItem ?? det?.igv_item ?? null,
    totalItem: det?.totalItem ?? det?.total_item ?? null,
    igvPorcentaje: det?.igvPorcentaje ?? det?.igv_porcentaje ?? null,
    precioIncluyeIgv: det?.precioIncluyeIgv ?? det?.precio_incluye_igv ?? null,
    descuentoTipo: det?.descuentoTipo ?? det?.descuento_tipo ?? null,
    descuentoValor: det?.descuentoValor ?? det?.descuento_valor ?? null,
    incrementoTipo: det?.incrementoTipo ?? det?.incremento_tipo ?? null,
    incrementoValor: det?.incrementoValor ?? det?.incremento_valor ?? null,
    stockPorAlmacen: det?.stockPorAlmacen || producto?.stockPorAlmacen || [],
    ajusteMonto: det?.ajusteMonto ?? det?.ajuste_monto ?? null,
    totalAjustado: det?.totalAjustado ?? det?.total_ajustado ?? null
  };
}

function mostrarMensajeSinDetalles() {
  const tbody = document.getElementById("npnCarritoBody");
  if (!tbody) return;
  tbody.innerHTML = `<tr><td colspan="4" class="text-center text-warning py-3">No se encontraron productos en esta Nota de Pedido (ver consola).</td></tr>`;
}

function construirDetallesPayload(cart) {
  return (cart || []).map(item => ({
    productoId: Number(item.productoId),
    cantidad: Number(item.cantidad),
    precioUnitario: Number(item.precioUnitario),
    precioTipo: item.precioTipo || "UNITARIO",
    retiros: item.retiros
  }));
}

function recalcularTotales() {
  npnState.totalesCache = actualizarTotales();
  npnState.totalesPrecargaCalculados = true;
}

function renderTotales() {
  if (!npnState.totalesCache) {
    npnState.totalesCache = actualizarTotales();
    return;
  }
  const totalBruto = npnState.totalesCache.totalBruto || 0;
  const subtotalAjustado = npnState.totalesCache.subtotal || 0;
  const igv = npnState.totalesCache.igv || 0;
  const total = npnState.totalesCache.total || 0;
  document.getElementById("npnSubtotal").textContent = formatMoney(subtotalAjustado);
  document.getElementById("npnIgv").textContent = formatMoney(igv);
  document.getElementById("npnTotal").textContent = formatMoney(total);
  renderAjusteInfo(totalBruto);
}

async function cargarVendedores(force = false) {
  if (!force && vendedoresCache.length) {
    renderVendedoresSelect();
    return vendedoresCache;
  }
  if (!force && vendedoresCachePromise) {
    await vendedoresCachePromise;
    renderVendedoresSelect();
    return vendedoresCache;
  }
  vendedoresCachePromise = window.http.get("/api/funcionarios/vendedores")
    .then(resp => {
      vendedoresCache = Array.isArray(resp.data) ? resp.data : [];
      return vendedoresCache;
    })
    .catch(e => {
      console.error("No se pudieron cargar vendedores", e);
      vendedoresCache = [];
      return vendedoresCache;
    })
    .finally(() => {
      vendedoresCachePromise = null;
    });
  await vendedoresCachePromise;
  renderVendedoresSelect();
  return vendedoresCache;
}

function renderVendedoresSelect() {
  const sel = document.getElementById("npnVendedor");
  if (sel) {
    const opciones = ['<option value="">Seleccione vendedor</option>'].concat(
      vendedoresCache.map(v => `<option value="${v.id}">${esc(v.nombreCompleto || "")}</option>`)
    );
    sel.innerHTML = opciones.join("");
    sel.value = npnState.vendedorId || "";
  }
  validarBotonesAccion();
}

function programarBusquedaCliente() {
  if (npnState.readOnly) return;
  const termino = (document.getElementById("npnClienteBuscar").value || "").trim();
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
  if (npnState.readOnly) return;
  const cont = document.getElementById("npnClienteResultados");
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
  if (npnState.readOnly) return;
  const cont = document.getElementById("npnClienteResultados");
  if (!cont) return;
  if (!lista.length) {
    cont.innerHTML = '<div class="list-group-item text-muted small">Sin resultados</div>';
    cont.classList.add("show");
    return;
  }
  cont.innerHTML = lista.map(c => {
    const nombre = resolverNombreCliente(c);
    const docNumero = (c.numeroDocumento || "").toString().trim();
    const docTipo = (c.tipoDocumentoNombre || "Documento").toString().trim();
    const docPreview = docNumero || (c.ruc || "-");
    const direccion = c.direccion || "";
    const persona = (c.tipoPersonaCodigo || "").toUpperCase();
    const ruc = persona === "JURIDICA" ? (docNumero || "") : (c.ruc || "");
    return `<button type="button" class="list-group-item list-group-item-action"
              data-id="${escAttr(c.id)}"
              data-nombre="${escAttr(nombre)}"
              data-doc-numero="${escAttr(docNumero)}"
              data-doc-tipo="${escAttr(docTipo)}"
              data-dir="${escAttr(direccion)}"
              data-tipo-cliente="${c.tipoClienteId != null ? c.tipoClienteId : ""}"
              data-tipo-persona="${escAttr(persona)}"
              data-ruc="${escAttr(ruc)}">
              ${esc(nombre)} <span class="text-muted small">(${esc(docPreview)})</span>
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
  if (npnState.readOnly) return;
  const id = Number(btn.getAttribute("data-id"));
  const personaCodigo = btn.getAttribute("data-tipo-persona") || "";
  const docNumero = btn.getAttribute("data-doc-numero") || "";
  const docTipoNombre = btn.getAttribute("data-doc-tipo") || "Documento";
  const ruc = btn.getAttribute("data-ruc") || "";
  const docInicial = resolveDocumentoInicial({
    tipoPersonaCodigo: personaCodigo,
    numeroDocumento: docNumero,
    docTipoNombre,
    ruc
  });
  npnState.cliente = {
    id,
    nombre: btn.getAttribute("data-nombre") || "",
    doc: docInicial.numero,
    docTipo: docInicial.tipo,
    docTipoNombre,
    numeroDocumento: docNumero,
    direccion: btn.getAttribute("data-dir") || "",
    tipoClienteId: Number(btn.getAttribute("data-tipo-cliente")) || null,
    tipoPersonaCodigo: personaCodigo,
    ruc
  };
  const idInput = document.getElementById("npnClienteId");
  if (idInput) idInput.value = id ? String(id) : "";
  renderDocumentoClienteSelect();
  document.getElementById("npnClienteNombre").value = npnState.cliente.nombre;
  const dirInput = document.getElementById("npnDireccion");
  if (dirInput) {
    dirInput.value = npnState.cliente.direccion || "";
  }
  markDirty();
  if (clienteHideTimer) clearTimeout(clienteHideTimer);
  limpiarResultadosClientes();
  renderProductos(npnState.catalogLista || []);
}

function resolveDocumentoInicial(info) {
  if (!info) return { tipo: "", numero: "" };
  const persona = (info.tipoPersonaCodigo || "").toUpperCase();
  const docNumero = (info.numeroDocumento || "").toString().trim();
  const docTipo = (info.docTipoNombre || info.docTipo || "Documento").toString().trim() || "Documento";
  const ruc = (info.ruc || "").toString().trim();
  if (persona === "JURIDICA") {
    const numero = docNumero || ruc;
    return { tipo: numero ? "RUC" : "", numero };
  }
  if (docNumero) {
    return { tipo: docTipo, numero: docNumero };
  }
  if (ruc) {
    return { tipo: "RUC", numero: ruc };
  }
  return { tipo: "", numero: "" };
}

function obtenerDocumentosCliente(cliente) {
  if (!cliente) return { persona: "", docs: [] };
  const persona = (cliente.tipoPersonaCodigo || "").toUpperCase();
  const docNumero = (cliente.numeroDocumento || "").toString().trim();
  const docTipo = (cliente.docTipoNombre || cliente.docTipo || "Documento").toString().trim() || "Documento";
  const ruc = (cliente.ruc || "").toString().trim();
  const docs = [];
  if (persona === "JURIDICA") {
    const numero = docNumero || ruc;
    if (numero) docs.push({ tipo: "RUC", numero });
  } else {
    if (docNumero) docs.push({ tipo: docTipo, numero: docNumero });
    if (ruc && ruc !== docNumero) docs.push({ tipo: "RUC", numero: ruc });
    if (!docs.length && ruc) docs.push({ tipo: "RUC", numero: ruc });
  }
  return { persona, docs };
}

function buildDocOptionValue(tipo, numero) {
  const tipoTexto = (tipo || "").toString().trim().toUpperCase();
  const numeroTexto = (numero || "").toString().trim();
  if (!numeroTexto) return "";
  return `${tipoTexto}:${numeroTexto}`;
}

function parseDocOptionValue(value) {
  const raw = String(value || "");
  const idx = raw.indexOf(":");
  if (idx === -1) return { tipo: "", numero: raw };
  return { tipo: raw.slice(0, idx), numero: raw.slice(idx + 1) };
}

function aplicarDocumentoSeleccion(value) {
  if (!npnState.cliente) return;
  const { tipo, numero } = parseDocOptionValue(value);
  npnState.cliente.doc = numero || "";
  npnState.cliente.docTipo = tipo || "";
}

function renderDocumentoClienteSelect() {
  const select = document.getElementById("npnClienteDocumento");
  if (!select) return;
  if (!npnState.cliente) {
    resetDocumentoClienteSelect();
    return;
  }
  const { persona, docs } = obtenerDocumentosCliente(npnState.cliente);
  const opciones = ['<option value="">Opcional</option>']
    .concat(docs.map(doc => {
      const value = buildDocOptionValue(doc.tipo, doc.numero);
      const label = `${doc.tipo} - ${doc.numero}`;
      return `<option value="${escAttr(value)}">${esc(label)}</option>`;
    }));
  select.innerHTML = opciones.join("");
  select.disabled = npnState.readOnly || persona === "JURIDICA";
  const preferValue = npnState.cliente.doc
    ? buildDocOptionValue(npnState.cliente.docTipo || docs[0]?.tipo || "", npnState.cliente.doc)
    : "";
  const hasPrefer = preferValue && Array.from(select.options).some(opt => opt.value === preferValue);
  if (hasPrefer) {
    select.value = preferValue;
  } else if (!npnState.cliente.doc) {
    select.value = "";
  } else if (docs.length) {
    select.value = buildDocOptionValue(docs[0].tipo, docs[0].numero);
  } else {
    select.value = "";
  }
  aplicarDocumentoSeleccion(select.value);
}

function resetDocumentoClienteSelect() {
  const select = document.getElementById("npnClienteDocumento");
  if (!select) return;
  select.innerHTML = '<option value="">Opcional</option>';
  select.value = "";
  select.disabled = true;
}

function clientePuedeUsarOferta() {
  return true;
}

function limpiarResultadosClientes() {
  const cont = document.getElementById("npnClienteResultados");
  if (cont) {
    cont.innerHTML = "";
    cont.classList.remove("show");
  }
}

function limpiarSeleccionCliente() {
  npnState.cliente = null;
  const buscarInput = document.getElementById("npnClienteBuscar");
  if (buscarInput && buscarInput.value) return;
  const nombreInput = document.getElementById("npnClienteNombre");
  const idInput = document.getElementById("npnClienteId");
  resetDocumentoClienteSelect();
  if (nombreInput) nombreInput.value = "";
  if (idInput) idInput.value = "";
}

async function cargarClientesCache(force = false) {
  if (!force && clientesCache.length) {
    return clientesCache;
  }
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
      return clientesCache;
    })
    .finally(() => {
      clientesCachePromise = null;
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

function mostrarResultadosClientes(show) {
  const cont = document.getElementById("npnClienteResultados");
  if (!cont) return;
  if (show && cont.innerHTML.trim()) {
    cont.classList.add("show");
  } else {
    cont.classList.remove("show");
  }
}

function resetCatalogo() {
  const input = document.getElementById("npnCatalogSearch");
  if (input) input.value = "";
  buscarProductos(true);
}

function maxProductosAlcanzado() {
  return npnState.cart.length >= MAX_NP_PRODUCTOS;
}

function productoEnCarrito(productoId) {
  return npnState.cart.some(item => item.productoId === productoId);
}

function bindCatalogScroll() {
  if (npnCatalogScrollBound) return;
  const modalBody = document.querySelector("#npnCatalogModal .modal-body");
  if (!modalBody) return;
  modalBody.addEventListener("scroll", onCatalogScroll, { passive: true });
  npnCatalogScrollBound = true;
}

function onCatalogScroll(ev) {
  const el = ev.target;
  if (!el) return;
  if (npnCatalogState.loading || !npnCatalogState.hasMore) return;
  const threshold = 140;
  if (el.scrollTop + el.clientHeight >= el.scrollHeight - threshold) {
    cargarCatalogoPagina();
  }
}

function abortCatalogRequest() {
  if (npnCatalogState.abortController) {
    npnCatalogState.abortController.abort();
    npnCatalogState.abortController = null;
  }
}

function resetCatalogoState(query) {
  abortCatalogRequest();
  npnCatalogState.page = 0;
  npnCatalogState.query = query;
  npnCatalogState.loading = false;
  npnCatalogState.hasMore = true;
  npnCatalogState.error = "";
  npnCatalogState.loadedIds = new Set();
  npnState.catalogLista = [];
}

function buscarProductos(force = false) {
  if (npnState.readOnly) return;
  const query = (document.getElementById("npnCatalogSearch")?.value || "").trim();
  if (force || query !== npnCatalogState.query) {
    resetCatalogoState(query);
  }
  cargarCatalogoPagina();
}

async function cargarCatalogoPagina() {
  if (npnState.readOnly) return;
  if (npnCatalogState.loading || !npnCatalogState.hasMore) return;
  npnCatalogState.loading = true;
  npnCatalogState.error = "";
  const token = ++npnCatalogState.requestToken;
  const controller = new AbortController();
  npnCatalogState.abortController = controller;
  renderProductos(npnState.catalogLista || []);
  try {
    const resp = await window.http.get("/api/catalogo/productos", {
      params: {
        query: npnCatalogState.query,
        page: npnCatalogState.page,
        size: npnCatalogState.size
      },
      signal: controller.signal
    });
    if (token !== npnCatalogState.requestToken) return;
    const payload = resp?.data ?? {};
    const items = Array.isArray(payload) ? payload : (payload.content || []);
    const nuevos = [];
    for (const item of items) {
      if (!item || item.id == null) continue;
      if (npnCatalogState.loadedIds.has(item.id)) continue;
      npnCatalogState.loadedIds.add(item.id);
      nuevos.push(item);
    }
    npnState.catalogLista = npnState.catalogLista.concat(nuevos);
    const totalPages = typeof payload.totalPages === "number" ? payload.totalPages : null;
    const totalElements = typeof payload.totalElements === "number" ? payload.totalElements : null;
    if (totalPages != null) {
      npnCatalogState.hasMore = npnCatalogState.page + 1 < totalPages;
    } else if (totalElements != null) {
      npnCatalogState.hasMore = npnState.catalogLista.length < totalElements;
    } else {
      npnCatalogState.hasMore = items.length === npnCatalogState.size;
    }
    if (items.length > 0) {
      npnCatalogState.page += 1;
    } else {
      npnCatalogState.hasMore = false;
    }
  } catch (e) {
    if (e?.code === "ERR_CANCELED") {
      return;
    }
    console.error("Error listando productos", e);
    npnCatalogState.error = "No se pudo cargar el catálogo";
  } finally {
    if (token === npnCatalogState.requestToken) {
      npnCatalogState.loading = false;
      npnCatalogState.abortController = null;
      renderProductos(npnState.catalogLista || []);
    }
  }
}

function obtenerStockTotalActivo(producto) {
  if (!producto) return 0;
  const activos = new Set((npnState.almacenes || []).map(a => Number(a.id)));
  const lista = producto.stockPorAlmacen || [];
  if (!activos.size) {
    return lista.reduce((acc, s) => acc + (Number(s.stock) || 0), 0);
  }
  return lista.reduce((acc, s) => {
    if (!activos.has(Number(s.almacenId))) return acc;
    return acc + (Number(s.stock) || 0);
  }, 0);
}

function abrirCatalogoModal() {
  const input = document.getElementById("npnCatalogSearch");
  if (input) input.value = "";
  npnCatalogModal.show();
  buscarProductos(true);
}

function renderProductos(lista) {
  const tbody = document.getElementById("npnCatalogTbody");
  const cards = document.getElementById("npnCatalogCards");
  if (!tbody && !cards) return;
  if (!lista.length) {
    if (npnCatalogState.loading) {
      if (tbody) tbody.innerHTML = renderCatalogoStatusRow("Buscando...");
      if (cards) cards.innerHTML = renderCatalogoStatusCard("Buscando...");
      return;
    }
    if (npnCatalogState.error) {
      if (tbody) tbody.innerHTML = renderCatalogoStatusRow(npnCatalogState.error, true);
      if (cards) cards.innerHTML = renderCatalogoStatusCard(npnCatalogState.error, true);
      return;
    }
    if (tbody) tbody.innerHTML = renderCatalogoStatusRow("Sin coincidencias.");
    if (cards) cards.innerHTML = renderCatalogoStatusCard("Sin coincidencias.");
    return;
  }
  lista.forEach(p => npnState.productos.set(p.id, p));
  npnState.catalogLista = lista;
  const maxReached = maxProductosAlcanzado();
  const rows = [];
  const cardsHtml = [];
  lista.forEach(p => {
    const totalStock = obtenerStockTotalActivo(p);
    const sinStock = totalStock <= 0;
    const yaEnCarrito = productoEnCarrito(p.id);
    const bloqueado = maxReached && !yaEnCarrito;
    const bloqueoMsg = bloqueado ? `Máximo ${MAX_NP_PRODUCTOS} productos por Nota de Pedido` : "";
    const precioGrid = [
      renderPrecioBtn(p, p.precioUnitario, "Unit", "UNITARIO", sinStock, bloqueoMsg, "npn-price-btn--card"),
      renderPrecioBtn(p, p.precioMayor, "Mayor", "MAYOR", sinStock, bloqueoMsg, "npn-price-btn--card"),
      renderPrecioBtn(p, p.precioPreferencial, "Pref", "PREFERENCIAL", sinStock, bloqueoMsg, "npn-price-btn--card"),
      renderPrecioBtn(p, p.precioR, "R", "R", sinStock, bloqueoMsg, "npn-price-btn--card"),
      renderPrecioBtn(p, p.precioOferta, "Oferta", "OFERTA", sinStock, bloqueoMsg, "npn-price-btn--card")
    ].join("");
    const stockHtml = renderStockPills(p, totalStock);
    rows.push(`
      <tr data-id="${p.id}">
        <td>${esc(p.codigoInventario || "")}</td>
        <td><div class="fw-semibold">${esc(p.nombre || "")}</div></td>
        <td class="text-center npn-price-col">${renderPrecioBtn(p, p.precioUnitario, "Unit", "UNITARIO", sinStock, bloqueoMsg)}</td>
        <td class="text-center npn-price-col">${renderPrecioBtn(p, p.precioMayor, "Mayor", "MAYOR", sinStock, bloqueoMsg)}</td>
        <td class="text-center npn-price-col">${renderPrecioBtn(p, p.precioPreferencial, "Pref", "PREFERENCIAL", sinStock, bloqueoMsg)}</td>
        <td class="text-center npn-price-col">${renderPrecioBtn(p, p.precioR, "R", "R", sinStock, bloqueoMsg)}</td>
        <td class="text-center npn-price-col">${renderPrecioBtn(p, p.precioOferta, "Oferta", "OFERTA", sinStock, bloqueoMsg)}</td>
        <td class="text-center">${stockHtml}</td>
        <td class="text-center npn-acciones-col">
          <button type="button"
                  class="btn btn-warning btn-sm text-dark fw-semibold w-100 npn-btn-trasladar"
                  data-producto-id="${p.id}">
            Trasladar
          </button>
        </td>
      </tr>
    `);
    cardsHtml.push(`
      <article class="npn-catalog-card" data-id="${p.id}">
        <div class="npn-catalog-card-header">
          <div>
            <div class="npn-catalog-title">${esc(p.nombre || "")}</div>
            <div class="npn-catalog-sku">SKU: ${esc(p.codigoInventario || "—")}</div>
          </div>
          <div class="npn-catalog-stock-total">
            <span class="npn-catalog-stock-label">Stock total</span>
            <span class="npn-catalog-stock-value">${totalStock}</span>
          </div>
        </div>
        <div class="npn-catalog-price-grid">
          ${precioGrid}
        </div>
        <div class="npn-catalog-stock">
          ${stockHtml}
        </div>
        <div class="npn-catalog-actions">
          <button type="button"
                  class="btn btn-warning btn-sm text-dark fw-semibold npn-btn-trasladar"
                  data-producto-id="${p.id}">
            Trasladar
          </button>
        </div>
      </article>
    `);
  });
  if (npnCatalogState.loading) {
    rows.push(renderCatalogoStatusRow("Cargando..."));
    cardsHtml.push(renderCatalogoStatusCard("Cargando..."));
  } else if (npnCatalogState.error) {
    rows.push(renderCatalogoStatusRow(npnCatalogState.error, true));
    cardsHtml.push(renderCatalogoStatusCard(npnCatalogState.error, true));
  } else if (!npnCatalogState.hasMore) {
    rows.push(renderCatalogoStatusRow("Fin de resultados"));
    cardsHtml.push(renderCatalogoStatusCard("Fin de resultados"));
  }
  if (tbody) tbody.innerHTML = rows.join("");
  if (cards) cards.innerHTML = cardsHtml.join("");

  bindCatalogActions(tbody);
  bindCatalogActions(cards);
}

function renderCatalogoStatusRow(message, isError = false) {
  const cls = isError ? "text-danger" : "text-muted";
  return `<tr class="npn-catalog-status">
            <td colspan="9" class="text-center ${cls} py-3">${esc(message)}</td>
          </tr>`;
}

function renderCatalogoStatusCard(message, isError = false) {
  const cls = isError ? "text-danger" : "text-muted";
  return `<div class="npn-catalog-card npn-catalog-card--status ${cls}">${esc(message)}</div>`;
}

function bindCatalogActions(container) {
  if (!container) return;
  container.querySelectorAll(".npn-price-btn").forEach(btn => {
    btn.addEventListener("click", () => {
      const id = Number(btn.getAttribute("data-id"));
      const precio = parseFloat(btn.getAttribute("data-precio"));
      const tipo = btn.getAttribute("data-tipo") || "UNITARIO";
      if (btn.disabled) return;
      openPriceModal(id, precio, { precioTipo: tipo });
    });
  });
  container.querySelectorAll(".npn-btn-trasladar").forEach(btn => {
    btn.addEventListener("click", () => {
      const id = Number(btn.getAttribute("data-producto-id"));
      if (id) {
        openTrasladoModal(id);
      }
    });
  });
}

// expone función para onclick inline
window.abrirModalTraslado = function (btn) {
  const id = Number(btn?.dataset?.productoId);
  if (id) {
    openTrasladoModal(id);
  }
};

function renderPrecioBtn(producto, precio, etiqueta, tipo, sinStock, bloqueadoMsg, extraClass = "") {
  const tienePrecio = precio != null && precio !== "";
  const valor = tienePrecio && Number.isFinite(Number(precio)) ? Number(precio).toFixed(2) : "";
  const texto = tienePrecio ? `S/. ${valor}` : "S/. -";
  const attrs = [];
  attrs.push(`data-id="${producto.id}"`);
  attrs.push(`data-precio="${tienePrecio ? valor : ""}"`);
  attrs.push(`data-tipo="${tipo}"`);
  if (sinStock) {
    attrs.push("disabled");
    attrs.push('title="Sin stock"');
  } else if (bloqueadoMsg) {
    attrs.push("disabled");
    attrs.push(`title="${escAttr(bloqueadoMsg)}"`);
  }
  const typeClassMap = {
    UNITARIO: "npn-price--unit",
    MAYOR: "npn-price--mayor",
    PREFERENCIAL: "npn-price--pref",
    OFERTA: "npn-price--oferta",
    R: "npn-price--r"
  };
  const iconMap = {
    UNITARIO: "bi-tag",
    MAYOR: "bi-boxes",
    PREFERENCIAL: "bi-award",
    OFERTA: "bi-star-fill",
    R: "bi-cash-coin"
  };
  const typeClass = typeClassMap[tipo] || "npn-price--unit";
  const iconClass = iconMap[tipo] || "bi-tag";
  const classList = ["npn-price-btn", "w-100", typeClass, extraClass].filter(Boolean).join(" ");
  return `<button type="button" class="${classList}" ${attrs.join(" ")}>
            <span class="npn-price-icon"><i class="bi ${iconClass}" aria-hidden="true"></i></span>
            <span class="npn-price-value">${texto}</span>
            <span class="npn-price-type">${etiqueta}</span>
          </button>`;
}

function renderStockPills(producto, totalStock) {
  const activos = new Map((npnState.almacenes || []).map(a => [Number(a.id), a]));
  const stock = (producto.stockPorAlmacen || [])
    .filter(s => activos.has(Number(s.almacenId)));
  if (!stock.length || totalStock <= 0) {
    return '<span class="text-danger small fw-semibold">Sin stock</span>';
  }
  return stock.map(s => {
    const alm = activos.get(Number(s.almacenId));
    return `<span class="npn-stock-pill">${esc(alm?.nombre || s.almacen || "Almacén")} <strong>${s.stock ?? 0}</strong></span>`;
  }).join("");
}

async function ensureAlmacenes(force = false) {
  if (!force && npnState.almacenes.length) return npnState.almacenes;
  if (!force && almacenesCachePromise) {
    return almacenesCachePromise;
  }
  almacenesCachePromise = window.http.get("/api/almacenes/activos")
    .then(resp => {
      npnState.almacenes = Array.isArray(resp.data) ? resp.data : [];
      return npnState.almacenes;
    })
    .catch(e => {
      console.error("No se pudieron cargar almacenes", e);
      npnState.almacenes = [];
      return npnState.almacenes;
    })
    .finally(() => {
      almacenesCachePromise = null;
    });
  return almacenesCachePromise;
}

function obtenerPrecioBaseDesdeProducto(producto, tipo, fallback) {
  if (!producto) return fallback ?? null;
  const key = (tipo || "UNITARIO").toUpperCase();
  const mapa = {
    UNITARIO: producto.precioUnitario,
    MAYOR: producto.precioMayor,
    PREFERENCIAL: producto.precioPreferencial,
    OFERTA: producto.precioOferta,
    R: producto.precioR
  };
  const valor = mapa[key];
  if (valor == null || valor === "") {
    return fallback ?? null;
  }
  const numero = Number(valor);
  if (Number.isNaN(numero)) {
    return fallback ?? null;
  }
  return numero;
}

async function openPriceModal(productoId, precio, opts = {}) {
  if (npnState.readOnly) return;
  const producto = npnState.productos.get(productoId) || opts.productoFallback;
  if (!producto) {
    toast("Producto no disponible en el catálogo actual");
    return;
  }
  const yaEnCarrito = productoEnCarrito(productoId);
  if (!opts.editar && maxProductosAlcanzado() && !yaEnCarrito) {
    toastInfo(`Máximo ${MAX_NP_PRODUCTOS} productos por Nota de Pedido`);
    return;
  }
  if (obtenerStockTotalActivo(producto) <= 0) {
    toast("Producto sin stock en almacenes activos.");
    return;
  }
  const precioTipo = opts.precioTipo || "UNITARIO";
  await ensureAlmacenes();
  const precioBase = obtenerPrecioBaseDesdeProducto(producto, precioTipo, opts.precioBase);
  npnState.seleccion = { productoId, editar: Boolean(opts.editar), precioTipo, precioBase };
  document.getElementById("npnPriceNombre").textContent = producto.nombre || "Producto";
  document.getElementById("npnPriceValor").value = isFinite(precio) ? Number(precio).toFixed(2) : "";
  renderRetirosModal(producto, opts.retiros);
  recalcularPrecioModal();
  npnPriceModal.show();
}

async function openTrasladoModal(productoId) {
  if (npnState.readOnly) return;
  const producto = npnState.productos.get(productoId);
  if (!producto) {
    toast("Producto no disponible");
    return;
  }
  await ensureAlmacenes();
  npnState.traslado = { productoId };
  document.getElementById("npnTrasladoNombre").textContent = producto.nombre || "Producto";
  const selOrigen = document.getElementById("npnTrasladoOrigen");
  const selDestino = document.getElementById("npnTrasladoDestino");
  if (selOrigen && selDestino) {
    const options = npnState.almacenes.map(a => `<option value="${a.id}">${esc(a.nombre || ("Almacén " + a.id))}</option>`).join("");
    selOrigen.innerHTML = options;
    selDestino.innerHTML = options;
    selDestino.setAttribute("disabled", "disabled");
    ajustarDestinoTraslado();
  }
  document.getElementById("npnTrasladoCantidad").value = 1;
  actualizarPreviewTraslado();
  npnTrasladoModal.show();
}

function ajustarDestinoTraslado() {
  const selOrigen = document.getElementById("npnTrasladoOrigen");
  const selDestino = document.getElementById("npnTrasladoDestino");
  if (!selOrigen || !selDestino) return;
  selDestino.setAttribute("disabled", "disabled");
  const origenId = Number(selOrigen.value);
  const destino = npnState.almacenes.find(a => Number(a.id) !== Number(origenId));
  selDestino.value = destino ? String(destino.id) : "";
}

function obtenerStockProductoEnAlmacen(productoId, almacenId) {
  const producto = npnState.productos.get(productoId);
  if (!producto || !producto.stockPorAlmacen) return 0;
  const registro = producto.stockPorAlmacen.find(s => Number(s.almacenId) === Number(almacenId));
  return registro ? (registro.stock || 0) : 0;
}

function actualizarPreviewTraslado() {
  const origenId = Number(document.getElementById("npnTrasladoOrigen")?.value);
  const destinoId = Number(document.getElementById("npnTrasladoDestino")?.value);
  const cantidad = parseInt(document.getElementById("npnTrasladoCantidad")?.value, 10) || 0;
  const productoId = npnState.traslado?.productoId;
  const stockOrigen = obtenerStockProductoEnAlmacen(productoId, origenId);
  const stockDestino = obtenerStockProductoEnAlmacen(productoId, destinoId);
  document.getElementById("npnTrasladoStockOrigen").textContent = stockOrigen;
  document.getElementById("npnTrasladoStockDestino").textContent = stockDestino;
  const finalOrigen = stockOrigen - cantidad;
  const finalDestino = stockDestino + cantidad;
  document.getElementById("npnTrasladoFinalOrigen").textContent = isFinite(finalOrigen) ? finalOrigen : "-";
  document.getElementById("npnTrasladoFinalDestino").textContent = isFinite(finalDestino) ? finalDestino : "-";
  const msgEl = document.getElementById("npnTrasladoMsg");
  const btn = document.getElementById("npnConfirmarTraslado");
  let error = false;
  if (!productoId) {
    error = true;
  }
  if (npnState.almacenes.length < 2) {
    msgEl.textContent = "Solo hay un almacén activo. No se puede trasladar.";
    error = true;
  } else if (!origenId || !destinoId || origenId === destinoId) {
    msgEl.textContent = "Selecciona almacenes distintos.";
    error = true;
  } else if (cantidad <= 0) {
    msgEl.textContent = "Cantidad debe ser mayor a cero.";
    error = true;
  } else if (cantidad > stockOrigen) {
    msgEl.textContent = "Cantidad supera el stock del origen.";
    error = true;
  } else {
    msgEl.textContent = "";
  }
  if (btn) btn.disabled = error;
}

async function confirmarTraslado() {
  if (npnState.readOnly) return;
  const origenId = Number(document.getElementById("npnTrasladoOrigen")?.value);
  const destinoId = Number(document.getElementById("npnTrasladoDestino")?.value);
  const cantidad = parseInt(document.getElementById("npnTrasladoCantidad")?.value, 10) || 0;
  const productoId = npnState.traslado?.productoId;
  actualizarPreviewTraslado();
  const btn = document.getElementById("npnConfirmarTraslado");
  if (btn?.disabled || !productoId) return;
  const payload = { almacenOrigenId: origenId, almacenDestinoId: destinoId, productoId, cantidad };
  try {
    const resp = await window.http.post("/api/stock/traslado", payload);
    const data = resp.data || {};
    actualizarStockProductoLocal(productoId, origenId, destinoId, data.stockOrigen, data.stockDestino, cantidad);
    renderProductos(npnState.catalogLista);
    npnTrasladoModal.hide();
    toastSuccess("Traslado realizado");
  } catch (e) {
    console.error("Error trasladando stock", e);
    const msg = e?.response?.data || "No se pudo completar el traslado";
    toastError(msg);
  }
}

function actualizarStockProductoLocal(productoId, origenId, destinoId, nuevoOrigen, nuevoDestino, cantidadFallback) {
  const prod = npnState.productos.get(productoId);
  if (!prod) return;
  if (!Array.isArray(prod.stockPorAlmacen)) {
    prod.stockPorAlmacen = [];
  }
  const origenEntry = prod.stockPorAlmacen.find(s => Number(s.almacenId) === Number(origenId));
  const destinoEntry = prod.stockPorAlmacen.find(s => Number(s.almacenId) === Number(destinoId));
  if (origenEntry) {
    origenEntry.stock = nuevoOrigen != null ? nuevoOrigen : Math.max((origenEntry.stock || 0) - (cantidadFallback || 0), 0);
  } else {
    prod.stockPorAlmacen.push({ almacenId: origenId, almacen: buscarNombreAlmacen(origenId), stock: nuevoOrigen != null ? nuevoOrigen : 0 });
  }
  if (destinoEntry) {
    destinoEntry.stock = nuevoDestino != null ? nuevoDestino : (destinoEntry.stock || 0) + (cantidadFallback || 0);
  } else {
    prod.stockPorAlmacen.push({ almacenId: destinoId, almacen: buscarNombreAlmacen(destinoId), stock: nuevoDestino != null ? nuevoDestino : (cantidadFallback || 0) });
  }
}

function buscarNombreAlmacen(id) {
  const alm = npnState.almacenes.find(a => Number(a.id) === Number(id));
  return alm?.nombre || `Almacén ${id}`;
}

function renderRetirosModal(producto, retiros) {
  const tbody = document.getElementById("npnPriceRetirosBody");
  const cards = document.getElementById("npnPriceRetirosCards");
  if (!tbody && !cards) return;
  const canUseCards = Boolean(cards) && window.matchMedia && window.matchMedia("(max-width: 991.98px)").matches;
  if (!npnState.almacenes.length) {
    if (tbody) {
      tbody.innerHTML = '<tr><td colspan="3" class="text-center text-muted py-3">No hay almacenes activos.</td></tr>';
    }
    if (cards) {
      cards.innerHTML = '<div class="npn-retiro-card npn-retiro-card--empty text-muted text-center">No hay almacenes activos.</div>';
    }
    return;
  }
  const retirosMap = new Map();
  (retiros || []).forEach(r => retirosMap.set(Number(r.almacenId), Number(r.cantidad)));
  let seeded = false;
  const stockMap = new Map((producto.stockPorAlmacen || []).map(s => [Number(s.almacenId), Number(s.stock) || 0]));
  const rows = [];
  const cardsHtml = [];
  npnState.almacenes.forEach((alm) => {
    const stock = stockMap.get(Number(alm.id)) ?? 0;
    let valor = retirosMap.has(Number(alm.id)) ? retirosMap.get(Number(alm.id)) : 0;
    if (!retiros && !seeded && stock > 0) {
      valor = 1;
      seeded = true;
    }
    const nombre = esc(alm.nombre || `Almacén ${alm.id}`);
    const inputHtml = `<input type="number" class="form-control form-control-sm npn-retiro" min="0" max="${stock}" value="${valor}" data-stock="${stock}">`;
    rows.push(`<tr data-almacen="${alm.id}">
      <td>${nombre}</td>
      <td class="text-center">${stock}</td>
      <td class="text-center">${inputHtml}</td>
    </tr>`);
    cardsHtml.push(`
      <article class="npn-retiro-card" data-almacen="${alm.id}">
        <div class="npn-retiro-header">
          <div class="npn-retiro-name">${nombre}</div>
          <div class="npn-retiro-stock">Stock: <strong>${stock}</strong></div>
        </div>
        <div class="npn-retiro-input">
          <label class="form-label small fw-semibold">Retirar</label>
          ${inputHtml}
        </div>
      </article>
    `);
  });
  if (canUseCards) {
    if (cards) cards.innerHTML = cardsHtml.join("");
    if (tbody) tbody.innerHTML = "";
  } else {
    if (tbody) tbody.innerHTML = rows.join("");
    if (cards) cards.innerHTML = "";
  }
  const scope = canUseCards ? cards : tbody;
  scope?.querySelectorAll(".npn-retiro").forEach(input => {
    input.addEventListener("input", recalcularPrecioModal);
  });
}

function recalcularPrecioModal() {
  const precioInput = document.getElementById("npnPriceValor");
  const retirosInputs = document.querySelectorAll(".npn-retiro");
  const totalLabel = document.getElementById("npnPriceCantidad");
  const subtotalLabel = document.getElementById("npnPriceSubtotal");
  const mensaje = document.getElementById("npnPriceMensaje");
  const btn = document.getElementById("npnConfirmarPrecio");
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
  if (!isFinite(precio)) {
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

async function confirmarSeleccionPrecio() {
  if (npnState.readOnly) return;
  const productoId = npnState.seleccion?.productoId;
  if (!productoId) return;
  const producto = npnState.productos.get(productoId);
  const precio = parseFloat(document.getElementById("npnPriceValor").value);
  const retirosInputs = document.querySelectorAll(".npn-retiro");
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
  if (!isFinite(precio) || total <= 0 || error) {
    toastInfo("Revisa precio y retiros por almacén.");
    return;
  }

  const precioTipo = npnState.seleccion?.precioTipo || "UNITARIO";
  const precioBase = npnState.seleccion?.precioBase != null ? Number(npnState.seleccion.precioBase) : null;

  const item = {
    productoId,
    nombre: producto?.nombre || "",
    sku: producto?.codigoInventario || "",
    precioUnitario: precio,
    cantidad: total,
    retiros,
    precioTipo,
    precioBase
  };
  const editar = Boolean(npnState.seleccion?.editar);
  if (!editar && !productoEnCarrito(productoId) && maxProductosAlcanzado()) {
    toastInfo(`Máximo ${MAX_NP_PRODUCTOS} productos por Nota de Pedido`);
    return;
  }
  if (!editar) {
    const idx = npnState.cart.findIndex(c => c.productoId === productoId);
    if (idx >= 0) {
      const existente = npnState.cart[idx];
      const precioPrevio = Number(existente.precioUnitario || 0);
      const precioNuevo = Number(precio || 0);
      const tipoPrevio = (existente.precioTipo || "").toUpperCase();
      const tipoNuevo = (precioTipo || "").toUpperCase();
      if (precioPrevio === precioNuevo && tipoPrevio === tipoNuevo) {
        toastInfo("Este producto ya está agregado con el mismo precio.");
        return;
      }
      const nombreProducto = producto?.nombre || "Producto";
      const mensaje = `Estás cambiando el precio del producto ${nombreProducto} de ${formatMoney(precioPrevio)} a ${formatMoney(precioNuevo)}. ¿Deseas aceptar?`;
      const ok = await uiConfirm({
        title: "Actualizar precio",
        message: mensaje,
        confirmText: "Sí, cambiar",
        cancelText: "No, mantener",
        variant: "warning"
      });
      if (!ok) {
        return;
      }
      npnState.cart[idx] = {
        ...existente,
        precioUnitario: precio,
        precioTipo,
        precioBase: precioBase != null ? precioBase : existente.precioBase
      };
      markDirty();
      renderCarrito();
      npnState.seleccion = null;
      npnPriceModal.hide();
      return;
    }
  }
  agregarAlCarrito(item, editar);
  npnState.seleccion = null;
  npnPriceModal.hide();
}

function agregarAlCarrito(item, reemplazar) {
  if (npnState.readOnly) return;
  if (!reemplazar && !productoEnCarrito(item.productoId) && maxProductosAlcanzado()) {
    toastInfo(`Máximo ${MAX_NP_PRODUCTOS} productos por Nota de Pedido`);
    return;
  }
  markDirty();
  const idx = npnState.cart.findIndex(c => c.productoId === item.productoId);
  if (idx >= 0) {
    if (reemplazar) {
      npnState.cart[idx] = item;
    } else {
      const prev = npnState.cart[idx];
      const retiros = fusionarRetiros(prev.retiros, item.retiros);
      npnState.cart[idx] = {
        ...prev,
        cantidad: prev.cantidad + item.cantidad,
        precioUnitario: item.precioUnitario,
        retiros,
        precioTipo: item.precioTipo || prev.precioTipo,
        precioBase: item.precioBase != null ? item.precioBase : prev.precioBase
      };
    }
  } else {
    npnState.cart.push(item);
  }
  renderCarrito();
}

function fusionarRetiros(a, b) {
  const mapa = new Map();
  (a || []).forEach(r => mapa.set(r.almacenId, (mapa.get(r.almacenId) || 0) + r.cantidad));
  (b || []).forEach(r => mapa.set(r.almacenId, (mapa.get(r.almacenId) || 0) + r.cantidad));
  return Array.from(mapa.entries()).map(([almacenId, cantidad]) => ({ almacenId, cantidad }));
}

function scheduleCarritoHeightUpdate() {
  if (npnCarritoHeightRaf) {
    cancelAnimationFrame(npnCarritoHeightRaf);
  }
  npnCarritoHeightRaf = requestAnimationFrame(() => {
    npnCarritoHeightRaf = null;
    ajustarAlturaCarrito();
  });
}

function resetCarritoHeight() {
  const wrapper = document.querySelector(".npn-cart-table");
  if (wrapper) {
    wrapper.style.maxHeight = "";
  }
}

function ajustarAlturaCarrito() {
  const wrapper = document.querySelector(".npn-cart-table");
  if (!wrapper) return;
  if (!window.matchMedia || !window.matchMedia("(min-width: 992px)").matches) {
    wrapper.style.maxHeight = "";
    return;
  }
  const tbody = wrapper.querySelector("tbody");
  if (!tbody) return;
  const rows = Array.from(tbody.querySelectorAll("tr"));
  if (!rows.length) {
    wrapper.style.maxHeight = "";
    return;
  }
  const header = wrapper.querySelector("thead");
  const visibleRows = rows.slice(0, NPN_CART_VISIBLE_ROWS);
  let rowsHeight = 0;
  visibleRows.forEach(row => {
    rowsHeight += row.offsetHeight;
  });
  if (!rowsHeight) {
    wrapper.style.maxHeight = "";
    return;
  }
  const headerHeight = header ? header.offsetHeight : 0;
  const borderOffset = wrapper.offsetHeight - wrapper.clientHeight;
  wrapper.style.maxHeight = `${Math.ceil(headerHeight + rowsHeight + borderOffset)}px`;
}

function renderCarrito() {
  const tbody = document.getElementById("npnCarritoBody");
  const cards = document.getElementById("npnCarritoCards");
  if (!tbody && !cards) return;
  actualizarTotales();
  const colCount = 4;
  if (!npnState.cart.length) {
    if (tbody) {
      tbody.innerHTML = `<tr><td colspan="${colCount}" class="text-center text-muted py-3">Agrega productos para continuar.</td></tr>`;
    }
    if (cards) {
      cards.innerHTML = `<div class="npn-carrito-card npn-carrito-card--empty text-muted text-center">Agrega productos para continuar.</div>`;
    }
    resetCarritoHeight();
    return;
  }
  const rows = [];
  const cardsHtml = [];
  npnState.cart.forEach(item => {
    const importe = roundTo((item.cantidad || 0) * (item.precioUnitario || 0), 2);
    const accionesHtml = npnState.readOnly
      ? ""
      : `<div class="npn-item-actions mt-1">
          <button class="btn btn-outline-light npn-cart-edit">Editar</button>
          <button class="btn btn-outline-danger npn-cart-remove">✕</button>
        </div>`;
    const accionesCard = npnState.readOnly
      ? ""
      : `<div class="npn-item-actions npn-carrito-actions">
          <button class="btn btn-outline-light npn-cart-edit">Editar</button>
          <button class="btn btn-outline-danger npn-cart-remove">Quitar</button>
        </div>`;
    rows.push(`<tr data-id="${item.productoId}">
      <td class="npn-cantidad-cell">
        <div class="npn-cantidad-value">${item.cantidad}</div>
        ${renderResumenRetiros(item)}
      </td>
      <td>
        <div class="fw-semibold">${esc(item.nombre || "")}</div>
        <div class="text-muted small">${esc(item.sku || "")}</div>
        ${accionesHtml}
      </td>
      <td class="text-end">${formatMoney(item.precioUnitario)}</td>
      <td class="text-end fw-semibold">${formatMoney(importe)}</td>
    </tr>`);
    cardsHtml.push(`
      <article class="npn-carrito-card" data-id="${item.productoId}">
        <div class="npn-carrito-header">
          <div>
            <div class="npn-carrito-title">${esc(item.nombre || "")}</div>
            <div class="npn-carrito-sku">${esc(item.sku || "")}</div>
          </div>
          <div class="npn-carrito-total">${formatMoney(importe)}</div>
        </div>
        <div class="npn-carrito-meta">
          <div class="npn-carrito-meta-row">
            <span class="npn-carrito-meta-label">Cantidad</span>
            <span class="npn-carrito-meta-value">${item.cantidad}</span>
          </div>
          <div class="npn-carrito-meta-row">
            <span class="npn-carrito-meta-label">Precio</span>
            <span class="npn-carrito-meta-value">${formatMoney(item.precioUnitario)}</span>
          </div>
          <div class="npn-carrito-meta-row">
            <span class="npn-carrito-meta-label">Retiros</span>
            <div class="npn-carrito-meta-value">${renderResumenRetiros(item)}</div>
          </div>
        </div>
        ${accionesCard}
      </article>
    `);
  });
  if (tbody) tbody.innerHTML = rows.join("");
  if (cards) cards.innerHTML = cardsHtml.join("");

  if (!npnState.readOnly) {
    bindCarritoActions(tbody);
    bindCarritoActions(cards);
  }
  scheduleCarritoHeightUpdate();
}

function bindCarritoActions(container) {
  if (!container) return;
  container.querySelectorAll(".npn-cart-remove").forEach(btn => {
    btn.addEventListener("click", async (ev) => {
      const row = ev.target.closest("[data-id]");
      const id = Number(row?.dataset?.id);
      const item = npnState.cart.find(c => c.productoId === id);
      const ok = await uiConfirm({
        title: "Eliminar producto",
        message: `¿Eliminar ${item?.nombre || "este producto"} del carrito?`,
        confirmText: "Eliminar",
        cancelText: "Cancelar",
        variant: "danger"
      });
      if (!ok) return;
      const DEBUG = false;
      if (DEBUG) {
        console.log("carrito_remove", { id, notaId: npnState.notaId, countAntes: npnState.cart.length });
      }
      npnState.cart = npnState.cart.filter(c => c.productoId !== id);
      markDirty();
      renderCarrito();
    });
  });
  container.querySelectorAll(".npn-cart-edit").forEach(btn => {
    btn.addEventListener("click", (ev) => {
      const row = ev.target.closest("[data-id]");
      const id = Number(row?.dataset?.id);
      const item = npnState.cart.find(c => c.productoId === id);
      if (!item) return;
      const DEBUG = false;
      if (DEBUG) {
        console.log("carrito_edit", { id, notaId: npnState.notaId });
      }
      const productoActual = npnState.productos.get(id);
      const fallback = productoActual || { id, nombre: item.nombre, codigoInventario: item.sku, stockPorAlmacen: productoActual?.stockPorAlmacen || [] };
      openPriceModal(id, item.precioUnitario, {
        editar: true,
        retiros: item.retiros,
        precioTipo: item.precioTipo,
        precioBase: item.precioBase,
        productoFallback: fallback
      });
    });
  });
}

function roundTo(valor, decimales) {
  const val = Number(valor);
  if (!isFinite(val)) return 0;
  const factor = Math.pow(10, decimales || 2);
  return Math.round((val + Number.EPSILON) * factor) / factor;
}

function renderResumenRetiros(item) {
  if (!item.retiros?.length) {
    return '<div class="npn-retiro-summary"><span class="npn-retiro-empty">Sin retiro asignado</span></div>';
  }
  const chips = item.retiros.map(r => {
    const alm = npnState.almacenes.find(a => Number(a.id) === Number(r.almacenId));
    const nombreRaw = alm?.nombre || `Almacén ${r.almacenId}`;
    const nombre = esc(String(nombreRaw).replace(/^Almac[eé]n\\s*/i, "Alm. "));
    const cantidad = esc(r.cantidad ?? 0);
    return `<span class="npn-retiro-chip"><span class="npn-retiro-chip-label">${nombre}</span><span class="npn-retiro-chip-value">${cantidad}</span></span>`;
  }).join("");
  return `<div class="npn-retiro-summary">${chips}</div>`;
}

function toggleAjuste(tipo) {
  const cont = document.getElementById("npnAjustesWrap");
  if (!cont) return;
  const existente = cont.querySelector(`[data-tipo="${tipo}"]`);
  if (existente) {
    cont.removeChild(existente);
    npnState.ajustes[tipo] = 0;
    actualizarTotales();
    return;
  }
  const label = tipo === "descuento" ? "Desc %" : "Incr %";
  const div = document.createElement("div");
  div.className = "npn-ajuste";
  div.dataset.tipo = tipo;
  div.innerHTML = `
    <span class="small text-muted">${label}</span>
    <input type="number" class="form-control form-control-sm" min="0" max="100" step="0.1" value="${npnState.ajustes[tipo] || 0}">
    <button class="btn btn-link text-danger p-0 small" type="button"><i class="bi bi-x-circle"></i></button>
  `;
  const input = div.querySelector("input");
  input.addEventListener("input", () => {
    const val = parseFloat(input.value);
    npnState.ajustes[tipo] = isFinite(val) && val >= 0 ? val : 0;
    actualizarTotales();
  });
  div.querySelector("button").addEventListener("click", () => toggleAjuste(tipo));
  cont.appendChild(div);
}

function actualizarTotales() {
  if (npnState.readOnly && npnState.totalesFromBackend && npnState.totalesCache) {
    const { subtotal, igv, total, totalBruto } = npnState.totalesCache;
    document.getElementById("npnSubtotal").textContent = formatMoney(subtotal);
    document.getElementById("npnIgv").textContent = formatMoney(igv);
    document.getElementById("npnTotal").textContent = formatMoney(total);
    renderAjusteInfo(totalBruto);
    return npnState.totalesCache;
  }
  const totalBruto = roundTo(
    npnState.cart.reduce((acc, item) => acc + (item.cantidad || 0) * (item.precioUnitario || 0), 0),
    2
  );
  let ajusteMonto = calcularAjusteMontoActual(totalBruto);
  let totalFinal = roundTo(totalBruto + ajusteMonto, 2);
  if (totalFinal < 0) {
    totalFinal = 0;
    ajusteMonto = roundTo(-totalBruto, 2);
  }
  npnState.ajuste.monto = ajusteMonto;
  const subtotal = roundTo(totalFinal / 1.18, 2);
  const igv = roundTo(totalFinal - subtotal, 2);
  document.getElementById("npnSubtotal").textContent = formatMoney(subtotal);
  document.getElementById("npnIgv").textContent = formatMoney(igv);
  document.getElementById("npnTotal").textContent = formatMoney(totalFinal);
  renderAjusteInfo(totalBruto);
  const totales = {
    subtotal,
    igv,
    total: totalFinal,
    ajusteMonto,
    totalBruto
  };
  npnState.totalesCache = totales;
  return totales;
}

function calcularAjusteMontoActual(totalBruto) {
  if (!totalBruto) return 0;
  const tipo = String(npnState.ajuste.tipo || "").toUpperCase();
  if (!tipo) return 0;
  const forma = String(npnState.ajuste.forma || "").toUpperCase();
  const valorRaw = npnState.ajuste.valor;
  const valor = Number(valorRaw);
  const montoPrevio = Number(npnState.ajuste.monto || 0);
  if (!isFinite(valor) || valor <= 0) {
    if (!montoPrevio) return 0;
    if (tipo === "DESCUENTO" && Math.abs(montoPrevio) > totalBruto) {
      return roundTo(-totalBruto, 2);
    }
    return roundTo(montoPrevio, 2);
  }
  let monto;
  if (forma === "PORCENTAJE") {
    const porcentaje = Math.min(Math.max(valor, 0), 100);
    monto = totalBruto * (porcentaje / 100);
  } else {
    monto = valor;
  }
  if (tipo === "DESCUENTO") {
    monto = -monto;
    if (Math.abs(monto) > totalBruto) {
      monto = -totalBruto;
    }
  }
  return roundTo(monto, 2);
}

function renderAjusteInfo(totalBruto) {
  const info = document.getElementById("npnAjusteInfo");
  if (!info) return;
  const monto = Number(npnState.ajuste.monto || 0);
  if (!monto) {
    info.classList.add("d-none");
    info.textContent = "";
    return;
  }
  const tipo = (npnState.ajuste.tipo || "").toUpperCase();
  const label = tipo === "DESCUENTO"
    ? "Descuento"
    : (tipo === "INCREMENTO" ? "Incremento" : "Ajuste");
  const signo = tipo === "DESCUENTO" ? "-" : (monto < 0 ? "-" : "+");
  info.textContent = `${label} aplicado: ${signo} ${formatMoney(Math.abs(monto))} (sobre total bruto ${formatMoney(totalBruto)})`;
  info.classList.remove("d-none");
}

function abrirAjusteModal(tipo) {
  if (npnState.readOnly) return;
  npnState.ajuste.tipo = tipo;
  const title = document.getElementById("npnAjusteTitulo");
  if (title) title.textContent = tipo === "DESCUENTO" ? "Aplicar Descuento" : "Aplicar Incremento";
  const valorInput = document.getElementById("npnAjusteValor");
  const err = document.getElementById("npnAjusteError");
  if (valorInput) {
    valorInput.value = npnState.ajuste.valor != null ? npnState.ajuste.valor : "";
    valorInput.focus();
  }
  if (err) err.textContent = "";
  npnAjusteModal.show();
}

function aplicarAjusteDesdeModal() {
  if (npnState.readOnly) return;
  const formaSel = document.getElementById("npnAjusteForma");
  const valorInput = document.getElementById("npnAjusteValor");
  const err = document.getElementById("npnAjusteError");
  if (!formaSel || !valorInput || !npnState.ajuste.tipo) return;
  const forma = formaSel.value;
  const val = parseFloat(valorInput.value);
  if (err) err.textContent = "";
  if (!val || val <= 0) {
    if (err) err.textContent = "Ingresa un valor mayor a cero";
    return;
  }
  const totalBruto = npnState.cart.reduce((acc, item) => acc + item.cantidad * item.precioUnitario, 0);
  if (forma === "PORCENTAJE" && val > 100) {
    if (err) err.textContent = "El porcentaje no puede ser mayor a 100";
    return;
  }
  if (npnState.ajuste.tipo === "DESCUENTO" && forma === "MONTO" && val > totalBruto) {
    if (err) err.textContent = "El descuento no puede superar el subtotal";
    return;
  }
  let monto = 0;
  if (forma === "PORCENTAJE") {
    monto = totalBruto * (val / 100);
  } else {
    monto = val;
  }
  if (npnState.ajuste.tipo === "DESCUENTO") {
    monto = -monto;
  }
  npnState.ajuste.forma = forma;
  npnState.ajuste.valor = val;
  npnState.ajuste.monto = Number(monto.toFixed(2));
  markDirty();
  npnAjusteModal.hide();
  renderCarrito();
}

function limpiarAjuste() {
  if (npnState.readOnly) return;
  npnState.ajuste = { tipo: null, forma: "PORCENTAJE", valor: null, monto: 0 };
  markDirty();
  renderCarrito();
}

async function guardarNota(aprobar) {
  if (npnActionInProgress) return;
  if (npnState.readOnly) {
    toastInfo("Esta nota no permite edición en su estado actual.");
    return;
  }
  if (!npnState.cliente?.id) {
    toastInfo("Selecciona un cliente antes de continuar.");
    return;
  }
  if (!npnState.vendedorId) {
    toastInfo("Debe seleccionar un vendedor.");
    return;
  }
  if (!npnState.cart.length) {
    toastInfo("Agrega al menos un producto.");
    return;
  }
  if (npnState.cart.length > MAX_NP_PRODUCTOS) {
    toastInfo(`Máximo ${MAX_NP_PRODUCTOS} productos por Nota de Pedido`);
    return;
  }
  const totales = actualizarTotales();
  const payload = {
    clienteId: npnState.cliente.id,
    detalles: construirDetallesPayload(npnState.cart),
    aprobar: Boolean(aprobar),
    direccion: document.getElementById("npnDireccion").value || null,
    ajusteTipo: npnState.ajuste.tipo,
    ajusteForma: npnState.ajuste.forma,
    ajusteValor: npnState.ajuste.valor,
    ajusteMonto: Number((npnState.ajuste.monto || 0).toFixed(2)),
    funcionarioId: npnState.vendedorId
  };
  if (npnState.notaId) {
    payload.id = npnState.notaId;
  }
  // DEBUG: activar temporalmente para verificar payload de edicion.
  const DEBUG = false;
  if (DEBUG) {
    console.log("payload_update", payload);
    console.log("detalles_count", payload.detalles?.length || payload.items?.length || 0);
  }
  try {
    setActionLoadingState(true, {
      buttonId: aprobar ? "npnAprobar" : "npnGuardar",
      label: aprobar ? "Aprobando..." : "Guardando..."
    });
    const resp = await window.http.post("/api/nota-pedido", payload);
    const notaResp = resp.data;
    aplicarRespuestaNota(notaResp);
    const estado = npnState.notaEstado;
    const aprobada = esNotaAprobada(estado, notaResp);
    toastSuccess(aprobar ? "Nota de pedido aprobada correctamente" : "Nota de pedido guardada correctamente");
    resetDirty();
    npnRedirecting = true;
    setActionLoadingState(true, {
      buttonId: aprobar ? "npnAprobar" : "npnGuardar",
      label: "Redirigiendo..."
    });
    setTimeout(() => {
      window.location.href = "/nota-pedido";
    }, 900);
  } catch (e) {
    const backendData = e?.response?.data;
    console.error("Error guardando nota de pedido", backendData, e);
    const fieldMsg = Array.isArray(backendData?.fieldErrors) && backendData.fieldErrors.length
      ? backendData.fieldErrors.map(fe => `${fe.field}: ${fe.message}`).join(" | ")
      : null;
    const msg = backendData?.message || "No se pudo guardar la nota de pedido.";
    toastError(fieldMsg ? `${msg}. ${fieldMsg}` : msg);
  } finally {
    if (!npnRedirecting) {
      setActionLoadingState(false);
    }
  }
}

function aplicarRespuestaNota(nota) {
  if (!nota) return;
  if (nota.id != null) {
    npnState.notaId = nota.id;
  }
  if (nota.estado) {
    npnState.notaEstado = nota.estado;
  }
  if (nota.serie) {
    const serieInput = document.getElementById("npnSerie");
    if (serieInput) serieInput.value = nota.serie;
  }
  const numero = construirNumeroNota(nota);
  if (numero) {
    const numeroInput = document.getElementById("npnNumero");
    if (numeroInput) numeroInput.value = numero;
  }
  if (nota.ajusteTipo) {
    npnState.ajuste.tipo = nota.ajusteTipo;
  }
  if (nota.ajusteForma) {
    npnState.ajuste.forma = nota.ajusteForma;
  }
  if (nota.ajusteValor != null) {
    npnState.ajuste.valor = Number(nota.ajusteValor);
  }
  if (nota.ajusteMonto != null) {
    npnState.ajuste.monto = Number(nota.ajusteMonto);
  }
}

function esNotaAprobada(estado, responseData) {
  if (responseData && responseData.aprobada === true) return true;
  const val = (estado || "").toString().trim().toUpperCase();
  return val === "CONFIRMADA" || val === "APROBADO";
}

async function confirmarAccion(tipo) {
  if (npnActionInProgress) return;
  if (npnState.readOnly && tipo !== "CANCELAR") {
    toastInfo("Esta nota no admite cambios en su estado actual.");
    return;
  }
  if (tipo === "CANCELAR" && !npnIsDirty) {
    window.location.href = "/nota-pedido";
    return;
  }
  const mensajes = {
    GUARDAR: "¿Deseas guardar la Nota de Pedido?",
    APROBAR: "¿Deseas aprobar y guardar la Nota de Pedido?",
    CANCELAR: "¿Deseas cancelar y salir sin guardar?"
  };
  // Antes: window.confirm(...) para confirmar acciones.
  const ok = await uiConfirm({
    title: "Confirmar acción",
    message: mensajes[tipo] || "¿Confirmar acción?",
    confirmText: "Confirmar",
    cancelText: "Cancelar",
    variant: tipo === "CANCELAR" ? "warning" : "info"
  });
  if (!ok) return;
  if (tipo === "GUARDAR") {
    guardarNota(false);
  } else if (tipo === "APROBAR") {
    guardarNota(true);
  } else if (tipo === "CANCELAR") {
    toastInfo("Operación cancelada");
    window.location.href = "/nota-pedido";
  }
}

function toggleCrearOtraNota(visible) {
  const btn = document.getElementById("npnCrearOtraNota");
  const wrapper = document.getElementById("npnCrearOtraWrapper");
  if (wrapper) {
    wrapper.classList.toggle("d-none", !visible);
  }
  if (!btn) return;
  btn.classList.toggle("d-none", !visible);
  btn.disabled = !visible;
}

async function crearOtraNotaPedido() {
  if (npnActionInProgress) return;
  const btn = document.getElementById("npnCrearOtraNota");
  if (btn) btn.disabled = true;
  toggleCrearOtraNota(false);
  npnState.notaId = null;
  npnState.notaEstado = "PENDIENTE";
  npnState.readOnly = false;
  npnState.vendedorId = null;
  npnState.cart = [];
  npnState.seleccion = null;
  npnState.traslado = null;
  npnState.totalesPrecargaCalculados = false;
  npnState.totalesCache = null;
  npnState.totalesFromBackend = false;
  npnState.ajuste = { tipo: null, forma: "PORCENTAJE", valor: null, monto: 0 };
  const buscarInput = document.getElementById("npnClienteBuscar");
  if (buscarInput) buscarInput.value = "";
  limpiarSeleccionCliente();
  limpiarResultadosClientes();
  const dirInput = document.getElementById("npnDireccion");
  if (dirInput) dirInput.value = "";
  const vendedorSel = document.getElementById("npnVendedor");
  if (vendedorSel) vendedorSel.value = "";
  const ajusteFormaSel = document.getElementById("npnAjusteForma");
  if (ajusteFormaSel) ajusteFormaSel.value = "PORCENTAJE";
  aplicarModoLectura(false);
  setFechaHoy();
  await loadNextNumber(true);
  renderProductos(npnState.catalogLista || []);
  resetDirty();
  if (btn) btn.disabled = false;
}

function aplicarModoLectura(readOnly) {
  npnState.readOnly = Boolean(readOnly);
  const ids = [
    "npnClienteBuscar",
    "npnDireccion",
    "npnVendedor",
    "npnAgregarProductos",
    "npnDescuentoBtn",
    "npnIncrementoBtn",
    "npnQuitarAjuste"
  ];
  ids.forEach(id => {
    const el = document.getElementById(id);
    if (!el) return;
    if (npnState.readOnly) {
      el.setAttribute("disabled", "disabled");
    } else {
      el.removeAttribute("disabled");
    }
  });
  if (npnState.readOnly) {
    mostrarResultadosClientes(false);
  }
  renderDocumentoClienteSelect();
  renderCarrito();
  validarBotonesAccion();
}

function validarBotonesAccion() {
  const disabled = !npnState.vendedorId;
  ["npnGuardar", "npnAprobar"].forEach(id => {
    const btn = document.getElementById(id);
    if (!btn) return;
    if (npnState.readOnly) {
      btn.classList.add("d-none");
      btn.disabled = true;
      return;
    }
    btn.classList.remove("d-none");
    btn.disabled = disabled;
  });
}

function formatMoney(num) {
  const val = isFinite(num) ? Number(num) : 0;
  return `S/ ${val.toFixed(2)}`;
}

function formatSignedMoney(num) {
  const val = isFinite(num) ? Number(num) : 0;
  const abs = formatMoney(Math.abs(val));
  if (val < 0) return `-${abs}`;
  if (val > 0) return `+${abs}`;
  return abs;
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

function construirNumeroNota(nota) {
  if (!nota) return "";
  if (nota.numero) return nota.numero;
  if (nota.correlativo != null) {
    const serie = nota.serie || "C001";
    return `${serie}-${String(nota.correlativo).padStart(8, "0")}`;
  }
  return "";
}

function toast(msg) {
  toastInfo(msg);
}

function uiConfirm(options) {
  if (window.UIFeedback?.confirm) {
    return window.UIFeedback.confirm(options);
  }
  return Promise.resolve(window.confirm(options?.message || "¿Confirmar accion?"));
}

function toastInfo(msg) {
  if (window.UIFeedback?.toastInfo) {
    window.UIFeedback.toastInfo(msg);
    return;
  }
  if (typeof window.showToast === "function") {
    window.showToast(msg, 3500);
  } else {
    alert(msg);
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

function markDirty() {
  if (!npnState.readOnly) npnIsDirty = true;
}

function resetDirty() {
  npnIsDirty = false;
}
