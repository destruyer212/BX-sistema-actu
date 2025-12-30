let productos = [];
let marcas = [];
let marcasCache = [];
let marcasPromise = null;
let categoriasCache = null;
let categoriasFiltro = [];
let categoriasPromise = null;
const modelosPorMarca = new Map();
let productoModal;
let productoActual = null;
let modalEsEdicion = false;
let productoModalMode = "CREATE";
let ingresoStockModal;
let productoIngresoSeleccionado = null;
let ocultarResultadosTimeout = null;
let trasladoModal;
let productoTrasladoSeleccionado = null;
let ocultarResultadosTrasladoTimeout = null;
let categoriaRapidaModal;
let marcaRapidaModal;
let modeloRapidaModal;
let categoriaPendienteSeleccion = null;
let marcaPendienteSeleccion = null;
let modeloPendienteSeleccion = null;
let errorModal;
let errorModalMessage;
let verFotoToastTimer = null;
let almacenesDisponibles = [];
let productoStockAjusteCache = [];
let proveedores = [];
let proveedoresCache = null;
let proveedoresPromise = null;
let ultimoProveedorSeleccionado = "";
let productoComprobantesUploader = null;
let ingresoComprobantesUploader = null;
let comprobantePreviewUploader = null;
let stockEventSource = null;
let stockEventRetryMs = 2000;
let pendingStockRefresh = false;
let productoFormValidationReady = false;
let ingresoFormValidationReady = false;
let ingresoStockSubmitting = false;
let trasladoStockSubmitting = false;
let permisosUsuario = new Set();
let productoModalLoading = false;
let productoModalLoadingCount = 0;
let productoModalActiveToken = 0;
let productoModalRetryState = null;
let productoModalLoadToken = 0;
let comprobantePreviewModal;
let comprobantePreviewImage;
let comprobantePreviewIndex = 0;
let comprobantePreviewUrl = null;
const filtros = { texto: "", categoria: "", marca: "", modelo: "" };
const filtrosAvanzados = { fechaInicio: null, fechaFin: null, stockOperador: null, stockValor: null };
let estadoTabActual = "activo";
const DEFAULT_PAGE_SIZE = 20;
const PAGE_SIZE_OPTIONS = [20, 50, 100];
const DEFAULT_SORT_PRODUCTOS = "fechaCreacion,desc";
const MAX_PAGE_LINKS_PRODUCTOS = 7;
const CATALOGO_CACHE_TTL_MS = 15000;
const catalogoCache = new Map();
let paginacionProductos = { page: 0, size: DEFAULT_PAGE_SIZE, totalPages: 0, totalElements: 0 };
let productosLoading = false;
let productosLoadToken = 0;
let productosHasMore = true;
let productosInfiniteObserver = null;
let filtroProductosTimer = null;
let busquedaIngresoTimer = null;
let busquedaTrasladoTimer = null;
let catalogoIngresoToken = 0;
let catalogoTrasladoToken = 0;
let catalogoResultadosIngreso = [];
let catalogoResultadosTraslado = [];
let fotoSeleccionada = null; // Key S3 existente o última subida
let fotoSeleccionadaFile = null;
let fotoPreviewUrl = null;
let fotoPreviewToken = 0;
let productoIgvOriginal = "GRAVADO";
let verTablaCooldownUntil = 0;
const UPLOAD_ENDPOINT = "/api/upload/foto";
const UPLOAD_FOLDER = "productos/imagenes";
const UPLOAD_COMPROBANTES_FOLDER = "comprobantes";
const FOTO_PRESIGN_TTL_MS = 9 * 60 * 1000;
const fotoPresignCache = new Map();
const fotoPresignPromises = new Map();
const MODAL_REQUEST_TIMEOUT_MS = 10000;
const opcionesDetalleMovimientoCreacion = {
    compra: [
        "Ingreso inicial",
        "Compra a proveedor"
    ],
    entrada: [
        "Ingreso inicial",
        "Compra a proveedor"
    ] // alias por compatibilidad
};
const ALMACENES_PREDETERMINADOS = [
    { numero: "1", nombre: "Almacén 1" },
    { numero: "2", nombre: "Almacén 2" },
    { numero: "3", nombre: "Almacén 3" }
];
const opcionesDetalleMovimiento = {
    compra: [
        "Ingreso inicial",
        "Compra a proveedor",
        "Devolución de cliente",
        "Reposición de stock"
    ],
    entrada: [
        "Ingreso inicial",
        "Compra a proveedor",
        "Devolución de cliente",
        "Reposición de stock"
    ], // alias por compatibilidad
    traslado: [
        "Traslado entre almacenes",
        "Reubicación interna",
        "Transferencia logística"
    ],
    ajuste: [
        "Ajuste por conteo físico",
        "Ajuste por daño",
        "Ajuste por vencimiento",
        "Ajuste por error ortográfico",
        "Ajuste por selección incorrecta",
        "Ajuste de precio"
    ]
};
// Mapeo de tipos de movimiento según backend
// 1: compra/entrada, 2: ajuste, 3: traslado, 4: inventario, 5: venta/salida
const MOVIMIENTO_IDS = {
    compra: 1,
    ajuste: 2,
    traslado: 3,
    inventario: 4,
    venta: 5
};
const TIPO_IGV_HELP = {
    GRAVADO: "Tus precios se interpretan como ‘incluyen IGV’. En comprobante se separará Base + IGV.",
    EXONERADO: "No se agregará IGV. Total = Subtotal.",
    INAFECTO: "No se agregará IGV. Total = Subtotal."
};
const TIPO_IGV_LEGAL_WARN = "Selecciona EXONERADO/INAFECTO solo si aplica legalmente.";
const MOTIVO_BLOQUEO_TIPO_IGV = {
    USO: "USO",
    ROL: "ROL"
};

async function cargarPermisosUsuario() {
    try {
        if (window.httpReady) {
            await window.httpReady;
        }
        const resp = await http.get("/api/usuarios/me/permisos");
        const lista = Array.isArray(resp?.data)
            ? resp.data
            : (resp?.data?.permisos || []);
        permisosUsuario = new Set(
            lista
                .map(p => (p?.codigo ?? p ?? "").toString().toUpperCase())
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

document.addEventListener("DOMContentLoaded", async () => {
    if (window.httpReady) {
        try {
            await withTimeout(window.httpReady, MODAL_REQUEST_TIMEOUT_MS, "httpReady");
        } catch (err) {
            console.warn("[MODAL_PRODUCTO] httpReady timeout/error", err);
        }
    }
    productoModal = new bootstrap.Modal(document.getElementById("productoModal"));
    ingresoStockModal = new bootstrap.Modal(document.getElementById("ingresoStockModal"));
    trasladoModal = new bootstrap.Modal(document.getElementById("trasladoModal"));
    categoriaRapidaModal = new bootstrap.Modal(document.getElementById("categoriaRapidaModal"));
    marcaRapidaModal = new bootstrap.Modal(document.getElementById("marcaRapidaModal"));
    modeloRapidaModal = new bootstrap.Modal(document.getElementById("modeloRapidaModal"));
    errorModal = new bootstrap.Modal(document.getElementById("errorModal"));
    errorModalMessage = document.getElementById("errorModalMessage");
    document.getElementById("productosPagination")?.addEventListener("click", handleProductosPaginationClick);
    document.getElementById("productosPageSize")?.addEventListener("change", () => {
        if (productosLoading) return;
        const select = document.getElementById("productosPageSize");
        const value = select ? Number(select.value) : DEFAULT_PAGE_SIZE;
        if (!Number.isFinite(value) || value <= 0 || !PAGE_SIZE_OPTIONS.includes(value)) return;
        if (paginacionProductos.size === value) return;
        paginacionProductos.size = value;
        resetPaginaProductos();
        cargarProductos();
    });
    const comprobanteModalEl = document.getElementById("comprobantePreviewModal");
    if (comprobanteModalEl) {
        comprobantePreviewModal = new bootstrap.Modal(comprobanteModalEl);
        comprobantePreviewImage = document.getElementById("comprobantePreviewImage");
        const prevBtn = document.getElementById("comprobantePrevBtn");
        const nextBtn = document.getElementById("comprobanteNextBtn");
        prevBtn?.addEventListener("click", () => mostrarComprobantePreview(comprobantePreviewIndex - 1));
        nextBtn?.addEventListener("click", () => mostrarComprobantePreview(comprobantePreviewIndex + 1));
        comprobanteModalEl.addEventListener("hidden.bs.modal", () => {
            if (comprobantePreviewUrl) {
                URL.revokeObjectURL(comprobantePreviewUrl);
                comprobantePreviewUrl = null;
            }
            comprobantePreviewUploader = null;
            comprobantePreviewIndex = 0;
            if (comprobantePreviewImage) {
                comprobantePreviewImage.src = "";
            }
        });
    }
    await cargarPermisosUsuario();
    const btnNuevoProducto = document.getElementById("btnNuevoProducto");
    if (btnNuevoProducto) {
        const puedeCrear = hasPermiso("PRODUCTO_CREAR");
        btnNuevoProducto.disabled = !puedeCrear;
        btnNuevoProducto.classList.toggle("disabled", !puedeCrear);
        btnNuevoProducto.setAttribute("aria-disabled", (!puedeCrear).toString());
    }
    const btnAbrirIngresoStock = document.getElementById("btnAbrirIngresoStock");
    if (btnAbrirIngresoStock) {
        const puedeIngresar = hasPermiso("MOVIMIENTO_CREAR");
        btnAbrirIngresoStock.disabled = !puedeIngresar;
        btnAbrirIngresoStock.classList.toggle("disabled", !puedeIngresar);
        btnAbrirIngresoStock.setAttribute("aria-disabled", (!puedeIngresar).toString());
    }
    const btnIngresoStockProducto = document.getElementById("btnIngresoStockProducto");
    if (btnIngresoStockProducto) {
        btnIngresoStockProducto.addEventListener("click", () => abrirIngresoStockDesdeProducto());
    }
    const btnAbrirTraslado = document.getElementById("btnAbrirTraslado");
    if (btnAbrirTraslado) {
        const puedeTrasladar = hasPermiso("MOVIMIENTO_CREAR");
        btnAbrirTraslado.disabled = !puedeTrasladar;
        btnAbrirTraslado.classList.toggle("disabled", !puedeTrasladar);
        btnAbrirTraslado.setAttribute("aria-disabled", (!puedeTrasladar).toString());
    }
    renderAlmacenesSelects();
    await cargarAlmacenesDisponibles();
    await asegurarCategoriasProductos().catch(() => {});
    await cargarProductos();
    initProductosInfiniteScroll();
    inicializarFiltros();
    inicializarIngresoStockModal();
    inicializarEventosStock();
    inicializarValidacionProducto();
    inicializarValidacionIngreso();
    const retryBtn = document.getElementById("productoModalRetryBtn");
    if (retryBtn) {
        retryBtn.addEventListener("click", () => {
            if (productoModalLoading) return;
            const retry = productoModalRetryState;
            if (!retry) return;
            openProductoModal(retry.producto, retry.options);
        });
    }
    const productoModalEl = document.getElementById("productoModal");
    if (productoModalEl) {
        productoModalEl.addEventListener("shown.bs.modal", () => {
            const token = productoModalLoadToken;
            logModalStep(token, "modal/shown", 0, productoModalLoadingCount);
        });
        productoModalEl.addEventListener("hidden.bs.modal", () => {
            productoModalLoadToken += 1;
            productoModalActiveToken = productoModalLoadToken;
            productoModalLoadingCount = 0;
            setProductoModalLoadingState(false, false, {
                label: "hidden",
                token: productoModalLoadToken,
                count: productoModalLoadingCount
            });
        });
    }
});

function inicializarIngresoStockModal() {
    const proveedorSelect = document.getElementById("ingresoProveedorSelect");
    if (proveedorSelect) {
        proveedorSelect.addEventListener("change", (event) => {
            ultimoProveedorSeleccionado = event.target.value || "";
            actualizarValidacionIngreso();
        });
    }
}

function inicializarValidacionProducto() {
    if (productoFormValidationReady) return;
    const camposInput = [
        "codigoInput",
        "nombreInput",
        "detalleInput",
        "precioUnitarioInput",
        "precioCompraInput",
        "precioMayorInput",
        "precioPreferencialInput",
        "precioOfertaInput",
        "precioRInput",
        "productoCompraCostoInput"
    ];
    const camposChange = [
        "categoriaInput",
        "productoProveedorSelect",
        "marcaInput",
        "modeloInput"
    ];
    camposInput.forEach(id => {
        const el = document.getElementById(id);
        el?.addEventListener("input", () => validarFormularioProducto());
    });
    camposChange.forEach(id => {
        const el = document.getElementById(id);
        el?.addEventListener("change", () => validarFormularioProducto());
    });
    const compraContainer = document.getElementById("productoCompraAlmacenesContainer");
    if (compraContainer) {
        compraContainer.addEventListener("input", () => validarFormularioProducto());
    }
    const tipoIgvSelect = document.getElementById("productoTipoIgvSelect");
    tipoIgvSelect?.addEventListener("change", () => {
        actualizarTipoIgvUI();
        validarFormularioProducto();
    });
    const tipoIgvConfirm = document.getElementById("productoTipoIgvConfirmCheck");
    tipoIgvConfirm?.addEventListener("change", () => validarFormularioProducto());
    productoFormValidationReady = true;
}

function inicializarValidacionIngreso() {
    if (ingresoFormValidationReady) return;
    const camposInput = [
        "ingresoCostoUnitario",
        "busquedaIngresoInput",
        "ingresoComprobantesInput",
        "ingresoDetalleInput",
        "cantidadIngresoInput"
    ];
    const camposChange = [
        "ingresoProveedorSelect",
        "detalleIngresoSelect",
        "almacenIngresoSelect"
    ];
    camposInput.forEach(id => {
        const el = document.getElementById(id);
        el?.addEventListener("input", () => actualizarValidacionIngreso());
    });
    camposChange.forEach(id => {
        const el = document.getElementById(id);
        el?.addEventListener("change", () => actualizarValidacionIngreso());
    });
    ingresoFormValidationReady = true;
}

function inicializarEventosStock() {
    if (!window.EventSource) return;
    try {
        stockEventSource?.close();
    } catch (_) { /* ignore */ }
    const es = new EventSource("/api/stock/events");
    stockEventSource = es;
    es.onmessage = (ev) => procesarEventoStock(ev.data);
    es.addEventListener("stock-updated", (ev) => procesarEventoStock(ev.data));
    es.onerror = () => {
        es.close();
        setTimeout(inicializarEventosStock, stockEventRetryMs);
        stockEventRetryMs = Math.min(stockEventRetryMs * 2, 30000);
    };
    es.onopen = () => {
        stockEventRetryMs = 2000;
    };
    // Al cerrar modales, refrescar si hubo evento pendiente
    ["productoModal", "ingresoStockModal", "trasladoModal"].forEach(id => {
        const modalEl = document.getElementById(id);
        if (!modalEl) return;
        modalEl.addEventListener("hidden.bs.modal", () => {
            if (pendingStockRefresh) {
                pendingStockRefresh = false;
                cargarProductos();
            }
        });
    });
}

function inicializarFiltros() {
    const inputTexto = document.getElementById("filtroTexto");
    const selectCategoria = document.getElementById("filtroCategoria");
    const selectMarca = document.getElementById("filtroMarca");
    const selectModelo = document.getElementById("filtroModelo");
    const btnLimpiar = document.getElementById("btnLimpiar");
    const btnPdf = document.getElementById("btnPdf");
    const btnExcelWin = document.getElementById("btnExcelWin");
    const tipoMovimiento = document.getElementById("tipoMovimientoSelect");
    const almacenOrigen = document.getElementById("almacenOrigenSelect");
    const almacenDestino = document.getElementById("almacenDestinoSelect");
    const almacenStockSelect = document.getElementById("almacenStockSelect");
    const fotoInput = document.getElementById("fotoInput");
    const detalleMovimientoSelect = document.getElementById("detalleMovimientoSelect");
    const marcaInput = document.getElementById("marcaInput");
    const modeloInput = document.getElementById("modeloInput");
    const compraCostoInput = document.getElementById("productoCompraCostoInput");
    const precioCompraInput = document.getElementById("precioCompraInput");
    const comprobantesProductoInput = document.getElementById("productoComprobantesInput");
    const comprobantesProductoAddBtn = document.getElementById("productoComprobantesAddBtn");
    const busquedaIngresoInput = document.getElementById("busquedaIngresoInput");
    const almacenIngresoSelect = document.getElementById("almacenIngresoSelect");
    const busquedaResultados = document.getElementById("busquedaIngresoResultados");
    const detalleIngresoSelect = document.getElementById("detalleIngresoSelect");
    const detalleIngresoInput = document.getElementById("detalleIngresoInput");
    const comprobantesIngresoInput = document.getElementById("ingresoComprobantesInput");
    const detallePresetSelect = document.getElementById("detallePresetSelect");
    const detalleNumeroInput = document.getElementById("detalleNumeroInput");
    const busquedaTrasladoInput = document.getElementById("busquedaTrasladoInput");
    const busquedaTrasladoResultados = document.getElementById("busquedaTrasladoResultados");
    const almacenTrasladoOrigenSelect = document.getElementById("almacenTrasladoOrigenSelect");
    const almacenTrasladoDestinoSelect = document.getElementById("almacenTrasladoDestinoSelect");
    const detalleTrasladoSelect = document.getElementById("detalleTrasladoSelect");
    const detalleTrasladoInput = document.getElementById("detalleTrasladoInput");
    const stockNuevoInput = document.getElementById("stockNuevoInput");
    const cantidadIngresoInput = document.getElementById("cantidadIngresoInput");
    const cantidadTrasladoInput = document.getElementById("cantidadTrasladoInput");
    const errorModalEl = document.getElementById("errorModal");
    const filtroFechaInicio = document.getElementById("filtroFechaInicio");
    const filtroFechaFin = document.getElementById("filtroFechaFin");
    const filtroFechaHoy = document.getElementById("filtroFechaHoy");
    const filtroFecha30 = document.getElementById("filtroFecha30");
    const filtroStockOperador = document.getElementById("filtroStockOperador");
    const filtroStockValor = document.getElementById("filtroStockValor");

    inputTexto?.addEventListener("input", () => {
        filtros.texto = (inputTexto.value || "").trim();
        programarRecargaProductos();
    });
    selectCategoria?.addEventListener("change", () => {
        filtros.categoria = selectCategoria.value || "";
        resetPaginaProductos();
        cargarProductos();
    });
    selectMarca?.addEventListener("focus", () => asegurarMarcas().catch(() => {}));
    selectMarca?.addEventListener("change", () => {
        filtros.marca = selectMarca.value || "";
        filtros.modelo = "";
        if (selectModelo) {
            selectModelo.value = "";
        }
        renderFiltroModeloOptions(selectMarca.value || "");
        resetPaginaProductos();
        cargarProductos();
    });
    selectModelo?.addEventListener("change", () => {
        filtros.modelo = selectModelo.value || "";
        resetPaginaProductos();
        cargarProductos();
    });
    btnLimpiar?.addEventListener("click", limpiarFiltros);
    btnPdf?.addEventListener("click", exportarPDF);
    btnExcelWin?.addEventListener("click", exportarExcelWindows);
    inicializarEstadoTabs();
    fotoInput?.addEventListener("change", handleFotoSeleccion);
    inicializarUploadersComprobantes();
    tipoMovimiento?.addEventListener("change", toggleTrasladoCampos);
    almacenStockSelect?.addEventListener("change", () => {
        if (document.getElementById("tipoMovimientoSelect")?.value === "ajuste") {
            syncStockAjuste();
        }
    });
    almacenOrigen?.addEventListener("change", () => syncAlmacenes("origen"));
    almacenDestino?.addEventListener("change", () => syncAlmacenes("destino"));
    detalleMovimientoSelect?.addEventListener("change", handleDetalleMovimientoChange);
    marcaInput?.addEventListener("change", () => {
        const marcaId = marcaInput.value || "";
        if (!marcaId) {
            renderModeloSelectModal("", "");
        } else {
            renderModeloSelectModal(marcaId, "");
        }
    });
    compraCostoInput?.addEventListener("input", () => {
        validarFormularioProducto();
    });
    precioCompraInput?.addEventListener("input", () => {
        validarFormularioProducto();
    });
    busquedaIngresoInput?.addEventListener("input", () => programarBusquedaCatalogoIngreso(busquedaIngresoInput.value));
    busquedaIngresoInput?.addEventListener("focus", () => renderResultadosBusqueda(busquedaIngresoInput.value));
    busquedaIngresoInput?.addEventListener("blur", () => {
        ocultarResultadosTimeout = setTimeout(() => toggleResultadosBusqueda(true), 150);
    });
    busquedaResultados?.addEventListener("mousedown", (e) => {
        const btn = e.target?.closest?.("[data-id]");
        if (btn?.dataset?.id) {
            e.preventDefault();
            e.stopPropagation();
            seleccionarProductoIngreso(Number(btn.dataset.id));
        }
    });
    almacenIngresoSelect?.addEventListener("change", actualizarStockIngresoActual);
    detalleIngresoSelect?.addEventListener("change", handleDetalleIngresoChange);
    detalleIngresoInput?.addEventListener("input", actualizarValidacionIngreso);
    detallePresetSelect?.addEventListener("change", handleDetalleProductoPresetChange);
    detalleNumeroInput?.addEventListener("input", handleDetalleProductoNumeroChange);
    busquedaTrasladoInput?.addEventListener("input", () => programarBusquedaCatalogoTraslado(busquedaTrasladoInput.value));
    busquedaTrasladoInput?.addEventListener("focus", () => renderResultadosTraslado(busquedaTrasladoInput.value));
    busquedaTrasladoInput?.addEventListener("blur", () => {
        ocultarResultadosTrasladoTimeout = setTimeout(() => toggleResultadosTraslado(true), 150);
    });
    busquedaTrasladoResultados?.addEventListener("mousedown", (e) => {
        const btn = e.target?.closest?.("[data-id]");
        if (btn?.dataset?.id) {
            e.preventDefault();
            e.stopPropagation();
            seleccionarProductoTraslado(Number(btn.dataset.id));
        }
    });
    almacenTrasladoOrigenSelect?.addEventListener("change", actualizarStockTrasladoActual);
    almacenTrasladoDestinoSelect?.addEventListener("change", actualizarStockTrasladoActual);
    detalleTrasladoSelect?.addEventListener("change", handleDetalleTrasladoChange);
    detalleTrasladoInput?.addEventListener("input", actualizarValidacionTraslado);
    cantidadTrasladoInput?.addEventListener("input", actualizarResumenTraslado);
    filtroFechaInicio?.addEventListener("change", () => {
        filtrosAvanzados.fechaInicio = filtroFechaInicio.value || null;
        resetPaginaProductos();
        cargarProductos();
    });
    filtroFechaFin?.addEventListener("change", () => {
        filtrosAvanzados.fechaFin = filtroFechaFin.value || null;
        validarRangoFechas();
        resetPaginaProductos();
        cargarProductos();
    });
    filtroFechaHoy?.addEventListener("click", () => setRangoRapidoFecha("hoy"));
    filtroFecha30?.addEventListener("click", () => setRangoRapidoFecha("30"));
    filtroStockOperador?.addEventListener("change", () => {
        filtrosAvanzados.stockOperador = filtroStockOperador.value || null;
        resetPaginaProductos();
        cargarProductos();
    });
    filtroStockValor?.addEventListener("input", () => {
        filtrosAvanzados.stockValor = filtroStockValor.value ? Number(filtroStockValor.value) : null;
        programarRecargaProductos();
    });
    sanitizeEnteroInput(stockNuevoInput, true);
    sanitizeEnteroInput(cantidadIngresoInput, false);
    cantidadIngresoInput?.addEventListener("input", actualizarValidacionIngreso);
    sanitizeEnteroInput(cantidadTrasladoInput, false);
    sanitizeEnteroInput(detalleNumeroInput, false);

    if (errorModalEl) {
        errorModalEl.addEventListener("show.bs.modal", () => {
            errorModalEl.style.zIndex = "2000";
        });
        errorModalEl.addEventListener("shown.bs.modal", () => {
            const backdrops = document.querySelectorAll(".modal-backdrop");
            const lastBackdrop = backdrops[backdrops.length - 1];
            if (lastBackdrop) lastBackdrop.style.zIndex = "1999";
        });
    }
}

function inicializarEstadoTabs() {
    const tabs = document.querySelectorAll("[data-tab-estado]");
    tabs.forEach(tab => {
        tab.addEventListener("click", () => {
            const estado = tab.dataset.tabEstado;
            if (estado) {
                setTabEstado(estado);
            }
        });
    });
    renderEstadoTabs();
}

function setTabEstado(estado, options = {}) {
    const { render = true, resetPage = true } = options;
    const target = normalize(estado) || "activo";
    if (target === estadoTabActual) {
        if (render) {
            if (resetPage) {
                resetPaginaProductos();
            }
            cargarProductos();
        }
        return;
    }
    estadoTabActual = target;
    renderEstadoTabs();
    if (render) {
        if (resetPage) {
            resetPaginaProductos();
        }
        cargarProductos();
    }
}

function renderEstadoTabs() {
    const tabs = document.querySelectorAll("[data-tab-estado]");
    tabs.forEach(tab => {
        const isActive = normalize(tab.dataset.tabEstado) === normalize(estadoTabActual);
        tab.classList.toggle("active", isActive);
        if (isActive) {
            tab.setAttribute("aria-selected", "true");
        } else {
            tab.removeAttribute("aria-selected");
        }
    });
}


function asegurarCategoriasProductos(force = false) {
    if (!force && Array.isArray(categoriasCache) && categoriasCache.length) {
        renderCategoriasModalSelect();
        actualizarCategoriasFiltro();
        return Promise.resolve(categoriasCache);
    }
    if (!force && categoriasPromise) {
        return categoriasPromise;
    }
    categoriasPromise = httpGetWithTimeout("/api/categorias", { params: { size: 500 } })
        .then(r => {
            const data = r?.data || {};
            categoriasCache = data.content || [];
            renderCategoriasModalSelect();
            actualizarCategoriasFiltro();
            return categoriasCache;
        })
        .catch(err => {
            categoriasCache = [];
            renderCategoriasModalSelect();
            throw err;
        })
        .finally(() => {
            categoriasPromise = null;
        });
    return categoriasPromise;
}

function actualizarCategoriasFiltro() {
    categoriasFiltro = (categoriasCache || [])
        .map(cat => ({ value: String(cat.id), label: cat.nombre }))
        .sort((a, b) => a.label.localeCompare(b.label));
    renderCategoriasFiltro();
}

function renderCategoriasFiltro() {
    const filtro = document.getElementById("filtroCategoria");
    if (!filtro) return;
    const opciones = ['<option value="">Todas</option>']
        .concat(categoriasFiltro.map(cat => `<option value="${escAttr(cat.value)}">${esc(cat.label)}</option>`))
        .join("");
    const seleccionActual = filtros.categoria || filtro.value;
    filtro.innerHTML = opciones;
    if (seleccionActual && categoriasFiltro.some(cat => cat.value === seleccionActual)) {
        filtro.value = seleccionActual;
    }
}

function renderCategoriasModalSelect() {
    const modalSelect = document.getElementById("categoriaInput");
    if (!modalSelect) return;
    if (!categoriasCache || !categoriasCache.length) {
        modalSelect.innerHTML = '<option value="">Sin categorías</option>';
        return;
    }
    modalSelect.innerHTML = categoriasCache.map(cat => `<option value="${escAttr(cat.id)}">${esc(cat.nombre)}</option>`).join("");
    if (categoriaPendienteSeleccion) {
        modalSelect.value = categoriaPendienteSeleccion;
        categoriaPendienteSeleccion = null;
    }
}

function asegurarMarcas(force = false) {
    if (!force && Array.isArray(marcasCache) && marcasCache.length) {
        marcas = marcasCache;
        renderMarcasSelects();
        return Promise.resolve(marcasCache);
    }
    if (!force && marcasPromise) {
        return marcasPromise;
    }
    marcasPromise = httpGetWithTimeout("/api/marcas", { params: { estado: "activo", size: 500 } })
        .then(r => {
            const data = r.data || {};
            const lista = Array.isArray(data.content) ? data.content : (Array.isArray(r.data) ? r.data : []);
            marcasCache = lista;
            marcas = lista;
            renderMarcasSelects();
            return marcasCache;
        })
        .catch(err => {
            marcasCache = [];
            marcas = [];
            renderMarcasSelects();
            throw err;
        })
        .finally(() => {
            marcasPromise = null;
        });
    return marcasPromise;
}

function cargarMarcas(force = false) {
    return asegurarMarcas(force);
}

function renderMarcasSelects() {
    const filtro = document.getElementById("filtroMarca");
    if (filtro) {
        const options = ['<option value="">Todas</option>']
            .concat(marcas.map(m => `<option value="${escAttr(m.id)}">${esc(m.nombre)}</option>`));
        filtro.innerHTML = options.join("");
        filtro.value = filtros.marca && marcas.some(m => String(m.id) === filtros.marca) ? filtros.marca : "";
        filtros.marca = filtro.value;
    }
    const marcaSelect = document.getElementById("marcaInput");
    if (marcaSelect) {
        const baseOptions = marcas.map(m => `<option value="${escAttr(m.id)}">${esc(m.nombre)}</option>`);
        const options = ['<option value="">Sin marca</option>'].concat(baseOptions);
        const current = marcaSelect.value;
        marcaSelect.innerHTML = options.join("");
        const target = marcaPendienteSeleccion || current;
        if (target && marcas.some(m => String(m.id) === String(target))) {
            marcaSelect.value = String(target);
        } else {
            marcaSelect.value = "";
        }
        marcaPendienteSeleccion = null;
    }
    const marcaModeloSelect = document.getElementById("modeloRapidaMarca");
    if (marcaModeloSelect) {
        if (marcas.length) {
            marcaModeloSelect.innerHTML = marcas.map(m => `<option value="${escAttr(m.id)}">${esc(m.nombre)}</option>`).join("");
        } else {
            marcaModeloSelect.innerHTML = '<option value="">Sin marcas disponibles</option>';
        }
    }
    if (filtros.marca) {
        renderFiltroModeloOptions(filtros.marca);
    }
}

function cargarModelosPorMarca(marcaId, forceReload, token) {
    if (!marcaId) return Promise.resolve([]);
    const key = String(marcaId);
    if (!forceReload && modelosPorMarca.has(key)) {
        return Promise.resolve(modelosPorMarca.get(key));
    }
    const start = performance.now();
    if (token) {
        logModalStep(token, `loadModelos/start marcaId=${key}`, 0, productoModalLoadingCount);
    }
    return withTimeout(
        httpGetWithTimeout("/api/modelos", { params: { marcaId: key, estado: "activo", size: 500 } }),
        MODAL_REQUEST_TIMEOUT_MS,
        "modelos"
    )
        .then(r => {
            const data = r.data || {};
            const lista = Array.isArray(data.content) ? data.content : (Array.isArray(r.data) ? r.data : []);
            modelosPorMarca.set(key, lista);
            if (token) {
                logModalStep(token, `loadModelos/done marcaId=${key}`, performance.now() - start, productoModalLoadingCount);
            }
            return lista;
        })
        .catch(() => {
            modelosPorMarca.set(key, []);
            if (token) {
                logModalStep(token, `loadModelos/error marcaId=${key}`, performance.now() - start, productoModalLoadingCount);
            }
            return [];
        });
}

function renderModeloSelectModal(marcaId, selectedId, token) {
    const modeloSelect = document.getElementById("modeloInput");
    if (!modeloSelect) return;
    if (!marcaId) {
        modeloSelect.innerHTML = '<option value="">Selecciona marca primero</option>';
        modeloSelect.disabled = true;
        modeloSelect.value = "";
        return;
    }
    cargarModelosPorMarca(marcaId, false, token).then(lista => {
        if (token && !isProductoModalTokenActive(token)) return;
        if (!modeloSelect) return;
        if (!lista.length) {
            modeloSelect.innerHTML = '<option value="">Sin modelos disponibles</option>';
            modeloSelect.disabled = false;
            modeloSelect.value = "";
            return;
        }
        const options = ['<option value="">Sin modelo</option>']
            .concat(lista.map(m => `<option value="${escAttr(m.id)}">${esc(m.nombre)}</option>`));
        modeloSelect.innerHTML = options.join("");
        modeloSelect.disabled = false;
        const target = selectedId || modeloPendienteSeleccion;
        if (target && lista.some(m => String(m.id) === String(target))) {
            modeloSelect.value = String(target);
        } else if (!selectedId) {
            modeloSelect.value = "";
        }
        modeloPendienteSeleccion = null;
    });
}

function renderFiltroModeloOptions(marcaId) {
    const filtroModelo = document.getElementById("filtroModelo");
    if (!filtroModelo) return;
    if (!marcaId) {
        filtroModelo.innerHTML = '<option value="">Selecciona una marca</option>';
        filtroModelo.disabled = true;
        filtroModelo.value = "";
        filtros.modelo = "";
        return;
    }
    cargarModelosPorMarca(marcaId).then(lista => {
        if (!filtroModelo) return;
        if (!lista.length) {
            filtroModelo.innerHTML = '<option value="">Sin modelos disponibles</option>';
            filtroModelo.disabled = true;
            filtroModelo.value = "";
            filtros.modelo = "";
            return;
        }
        const options = ['<option value="">Todos</option>']
            .concat(lista.map(m => `<option value="${escAttr(m.id)}">${esc(m.nombre)}</option>`));
        filtroModelo.innerHTML = options.join("");
        filtroModelo.disabled = false;
        if (filtros.modelo && !lista.some(m => String(m.id) === filtros.modelo)) {
            filtros.modelo = "";
        }
        filtroModelo.value = filtros.modelo || "";
    });
}

function cargarAlmacenesDisponibles() {
    return http.get("/api/almacenes")
        .then(r => {
            const data = r.data || {};
            const lista = Array.isArray(data.content) ? data.content : (Array.isArray(r.data) ? r.data : []);
            almacenesDisponibles = lista.filter(a => normalize(a.estado) === "activo");
            almacenesDisponibles.sort((a, b) => (Number(a.numero) || 0) - (Number(b.numero) || 0));
        })
        .catch(() => {
            almacenesDisponibles = [];
        })
        .finally(() => renderAlmacenesSelects());
}

function renderAlmacenesSelects() {
    const lista = obtenerListaAlmacenesParaSelect();
    const options = lista.map(a => `<option value="${escAttr(a.numero)}">${esc(a.nombre || `Almacén ${a.numero}`)}</option>`).join("");
    const selects = [
        "almacenTrasladoOrigenSelect",
        "almacenTrasladoDestinoSelect"
    ];
    selects.forEach(id => {
        const select = document.getElementById(id);
        if (!select) return;
        const current = select.value;
        select.innerHTML = options;
        const hasCurrent = lista.some(almacen => String(almacen.numero) === String(current));
        const defaultValue = lista[0]?.numero || ALMACENES_PREDETERMINADOS[0].numero;
        select.value = hasCurrent ? current : String(defaultValue);
    });
    renderCompraInicialInputs();
    renderIngresoStockInputs();
    renderTablaHeader();
}

function inicializarUploadersComprobantes() {
    if (!productoComprobantesUploader) {
        productoComprobantesUploader = createMultiFileUploader({
            inputId: "productoComprobantesInput",
            addBtnId: "productoComprobantesAddBtn",
            listId: "productoComprobantesList",
            allowMultiple: true,
            emptyText: "Sin fotos seleccionadas."
        });
    } else {
        productoComprobantesUploader.render();
    }
    if (!ingresoComprobantesUploader) {
        ingresoComprobantesUploader = createMultiFileUploader({
            inputId: "ingresoComprobantesInput",
            addBtnId: "ingresoComprobantesAddBtn",
            listId: "ingresoComprobantesList",
            allowMultiple: true,
            emptyText: "Sin fotos seleccionadas."
        });
    } else {
        ingresoComprobantesUploader.render();
    }
}

function createMultiFileUploader({ inputId, addBtnId, listId, allowMultiple = true, emptyText = "Sin fotos seleccionadas." }) {
    const input = document.getElementById(inputId);
    const list = document.getElementById(listId);
    if (!input || !list) return null;
    const addBtn = document.getElementById(addBtnId);
    const state = {
        files: [],
        previewUrls: [],
        fingerprints: new Set()
    };

    const notifyDuplicate = () => {
        if (typeof notificarWarning === "function") {
            notificarWarning("Esta imagen ya fue agregada.");
        }
    };

    const clearPreviewUrls = () => {
        state.previewUrls.forEach(url => URL.revokeObjectURL(url));
        state.previewUrls = [];
    };

    const setFiles = (files) => {
        state.files = Array.from(files || []);
        state.fingerprints = new Set(state.files.map(obtenerFingerprint).filter(Boolean));
        input.value = "";
        render();
    };

    const addFiles = (files) => {
        let agregados = 0;
        let duplicados = 0;
        (files || []).forEach(file => {
            const fingerprint = obtenerFingerprint(file);
            if (fingerprint && state.fingerprints.has(fingerprint)) {
                duplicados += 1;
                return;
            }
            if (!allowMultiple) {
                state.files = [];
                state.fingerprints.clear();
            }
            state.files.push(file);
            if (fingerprint) {
                state.fingerprints.add(fingerprint);
            }
            agregados += 1;
        });
        if (duplicados > 0) {
            notifyDuplicate();
        }
        if (agregados > 0) {
            render();
        }
    };

    const removeFile = (index) => {
        const actual = state.files[index];
        const fingerprint = obtenerFingerprint(actual);
        if (fingerprint) {
            state.fingerprints.delete(fingerprint);
        }
        state.files.splice(index, 1);
        render();
    };

    const render = () => {
        clearPreviewUrls();
        list.innerHTML = "";
        if (!state.files.length) {
            list.innerHTML = `<div class="text-muted small">${emptyText}</div>`;
            return;
        }
        state.files.forEach((file, index) => {
            const url = URL.createObjectURL(file);
            state.previewUrls.push(url);
            const row = document.createElement("div");
            row.className = "d-flex align-items-center gap-2 border rounded p-2 bg-white";
            const img = document.createElement("img");
            img.src = url;
            img.alt = file.name || `Comprobante ${index + 1}`;
            img.className = "rounded border";
            img.style.width = "56px";
            img.style.height = "56px";
            img.style.objectFit = "cover";
            const info = document.createElement("div");
            info.className = "flex-grow-1";
            const name = document.createElement("div");
            name.className = "small fw-semibold";
            name.textContent = file.name || `Foto ${index + 1}`;
            const meta = document.createElement("div");
            meta.className = "text-muted small";
            meta.textContent = formatBytes(file.size);
            const viewBtn = document.createElement("button");
            viewBtn.type = "button";
            viewBtn.className = "btn btn-outline-primary btn-sm";
            viewBtn.textContent = "Ver";
            viewBtn.addEventListener("click", () => abrirComprobantePreview(uploader, index));
            const removeBtn = document.createElement("button");
            removeBtn.type = "button";
            removeBtn.className = "btn btn-outline-danger btn-sm";
            removeBtn.textContent = "Quitar";
            removeBtn.addEventListener("click", () => removeFile(index));
            info.append(name, meta);
            row.append(img, info, viewBtn, removeBtn);
            list.append(row);
        });
    };

    const uploader = {
        getFiles: () => state.files.slice(),
        clear: () => setFiles([]),
        render
    };

    addBtn?.addEventListener("click", () => {
        input.click();
    });
    input.addEventListener("change", (e) => {
        const files = Array.from(e.target?.files || []);
        if (!files.length) return;
        if (allowMultiple) {
            addFiles(files);
        } else {
            setFiles([files[0]]);
        }
        input.value = "";
    });

    render();
    return uploader;
}

function obtenerFingerprint(file) {
    if (!file) return "";
    const name = file.name || "";
    const size = Number(file.size || 0);
    const lastModified = Number(file.lastModified || 0);
    return `${name}|${size}|${lastModified}`;
}

function abrirComprobantePreview(uploader, index) {
    comprobantePreviewUploader = uploader;
    mostrarComprobantePreview(index);
}

function mostrarComprobantePreview(index) {
    const files = comprobantePreviewUploader?.getFiles?.() || [];
    if (!files.length) return;
    const total = files.length;
    const nextIndex = Math.min(Math.max(index, 0), total - 1);
    const file = files[nextIndex];
    if (!file || !comprobantePreviewImage) return;
    comprobantePreviewIndex = nextIndex;
    if (comprobantePreviewUrl) {
        URL.revokeObjectURL(comprobantePreviewUrl);
    }
    comprobantePreviewUrl = URL.createObjectURL(file);
    comprobantePreviewImage.src = comprobantePreviewUrl;
    actualizarComprobantePreviewControls(total);
    const modalEl = document.getElementById("comprobantePreviewModal");
    const isOpen = modalEl?.classList.contains("show");
    if (!isOpen) {
        comprobantePreviewModal?.show();
    }
}

function actualizarComprobantePreviewControls(total) {
    const prevBtn = document.getElementById("comprobantePrevBtn");
    const nextBtn = document.getElementById("comprobanteNextBtn");
    if (!prevBtn || !nextBtn) return;
    const hayVarios = total > 1;
    prevBtn.disabled = !hayVarios || comprobantePreviewIndex <= 0;
    nextBtn.disabled = !hayVarios || comprobantePreviewIndex >= total - 1;
}

function formatBytes(value) {
    if (!Number.isFinite(value) || value <= 0) return "0 KB";
    const kb = Math.max(1, Math.ceil(value / 1024));
    return `${kb} KB`;
}

function renderStockInicialInputs() {
    const contenedor = document.getElementById("stockInicialInputsContainer");
    if (!contenedor) return;
    const lista = obtenerListaAlmacenesParaSelect();
    if (!lista.length) {
        contenedor.innerHTML = '<div class="col-12 text-muted small">No hay almacenes activos disponibles.</div>';
        return;
    }
    contenedor.innerHTML = lista.map(almacen => `
        <div class="col-12 col-md-4">
            <label class="form-label small fw-semibold mb-1">${esc(almacen.nombre || `Almacén ${almacen.numero}`)}</label>
            <input type="number" class="form-control form-control-sm" min="0" step="1"
                placeholder="Stock inicial" data-almacen="${escAttr(almacen.numero)}">
        </div>
    `).join("");
    obtenerStockInicialInputs().forEach(input => sanitizeEnteroInput(input, true));
    resetStockInicialInputs(productoActual);
}

function renderIngresoStockInputs() {
    const contenedor = document.getElementById("ingresoStockAlmacenesContainer");
    if (!contenedor) return;
    const lista = obtenerListaAlmacenesParaSelect();
    if (!lista.length) {
        contenedor.innerHTML = '<div class="col-12 text-muted small">No hay almacenes activos disponibles.</div>';
        return;
    }
    contenedor.innerHTML = lista.map(almacen => `
        <div class="col-12 col-lg-4">
            <div class="card card-body p-2 border-secondary-subtle h-100">
                <div class="fw-semibold small mb-1">${esc(almacen.nombre || `Almacén ${almacen.numero}`)}</div>
                <div class="mb-2">
                    <label class="form-label small mb-0">Stock actual</label>
                    <input type="text" class="form-control form-control-sm" data-stock-actual="${escAttr(almacen.numero)}" disabled>
                </div>
                <div class="mb-2">
                    <label class="form-label small mb-0">Cantidad a ingresar *</label>
                    <input type="number" class="form-control form-control-sm" min="0" step="1"
                        id="ingresoCantidad-${escAttr(almacen.numero)}"
                        data-almacen-ingreso="${escAttr(almacen.numero)}" placeholder="0">
                </div>
                <div>
                    <label class="form-label small mb-0">Stock final</label>
                    <input type="text" class="form-control form-control-sm" data-stock-final="${escAttr(almacen.numero)}" disabled>
                </div>
            </div>
        </div>
    `).join("");
    const inputs = contenedor.querySelectorAll("input[data-almacen-ingreso]");
    inputs.forEach(input => {
        sanitizeEnteroInput(input, true);
        input.addEventListener("input", () => actualizarValidacionIngreso());
    });
    actualizarResumenIngresoMultiple();
}

function renderCompraInicialInputs() {
    const contenedor = document.getElementById("productoCompraAlmacenesContainer");
    if (!contenedor) return;
    const lista = obtenerListaAlmacenesParaSelect();
    if (!lista.length) {
        contenedor.innerHTML = '<div class="col-12 text-muted small">No hay almacenes activos disponibles.</div>';
        return;
    }
    contenedor.innerHTML = lista.map(almacen => `
        <div class="col-12 col-md-4">
            <label class="form-label small fw-semibold mb-1">${esc(almacen.nombre || `Almacén ${almacen.numero}`)}</label>
            <input type="number" class="form-control form-control-sm"
                id="productoCompraCantidad-${escAttr(almacen.id ?? almacen.numero)}"
                data-almacen-compra="${escAttr(almacen.id ?? almacen.numero)}"
                min="0" step="1" placeholder="Cantidad inicial">
        </div>
    `).join("");
    const inputs = contenedor.querySelectorAll("input[data-almacen-compra]");
    inputs.forEach(input => {
        sanitizeEnteroInput(input, true);
        input.addEventListener("input", () => validarFormularioProducto());
    });
}

function renderProductoStockAjuste(lista) {
    const contenedor = document.getElementById("productoStockAjusteContainer");
    if (!contenedor) return;
    const data = Array.isArray(lista) ? lista : [];
    productoStockAjusteCache = data;
    if (!data.length) {
        contenedor.innerHTML = '<div class="col-12 text-muted small">No hay almacenes activos disponibles.</div>';
        return;
    }
    contenedor.innerHTML = data.map(item => {
        const nombre = item?.almacenNombre || item?.almacen || `Almacén ${item?.almacenId || ""}`;
        const stockActual = Number(item?.stockActual ?? item?.stock ?? 0);
        const almacenId = item?.almacenId ?? "";
        return `
        <div class="col-12 col-md-4">
            <div class="card card-body p-2 border-secondary-subtle h-100">
                <div class="fw-semibold small mb-1">${esc(nombre)}</div>
                <div class="mb-2">
                    <label class="form-label small mb-0">Stock actual</label>
                    <input type="text" class="form-control form-control-sm" value="${fmt(stockActual)}" readonly disabled>
                </div>
                <div>
                    <label class="form-label small mb-0">Stock final</label>
                    <input type="number" class="form-control form-control-sm" step="1" min="0"
                        placeholder="Nuevo stock" data-almacen-ajuste="${escAttr(almacenId)}"
                        data-stock-actual="${escAttr(stockActual)}">
                </div>
            </div>
        </div>`;
    }).join("");
    contenedor.querySelectorAll("input[data-almacen-ajuste]").forEach(input => {
        input.addEventListener("input", () => validarAjusteStockInput(input));
    });
}

function obtenerCompraInicialValores() {
    const contenedor = document.getElementById("productoCompraAlmacenesContainer");
    if (!contenedor) return [];
    return Array.from(contenedor.querySelectorAll("input[data-almacen-compra]"))
        .map(input => {
            const numero = input.dataset.almacenCompra;
            const raw = (input.value || "").trim();
            const cantidad = raw === "" ? 0 : parseEntero(raw, true);
            return {
                almacenId: numero ? Number(numero) : null,
                cantidad
            };
        });
}

function obtenerAjustesStockProducto() {
    const contenedor = document.getElementById("productoStockAjusteContainer");
    if (!contenedor) return { ajustes: [], invalido: false };
    const ajustes = [];
    let invalido = false;
    Array.from(contenedor.querySelectorAll("input[data-almacen-ajuste]")).forEach(input => {
        const raw = (input.value || "").trim();
        if (!raw) {
            input.classList.remove("is-invalid");
            const err = getFieldErrorElement(input);
            if (err) err.textContent = "";
            return;
        }
        if (!validarAjusteStockInput(input)) {
            invalido = true;
            return;
        }
        const stockFinal = Number(raw);
        const almacenId = Number(input.dataset.almacenAjuste);
        const stockActual = Number(input.dataset.stockActual ?? 0);
        if (!almacenId) {
            invalido = true;
            input.classList.add("is-invalid");
            const err = getFieldErrorElement(input);
            if (err) err.textContent = "Almacén inválido";
            return;
        }
        ajustes.push({ almacenId, stockFinal, stockActual });
    });
    return { ajustes, invalido };
}

function renderTablaHeader() {
    const thead = document.getElementById("productosTableHead");
    if (!thead) return;
    const almacenes = obtenerAlmacenesParaTabla();
    const stockHeaders = almacenes.map(alm => {
        const nombre = alm.nombre || `Almacén ${alm.numero || alm.id || ""}`;
        return `<th class="stock-col" style="width: 110px;">${esc(nombre)}</th>`;
    }).join("");
    const columns = [
        '<th style="width: 140px;">CÓDIGO</th>',
        '<th>PRODUCTO</th>',
        '<th>DETALLE</th>',
        '<th class="numeric-col" style="width: 110px;">P. UNIT</th>',
        '<th class="numeric-col" style="width: 110px;">P. COMPRA</th>',
        '<th class="numeric-col" style="width: 110px;">P. MAYOR</th>',
        '<th class="numeric-col" style="width: 130px;">P. PREFERENCIAL</th>',
        '<th class="numeric-col" style="width: 120px;">P. OFERTA</th>',
        stockHeaders,
        '<th class="stock-col" style="width: 110px;">TOTAL</th>',
        '<th style="width: 160px;">ACCIONES</th>'
    ];
    thead.innerHTML = `<tr>${columns.join("")}</tr>`;
}

function obtenerAlmacenesParaTabla() {
    return almacenesDisponibles.length ? almacenesDisponibles : ALMACENES_PREDETERMINADOS;
}

function obtenerStockInicialInputs() {
    const contenedor = document.getElementById("stockInicialInputsContainer");
    if (!contenedor) return [];
    return Array.from(contenedor.querySelectorAll("input[data-almacen]"));
}

function resetStockInicialInputs(producto) {
    const inputs = obtenerStockInicialInputs();
    inputs.forEach(input => {
        if (!producto) {
            input.value = "";
            return;
        }
        const numero = input.dataset.almacen;
        const stock = obtenerStockProductoPorNumero(producto, numero);
        input.value = Number.isFinite(stock) && stock > 0 ? stock : "";
    });
}

function obtenerStockInicialValores() {
    const valores = {};
    obtenerStockInicialInputs().forEach(input => {
        const numero = input.dataset.almacen;
        if (!numero) return;
        const raw = (input.value || "").trim();
        if (!raw) {
            valores[numero] = 0;
            return;
        }
        const parsed = parseEntero(raw, true);
        valores[numero] = parsed == null ? null : parsed;
    });
    return valores;
}

function obtenerListaAlmacenesParaSelect() {
    return almacenesDisponibles.length ? almacenesDisponibles : ALMACENES_PREDETERMINADOS;
}

function obtenerPrimerAlmacenActivo() {
    const lista = obtenerListaAlmacenesParaSelect();
    return String(lista[0]?.numero || ALMACENES_PREDETERMINADOS[0].numero);
}

function obtenerSegundoAlmacenActivo() {
    const lista = obtenerListaAlmacenesParaSelect();
    if (lista.length >= 2) {
        return String(lista[1].numero);
    }
    return obtenerPrimerAlmacenActivo();
}

function ensureProveedoresCargados() {
    if (Array.isArray(proveedoresCache) && proveedoresCache.length) {
        proveedores = proveedoresCache;
        renderProveedorSelects();
        return Promise.resolve();
    }
    if (proveedoresPromise) return proveedoresPromise;
    proveedoresPromise = cargarProveedores()
        .catch((err) => {
            console.warn("No se pudieron cargar proveedores", err);
            throw err;
        })
        .finally(() => {
            proveedoresPromise = null;
        });
    return proveedoresPromise;
}

function cargarProveedores() {
    return httpGetWithTimeout("/api/proveedores")
        .then(r => {
            const data = Array.isArray(r.data) ? r.data : (r.data?.content || []);
            proveedores = data;
            proveedoresCache = data;
            renderProveedorSelects();
        })
        .catch((err) => {
            proveedores = [];
            proveedoresCache = [];
            renderProveedorSelects();
            throw err;
        });
}

function renderProveedorSelects() {
    const options = ['<option value="">Selecciona proveedor</option>'].concat(
        proveedores.map(p => {
            const label = `${p.nombre || p.responsable || "Proveedor"}${p.numeroDocumento ? " - " + p.numeroDocumento : ""}`;
            return `<option value="${p.id}">${esc(label)}</option>`;
        })
    );
    const ingresoSelect = document.getElementById("ingresoProveedorSelect");
    if (ingresoSelect) {
        ingresoSelect.innerHTML = options.join("");
        if (ultimoProveedorSeleccionado) {
            ingresoSelect.value = ultimoProveedorSeleccionado;
        }
    }
    const productoSelect = document.getElementById("productoProveedorSelect");
    if (productoSelect) {
        productoSelect.innerHTML = options.join("");
    }
}

function invalidateProductoModalCache(options = {}) {
    if (options.categorias) {
        categoriasCache = null;
        categoriasPromise = null;
    }
    if (options.marcas) {
        marcasCache = null;
        marcasPromise = null;
    }
    if (options.proveedores) {
        proveedoresCache = null;
        proveedoresPromise = null;
    }
}

function resetPaginaProductos() {
    paginacionProductos.page = 0;
}

function programarRecargaProductos() {
    if (filtroProductosTimer) {
        clearTimeout(filtroProductosTimer);
    }
    resetPaginaProductos();
    filtroProductosTimer = setTimeout(() => cargarProductos(), 350);
}

function buildProductosParams() {
    const params = {
        page: paginacionProductos.page || 0,
        size: paginacionProductos.size || DEFAULT_PAGE_SIZE,
        sort: DEFAULT_SORT_PRODUCTOS
    };
    const texto = (filtros.texto || "").trim();
    if (texto) {
        params.texto = texto;
    }
    const categoriaId = filtros.categoria ? Number(filtros.categoria) : null;
    if (Number.isFinite(categoriaId) && categoriaId > 0) {
        params.categoriaId = categoriaId;
    }
    const marcaId = filtros.marca ? Number(filtros.marca) : null;
    if (Number.isFinite(marcaId) && marcaId > 0) {
        params.marcaId = marcaId;
    }
    const modeloId = filtros.modelo ? Number(filtros.modelo) : null;
    if (Number.isFinite(modeloId) && modeloId > 0) {
        params.modeloId = modeloId;
    }
    if (estadoTabActual) {
        params.estado = estadoTabActual;
    }
    if (filtrosAvanzados.fechaInicio) {
        params.fechaInicio = filtrosAvanzados.fechaInicio;
    }
    if (filtrosAvanzados.fechaFin) {
        params.fechaFin = filtrosAvanzados.fechaFin;
    }
    if (filtrosAvanzados.stockOperador && filtrosAvanzados.stockValor != null) {
        params.stockOperador = filtrosAvanzados.stockOperador;
        params.stockValor = filtrosAvanzados.stockValor;
    }
    return params;
}

function actualizarPaginacionProductos(payload, fallbackCount = 0) {
    const page = Number(payload.page ?? payload.number);
    const size = Number(payload.size ?? payload.pageable?.pageSize);
    const totalElements = Number(payload.totalElements);
    const totalPages = Number(payload.totalPages);
    if (!Number.isNaN(page)) paginacionProductos.page = page;
    if (!Number.isNaN(size) && size > 0) paginacionProductos.size = size;
    if (!Number.isNaN(totalElements)) {
        paginacionProductos.totalElements = totalElements;
    } else {
        paginacionProductos.totalElements = fallbackCount || 0;
    }
    if (!Number.isNaN(totalPages)) {
        paginacionProductos.totalPages = totalPages;
    } else {
        paginacionProductos.totalPages = paginacionProductos.size > 0
            ? Math.ceil((fallbackCount || 0) / paginacionProductos.size)
            : 0;
    }
    syncPageSizeSelect();
}

function setProductosLoading(loading) {
    productosLoading = loading;
    const select = document.getElementById("productosPageSize");
    if (select) {
        select.disabled = loading;
    }
    const indicator = document.getElementById("productosLoadingIndicator");
    if (indicator) {
        indicator.classList.toggle("d-none", !loading);
    }
}

async function cargarProductos(options = {}) {
    const append = Boolean(options.append);
    const loadToken = ++productosLoadToken;
    setProductosLoading(true);
    if (!append) {
        productosHasMore = true;
        renderTablaLoading();
    }
    try {
        const params = buildProductosParams();
        const resp = await http.get("/api/productos", { params });
        if (loadToken !== productosLoadToken) return;
        const data = resp?.data || {};
        const nuevos = Array.isArray(data.content) ? data.content : [];
        if (append) {
            productos = productos.concat(nuevos);
        } else {
            productos = nuevos;
        }
        actualizarPaginacionProductos(data, productos.length);
        actualizarProductosHasMore(data, nuevos);
        renderTabla();
    } catch (_) {
        if (loadToken !== productosLoadToken) return;
        if (!append) {
            productos = [];
            actualizarPaginacionProductos({}, 0);
            renderError("No se pudieron cargar los productos");
        } else {
            productosHasMore = false;
        }
    } finally {
        if (loadToken === productosLoadToken) {
            setProductosLoading(false);
        }
    }
}

function renderTablaLoading() {
    const grid = document.getElementById("productosCardGrid");
    if (!grid) return;
    grid.innerHTML = `
        <div class="productos-item-card productos-item-card--empty text-muted text-center">
            <span class="spinner-border spinner-border-sm me-2"></span>Cargando productos...
        </div>`;
    renderProductosResumen(true);
}

function renderTabla() {
    const grid = document.getElementById("productosCardGrid");
    if (!grid) return;
    const lista = productos || [];
    if (!lista.length) {
        grid.innerHTML = `<div class="productos-item-card productos-item-card--empty text-muted text-center">No hay productos</div>`;
        renderProductosResumen();
        return;
    }

    grid.innerHTML = lista.map(p => renderProductoCard(p)).join("");
    renderProductosResumen();
}

function renderProductoCard(producto) {
    const enCooldownTabla = Date.now() < verTablaCooldownUntil;
    const estado = normalize(producto?.estado || "");
    const estadoLabel = estado === "inactivo" ? "Inactivo" : "Activo";
    const estadoClass = estado === "inactivo"
        ? "productos-item-card-status--inactivo"
        : "productos-item-card-status--activo";
    return `
        <article class="productos-item-card">
            <div class="productos-item-card-header">
                <span class="productos-item-card-code">${esc(producto?.codigoInventario || producto?.codInventario || "-")}</span>
                <span class="productos-item-card-status ${estadoClass}">${esc(estadoLabel)}</span>
            </div>
            <div>
                <div class="productos-item-card-name">${esc(producto?.nombre || "-")}</div>
                <div class="productos-item-card-detail">${esc(producto?.detalle || "-")}</div>
            </div>
            <div>
                <div class="productos-item-card-section-header">
                    <div class="productos-item-card-section-title">Precios</div>
                    <div class="productos-item-card-actions bx-card-actions">
                        <button class="btn btn-sm btn-outline-primary btn-accion-table ${enCooldownTabla ? "disabled" : ""}"
                                ${enCooldownTabla ? "disabled aria-disabled=\"true\"" : ""}
                                onclick="verFotoDesdeTabla(${producto?.id})"
                                title="${enCooldownTabla ? "Espera unos segundos para ver la imagen" : "Ver foto"}">Ver</button>
                        <button class="btn btn-sm btn-outline-info btn-accion-table ${hasPermiso('PRODUCTO_EDITAR') ? "" : "disabled"}"
                                ${hasPermiso('PRODUCTO_EDITAR') ? "" : "disabled aria-disabled=\"true\""}
                                onclick="editarProducto(${producto?.id})">Editar</button>
                        <button class="btn btn-sm btn-toggle-estado ${estado === 'activo' ? 'btn-danger' : 'btn-success'} ${hasPermiso('PRODUCTO_INACTIVAR') ? "" : "disabled"}"
                                ${hasPermiso('PRODUCTO_INACTIVAR') ? "" : "disabled aria-disabled=\"true\""}
                                onclick="toggleProducto(${producto?.id}, '${producto?.estado}')">
                            ${estado === 'activo' ? 'Inactivar' : 'Activar'}
                        </button>
                    </div>
                </div>
                <div class="productos-item-card-prices">
                    ${renderPrecioChip("Unit", producto?.precioUnitario, "unit")}
                    ${renderPrecioChip("Compra", producto?.precioCompra, "compra")}
                    ${renderPrecioChip("Mayor", producto?.precioMayor, "mayor")}
                    ${renderPrecioChip("Pref", producto?.precioPreferencial, "pref")}
                    ${renderPrecioChip("R", producto?.precioR, "r")}
                    ${renderPrecioChip("Oferta", producto?.precioOferta, "oferta")}
                </div>
            </div>
            <div>
                <div class="productos-item-card-section-title">Stock</div>
                <div class="productos-item-card-stocks">
                    ${renderStockChips(producto)}
                    <span class="productos-stock-chip productos-stock-chip--total">Total: ${fmt(producto?.stockTotal)}</span>
                </div>
            </div>
        </article>
    `;
}

function renderPrecioChip(label, value, variant) {
    return `
        <div class="productos-price-chip productos-price-chip--${variant}">
            <span class="productos-price-label">${esc(label)}</span>
            <span class="productos-price-value">S/ ${fmtPrecio(value)}</span>
        </div>
    `;
}

function renderStockChips(producto) {
    const almacenes = obtenerAlmacenesParaTabla();
    if (!almacenes.length) {
        return '<span class="productos-stock-chip">Sin almacenes</span>';
    }
    return almacenes.map(alm => {
        const numero = alm.numero || alm.id;
        const clave = `stockAlmacen${numero}`;
        const stock = producto?.[clave] ?? producto?.[`stockAlmacen${alm.id}`] ?? 0;
        const nombre = alm.nombre || `Alm ${numero}`;
        return `<span class="productos-stock-chip">${esc(nombre)}: ${fmt(stock)}</span>`;
    }).join("");
}

function getProductosFiltrados() {
    return productos || [];
}

function renderProductosResumen(loading = false) {
    const el = document.getElementById("productosRangeInfo");
    if (!el) return;
    if (loading) {
        el.textContent = "Cargando...";
        return;
    }
    const loaded = (productos || []).length;
    const total = Number(paginacionProductos.totalElements || 0);
    if (!total) {
        el.textContent = `Mostrando ${loaded} producto${loaded === 1 ? "" : "s"}`;
        return;
    }
    el.textContent = `Mostrando ${loaded} de ${total}`;
}

function renderPaginacionProductos() {
    const pag = document.getElementById("productosPagination");
    if (!pag) return;
    const totalPaginas = paginacionProductos.totalPages || 0;
    if (totalPaginas <= 1) {
        pag.innerHTML = "";
        return;
    }
    const current = paginacionProductos.page || 0;
    let start = Math.max(0, current - Math.floor(MAX_PAGE_LINKS_PRODUCTOS / 2));
    let end = Math.min(totalPaginas - 1, start + MAX_PAGE_LINKS_PRODUCTOS - 1);
    if (end - start < MAX_PAGE_LINKS_PRODUCTOS - 1) {
        start = Math.max(0, end - (MAX_PAGE_LINKS_PRODUCTOS - 1));
    }

    const items = [];
    const prevDisabled = current <= 0;
    items.push(buildProductoPageItem("«", current - 1, prevDisabled, false));
    for (let i = start; i <= end; i += 1) {
        items.push(buildProductoPageItem(String(i + 1), i, false, i === current));
    }
    const nextDisabled = current >= totalPaginas - 1;
    items.push(buildProductoPageItem("»", current + 1, nextDisabled, false));
    pag.innerHTML = items.join("");
}

function buildProductoPageItem(label, page, disabled, active) {
    const classes = ["page-item"];
    if (disabled) classes.push("disabled");
    if (active) classes.push("active");
    return `
        <li class="${classes.join(" ")}">
            <a class="page-link" href="#" data-page="${disabled ? "" : page}">${label}</a>
        </li>
    `;
}

function handleProductosPaginationClick(event) {
    const link = event.target.closest("a[data-page]");
    if (!link) return;
    event.preventDefault();
    if (productosLoading) return;
    if (!link.dataset.page) return;
    const page = Number(link.dataset.page);
    if (Number.isNaN(page) || page === paginacionProductos.page) return;
    if (page < 0 || page >= (paginacionProductos.totalPages || 0)) return;
    paginacionProductos.page = page;
    cargarProductos();
}

function syncPageSizeSelect() {
    const select = document.getElementById("productosPageSize");
    if (!select) return;
    const size = String(paginacionProductos.size || DEFAULT_PAGE_SIZE);
    if (select.value !== size) {
        select.value = size;
    }
}

function actualizarProductosHasMore(payload, nuevos = []) {
    const total = Number(payload?.totalElements ?? paginacionProductos.totalElements);
    if (Number.isFinite(total) && total > 0) {
        productosHasMore = productos.length < total;
        return;
    }
    const size = paginacionProductos.size || DEFAULT_PAGE_SIZE;
    if (!(nuevos || []).length) {
        productosHasMore = false;
        return;
    }
    productosHasMore = (nuevos || []).length >= size;
}

function initProductosInfiniteScroll() {
    const sentinel = document.getElementById("productosInfiniteSentinel");
    const scrollContainer = document.getElementById("productosListScroll");
    if (!sentinel) return;
    if (productosInfiniteObserver) {
        productosInfiniteObserver.disconnect();
    }
    productosInfiniteObserver = new IntersectionObserver((entries) => {
        const entry = entries[0];
        if (!entry || !entry.isIntersecting) return;
        cargarMasProductos();
    }, { root: scrollContainer || null, rootMargin: "240px 0px", threshold: 0 });
    productosInfiniteObserver.observe(sentinel);
}

function cargarMasProductos() {
    if (productosLoading || !productosHasMore) return;
    const totalPages = paginacionProductos.totalPages || 0;
    if (totalPages && paginacionProductos.page >= totalPages - 1) {
        productosHasMore = false;
        return;
    }
    paginacionProductos.page += 1;
    cargarProductos({ append: true });
}

function getProductosColspan() {
    const stockCount = obtenerAlmacenesParaTabla().length;
    return 10 + stockCount;
}

function limpiarFiltros() {
    const inputTexto = document.getElementById("filtroTexto");
    const selectCategoria = document.getElementById("filtroCategoria");
    const selectMarca = document.getElementById("filtroMarca");
    const selectModelo = document.getElementById("filtroModelo");
    const filtroFechaInicio = document.getElementById("filtroFechaInicio");
    const filtroFechaFin = document.getElementById("filtroFechaFin");
    const filtroFechaHoy = document.getElementById("filtroFechaHoy");
    const filtroFecha30 = document.getElementById("filtroFecha30");
    if (inputTexto) inputTexto.value = "";
    if (selectCategoria) selectCategoria.value = "";
    if (selectMarca) selectMarca.value = "";
    if (selectModelo) {
        selectModelo.innerHTML = '<option value="">Selecciona una marca</option>';
        selectModelo.disabled = true;
    }
    if (filtroFechaInicio) filtroFechaInicio.value = "";
    if (filtroFechaFin) filtroFechaFin.value = "";
    const filtroStockOperador = document.getElementById("filtroStockOperador");
    const filtroStockValor = document.getElementById("filtroStockValor");
    if (filtroStockOperador) filtroStockOperador.value = "";
    if (filtroStockValor) filtroStockValor.value = "";
    if (filtroFechaHoy) filtroFechaHoy.classList.remove("active");
    if (filtroFecha30) filtroFecha30.classList.remove("active");
    filtros.texto = "";
    filtros.categoria = "";
    filtros.marca = "";
    filtros.modelo = "";
    filtrosAvanzados.fechaInicio = null;
    filtrosAvanzados.fechaFin = null;
    filtrosAvanzados.stockOperador = null;
    filtrosAvanzados.stockValor = null;
    resetPaginaProductos();
    cargarProductos();
}

function waitForProductoModalShown(token) {
    const modalEl = document.getElementById("productoModal");
    if (!modalEl || modalEl.classList.contains("show")) {
        return Promise.resolve();
    }
    return new Promise((resolve) => {
        let done = false;
        const finish = () => {
            if (done) return;
            done = true;
            modalEl.removeEventListener("shown.bs.modal", onShown);
            modalEl.removeEventListener("hidden.bs.modal", onHidden);
            resolve();
        };
        const onShown = () => {
            if (token && isProductoModalTokenActive(token)) {
                logModalStep(token, "modal/shown", 0, productoModalLoadingCount);
            }
            finish();
        };
        const onHidden = () => {
            if (token && isProductoModalTokenActive(token)) {
                logModalStep(token, "modal/hidden-before-shown", 0, productoModalLoadingCount);
            }
            finish();
        };
        modalEl.addEventListener("shown.bs.modal", onShown);
        modalEl.addEventListener("hidden.bs.modal", onHidden);
    });
}

function setProductoModalMode(mode) {
    productoModalMode = mode;
    modalEsEdicion = mode === "EDIT";
    const compraGroup = document.getElementById("productoCompraInicialGroup");
    if (compraGroup) {
        compraGroup.classList.toggle("d-none", modalEsEdicion);
    }
    const ajusteGroup = document.getElementById("productoStockAjusteGroup");
    if (ajusteGroup) {
        ajusteGroup.classList.toggle("d-none", !modalEsEdicion);
    }
}

function aplicarProductoModal(producto, token) {
    productoActual = producto || null;
    document.getElementById("productoId").value = producto?.id || "";
    actualizarBotonIngresoStockProducto();
    document.getElementById("codigoInput").value = producto?.codigoInventario || producto?.codInventario || "";
    document.getElementById("nombreInput").value = producto?.nombre || "";
    inicializarDetalleProducto(producto?.detalle || "");
    document.getElementById("categoriaInput").value = producto?.categoriaId || "";
    const marcaSelect = document.getElementById("marcaInput");
    const modeloSelect = document.getElementById("modeloInput");
    const marcaIdProducto = producto?.marcaId ? String(producto.marcaId) : "";
    if (marcaSelect) {
        marcaSelect.value = marcaIdProducto;
    }
    if (marcaIdProducto) {
        renderModeloSelectModal(marcaIdProducto, producto?.modeloId ? String(producto.modeloId) : "", token);
    } else if (modeloSelect) {
        renderModeloSelectModal("", "", token);
    }
    document.getElementById("precioUnitarioInput").value = producto?.precioUnitario ?? "";
    document.getElementById("precioCompraInput").value = producto?.precioCompra ?? "";
    document.getElementById("precioMayorInput").value = producto?.precioMayor ?? "";
    document.getElementById("precioPreferencialInput").value = producto?.precioPreferencial ?? "";
    document.getElementById("precioOfertaInput").value = producto?.precioOferta ?? "";
    document.getElementById("precioRInput").value = producto?.precioR ?? "";
    const tipoIgvSelect = document.getElementById("productoTipoIgvSelect");
    productoIgvOriginal = (producto?.tipoIgv || "GRAVADO").toString().toUpperCase();
    if (tipoIgvSelect) {
        tipoIgvSelect.value = productoIgvOriginal;
    }
    const tipoIgvConfirm = document.getElementById("productoTipoIgvConfirmCheck");
    if (tipoIgvConfirm) {
        tipoIgvConfirm.checked = false;
    }
    actualizarTipoIgvUI();
    const compraCostoInput = document.getElementById("productoCompraCostoInput");
    if (compraCostoInput) {
        compraCostoInput.value = producto?.precioCompra ?? "";
    }
    renderCompraInicialInputs();
    const compraProveedorSelect = document.getElementById("productoProveedorSelect");
    if (compraProveedorSelect) {
        compraProveedorSelect.value = "";
    }
    productoComprobantesUploader?.clear();
    fotoSeleccionada = producto?.foto || null;
    actualizarFotoPreview();
    validarFormularioProducto();
}

async function openProductoModal(producto, options = {}) {
    const mode = options.mode || (producto ? "EDIT" : "CREATE");
    const esEdicion = mode === "EDIT";
    const productoId = options.productoId || producto?.id || null;
    if (esEdicion && !hasPermiso("PRODUCTO_EDITAR")) {
        mostrarToast("No tienes permisos para editar productos.", "warning");
        return;
    }
    if (!esEdicion && !hasPermiso("PRODUCTO_CREAR")) {
        mostrarToast("No tienes permisos para crear productos.", "warning");
        return;
    }
    if (esEdicion && !producto && !productoId) {
        mostrarToast("No se pudo resolver el producto a editar.", "warning");
        return;
    }
    if (productoModalLoading && isProductoModalOpen()) {
        console.info("[MODAL_PRODUCTO] paso=open/skip ya cargando");
        return;
    }
    if (productoModalLoading && !isProductoModalOpen()) {
        resetProductoModalLoading("open/force-reset", productoModalLoadToken);
    }
    const presetToken = Number.isFinite(options?.token) ? options.token : null;
    const loadToken = presetToken != null ? presetToken : (productoModalLoadToken + 1);
    productoModalLoadToken = loadToken;
    productoModalActiveToken = loadToken;
    productoModalLoadingCount = 0;
    resetProductoModalLoading("open/init", loadToken);
    productoModalRetryState = { producto, options: { mode, productoId } };
    setProductoModalMode(mode);
    productoActual = producto || null;
    const errorEl = document.getElementById("productoModalError");
    try {
        logModalStep(loadToken, esEdicion ? "openEditar/start" : "openNuevo/start", 0, productoModalLoadingCount);
        if (errorEl) {
            errorEl.textContent = "";
        }
        if (!esEdicion) {
            document.getElementById("productoForm").reset();
        }
        limpiarErroresProducto();
        resetFotoSeleccion();
        const fotoInput = document.getElementById("fotoInput");
        if (fotoInput) fotoInput.value = "";
        document.getElementById("productoModalTitle").textContent = esEdicion ? "Editar Producto" : "Crear Producto";
        productoComprobantesUploader?.clear();
        productoModal.show();
        const shownPromise = waitForProductoModalShown(loadToken);
        const needsCategorias = !Array.isArray(categoriasCache) || !categoriasCache.length;
        const needsMarcas = !Array.isArray(marcasCache) || !marcasCache.length;
        const needsProveedores = !esEdicion && (!Array.isArray(proveedoresCache) || !proveedoresCache.length);
        const errores = [];
        if (window.httpReady) {
            const start = performance.now();
            try {
                await withTimeout(window.httpReady, MODAL_REQUEST_TIMEOUT_MS, "httpReady");
                logModalStep(loadToken, "httpReady/done", performance.now() - start, productoModalLoadingCount);
            } catch (err) {
                logModalStep(loadToken, "httpReady/error", performance.now() - start, productoModalLoadingCount);
                errores.push("http");
            }
        }
        let productoData = producto || null;
        let stockData = [];
        const stockContainer = document.getElementById("productoStockAjusteContainer");
        if (esEdicion && stockContainer) {
            stockContainer.innerHTML = '<div class="col-12 text-muted small">Cargando almacenes...</div>';
        }
        const tareas = [];
        if (esEdicion && !productoData && productoId) {
            tareas.push(runProductoModalTask("producto", loadToken, async () => {
                const resp = await httpGetWithTimeout(`/api/productos/${productoId}`);
                productoData = resp?.data || null;
                return productoData;
            }).catch(() => errores.push("producto")));
        }
        if (esEdicion && productoId) {
            tareas.push(runProductoModalTask("stock", loadToken, async () => {
                const resp = await httpGetWithTimeout(`/api/productos/${productoId}/stock-por-almacen`);
                stockData = Array.isArray(resp?.data) ? resp.data : [];
                return stockData;
            }).catch(() => errores.push("stock")));
        }
        if (needsProveedores) {
            tareas.push(runProductoModalTask("proveedores", loadToken, () => ensureProveedoresCargados())
                .catch(() => errores.push("proveedores")));
        }
        if (needsCategorias) {
            tareas.push(runProductoModalTask("categorias", loadToken, () => asegurarCategoriasProductos())
                .catch(() => errores.push("categorias")));
        }
        if (needsMarcas) {
            tareas.push(runProductoModalTask("marcas", loadToken, () => asegurarMarcas())
                .catch(() => errores.push("marcas")));
        }
        if (tareas.length) {
            await Promise.all(tareas);
        }
        await shownPromise;

        if (!isProductoModalTokenActive(loadToken) || !isProductoModalOpen()) {
            return;
        }
        if (errores.length) {
            mostrarError("No se pudieron cargar algunos datos. Puedes continuar.", errorEl);
        }
        if (esEdicion) {
            if (!productoData) {
                mostrarError("No se pudo cargar el producto. Intenta nuevamente.", errorEl);
            } else {
                aplicarProductoModal(productoData, loadToken);
            }
            renderProductoStockAjuste(stockData);
        } else {
            aplicarProductoModal(null, loadToken);
            renderProductoStockAjuste([]);
        }
        logModalStep(loadToken, esEdicion ? "openEditar/ready" : "openNuevo/ready", 0, productoModalLoadingCount);
    } catch (err) {
        const msg = err?.code === "TIMEOUT" ? "Tiempo de espera agotado" : "No se pudo cargar el modal.";
        mostrarError(msg, errorEl);
        logModalStep(loadToken, "open/error", 0, productoModalLoadingCount);
    } finally {
        if (isProductoModalTokenActive(loadToken)) {
            resetProductoModalLoading("open/finally", loadToken);
        }
    }
}

function setProductoModalLoadingState(loading, showRetry, meta = {}) {
    productoModalLoading = loading;
    const label = meta.label || "state";
    const token = meta.token != null ? meta.token : productoModalLoadToken;
    const count = Number.isFinite(meta.count) ? meta.count : (loading ? 1 : 0);
    const ms = Number.isFinite(meta.ms) ? Math.round(meta.ms) : null;
    const msText = ms != null ? ` ms=${ms}` : "";
    console.info(`[MODAL_PRODUCTO] token=${token} paso=loading/${label}${msText} loading=${loading} count=${count}`);
    const loader = document.getElementById("productoModalLoader");
    if (loader) {
        loader.classList.toggle("d-none", !loading);
    }
    const retryBtn = document.getElementById("productoModalRetryBtn");
    if (retryBtn) {
        retryBtn.disabled = !showRetry;
        retryBtn.classList.toggle("d-none", !showRetry);
    }
    const form = document.getElementById("productoForm");
    if (form) {
        form.querySelectorAll("input, select, textarea").forEach(el => {
            if (el.hasAttribute("data-keep-enabled")) return;
            el.disabled = loading;
        });
    }
    const btnGuardar = document.getElementById("btnGuardarProducto");
    if (btnGuardar) {
        btnGuardar.disabled = loading;
    }
}

function isProductoModalOpen() {
    const modalEl = document.getElementById("productoModal");
    return modalEl?.classList.contains("show");
}

function actualizarBotonIngresoStockProducto() {
    const btn = document.getElementById("btnIngresoStockProducto");
    if (!btn) return;
    const tieneId = !!document.getElementById("productoId")?.value;
    const permitido = hasPermiso("MOVIMIENTO_CREAR");
    const mostrar = tieneId && permitido;
    btn.classList.toggle("d-none", !mostrar);
    btn.disabled = !mostrar;
}

function abrirIngresoStockDesdeProducto() {
    const id = document.getElementById("productoId")?.value;
    if (!id || !productoActual) return;
    if (productoModal) {
        productoModal.hide();
    }
    openIngresoStockModal()
        .then(() => {
            productoIngresoSeleccionado = productoActual;
            rellenarDatosProductoIngreso();
            const buscador = document.getElementById("busquedaIngresoInput");
            if (buscador) {
                buscador.value = "";
                buscador.readOnly = true;
            }
            toggleResultadosBusqueda(true);
            actualizarValidacionIngreso();
        });
}

async function openIngresoStockModal() {
    if (!hasPermiso("MOVIMIENTO_CREAR")) {
        mostrarToast("No tienes permisos para realizar esta acción.", "warning");
        return;
    }
    try {
        await ensureProveedoresCargados();
    } catch (_) {
        mostrarError("No se pudieron cargar los proveedores. Intenta nuevamente.", document.getElementById("ingresoStockError"));
    }
    ingresoComprobantesUploader?.clear();
    ingresoStockSubmitting = false;
    productoIngresoSeleccionado = null;
    document.getElementById("ingresoStockError").textContent = "";
    setFieldError("ingresoProveedorSelect", "");
    setFieldError("ingresoCostoUnitario", "");
    setFieldError("cantidadIngresoInput", "");
    setFieldError("detalleIngresoInput", "");
    setFieldError("detalleIngresoSelect", "");
    const stockError = document.getElementById("ingresoStockAlmacenesError");
    if (stockError) stockError.textContent = "";
    const buscador = document.getElementById("busquedaIngresoInput");
    const productoSelect = document.getElementById("productoIngresoSeleccion");
    const codigo = document.getElementById("ingresoCodigo");
    const nombre = document.getElementById("ingresoNombre");
    const categoria = document.getElementById("ingresoCategoria");
    const detalle = document.getElementById("detalleIngresoInput");
    const detalleSelect = document.getElementById("detalleIngresoSelect");
    const btnIngresar = document.getElementById("btnIngresarStock");
    const hintCantidad = document.getElementById("ingresoCantidadHint");
    const hintDetalle = document.getElementById("ingresoDetalleHint");
    const proveedorSelect = document.getElementById("ingresoProveedorSelect");
    const costoUnitario = document.getElementById("ingresoCostoUnitario");
    if (buscador) {
        buscador.value = "";
        buscador.readOnly = false;
    }
    if (productoSelect) productoSelect.value = "";
    if (codigo) codigo.value = "";
    if (nombre) nombre.value = "";
    if (categoria) categoria.value = "";
    renderIngresoStockInputs();
    if (detalle) detalle.value = "";
    if (detalleSelect) detalleSelect.value = "";
    if (btnIngresar) btnIngresar.disabled = true;
    if (hintCantidad) hintCantidad.textContent = "";
    if (hintDetalle) hintDetalle.textContent = "";
    if (proveedorSelect) {
        proveedorSelect.value = ultimoProveedorSeleccionado || "";
    }
    if (costoUnitario) {
        costoUnitario.value = "";
    }
    renderResultadosBusqueda("");
    ingresoStockModal.show();
    actualizarValidacionIngreso();
    return true;
}

function limpiarBusquedaIngreso() {
    resetIngresoForm(false);
    renderResultadosBusqueda("");
}

function resetIngresoForm(keepModalOpen) {
    productoIngresoSeleccionado = null;
    const buscador = document.getElementById("busquedaIngresoInput");
    const productoSelect = document.getElementById("productoIngresoSeleccion");
    const codigo = document.getElementById("ingresoCodigo");
    const nombre = document.getElementById("ingresoNombre");
    const categoria = document.getElementById("ingresoCategoria");
    const detalle = document.getElementById("detalleIngresoInput");
    const detalleSelect = document.getElementById("detalleIngresoSelect");
    const btnIngresar = document.getElementById("btnIngresarStock");
    const hintCantidad = document.getElementById("ingresoCantidadHint");
    const hintDetalle = document.getElementById("ingresoDetalleHint");
    const stockError = document.getElementById("ingresoStockAlmacenesError");
    if (buscador) {
        buscador.value = "";
        buscador.readOnly = false;
    }
    if (productoSelect) productoSelect.value = "";
    if (codigo) codigo.value = "";
    if (nombre) nombre.value = "";
    if (categoria) categoria.value = "";
    renderIngresoStockInputs();
    if (detalle) {
        detalle.value = "";
        detalle.disabled = true;
        detalle.placeholder = "Escribe otro detalle";
    }
    if (detalleSelect) detalleSelect.value = "";
    renderIngresoStockInputs();
    if (btnIngresar) btnIngresar.disabled = true;
    if (hintCantidad) hintCantidad.textContent = "";
    if (hintDetalle) hintDetalle.textContent = "";
    if (stockError) stockError.textContent = "";
    const proveedorSelect = document.getElementById("ingresoProveedorSelect");
    const costoUnitario = document.getElementById("ingresoCostoUnitario");
    if (proveedorSelect) {
        proveedorSelect.value = ultimoProveedorSeleccionado || "";
    }
    if (costoUnitario) {
        costoUnitario.value = "";
    }
    if (keepModalOpen === false) {
        toggleResultadosBusqueda(true);
    }
}

function openTrasladoModal() {
    if (!hasPermiso("MOVIMIENTO_CREAR")) {
        mostrarToast("No tienes permisos para realizar esta acción.", "warning");
        return;
    }
    productoTrasladoSeleccionado = null;
    const error = document.getElementById("trasladoModalError");
    if (error) error.textContent = "";
    const buscador = document.getElementById("busquedaTrasladoInput");
    const productoSel = document.getElementById("productoTrasladoSeleccion");
    const stockOrigen = document.getElementById("trasladoStockOrigen");
    const stockDestino = document.getElementById("trasladoStockDestino");
    const stockDestinoFinal = document.getElementById("trasladoStockDestinoFinal");
    const cantidad = document.getElementById("cantidadTrasladoInput");
    const detalle = document.getElementById("detalleTrasladoInput");
    const detalleSelect = document.getElementById("detalleTrasladoSelect");
    const origenSelect = document.getElementById("almacenTrasladoOrigenSelect");
    const destinoSelect = document.getElementById("almacenTrasladoDestinoSelect");
    const btnTrasladar = document.getElementById("btnTrasladarStock");
    const hintCantidad = document.getElementById("trasladoCantidadHint");
    const hintDetalle = document.getElementById("trasladoDetalleHint");
    if (buscador) {
        buscador.value = "";
        buscador.readOnly = false;
    }
    if (productoSel) productoSel.value = "";
    if (stockOrigen) stockOrigen.value = "";
    if (stockDestino) stockDestino.value = "";
    if (stockDestinoFinal) stockDestinoFinal.value = "";
    if (cantidad) {
        cantidad.value = "";
        cantidad.disabled = true;
    }
    if (detalle) {
        detalle.value = "";
        detalle.disabled = true;
    }
    if (detalleSelect) detalleSelect.value = "";
    if (origenSelect) origenSelect.value = obtenerPrimerAlmacenActivo();
    if (destinoSelect) destinoSelect.value = obtenerSegundoAlmacenActivo();
    if (btnTrasladar) btnTrasladar.disabled = true;
    if (hintCantidad) hintCantidad.textContent = "";
    if (hintDetalle) hintDetalle.textContent = "";
    renderResultadosTraslado("");
    trasladoModal.show();
}

function programarBusquedaCatalogoIngreso(texto) {
    if (busquedaIngresoTimer) {
        clearTimeout(busquedaIngresoTimer);
    }
    busquedaIngresoTimer = setTimeout(() => renderResultadosBusqueda(texto), 250);
}

function programarBusquedaCatalogoTraslado(texto) {
    if (busquedaTrasladoTimer) {
        clearTimeout(busquedaTrasladoTimer);
    }
    busquedaTrasladoTimer = setTimeout(() => renderResultadosTraslado(texto), 250);
}

function buscarCatalogoProductos(query) {
    const texto = (query || "").trim();
    const key = texto.toLowerCase();
    const cached = catalogoCache.get(key);
    if (cached && Date.now() - cached.timestamp < CATALOGO_CACHE_TTL_MS) {
        return Promise.resolve(cached.data);
    }
    return http.get("/api/catalogo/productos", { params: { query: texto } })
        .then(r => {
            const data = Array.isArray(r.data) ? r.data : (r.data?.content || []);
            catalogoCache.set(key, { timestamp: Date.now(), data });
            return data;
        })
        .catch(() => []);
}

function renderResultadosBusqueda(filtro) {
    clearTimeout(ocultarResultadosTimeout);
    const contenedor = document.getElementById("busquedaIngresoResultados");
    const input = document.getElementById("busquedaIngresoInput");
    if (!contenedor) return;
    const texto = (filtro || "").trim();
    const token = ++catalogoIngresoToken;
    contenedor.innerHTML = '<div class="list-group-item text-muted small">Buscando...</div>';
    buscarCatalogoProductos(texto).then(lista => {
        if (token !== catalogoIngresoToken) return;
        catalogoResultadosIngreso = Array.isArray(lista) ? lista : [];
        if (!catalogoResultadosIngreso.length) {
            contenedor.innerHTML = '<div class="list-group-item text-muted small">Sin resultados</div>';
        } else {
            contenedor.innerHTML = catalogoResultadosIngreso.map(p => `
                <button type="button" class="list-group-item list-group-item-action" data-id="${p.id}">
                    <div class="fw-semibold">${esc(p.nombre || "")}</div>
                    <div class="small text-muted">${esc(p.codigoInventario || "-")}</div>
                </button>
            `).join("");
        }
        toggleResultadosBusqueda(false);
        if (input) {
            input.setAttribute("aria-expanded", "true");
        }
    });
}

function toggleResultadosBusqueda(ocultar) {
    const contenedor = document.getElementById("busquedaIngresoResultados");
    if (!contenedor) return;
    contenedor.classList.toggle("d-none", !!ocultar);
}

function seleccionarProductoIngreso(id) {
    const inputBusqueda = document.getElementById("busquedaIngresoInput");
    clearTimeout(ocultarResultadosTimeout);
    const seleccionado = catalogoResultadosIngreso.find(p => p.id === id)
        || productos.find(p => p.id === id);
    if (!seleccionado) return;
    productoIngresoSeleccionado = seleccionado;
    if (inputBusqueda) {
        inputBusqueda.value = "";
        inputBusqueda.blur();
    }
    rellenarDatosProductoIngreso();
    toggleResultadosBusqueda(true);
}

function rellenarDatosProductoIngreso() {
    const codigo = document.getElementById("ingresoCodigo");
    const nombre = document.getElementById("ingresoNombre");
    const categoria = document.getElementById("ingresoCategoria");
    const cantidad = document.getElementById("cantidadIngresoInput");
    const productoSelect = document.getElementById("productoIngresoSeleccion");
    if (!productoIngresoSeleccionado) {
        if (codigo) codigo.value = "";
        if (nombre) nombre.value = "";
        if (categoria) categoria.value = "";
        if (productoSelect) productoSelect.value = "";
        if (cantidad) {
            cantidad.value = "";
            cantidad.disabled = true;
        }
        actualizarValidacionIngreso();
        return;
    }
    if (codigo) codigo.value = productoIngresoSeleccionado.codigoInventario || productoIngresoSeleccionado.codInventario || "";
    if (nombre) nombre.value = productoIngresoSeleccionado.nombre || "";
    if (categoria) categoria.value = productoIngresoSeleccionado.categoriaNombre || "";
    if (productoSelect) productoSelect.value = `${productoIngresoSeleccionado.codigoInventario || productoIngresoSeleccionado.codInventario || ""} - ${productoIngresoSeleccionado.nombre || ""}`;
    if (cantidad) {
        cantidad.value = "";
        cantidad.disabled = false;
    }
    actualizarStockIngresoActual();
}

function actualizarStockIngresoActual() {
    actualizarResumenIngresoMultiple();
    actualizarValidacionIngreso();
}

function actualizarResumenIngresoMultiple() {
    const contenedor = document.getElementById("ingresoStockAlmacenesContainer");
    if (!contenedor) return;
    const inputs = contenedor.querySelectorAll("input[data-almacen-ingreso]");
    inputs.forEach(input => {
        const numero = input.dataset.almacenIngreso;
        const actualEl = contenedor.querySelector(`input[data-stock-actual="${numero}"]`);
        const finalEl = contenedor.querySelector(`input[data-stock-final="${numero}"]`);
        const stockActual = productoIngresoSeleccionado
            ? obtenerStockPorAlmacen(productoIngresoSeleccionado, numero)
            : "";
        if (actualEl) actualEl.value = fmt(stockActual);
        const raw = input.value;
        const cantidad = parseEntero(raw, true);
        const finalValor = Number(stockActual || 0) + (Number.isFinite(cantidad) ? cantidad : 0);
        if (finalEl) finalEl.value = raw === "" || cantidad == null ? "" : fmt(finalValor);
    });
}

function actualizarValidacionIngreso() {
    actualizarResumenIngresoMultiple();
    const btnIngresar = document.getElementById("btnIngresarStock");
    const hintCantidad = document.getElementById("ingresoCantidadHint");
    const hintDetalle = document.getElementById("ingresoDetalleHint");
    const stockError = document.getElementById("ingresoStockAlmacenesError");
    const detalleSelect = document.getElementById("detalleIngresoSelect");
    const detalleInput = document.getElementById("detalleIngresoInput");
    const proveedorSelect = document.getElementById("ingresoProveedorSelect");
    const costoInput = document.getElementById("ingresoCostoUnitario");
    let mensajeCantidad = "";
    let mensajeDetalle = "";
    let disabled = false;

    if (!productoIngresoSeleccionado) {
        disabled = true;
    } else {
        setFieldError("ingresoProveedorSelect", "");
        const costoRaw = costoInput?.value ?? "";
        if (costoRaw !== "") {
            const costoNum = Number(costoRaw);
            if (!Number.isFinite(costoNum) || costoNum < 0) {
                setFieldError("ingresoCostoUnitario", "Precio inválido");
                disabled = true;
            } else {
                setFieldError("ingresoCostoUnitario", "");
            }
        } else {
            setFieldError("ingresoCostoUnitario", "");
        }

        const contenedor = document.getElementById("ingresoStockAlmacenesContainer");
        const inputs = contenedor ? contenedor.querySelectorAll("input[data-almacen-ingreso]") : [];
        let sumaCantidad = 0;
        let camposInvalidos = false;
        inputs.forEach(input => {
            const raw = input.value;
            if (raw === "") {
                setFieldError(input.id || "", "");
                return;
            }
            const num = parseEntero(raw, true);
            if (num == null || num < 0) {
                setFieldError(input.id || "", "Ingresa un número válido");
                camposInvalidos = true;
                return;
            }
            setFieldError(input.id || "", "");
            if (num > 0) sumaCantidad += num;
        });
        if (camposInvalidos) {
            disabled = true;
        }
        if (!inputs.length || sumaCantidad <= 0) {
            mensajeCantidad = "Ingresa stock en al menos un almacén";
            disabled = true;
        }
        const detalle = obtenerDetalleConOpcional(detalleSelect, detalleInput);
        if (!detalle) {
            mensajeDetalle = "Selecciona detalle.";
            disabled = true;
        }
        setFieldError("detalleIngresoSelect", mensajeDetalle);
        setFieldError("detalleIngresoInput", mensajeDetalle);
    }

    if (hintCantidad) hintCantidad.textContent = mensajeCantidad;
    if (hintDetalle) hintDetalle.textContent = mensajeDetalle;
    if (stockError) stockError.textContent = mensajeCantidad;
    if (btnIngresar) btnIngresar.disabled = disabled;
    return !disabled;
}

function renderResultadosTraslado(filtro) {
    clearTimeout(ocultarResultadosTrasladoTimeout);
    const contenedor = document.getElementById("busquedaTrasladoResultados");
    const input = document.getElementById("busquedaTrasladoInput");
    if (!contenedor) return;
    const texto = (filtro || "").trim();
    const token = ++catalogoTrasladoToken;
    contenedor.innerHTML = '<div class="list-group-item text-muted small">Buscando...</div>';
    buscarCatalogoProductos(texto).then(lista => {
        if (token !== catalogoTrasladoToken) return;
        catalogoResultadosTraslado = Array.isArray(lista) ? lista : [];
        if (!catalogoResultadosTraslado.length) {
            contenedor.innerHTML = '<div class="list-group-item text-muted small">Sin resultados</div>';
        } else {
            contenedor.innerHTML = catalogoResultadosTraslado.map(p => `
                <button type="button" class="list-group-item list-group-item-action" data-id="${p.id}">
                    <div class="fw-semibold">${esc(p.nombre || "")}</div>
                    <div class="small text-muted">${esc(p.codigoInventario || "-")}</div>
                </button>
            `).join("");
        }
        toggleResultadosTraslado(false);
        if (input) {
            input.setAttribute("aria-expanded", "true");
        }
    });
}

function toggleResultadosTraslado(ocultar) {
    const contenedor = document.getElementById("busquedaTrasladoResultados");
    if (!contenedor) return;
    contenedor.classList.toggle("d-none", !!ocultar);
}

function seleccionarProductoTraslado(id) {
    const inputBusqueda = document.getElementById("busquedaTrasladoInput");
    clearTimeout(ocultarResultadosTrasladoTimeout);
    const seleccionado = catalogoResultadosTraslado.find(p => p.id === id)
        || productos.find(p => p.id === id);
    if (!seleccionado) return;
    productoTrasladoSeleccionado = seleccionado;
    if (inputBusqueda) {
        inputBusqueda.value = "";
        inputBusqueda.blur();
    }
    rellenarDatosProductoTraslado();
    toggleResultadosTraslado(true);
}

function rellenarDatosProductoTraslado() {
    const productoSel = document.getElementById("productoTrasladoSeleccion");
    const cantidad = document.getElementById("cantidadTrasladoInput");
    if (!productoTrasladoSeleccionado) {
        if (productoSel) productoSel.value = "";
        if (cantidad) {
            cantidad.value = "";
            cantidad.disabled = true;
        }
        const stockOrigen = document.getElementById("trasladoStockOrigen");
        if (stockOrigen) stockOrigen.value = "";
        actualizarResumenTraslado();
        return;
    }
    if (productoSel) {
        productoSel.value = `${productoTrasladoSeleccionado.codigoInventario || productoTrasladoSeleccionado.codInventario || ""} - ${productoTrasladoSeleccionado.nombre || ""}`;
    }
    if (cantidad) {
        cantidad.value = "";
        cantidad.disabled = false;
    }
    actualizarStockTrasladoActual();
}

function actualizarStockTrasladoActual() {
    const stockOrigen = document.getElementById("trasladoStockOrigen");
    const origenSelect = document.getElementById("almacenTrasladoOrigenSelect");
    const destinoSelect = document.getElementById("almacenTrasladoDestinoSelect");
    if (!stockOrigen || !origenSelect || !destinoSelect) return;
    if (destinoSelect && origenSelect && destinoSelect.value === origenSelect.value) {
        const opciones = [...destinoSelect.options].map(o => o.value).filter(v => v && v !== origenSelect.value);
        destinoSelect.value = opciones[0] || "";
    }
    if (destinoSelect) destinoSelect.disabled = false;
    if (!productoTrasladoSeleccionado) {
        stockOrigen.value = "";
        actualizarResumenTraslado();
        return;
    }
    const origen = origenSelect.value || "1";
    const stock = obtenerStockPorAlmacen(productoTrasladoSeleccionado, origen);
    stockOrigen.value = fmt(stock);
    actualizarResumenTraslado();
}

function actualizarResumenTraslado() {
    const stockDestino = document.getElementById("trasladoStockDestino");
    const stockDestinoFinal = document.getElementById("trasladoStockDestinoFinal");
    const cantidadInput = document.getElementById("cantidadTrasladoInput");
    const destinoSelect = document.getElementById("almacenTrasladoDestinoSelect");
    if (!stockDestino || !stockDestinoFinal || !destinoSelect) return;
    if (!productoTrasladoSeleccionado) {
        stockDestino.value = "";
        stockDestinoFinal.value = "";
        actualizarValidacionTraslado();
        return;
    }
    const destino = destinoSelect.value || "1";
    const stockActual = obtenerStockPorAlmacen(productoTrasladoSeleccionado, destino);
    stockDestino.value = fmt(stockActual);
    const cantidadRaw = cantidadInput?.value ?? "";
    if (!cantidadRaw) {
        stockDestinoFinal.value = "";
        actualizarValidacionTraslado();
        return;
    }
    const cantidad = parseEntero(cantidadRaw, true);
    if (cantidad == null) {
        stockDestinoFinal.value = "";
        actualizarValidacionTraslado();
        return;
    }
    stockDestinoFinal.value = fmt(Number(stockActual || 0) + cantidad);
    actualizarValidacionTraslado();
}

function actualizarValidacionTraslado() {
    const hint = document.getElementById("trasladoCantidadHint");
    const hintDetalle = document.getElementById("trasladoDetalleHint");
    const btnTrasladar = document.getElementById("btnTrasladarStock");
    const cantidadInput = document.getElementById("cantidadTrasladoInput");
    const origenSelect = document.getElementById("almacenTrasladoOrigenSelect");
    const destinoSelect = document.getElementById("almacenTrasladoDestinoSelect");
    const detalleSelect = document.getElementById("detalleTrasladoSelect");
    const detalleInput = document.getElementById("detalleTrasladoInput");
    let mensaje = "";
    let mensajeDetalle = "";
    let disabled = false;

    if (!productoTrasladoSeleccionado) {
        disabled = true;
    } else {
        const origen = origenSelect?.value || "1";
        const destino = destinoSelect?.value || "1";
        if (origen === destino) {
            mensaje = "Origen y destino deben ser distintos.";
            disabled = true;
        }
        const cantidadRaw = cantidadInput?.value ?? "";
        const cantidad = parseEntero(cantidadRaw, false);
        if (!cantidadRaw) {
            disabled = true;
        } else if (cantidad == null || cantidad <= 0) {
            mensaje = "Ingresa una cantidad válida.";
            disabled = true;
        } else {
            const stockOrigenActual = obtenerStockPorAlmacen(productoTrasladoSeleccionado, origen);
            if (cantidad > stockOrigenActual) {
                mensaje = "No hay stock suficiente en el almacén origen.";
                disabled = true;
            }
        }
        const detalle = obtenerDetalleConOpcional(detalleSelect, detalleInput);
        if (!detalle) {
            mensajeDetalle = "Selecciona detalle.";
            disabled = true;
        }
    }

    if (hint) hint.textContent = mensaje;
    if (hintDetalle) hintDetalle.textContent = mensajeDetalle;
    if (btnTrasladar) btnTrasladar.disabled = disabled;
}

function trasladarStock() {
    const error = document.getElementById("trasladoModalError");
    mostrarError("", error);
    if (trasladoStockSubmitting) {
        return;
    }
    if (!productoTrasladoSeleccionado) {
        mostrarError("Selecciona un producto", error);
        return;
    }
    const origenSelect = document.getElementById("almacenTrasladoOrigenSelect");
    const destinoSelect = document.getElementById("almacenTrasladoDestinoSelect");
    const cantidadInput = document.getElementById("cantidadTrasladoInput");
    const detalleInput = document.getElementById("detalleTrasladoInput");
    const detalleSelect = document.getElementById("detalleTrasladoSelect");
    const cantidad = parseEntero(cantidadInput?.value, false);
    const origen = origenSelect?.value || "1";
    const destino = destinoSelect?.value || "1";

    if (origen === destino) {
        mostrarError("Origen y destino deben ser distintos", error);
        return;
    }
    if (cantidad == null || cantidad <= 0) {
        mostrarError("Ingresa una cantidad válida", error);
        return;
    }

    const stockOrigenActual = obtenerStockPorAlmacen(productoTrasladoSeleccionado, origen);
    if (cantidad > stockOrigenActual) {
        mostrarError("No puedes trasladar más del stock disponible en origen", error);
        return;
    }
    const detalleMovimiento = obtenerDetalleConOpcional(detalleSelect, detalleInput);
    if (!detalleMovimiento) {
        mostrarError("Selecciona o escribe un detalle", error);
        return;
    }

    const btnTrasladar = document.getElementById("btnTrasladarStock");
    trasladoStockSubmitting = true;
    if (btnTrasladar) {
        btnTrasladar.disabled = true;
        btnTrasladar.innerHTML = '<i class="bi bi-arrow-repeat"></i> TRASLADANDO';
    }

    const payload = {
        productoId: productoTrasladoSeleccionado.id,
        almacenOrigenId: Number(origen),
        almacenDestinoId: Number(destino),
        cantidad,
        detalle: detalleMovimiento
    };

    http.post("/api/stock/traslados", payload)
        .then(() => {
            trasladoModal.hide();
            cargarProductos();
            notificarSuccess("Traslado registrado.");
        })
        .catch((err) => {
            const msg = err?.response?.data?.message || err?.response?.data || "Error al trasladar stock";
            mostrarError(typeof msg === "string" ? msg : "Error al trasladar stock", error);
        })
        .finally(() => {
            trasladoStockSubmitting = false;
            if (btnTrasladar) {
                btnTrasladar.disabled = false;
                btnTrasladar.innerHTML = '<i class="bi bi-arrow-left-right"></i> TRASLADAR';
            }
        });
}

function ingresarStock() {
    const error = document.getElementById("ingresoStockError");
    mostrarError("", error);
    const esValido = actualizarValidacionIngreso();
    if (!esValido) {
        return;
    }
    if (!productoIngresoSeleccionado) {
        mostrarError("Selecciona un producto", error);
        return;
    }
    const contenedor = document.getElementById("ingresoStockAlmacenesContainer");
    const detalleInput = document.getElementById("detalleIngresoInput");
    const detalleSelect = document.getElementById("detalleIngresoSelect");
    const proveedorSelect = document.getElementById("ingresoProveedorSelect");
    const detalleMovimiento = obtenerDetalleConOpcional(detalleSelect, detalleInput);
    if (!detalleMovimiento) {
        mostrarError("Selecciona o escribe un detalle", error);
        return;
    }
    const proveedorId = proveedorSelect?.value ? Number(proveedorSelect.value) : null;
    ultimoProveedorSeleccionado = proveedorSelect?.value || "";
    const costoInput = document.getElementById("ingresoCostoUnitario");
    const costoRaw = costoInput?.value ?? "";
    const costo = costoRaw === "" ? null : Number(costoRaw);

    const items = [];
    const inputs = contenedor ? contenedor.querySelectorAll("input[data-almacen-ingreso]") : [];
    inputs.forEach(input => {
        const raw = input.value;
        const cantidad = parseEntero(raw, false);
        if (cantidad == null || cantidad <= 0) return;
        const almacenNumero = input.dataset.almacenIngreso;
        items.push({
            almacenId: Number(almacenNumero),
            cantidad
        });
    });
    if (!items.length) {
        mostrarError("Ingresa stock en al menos un almacén", error);
        return;
    }
    if (ingresoStockSubmitting) {
        return;
    }
    ingresoStockSubmitting = true;
    const btnIngresar = document.getElementById("btnIngresarStock");
    const btnHtml = btnIngresar ? btnIngresar.innerHTML : "";
    if (btnIngresar) {
        btnIngresar.disabled = true;
        btnIngresar.innerHTML = '<span class="spinner-border spinner-border-sm me-1"></span>Ingresando...';
        btnIngresar.setAttribute("aria-busy", "true");
    }

    const payload = {
        detalle: detalleMovimiento,
        proveedorId: proveedorId || null,
        costoUnitario: Number.isFinite(costo) ? costo : null,
        items
    };

    subirComprobantes(ingresoComprobantesUploader?.getFiles() || [])
        .then((comprobantesUrls) => {
            payload.comprobantes = comprobantesUrls || [];
            return http.post(`/api/productos/${productoIngresoSeleccionado.id}/ingresar-stock`, payload);
        })
        .then(() => {
            ingresoStockModal.hide();
            cargarProductos();
            notificarSuccess("Ingreso registrado.");
        })
        .catch((err) => {
            const backendMsg = err?.response?.data?.message || err?.message;
            const msg = err?.__uploadError ? err.message : (backendMsg || "Error al ingresar stock");
            mostrarError(msg, error);
        })
        .finally(() => {
            ingresoStockSubmitting = false;
            if (btnIngresar) {
                btnIngresar.innerHTML = btnHtml || '<i class="bi bi-box-arrow-in-down"></i> INGRESAR';
                btnIngresar.removeAttribute("aria-busy");
            }
            actualizarValidacionIngreso();
        });
}

function editarProducto(id) {
    if (!id) return;
    openProductoModal(null, { mode: "EDIT", productoId: id });
}

function guardarProducto() {
    const error = document.getElementById("productoModalError");
    mostrarError("", error);
    const btnGuardar = document.getElementById("btnGuardarProducto");
    if (btnGuardar?.disabled) {
        return;
    }
    if (btnGuardar) {
        btnGuardar.disabled = true;
        btnGuardar.innerHTML = '<span class="spinner-border spinner-border-sm me-1"></span>Guardando...';
        btnGuardar.setAttribute("aria-busy", "true");
    }
    const esValido = validarFormularioProducto(true);
    if (!esValido) {
        resetBtn();
        return;
    }

    const stockAlmacen1Actual = Number(productoActual?.stockAlmacen1 ?? 0);
    const stockAlmacen2Actual = Number(productoActual?.stockAlmacen2 ?? 0);
    const stockAlmacen3Actual = Number(productoActual?.stockAlmacen3 ?? 0);
    const detalleProducto = document.getElementById("detalleInput").value.trim();
    const esNuevo = !document.getElementById("productoId").value;
    let ajustesStock = [];
    if (!esNuevo) {
        const ajusteInfo = obtenerAjustesStockProducto();
        if (ajusteInfo.invalido) {
            mostrarError("Revisa los ajustes de stock antes de guardar.", error);
            resetBtn();
            return;
        }
        ajustesStock = ajusteInfo.ajustes;
        if (ajustesStock.length && !hasPermiso("MOVIMIENTO_CREAR")) {
            mostrarError("No tienes permisos para ajustar stock.", error);
            resetBtn();
            return;
        }
    }
    const proveedorRaw = esNuevo ? (document.getElementById("productoProveedorSelect")?.value || "") : "";
    const proveedorId = esNuevo && proveedorRaw ? Number(proveedorRaw) : null;
    const compraCostoRaw = esNuevo ? (document.getElementById("productoCompraCostoInput")?.value || "") : "";
    const compraCosto = esNuevo && compraCostoRaw !== "" ? Number(compraCostoRaw) : null;

    const modeloSeleccionado = document.getElementById("modeloInput")?.value || "";
    const tipoIgvSelect = document.getElementById("productoTipoIgvSelect");
    const tipoIgvSeleccionado = tipoIgvSelect ? obtenerTipoIgvSeleccionado() : "GRAVADO";
    const precioUnitarioRaw = document.getElementById("precioUnitarioInput").value;
    const precioCompraRaw = document.getElementById("precioCompraInput").value;
    const precioMayorRaw = document.getElementById("precioMayorInput").value;
    const precioPreferencialRaw = document.getElementById("precioPreferencialInput").value;
    const precioOfertaRaw = document.getElementById("precioOfertaInput").value;
    const precioRRaw = document.getElementById("precioRInput").value;
    const payload = {
        codigoInventario: document.getElementById("codigoInput").value.trim(),
        nombre: document.getElementById("nombreInput").value.trim(),
        detalle: document.getElementById("detalleInput").value.trim(),
        categoriaId: document.getElementById("categoriaInput").value,
        modeloId: modeloSeleccionado ? Number(modeloSeleccionado) : null,
        precioUnitario: precioUnitarioRaw === "" ? null : Number(precioUnitarioRaw),
        precioCompra: precioCompraRaw === "" ? null : Number(precioCompraRaw),
        precioMayor: precioMayorRaw === "" ? null : Number(precioMayorRaw),
        precioPreferencial: precioPreferencialRaw === "" ? null : Number(precioPreferencialRaw),
        precioOferta: precioOfertaRaw === "" ? null : Number(precioOfertaRaw),
        precioR: precioRRaw === "" ? null : Number(precioRRaw),
        stockAlmacen1: esNuevo ? 0 : stockAlmacen1Actual,
        stockAlmacen2: esNuevo ? 0 : stockAlmacen2Actual,
        stockAlmacen3: esNuevo ? 0 : stockAlmacen3Actual,
        foto: ""
    };

    if (!payload.codigoInventario || !payload.nombre || !payload.categoriaId) {
        mostrarError("Completa los campos obligatorios", error);
        resetBtn();
        return;
    }
    const preciosInvalidos = [
        payload.precioUnitario,
        payload.precioCompra,
        payload.precioMayor,
        payload.precioPreferencial,
        payload.precioOferta,
        payload.precioR
    ].some(valor => valor != null && Number.isNaN(valor));
    if (preciosInvalidos) {
        mostrarError("Revisa los precios ingresados", error);
        resetBtn();
        return;
    }
    if (!detalleProducto) {
        mostrarError("Ingresa el detalle del producto", error);
        resetBtn();
        return;
    }
    const id = document.getElementById("productoId").value;
    const method = id ? "put" : "post";
    const endpoint = id ? `/api/productos/${id}` : "/api/productos";
    const cambioTipoIgv = !esNuevo && !!tipoIgvSelect
        && tipoIgvSeleccionado !== (productoIgvOriginal || "GRAVADO");
    const puedeEditarIgv = !!productoActual?.puedeEditarIgv;
    if (cambioTipoIgv && puedeEditarIgv) {
        const ok = window.confirm("¿Seguro que deseas cambiar el Tipo IGV de este producto?");
        if (!ok) {
            resetBtn();
            return;
        }
    }

    const comprobantesProductoFiles = productoComprobantesUploader?.getFiles() || [];
    const comprobantesPromise = esNuevo && comprobantesProductoFiles.length
        ? subirComprobantes(comprobantesProductoFiles)
        : Promise.resolve([]);

    let productoCreadoResp = null;
    Promise.all([uploadFotoSeleccionada(), comprobantesPromise])
        .then(([fotoUrl, comprobantesUrls]) => {
            payload.foto = fotoUrl || fotoSeleccionada || productoActual?.foto || "";
            return http[method](endpoint, payload)
                .then((res) => ({ res, comprobantesUrls }));
        })
        .then(({ res, comprobantesUrls }) => {
            const productoResp = res?.data || {};
            if (esNuevo && productoResp?.id) {
                productoCreadoResp = productoResp;
            }
            const prodId = productoResp.id || id;
            if (prodId) {
                fotoPresignCache.delete(Number(prodId));
            }
            if (!esNuevo) {
                return { productoResp, movResp: null };
            }
            if (!prodId) {
                throw new Error("No se pudo resolver el producto creado.");
            }
            const compras = obtenerCompraInicialValores()
                .filter(item => Number.isFinite(item.cantidad) && item.cantidad > 0 && item.almacenId);
            if (!compras.length) {
                return { productoResp, movResp: [] };
            }
            const promesas = compras.map(item => registrarMovimientoStock({
                productoId: prodId,
                almacenId: item.almacenId,
                cantidad: item.cantidad,
                tipoMovimientoId: MOVIMIENTO_IDS.compra,
                motivo: "Compra inicial",
                detalle: "Compra inicial",
                proveedorId: proveedorId || undefined,
                costoUnitario: Number.isFinite(compraCosto) ? compraCosto : undefined,
                comprobantes: comprobantesUrls,
                salida: false
            }));
            return Promise.all(promesas).then((movResp) => ({ productoResp, movResp }));
        })
        .then(({ productoResp, movResp }) => {
            if (!esNuevo && ajustesStock.length) {
                const items = ajustesStock
                    .filter(item => Number.isFinite(item.stockFinal)
                        && Number.isFinite(item.stockActual)
                        && item.stockFinal !== item.stockActual)
                    .map(item => ({
                        almacenId: item.almacenId,
                        stockFinal: item.stockFinal
                    }));
                if (!items.length) {
                    return { productoResp, movResp };
                }
                const prodId = productoResp.id || id;
                if (!prodId) {
                    throw new Error("No se pudo resolver el producto para ajustar stock.");
                }
                console.info(`[STOCK_EDIT] productoId=${prodId} items=${items.length} ok=pendiente`);
                return http.post(`/api/productos/${prodId}/ajustar-stock`, { items })
                    .then(() => {
                        console.info(`[STOCK_EDIT] productoId=${prodId} items=${items.length} ok=true`);
                        return { productoResp, movResp };
                    })
                    .catch((err) => {
                        console.info(`[STOCK_EDIT] productoId=${prodId} items=${items.length} ok=false`);
                        throw err;
                    });
            }
            return { productoResp, movResp };
        })
        .then(({ productoResp, movResp }) => {
            activarCooldownTablaVer();
            productoModal.hide();
            resetFotoSeleccion();
            cargarProductos();
            if (Array.isArray(movResp) && movResp.length) {
                notificarEstadoMovimiento(movResp);
            } else if (movResp) {
                notificarEstadoMovimiento([movResp]);
            }
            notificarSuccess(esNuevo ? "Producto registrado." : "Producto actualizado.");
        })
        .catch((err) => {
            if (esNuevo && productoCreadoResp?.id) {
                productoActual = productoCreadoResp;
                document.getElementById("productoId").value = productoCreadoResp.id;
                document.getElementById("productoModalTitle").textContent = "Editar Producto";
                actualizarBotonIngresoStockProducto();
                const compraGroup = document.getElementById("productoCompraInicialGroup");
                if (compraGroup) {
                    compraGroup.classList.add("d-none");
                }
                mostrarErrorCompraInicial(error);
                return;
            }
            const msg = err?.__uploadError
                ? err.message
                : (err?.response?.status === 400 || err?.response?.status === 403 || err?.response?.status === 409
                    ? err?.response?.data?.message || "Validación inválida"
                    : "Error al guardar el producto");
            mostrarError(msg, error);
        })
        .finally(resetBtn);

    function resetBtn() {
        if (!btnGuardar) return;
        btnGuardar.disabled = false;
        btnGuardar.innerHTML = '<i class="bi bi-arrow-repeat"></i> GUARDAR';
        btnGuardar.removeAttribute("aria-busy");
    }
}

function toggleTrasladoCampos() {
    const tipoMovimiento = document.getElementById("tipoMovimientoSelect")?.value;
    const esTraslado = tipoMovimiento === "traslado";
    const esAjuste = tipoMovimiento === "ajuste";
    const origenGroup = document.getElementById("origenGroup");
    const destinoGroup = document.getElementById("destinoGroup");
    const grupoAlmacenInicial = document.getElementById("grupoAlmacenInicial");
    const grupoStockInicial = document.getElementById("grupoStockInicial");
    const stockActualGroup = document.getElementById("stockActualGroup");
    const stockNuevoGroup = document.getElementById("stockNuevoGroup");
    if (origenGroup) origenGroup.classList.toggle("d-none", !esTraslado);
    if (destinoGroup) destinoGroup.classList.toggle("d-none", !esTraslado);
    if (grupoAlmacenInicial) grupoAlmacenInicial.classList.toggle("d-none", !esAjuste);
    if (grupoStockInicial) grupoStockInicial.classList.toggle("d-none", esTraslado || esAjuste);
    if (stockActualGroup) stockActualGroup.classList.toggle("d-none", !esAjuste);
    if (stockNuevoGroup) stockNuevoGroup.classList.toggle("d-none", !esAjuste);
    if (esTraslado) {
        syncAlmacenes();
    }
    if (esAjuste) {
        syncStockAjuste();
    } else {
        const stockNuevo = document.getElementById("stockNuevoInput");
        if (stockNuevo) stockNuevo.value = "";
    }
    renderDetalleMovimientoOpciones(tipoMovimiento, !productoActual);
    actualizarPlaceholderDetalleMovimiento(tipoMovimiento);
}

function syncAlmacenes(changed) {
    const origen = document.getElementById("almacenOrigenSelect");
    const destino = document.getElementById("almacenDestinoSelect");
    if (!origen || !destino) return;

    const origenVal = origen.value;
    const destinoVal = destino.value;

    if (changed === "origen" && origenVal && destinoVal === origenVal) {
        destino.value = "";
    }
    if (changed === "destino" && destinoVal && origenVal === destinoVal) {
        origen.value = "";
    }

    [...destino.options].forEach(opt => {
        opt.disabled = origenVal && opt.value === origenVal;
    });
    if (destino.value === origenVal) {
        const firstEnabled = [...destino.options].find(o => !o.disabled);
        destino.value = firstEnabled ? firstEnabled.value : "";
    }

    [...origen.options].forEach(opt => {
        opt.disabled = destinoVal && opt.value === destinoVal;
    });
    if (origen.value === destinoVal) {
        const firstEnabled = [...origen.options].find(o => !o.disabled);
        origen.value = firstEnabled ? firstEnabled.value : "";
    }
}

function obtenerStockProductoPorNumero(producto, numero) {
    if (!producto || numero == null) {
        return 0;
    }
    const clave = `stockAlmacen${numero}`;
    const directo = producto?.[clave];
    if (directo != null) {
        return Number(directo ?? 0);
    }
    const lista = producto?.stockPorAlmacen || producto?.stockPorAlmacenes;
    if (Array.isArray(lista) && lista.length) {
        const almacenId = resolveAlmacenIdDesdeNumero(numero);
        const encontrado = lista.find(item => String(item?.almacenId) === String(almacenId));
        if (encontrado) {
            return Number(encontrado.stock ?? 0);
        }
    }
    return 0;
}

function resolveAlmacenIdDesdeNumero(numero) {
    const numeroStr = String(numero);
    const encontrado = almacenesDisponibles.find(alm => String(alm.numero ?? alm.id) === numeroStr);
    return encontrado?.id ?? Number(numero);
}

function obtenerStockPorAlmacen(producto, almacenSeleccionado) {
    const numero = almacenSeleccionado || "1";
    return obtenerStockProductoPorNumero(producto, numero);
}

function obtenerStockActualSeleccionado(almacenSeleccionado) {
    return obtenerStockPorAlmacen(productoActual, almacenSeleccionado);
}

function obtenerAlmacenConMasStock(producto) {
    const lista = obtenerListaAlmacenesParaSelect();
    if (!lista.length) return "1";
    let mejor = String(lista[0].numero);
    let maxStock = obtenerStockProductoPorNumero(producto, mejor);
    lista.forEach(almacen => {
        const numero = String(almacen.numero);
        const stock = obtenerStockProductoPorNumero(producto, numero);
        if (stock >= maxStock) {
            maxStock = stock;
            mejor = numero;
        }
    });
    return mejor;
}

function syncStockAjuste() {
    const almacenSeleccionado = document.getElementById("almacenStockSelect")?.value || "1";
    const stockActualInput = document.getElementById("stockActualInput");
    const stockNuevoInput = document.getElementById("stockNuevoInput");
    if (!stockActualInput) return;
    const stockActual = obtenerStockActualSeleccionado(almacenSeleccionado);
    stockActualInput.value = stockActual;
    if (stockNuevoInput && !stockNuevoInput.value) {
        stockNuevoInput.placeholder = `Nuevo stock para almacén ${almacenSeleccionado}`;
    }
}

function renderDetalleMovimientoOpciones(tipoMovimiento, esCreacionProducto) {
    const select = document.getElementById("detalleMovimientoSelect");
    const textarea = document.getElementById("detalleMovimientoInput");
    if (!select) return;
    const source = esCreacionProducto ? opcionesDetalleMovimientoCreacion : opcionesDetalleMovimiento;
    const opciones = source[tipoMovimiento] || source.compra || [];
    const html = ['<option value="">Selecciona detalle</option>']
        .concat(opciones.map(o => `<option value="${esc(o)}">${esc(o)}</option>`))
        .concat(['<option value="otro">Escribir otro</option>'])
        .join("");
    select.innerHTML = html;
    select.value = "";
    if (textarea) {
        textarea.value = "";
        textarea.disabled = true;
        textarea.placeholder = "Selecciona un detalle o elige 'Escribir otro'";
    }
}

function handleDetalleMovimientoChange() {
    const select = document.getElementById("detalleMovimientoSelect");
    const textarea = document.getElementById("detalleMovimientoInput");
    if (!select || !textarea) return;
    const value = select.value;
    if (value === "otro") {
        textarea.disabled = false;
        textarea.value = "";
        textarea.placeholder = "Escribe el detalle del movimiento";
        textarea.focus();
    } else if (value) {
        textarea.disabled = true;
        const text = select.options[select.selectedIndex]?.text || value;
        textarea.value = text;
        textarea.placeholder = "Selecciona un detalle o elige 'Escribir otro'";
    } else {
        textarea.disabled = true;
        textarea.value = "";
        textarea.placeholder = "Selecciona un detalle o elige 'Escribir otro'";
    }
}

function actualizarPlaceholderDetalleMovimiento(tipoMovimiento) {
    const detalleMovimiento = document.getElementById("detalleMovimientoInput");
    if (!detalleMovimiento) return;
    const placeholders = {
        compra: "Ej: Ingreso inicial / compra a proveedor",
        entrada: "Ej: Ingreso inicial / recepción de mercadería",
        traslado: "Ej: Traslado entre almacenes",
        ajuste: "Ej: Ajuste por conteo físico"
    };
    detalleMovimiento.placeholder = placeholders[tipoMovimiento] || "Detalle del movimiento";
}

function obtenerDetalleConOpcional(select, input) {
    if (!select || !input) return null;
    const val = select.value;
    if (!val) return null;
    if (val === "otro") {
        const texto = (input.value || "").trim();
        return texto || null;
    }
    return select.options[select.selectedIndex]?.text || val;
}

function handleDetalleIngresoChange() {
    const select = document.getElementById("detalleIngresoSelect");
    const input = document.getElementById("detalleIngresoInput");
    if (!select || !input) return;
    if (select.value === "otro") {
        input.disabled = false;
        input.value = "";
        input.placeholder = "Escribe otro detalle";
        input.focus();
    } else if (select.value) {
        input.disabled = true;
        input.value = select.options[select.selectedIndex]?.text || select.value;
        input.placeholder = "Escribe otro detalle";
    } else {
        input.disabled = true;
        input.value = "";
        input.placeholder = "Escribe otro detalle";
    }
    actualizarValidacionIngreso();
}

function handleDetalleTrasladoChange() {
    const select = document.getElementById("detalleTrasladoSelect");
    const input = document.getElementById("detalleTrasladoInput");
    if (!select || !input) return;
    if (select.value === "otro") {
        input.disabled = false;
        input.value = "";
        input.placeholder = "Escribe otro detalle";
        input.focus();
    } else if (select.value) {
        input.disabled = true;
        input.value = select.options[select.selectedIndex]?.text || select.value;
        input.placeholder = "Escribe otro detalle";
    } else {
        input.disabled = true;
        input.value = "";
        input.placeholder = "Escribe otro detalle";
    }
    actualizarValidacionTraslado();
}

function openCategoriaRapidaModal() {
    const error = document.getElementById("categoriaRapidaError");
    if (error) error.textContent = "";
    const nombre = document.getElementById("categoriaRapidaNombre");
    const detalle = document.getElementById("categoriaRapidaDetalle");
    if (nombre) nombre.value = "";
    if (detalle) detalle.value = "";
    categoriaRapidaModal?.show();
}

function guardarCategoriaRapida() {
    const error = document.getElementById("categoriaRapidaError");
    if (error) error.textContent = "";
    const nombre = document.getElementById("categoriaRapidaNombre")?.value?.trim();
    const detalle = document.getElementById("categoriaRapidaDetalle")?.value?.trim();
    const btnGuardar = document.querySelector("#categoriaRapidaModal .btn-primary");

    if (!nombre) {
        if (error) error.textContent = "Ingresa el nombre de la categoría";
        return;
    }
    if (btnGuardar) {
        btnGuardar.disabled = true;
        btnGuardar.innerHTML = '<span class="spinner-border spinner-border-sm me-1"></span>Guardando...';
    }

    const payload = { nombre, detalle, estado: "Activo" };
    http.post("/api/categorias", payload)
        .then(r => {
            const data = r?.data || {};
            categoriaPendienteSeleccion = data.id ? String(data.id) : null;
            return asegurarCategoriasProductos(true);
        })
        .then(() => {
            categoriaRapidaModal?.hide();
        })
        .catch(err => {
            if (error) error.textContent = err?.response?.data?.message || "Error al guardar la categoría";
        })
        .finally(() => {
            if (btnGuardar) {
                btnGuardar.disabled = false;
                btnGuardar.innerHTML = '<i class="bi bi-save"></i> GUARDAR';
            }
        });
}

function openMarcaRapidaModal() {
    const error = document.getElementById("marcaRapidaError");
    if (error) error.textContent = "";
    const nombre = document.getElementById("marcaRapidaNombre");
    const detalle = document.getElementById("marcaRapidaDetalle");
    if (nombre) nombre.value = "";
    if (detalle) detalle.value = "";
    marcaRapidaModal?.show();
}

function guardarMarcaRapida() {
    const error = document.getElementById("marcaRapidaError");
    if (error) error.textContent = "";
    const nombre = document.getElementById("marcaRapidaNombre")?.value?.trim();
    const detalle = document.getElementById("marcaRapidaDetalle")?.value?.trim();
    const btnGuardar = document.querySelector("#marcaRapidaModal .btn-primary");

    if (!nombre) {
        if (error) error.textContent = "Ingresa el nombre de la marca";
        return;
    }
    if (btnGuardar) {
        btnGuardar.disabled = true;
        btnGuardar.innerHTML = '<span class="spinner-border spinner-border-sm me-1"></span>Guardando...';
    }

    const payload = { nombre, detalle, estado: "Activo" };
    http.post("/api/marcas", payload)
        .then(r => {
            const data = r?.data || {};
            marcaPendienteSeleccion = data.id ? String(data.id) : null;
            return asegurarMarcas(true);
        })
        .then(() => {
            const marcaId = marcaPendienteSeleccion;
            if (marcaId) {
                const marcaSelect = document.getElementById("marcaInput");
                if (marcaSelect) {
                    marcaSelect.value = marcaId;
                    renderModeloSelectModal(marcaId, "");
                }
            }
            marcaRapidaModal?.hide();
        })
        .catch(err => {
            if (error) error.textContent = err?.response?.data?.message || "Error al guardar la marca";
        })
        .finally(() => {
            if (btnGuardar) {
                btnGuardar.disabled = false;
                btnGuardar.innerHTML = '<i class="bi bi-save"></i> GUARDAR';
            }
        });
}

function openModeloRapidaModal() {
    const marcaActual = document.getElementById("marcaInput")?.value;
    if (!marcaActual) {
        const errorProducto = document.getElementById("productoModalError");
        if (errorProducto) {
            errorProducto.textContent = "Selecciona una marca antes de crear un modelo";
        }
        return;
    }
    const error = document.getElementById("modeloRapidaError");
    if (error) error.textContent = "";
    const nombre = document.getElementById("modeloRapidaNombre");
    const detalle = document.getElementById("modeloRapidaDetalle");
    const marcaSelect = document.getElementById("modeloRapidaMarca");
    if (nombre) nombre.value = "";
    if (detalle) detalle.value = "";
    if (marcaSelect) marcaSelect.value = marcaActual;
    modeloRapidaModal?.show();
}

function guardarModeloRapida() {
    const error = document.getElementById("modeloRapidaError");
    if (error) error.textContent = "";
    const marcaId = document.getElementById("modeloRapidaMarca")?.value;
    const nombre = document.getElementById("modeloRapidaNombre")?.value?.trim();
    const detalle = document.getElementById("modeloRapidaDetalle")?.value?.trim();
    const btnGuardar = document.querySelector("#modeloRapidaModal .btn-primary");

    if (!marcaId) {
        if (error) error.textContent = "Selecciona una marca";
        return;
    }
    if (!nombre) {
        if (error) error.textContent = "Ingresa el nombre del modelo";
        return;
    }
    if (btnGuardar) {
        btnGuardar.disabled = true;
        btnGuardar.innerHTML = '<span class="spinner-border spinner-border-sm me-1"></span>Guardando...';
    }

    const payload = { nombre, detalle, marcaId: Number(marcaId), estado: "Activo" };
    http.post("/api/modelos", payload)
        .then(r => {
            const data = r?.data || {};
            modeloPendienteSeleccion = data.id ? String(data.id) : null;
            return cargarModelosPorMarca(marcaId, true);
        })
        .then(() => {
            const marcaSelect = document.getElementById("marcaInput");
            if (marcaSelect) {
                marcaSelect.value = marcaId;
            }
            renderModeloSelectModal(marcaId, modeloPendienteSeleccion || "");
            modeloRapidaModal?.hide();
        })
        .catch(err => {
            if (error) error.textContent = err?.response?.data?.message || "Error al guardar el modelo";
        })
        .finally(() => {
            if (btnGuardar) {
                btnGuardar.disabled = false;
                btnGuardar.innerHTML = '<i class="bi bi-save"></i> GUARDAR';
            }
        });
}

function inicializarDetalleProducto(detalle) {
    const presetSelect = document.getElementById("detallePresetSelect");
    const numeroInput = document.getElementById("detalleNumeroInput");
    const detalleInput = document.getElementById("detalleInput");
    if (!presetSelect || !numeroInput || !detalleInput) return;
    const presets = ["100 x caja", "50 x caja", "20 x caja"];
    presetSelect.value = "";
    numeroInput.value = "";
    numeroInput.disabled = true;
    detalleInput.readOnly = true;
    detalleInput.value = detalle || "";

    const detalleNorm = (detalle || "").trim().toLowerCase();
    const presetEncontrado = presets.find(p => p.toLowerCase() === detalleNorm);
    if (presetEncontrado) {
        presetSelect.value = presetEncontrado;
        detalleInput.value = presetEncontrado;
        return;
    }
    const matchNumero = (detalle || "").trim().match(/^(\d+)\s*x\s*caja$/i);
    if (matchNumero) {
        const num = matchNumero[1];
        if (presets.includes(`${num} x caja`)) {
            presetSelect.value = `${num} x caja`;
            detalleInput.value = `${num} x caja`;
            return;
        }
        presetSelect.value = "custom";
        numeroInput.disabled = false;
        numeroInput.value = num;
        detalleInput.value = `${num} x caja`;
        return;
    }
    if (detalle) {
        presetSelect.value = "texto";
        numeroInput.disabled = true;
        detalleInput.readOnly = false;
        detalleInput.value = detalle;
        return;
    }
}

function handleDetalleProductoPresetChange() {
    const presetSelect = document.getElementById("detallePresetSelect");
    const numeroInput = document.getElementById("detalleNumeroInput");
    const detalleInput = document.getElementById("detalleInput");
    if (!presetSelect || !numeroInput || !detalleInput) return;
    const value = presetSelect.value;
    if (value === "custom") {
        numeroInput.disabled = false;
        numeroInput.value = "";
        detalleInput.value = "";
        detalleInput.readOnly = true;
        numeroInput.focus();
        return;
    }
    if (value === "texto") {
        numeroInput.disabled = true;
        numeroInput.value = "";
        detalleInput.readOnly = false;
        detalleInput.value = "";
        detalleInput.placeholder = "Escribe el detalle del producto";
        detalleInput.focus();
        return;
    }
    numeroInput.disabled = true;
    numeroInput.value = "";
    detalleInput.readOnly = true;
    detalleInput.value = value || "";
}

function handleDetalleProductoNumeroChange() {
    const numeroInput = document.getElementById("detalleNumeroInput");
    const detalleInput = document.getElementById("detalleInput");
    if (!numeroInput || !detalleInput) return;
    const num = parseEntero(numeroInput.value, false);
    if (num == null || num <= 0) {
        detalleInput.value = "";
        return;
    }
    detalleInput.value = `${num} x caja`;
}

function toggleProducto(id, estadoActual) {
    if (!hasPermiso("PRODUCTO_INACTIVAR")) {
        mostrarToast("No tienes permisos para cambiar el estado de productos.", "warning");
        return;
    }
    const activar = normalize(estadoActual) === "inactivo";
    const msg = activar ? "¿Activar este producto?" : "¿Inactivar este producto?";
    mostrarConfirmacionEstado(msg, () => {
        http.post(`/api/productos/${id}/toggle-estado`)
            .then(() => {
                setTabEstado(activar ? "activo" : "inactivo");
            })
            .catch(() => alert("Error al actualizar estado"));
    });
}

function renderError(msg) {
    const grid = document.getElementById("productosCardGrid");
    if (grid) {
        grid.innerHTML = `
            <div class="productos-item-card productos-item-card--empty text-danger text-center">
                ${esc(msg || "Error al cargar")}
            </div>
        `;
    }
    renderProductosResumen();
}

function fmt(value) {
    const n = Number(value);
    return isNaN(n) ? "-" : n.toLocaleString("es-PE");
}

function fmtPrecio(value) {
    const n = Number(value);
    return isNaN(n)
        ? "-"
        : n.toLocaleString("es-PE", { minimumFractionDigits: 2, maximumFractionDigits: 2 });
}

function mostrarConfirmacionEstado(mensaje, onConfirm) {
    let modalEl = document.getElementById("confirmModalEstado");
    if (!modalEl) {
        const html = `
        <div class="modal fade" id="confirmModalEstado" tabindex="-1" aria-hidden="true">
          <div class="modal-dialog modal-dialog-centered">
            <div class="modal-content">
              <div class="modal-header bg-warning-subtle">
                <h6 class="modal-title fw-bold text-dark mb-0">Confirmar acción</h6>
                <button type="button" class="btn-close" data-bs-dismiss="modal" aria-label="Close"></button>
              </div>
              <div class="modal-body">
                <p id="confirmModalEstadoMsg" class="mb-0"></p>
              </div>
              <div class="modal-footer">
                <button type="button" class="btn btn-secondary btn-sm" data-bs-dismiss="modal">Cancelar</button>
                <button type="button" class="btn btn-danger btn-sm" id="confirmModalEstadoAceptar">Sí, continuar</button>
              </div>
            </div>
          </div>
        </div>`;
        document.body.insertAdjacentHTML("beforeend", html);
        modalEl = document.getElementById("confirmModalEstado");
    }
    const msgEl = document.getElementById("confirmModalEstadoMsg");
    if (msgEl) msgEl.textContent = mensaje || "¿Confirmar acción?";
    const btnAceptar = document.getElementById("confirmModalEstadoAceptar");
    const modal = new bootstrap.Modal(modalEl);
    if (btnAceptar) {
        const handler = () => {
            if (typeof onConfirm === "function") onConfirm();
            modal.hide();
            btnAceptar.removeEventListener("click", handler);
        };
        btnAceptar.addEventListener("click", handler);
    }
    modal.show();
}

function fmtFecha(date) {
    if (!date) return "-";
    try {
        let d = date;
        if (Array.isArray(date)) {
            d = new Date(date[0], (date[1] || 1) - 1, date[2] || 1, date[3] || 0, date[4] || 0, date[5] || 0);
        }
        if (window.DateUtils?.formatDateTime) {
            return window.DateUtils.formatDateTime(d) || "-";
        }
        const parsed = new Date(d);
        return isNaN(parsed.getTime()) ? "-" : parsed.toLocaleString("es-PE", { timeZone: "America/Lima" });
    } catch (e) {
        return "-";
    }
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

function normalize(value) {
    return (value || "").toString().trim().toLowerCase();
}

function escAttr(value) {
    const str = value == null ? "" : String(value);
    return str.replace(/"/g, "&quot;").replace(/'/g, "&#39;");
}

function isAbsoluteUrl(value) {
    return /^https?:\/\//i.test(value || "");
}

function isLocalUrl(value) {
    return /^blob:|^data:/i.test(value || "");
}

function extractKeyFromUrl(value) {
    const raw = (value || "").trim();
    if (!raw) return "";
    if (!isAbsoluteUrl(raw) && !raw.startsWith("s3://")) {
        return raw.startsWith("/") ? raw.slice(1) : raw;
    }
    try {
        const url = new URL(raw);
        let path = decodeURIComponent(url.pathname || "");
        if (path.startsWith("/")) path = path.slice(1);
        return path;
    } catch (_) {
        return raw;
    }
}

function httpGetWithTimeout(url, config = {}, timeoutMs = MODAL_REQUEST_TIMEOUT_MS) {
    const finalConfig = { ...config, timeout: timeoutMs };
    return http.get(url, finalConfig);
}

async function authFetchWithTimeout(url, options = {}, timeoutMs = MODAL_REQUEST_TIMEOUT_MS) {
    const controller = new AbortController();
    const timer = setTimeout(() => controller.abort(), timeoutMs);
    try {
        return await authFetch(url, { ...options, signal: controller.signal });
    } catch (err) {
        if (err?.name === "AbortError") {
            throw new Error("Tiempo de espera agotado");
        }
        throw err;
    } finally {
        clearTimeout(timer);
    }
}

function withTimeout(promise, timeoutMs, label) {
    let timer = null;
    const timeoutPromise = new Promise((_, reject) => {
        timer = setTimeout(() => {
            const err = new Error(`TIMEOUT${label ? `_${label}` : ""}`);
            err.code = "TIMEOUT";
            reject(err);
        }, timeoutMs);
    });
    return Promise.race([promise, timeoutPromise]).finally(() => {
        if (timer) clearTimeout(timer);
    });
}

function isProductoModalTokenActive(token) {
    return token && token === productoModalLoadToken;
}

function logModalStep(token, paso, ms, loading) {
    const elapsed = Number.isFinite(ms) ? Math.round(ms) : null;
    const loadingState = typeof loading === "number" ? loading : productoModalLoadingCount;
    const msText = elapsed != null ? ` ms=${elapsed}` : "";
    console.info(`[MODAL_PRODUCTO] token=${token} paso=${paso}${msText} loading=${loadingState}`);
}

function setProductoModalLoadingCount(count, label, token) {
    productoModalLoadingCount = Math.max(0, count);
    const loading = productoModalLoadingCount > 0;
    setProductoModalLoadingState(loading, false, {
        label: label || "count",
        token,
        count: productoModalLoadingCount
    });
}

function startProductoModalLoading(label, token) {
    if (!isProductoModalTokenActive(token)) return;
    setProductoModalLoadingCount(productoModalLoadingCount + 1, `${label}/start`, token);
}

function endProductoModalLoading(label, token) {
    if (!isProductoModalTokenActive(token)) return;
    setProductoModalLoadingCount(productoModalLoadingCount - 1, `${label}/end`, token);
}

function resetProductoModalLoading(label, token) {
    setProductoModalLoadingCount(0, label, token);
}

async function runProductoModalTask(label, token, task) {
    if (!isProductoModalTokenActive(token)) {
        return null;
    }
    const start = performance.now();
    startProductoModalLoading(label, token);
    logModalStep(token, `${label}/start`, 0, productoModalLoadingCount);
    try {
        const result = await withTimeout(Promise.resolve().then(task), MODAL_REQUEST_TIMEOUT_MS, label);
        logModalStep(token, `${label}/done`, performance.now() - start, productoModalLoadingCount);
        return result;
    } catch (err) {
        logModalStep(token, `${label}/error`, performance.now() - start, productoModalLoadingCount);
        throw err;
    } finally {
        endProductoModalLoading(label, token);
    }
}

async function fetchProductoFotoUrl(productoId) {
    if (!productoId) {
        throw new Error("No hay foto para mostrar");
    }
    const cached = fotoPresignCache.get(productoId);
    if (cached && cached.expiresAt > Date.now()) {
        return cached.url;
    }
    if (fotoPresignPromises.has(productoId)) {
        return fotoPresignPromises.get(productoId);
    }
    const request = (async () => {
        const token = productoModalActiveToken || productoModalLoadToken || 0;
        const start = performance.now();
        logModalStep(token, `loadFoto/start productoId=${productoId}`, 0, productoModalLoadingCount);
        try {
            const resp = await withTimeout(
                authFetchWithTimeout(`/api/productos/${productoId}/foto`, {
                    headers: { "X-Requested-With": "XMLHttpRequest" },
                    credentials: "include"
                }),
                MODAL_REQUEST_TIMEOUT_MS,
                "foto"
            );
            if (!resp.ok) {
                throw new Error("No se pudo cargar imagen (S3 permisos)");
            }
            const data = await resp.json().catch(() => ({}));
            if (!data?.tieneFoto || !data?.url) {
                throw new Error("No hay foto para mostrar");
            }
            fotoPresignCache.set(productoId, {
                url: data.url,
                expiresAt: Date.now() + FOTO_PRESIGN_TTL_MS
            });
            logModalStep(token, `loadFoto/done productoId=${productoId}`, performance.now() - start, productoModalLoadingCount);
            return data.url;
        } catch (err) {
            logModalStep(token, `loadFoto/error productoId=${productoId}`, performance.now() - start, productoModalLoadingCount);
            if (err?.code === "TIMEOUT") {
                throw new Error("Tiempo de espera agotado");
            }
            throw err;
        }
    })();
    fotoPresignPromises.set(productoId, request);
    try {
        return await request;
    } finally {
        fotoPresignPromises.delete(productoId);
    }
}

function limpiarPreviewFoto() {
    if (fotoPreviewUrl) {
        URL.revokeObjectURL(fotoPreviewUrl);
        fotoPreviewUrl = null;
    }
}

function resetFotoSeleccion() {
    fotoSeleccionadaFile = null;
    limpiarPreviewFoto();
}

function actualizarFotoPreview() {
    const img = document.getElementById("productoFotoPreview");
    const empty = document.getElementById("productoFotoPreviewEmpty");
    if (!img) return;
    const localUrl = fotoPreviewUrl;
    if (localUrl) {
        mostrarFotoPreview(localUrl, img, empty);
        return;
    }
    const raw = fotoSeleccionada || productoActual?.foto || "";
    if (!raw) {
        img.src = "";
        img.classList.add("d-none");
        if (empty) {
            empty.textContent = "Sin foto cargada.";
            empty.classList.remove("d-none");
        }
        return;
    }
    if (isLocalUrl(raw)) {
        mostrarFotoPreview(raw, img, empty);
        return;
    }
    const productoId = productoActual?.id;
    if (isAbsoluteUrl(raw) && !productoId) {
        mostrarFotoPreview(raw, img, empty);
        return;
    }
    if (!productoId) {
        img.src = "";
        img.classList.add("d-none");
        if (empty) {
            empty.textContent = "No hay foto para mostrar.";
            empty.classList.remove("d-none");
        }
        return;
    }
    const token = ++fotoPreviewToken;
    img.src = "";
    img.classList.add("d-none");
    if (empty) {
        empty.textContent = "Cargando imagen...";
        empty.classList.remove("d-none");
    }
    fetchProductoFotoUrl(productoId)
        .then((url) => {
            if (token !== fotoPreviewToken) return;
            mostrarFotoPreview(url, img, empty);
        })
        .catch((err) => {
            if (token !== fotoPreviewToken) return;
            img.src = "";
            img.classList.add("d-none");
            if (empty) {
                empty.textContent = err?.message || "No se pudo cargar imagen (S3 permisos)";
                empty.classList.remove("d-none");
            }
        });
}

function mostrarFotoPreview(url, img, empty) {
    img.onerror = () => {
        img.src = "";
        img.classList.add("d-none");
        if (empty) {
            empty.textContent = "No se pudo cargar imagen (S3 permisos)";
            empty.classList.remove("d-none");
        }
    };
    img.src = url;
    img.classList.remove("d-none");
    if (empty) {
        empty.classList.add("d-none");
    }
}

function handleFotoSeleccion(e) {
    const file = e.target?.files?.[0];
    resetFotoSeleccion();
    if (!file) {
        fotoSeleccionada = productoActual?.foto || null;
        actualizarFotoPreview();
        return;
    }
    fotoSeleccionada = null;
    fotoSeleccionadaFile = file;
    fotoPreviewUrl = URL.createObjectURL(file);
    actualizarFotoPreview();
}

function verFoto() {
    if (fotoPreviewUrl) {
        mostrarFotoEnModal(fotoPreviewUrl);
        return;
    }
    const raw = fotoSeleccionada || productoActual?.foto || "";
    if (raw && isLocalUrl(raw)) {
        mostrarFotoEnModal(raw);
        return;
    }
    const productoId = productoActual?.id;
    if (raw && isAbsoluteUrl(raw) && !productoId) {
        mostrarFotoEnModal(raw);
        return;
    }
    if (!productoId) {
        const msg = modalEsEdicion ? "No hay foto para mostrar" : "Selecciona una imagen para previsualizar";
        return notificar(msg);
    }
    fetchProductoFotoUrl(productoId)
        .then((url) => mostrarFotoEnModal(url))
        .catch((err) => notificar(err?.message || "No se pudo cargar imagen (S3 permisos)"));
}

function uploadFotoSeleccionada() {
    if (!fotoSeleccionadaFile) {
        return Promise.resolve(fotoSeleccionada || productoActual?.foto || "");
    }
    const formData = new FormData();
    formData.append("file", fotoSeleccionadaFile);
    if (UPLOAD_FOLDER) formData.append("folder", UPLOAD_FOLDER);

    return authFetch(UPLOAD_ENDPOINT, {
        method: "POST",
        body: formData
    })
        .then(async (resp) => {
            if (!resp.ok) {
                const detail = await resp.json().catch(() => ({}));
                const msg = detail?.message || "No se pudo subir la foto.";
                throw { __uploadError: true, message: msg };
            }
            return resp.json();
        })
        .then((data) => {
            const key = data?.key || extractKeyFromUrl(data?.url || "");
            if (!key) throw { __uploadError: true, message: "El servicio de subida no devolvió la key de la imagen." };
            fotoSeleccionada = key;
            fotoSeleccionadaFile = null;
            actualizarFotoPreview();
            return key;
        })
        .catch((err) => {
            if (err?.__uploadError) throw err;
            throw { __uploadError: true, message: "Error al subir la foto." };
        });
}

function subirComprobantes(files, folder = UPLOAD_COMPROBANTES_FOLDER) {
    const lista = Array.from(files || []);
    if (!lista.length) return Promise.resolve([]);
    const uploads = lista.map(file => uploadArchivo(file, folder));
    return Promise.all(uploads).then(urls => urls.filter(Boolean));
}

function uploadArchivo(file, folder) {
    const formData = new FormData();
    formData.append("file", file);
    if (folder) formData.append("folder", folder);
    return authFetch(UPLOAD_ENDPOINT, {
        method: "POST",
        body: formData
    }).then(async (resp) => {
        if (!resp.ok) {
            const detail = await resp.json().catch(() => ({}));
            const msg = detail?.message || "No se pudo subir el archivo.";
            throw { __uploadError: true, message: msg };
        }
        return resp.json();
    }).then(data => {
        const url = data?.url;
        if (!url) throw { __uploadError: true, message: "El servicio de subida no devolvió la URL del archivo." };
        return url;
    }).catch(err => {
        if (err?.__uploadError) throw err;
        throw { __uploadError: true, message: "Error al subir el archivo." };
    });
}

function verFotoDesdeTabla(productoId) {
    const ahora = Date.now();
    if (ahora < verTablaCooldownUntil) {
        const restante = Math.ceil((verTablaCooldownUntil - ahora) / 1000);
        return notificar(`Espera ${restante}s para ver la imagen.`);
    }
    if (!productoId) return notificar("No hay foto para mostrar");
    fetchProductoFotoUrl(productoId)
        .then((url) => mostrarFotoEnModal(url))
        .catch((err) => notificar(err?.message || "No se pudo cargar imagen (S3 permisos)"));
}

function mostrarFotoEnModal(url) {
    let modalEl = document.getElementById("fotoModal");
    if (!modalEl) {
        const modalHtml = `
            <div class="modal fade" id="fotoModal" tabindex="-1" aria-hidden="true">
              <div class="modal-dialog modal-dialog-centered modal-lg">
                <div class="modal-content">
                  <div class="modal-header">
                    <h6 class="modal-title mb-0">Foto del producto</h6>
                    <button type="button" class="btn-close" data-bs-dismiss="modal" aria-label="Close"></button>
                  </div>
                  <div class="modal-body d-flex flex-column justify-content-center align-items-center gap-2">
                    <img id="fotoModalImg" src="" alt="Foto" style="max-width:100%; max-height:70vh;" class="shadow-sm rounded">
                    <div id="fotoModalError" class="text-danger small d-none">No se pudo cargar imagen (S3 permisos)</div>
                  </div>
                </div>
              </div>
            </div>`;
        document.body.insertAdjacentHTML("beforeend", modalHtml);
        modalEl = document.getElementById("fotoModal");
    }
    const imgEl = document.getElementById("fotoModalImg");
    const errorEl = document.getElementById("fotoModalError");
    if (imgEl) {
        imgEl.onerror = () => {
            imgEl.src = "";
            if (errorEl) errorEl.classList.remove("d-none");
        };
        if (errorEl) errorEl.classList.add("d-none");
        imgEl.src = url;
    }
    const bsModal = new bootstrap.Modal(modalEl);
    bsModal.show();
}

function activarCooldownTablaVer(ms = 5000) {
    verTablaCooldownUntil = Date.now() + ms;
    setTimeout(() => {
        if (Date.now() >= verTablaCooldownUntil) {
            renderTabla();
            notificarSuccess("Ya puedes visualizar la imagen.");
        }
    }, ms + 50);
}

function exportarPDF() {
    const data = getProductosFiltrados();
    if (!data.length) {
        notificar("No hay datos para exportar");
        return;
    }
    const filas = data.map(p => `
        <tr>
            <td>${esc(p.codigoInventario || p.codInventario || "")}</td>
            <td>${esc(p.nombre || "")}</td>
            <td>${esc(p.detalle || "")}</td>
            <td>${fmtPrecio(p.precioUnitario)}</td>
            <td>${fmtPrecio(p.precioCompra)}</td>
            <td>${fmtPrecio(p.precioMayor)}</td>
            <td>${fmtPrecio(p.precioPreferencial)}</td>
            <td>${fmtPrecio(p.precioR)}</td>
            <td>${fmtPrecio(p.precioOferta)}</td>
            <td>${fmt(p.stockAlmacen1)}</td>
            <td>${fmt(p.stockAlmacen2)}</td>
            <td>${fmt(p.stockAlmacen3)}</td>
            <td>${fmt(p.stockTotal)}</td>
        </tr>
    `).join("");
    const html = `
        <html>
        <head>
            <title>Productos</title>
            <style>
                body { font-family: Arial, sans-serif; margin: 20px; }
                h3 { margin-bottom: 10px; }
                table { width: 100%; border-collapse: collapse; }
                th, td { border: 1px solid #ccc; padding: 6px; font-size: 12px; }
                th { background: #f1f1f1; text-align: left; }
            </style>
        </head>
        <body>
            <h3>Productos</h3>
            <table>
                <thead>
                    <tr>
                        <th>Código</th><th>Producto</th><th>Detalle</th><th>P. Unit</th><th>P. Compra</th><th>P. Mayor</th><th>P. Preferencial</th><th>P. R</th><th>P. Oferta</th><th>Almacén 1</th><th>Almacén 2</th><th>Almacén 3</th><th>Total</th>
                    </tr>
                </thead>
                <tbody>${filas}</tbody>
            </table>
        </body>
        </html>
    `;
    const ventana = window.open("", "_blank");
    if (!ventana) {
        notificar("Habilita las ventanas emergentes para exportar");
        return;
    }
    ventana.document.write(html);
    ventana.document.close();
    ventana.focus();
    ventana.print();
}

function exportarExcelWindows() {
    const data = getProductosFiltrados();
    if (!data.length) {
        notificar("No hay datos para exportar");
        return;
    }
    const headers = ["Código","Producto","Detalle","P. Unit","P. Compra","P. Mayor","P. Preferencial","P. R","P. Oferta","Almacén 1","Almacén 2","Almacén 3","Total"];
    const filas = data.map(p => [
        p.codigoInventario || p.codInventario || "",
        p.nombre || "",
        p.detalle || "",
        fmtPrecio(p.precioUnitario),
        fmtPrecio(p.precioCompra),
        fmtPrecio(p.precioMayor),
        fmtPrecio(p.precioPreferencial),
        fmtPrecio(p.precioR),
        fmtPrecio(p.precioOferta),
        fmt(p.stockAlmacen1),
        fmt(p.stockAlmacen2),
        fmt(p.stockAlmacen3),
        fmt(p.stockTotal)
    ]);

    const tablaHtml = `
        <table border="1">
            <tr>${headers.map(h => `<th>${h}</th>`).join("")}</tr>
            ${filas.map(row => `<tr>${row.map(col => `<td>${(col ?? "").toString()}</td>`).join("")}</tr>`).join("")}
        </table>
    `;

    const blob = new Blob([`<html><head><meta charset="UTF-8"></head><body>${tablaHtml}</body></html>`], { type: "application/vnd.ms-excel" });
    const url = URL.createObjectURL(blob);
    const link = document.createElement("a");
    link.href = url;
    link.download = "productos_windows.xls";
    document.body.appendChild(link);
    link.click();
    document.body.removeChild(link);
    URL.revokeObjectURL(url);
}

function notificar(msg) {
    if (typeof window.showToast === "function") {
        window.showToast(msg, 4000);
    } else {
        alert(msg);
    }
}

function notificarSuccess(msg) {
    if (typeof window.showToast === "function") {
        window.showToast(msg, 4000, "success");
    }
}

function notificarWarning(msg) {
    if (typeof window.showToast === "function") {
        window.showToast(msg, 4000, "warning");
    } else if (msg) {
        alert(msg);
    }
}

function notificarEstadoMovimiento(respuestas) {
    const lista = Array.isArray(respuestas) ? respuestas : (respuestas ? [respuestas] : []);
    const estados = lista.map(r => r?.data?.estado).filter(Boolean);
    if (estados.some(e => e === "PENDIENTE")) {
        notificarWarning("Movimiento registrado en estado PENDIENTE.");
    }
}

function parseEntero(valor, permitirCero) {
    if (valor === null || valor === undefined || valor === "") return permitirCero ? 0 : null;
    const n = Number(valor);
    if (!Number.isInteger(n)) return null;
    if (permitirCero) {
        return n >= 0 ? n : null;
    }
    return n > 0 ? n : null;
}

function sanitizeEnteroInput(element, permitirCero) {
    if (!element) return;
    element.addEventListener("input", () => {
        const raw = element.value || "";
        let digits = (raw.match(/^\d+/) || [""])[0];
        if (!permitirCero && digits === "0") {
            digits = "";
        }
        if (digits !== raw) {
            element.value = digits;
        }
    });
}

function validarAjusteStockInput(input) {
    if (!input) return true;
    const raw = (input.value || "").trim();
    if (!raw) {
        input.classList.remove("is-invalid");
        const err = getFieldErrorElement(input);
        if (err) err.textContent = "";
        return true;
    }
    if (!/^\d+$/.test(raw)) {
        input.classList.add("is-invalid");
        const err = getFieldErrorElement(input);
        if (err) err.textContent = "Ingresa un entero >= 0";
        return false;
    }
    const value = Number(raw);
    if (!Number.isInteger(value) || value < 0) {
        input.classList.add("is-invalid");
        const err = getFieldErrorElement(input);
        if (err) err.textContent = "Ingresa un entero >= 0";
        return false;
    }
    input.classList.remove("is-invalid");
    const err = getFieldErrorElement(input);
    if (err) err.textContent = "";
    return true;
}

function procesarEventoStock(raw) {
    let data = null;
    try {
        data = typeof raw === "string" ? JSON.parse(raw) : raw;
    } catch (_) {
        // ignorar
    }
    if (!data || data.type !== "stock-updated") return;
    const hayModal = ["productoModal", "ingresoStockModal", "trasladoModal"].some(id => {
        const el = document.getElementById(id);
        return el && el.classList.contains("show");
    });
    if (hayModal) {
        pendingStockRefresh = true;
        return;
    }
    cargarProductos();
}

function registrarMovimientoStock({ productoId, almacenId, cantidad, tipoMovimientoId, motivo, detalle, salida, proveedorId, costoUnitario, comprobantes }) {
    const payload = {
        productoId,
        almacenId,
        tipoMovimientoId,
        cantidad,
        motivo,
        detalle,
        salida,
        proveedorId,
        costoUnitario,
        comprobantes,
    };
    return http.post("/api/movimientos", payload);
}

function getFieldErrorElement(inputEl) {
    if (!inputEl) return null;
    let err = inputEl.nextElementSibling;
    if (!err || !err.classList.contains("invalid-feedback")) {
        err = document.createElement("div");
        err.className = "invalid-feedback d-block";
        err.style.fontSize = "0.8rem";
        inputEl.insertAdjacentElement("afterend", err);
    }
    return err;
}

function setFieldError(fieldId, message) {
    const el = document.getElementById(fieldId);
    if (!el) return;
    const err = getFieldErrorElement(el);
    if (message) {
        el.classList.add("is-invalid");
        if (err) err.textContent = message;
    } else {
        el.classList.remove("is-invalid");
        if (err) err.textContent = "";
    }
}

function setGroupError(containerId, message) {
    const container = document.getElementById(containerId);
    if (!container) return;
    let err = document.getElementById(containerId + "Error");
    if (!err) {
        err = document.createElement("div");
        err.id = containerId + "Error";
        err.className = "text-danger small mt-1";
        container.insertAdjacentElement("afterend", err);
    }
    err.textContent = message || "";
}

function limpiarErroresProducto() {
    const campos = [
        "codigoInput",
        "nombreInput",
        "detalleInput",
        "productoProveedorSelect",
        "productoCompraCostoInput",
        "categoriaInput",
        "precioUnitarioInput",
        "precioCompraInput",
        "precioMayorInput",
        "precioPreferencialInput",
        "precioOfertaInput",
        "precioRInput"
    ];
    campos.forEach(id => setFieldError(id, ""));
    setGroupError("productoCompraAlmacenesContainer", "");
    setPriceOrderError("");
    setTipoIgvConfirmError("");
    const botonGuardar = document.getElementById("btnGuardarProducto");
    if (botonGuardar) {
        botonGuardar.disabled = true;
        botonGuardar.innerHTML = '<i class="bi bi-arrow-repeat"></i> GUARDAR';
    }
    const general = document.getElementById("productoModalError");
    if (general) general.textContent = "";
}

function obtenerTipoIgvSeleccionado() {
    const raw = document.getElementById("productoTipoIgvSelect")?.value || "GRAVADO";
    return raw.toString().toUpperCase();
}

function actualizarTipoIgvUI() {
    const tipo = obtenerTipoIgvSeleccionado();
    const help = document.getElementById("productoTipoIgvHelp");
    const confirmGroup = document.getElementById("productoTipoIgvConfirmGroup");
    const confirmCheck = document.getElementById("productoTipoIgvConfirmCheck");
    const adminHint = document.getElementById("productoTipoIgvAdminHint");
    const usoHint = document.getElementById("productoTipoIgvUsoHint");
    const legalWarn = document.getElementById("productoTipoIgvLegalWarn");
    const select = document.getElementById("productoTipoIgvSelect");

    const esGravado = tipo === "GRAVADO";
    const bloqueadoPorUso = modalEsEdicion
        && productoActual?.bloqueoTipoIgv === true
        && (productoActual?.motivoBloqueoTipoIgv || "").toString().toUpperCase() === MOTIVO_BLOQUEO_TIPO_IGV.USO;
    const puedeEditar = !modalEsEdicion || (productoActual?.puedeEditarIgv === true && !bloqueadoPorUso);
    if (select) {
        select.disabled = modalEsEdicion && !puedeEditar;
    }
    if (adminHint) {
        adminHint.classList.toggle("d-none", !modalEsEdicion || puedeEditar || bloqueadoPorUso);
    }
    if (usoHint) {
        usoHint.classList.toggle("d-none", !bloqueadoPorUso);
    }
    if (help) {
        help.textContent = TIPO_IGV_HELP[tipo] || "";
    }
    if (legalWarn) {
        legalWarn.textContent = TIPO_IGV_LEGAL_WARN;
        legalWarn.classList.toggle("d-none", esGravado);
    }
    const requiereConfirmacion = !esGravado && (!modalEsEdicion || (modalEsEdicion && puedeEditar));
    if (confirmGroup) {
        confirmGroup.classList.toggle("d-none", !requiereConfirmacion);
    }
    if (!requiereConfirmacion && confirmCheck) {
        confirmCheck.checked = false;
    }
}

function setTipoIgvConfirmError(message) {
    const el = document.getElementById("productoTipoIgvConfirmError");
    if (el) {
        el.textContent = message || "";
    }
}

function validarFormularioProducto(fromSubmit = false) {
    let valido = true;

    const codigo = (document.getElementById("codigoInput")?.value || "").trim();
    const currentId = document.getElementById("productoId")?.value || "";
    let codigoMsg = "";
    if (!codigo) {
        codigoMsg = "Requerido";
        valido = false;
    } else {
        const codigoNormalizado = normalize(codigo);
        const duplicado = productos.some(p => normalize(p.codigoInventario || p.codInventario) === codigoNormalizado
            && String(p.id || "") !== String(currentId || ""));
        if (duplicado) {
            codigoMsg = "El código ya existe";
            valido = false;
        }
    }
    setFieldError("codigoInput", codigoMsg);

    const nombre = (document.getElementById("nombreInput")?.value || "").trim();
    setFieldError("nombreInput", nombre ? "" : "Requerido");
    if (!nombre) valido = false;

    const detalleProducto = (document.getElementById("detalleInput")?.value || "").trim();
    setFieldError("detalleInput", detalleProducto ? "" : "Requerido");
    if (!detalleProducto) valido = false;

    const categoriaId = document.getElementById("categoriaInput")?.value;
    setFieldError("categoriaInput", categoriaId ? "" : "Requerido");
    if (!categoriaId) valido = false;

    if (!document.getElementById("productoId")?.value) {
        const compras = obtenerCompraInicialValores();
        let total = 0;
        compras.forEach(item => {
            const inputId = `productoCompraCantidad-${item.almacenId || ""}`;
            if (item.cantidad == null || Number.isNaN(item.cantidad)) {
                if (item.almacenId != null) {
                    setFieldError(inputId, "Cantidad inválida");
                }
                valido = false;
                return;
            }
            if (item.cantidad < 0) {
                setFieldError(inputId, "Cantidad inválida");
                valido = false;
                return;
            }
            if (item.almacenId != null) {
                setFieldError(inputId, "");
            }
            total += item.cantidad;
        });
        if (total <= 0) {
            setGroupError("productoCompraAlmacenesContainer", "Ingresa cantidad en al menos un almacén");
            valido = false;
        } else {
            setGroupError("productoCompraAlmacenesContainer", "");
        }

        const costoRaw = document.getElementById("productoCompraCostoInput")?.value;
        if (costoRaw != null && costoRaw !== "") {
            const costo = Number(costoRaw);
            if (!Number.isFinite(costo) || costo < 0) {
                setFieldError("productoCompraCostoInput", "Costo inválido");
                valido = false;
            } else {
                setFieldError("productoCompraCostoInput", "");
            }
        } else {
            setFieldError("productoCompraCostoInput", "");
        }
        setFieldError("productoProveedorSelect", "");
    } else {
        setFieldError("productoProveedorSelect", "");
        setGroupError("productoCompraAlmacenesContainer", "");
        setFieldError("productoCompraCostoInput", "");
    }

    const precios = {};
    [
        { id: "precioUnitarioInput", key: "unitario", label: "Precio unitario" },
        { id: "precioCompraInput", key: "compra", label: "Precio compra" },
        { id: "precioMayorInput", key: "mayor", label: "Precio mayor" },
        { id: "precioPreferencialInput", key: "preferencial", label: "Precio preferencial" },
        { id: "precioOfertaInput", key: "oferta", label: "Precio oferta" },
        { id: "precioRInput", key: "r", label: "Precio R" }
    ].forEach(({ id, key }) => {
        const raw = document.getElementById(id)?.value;
        if (raw === "" || raw == null) {
            setFieldError(id, "");
            precios[key] = null;
            return;
        }
        const num = Number(raw);
        if (!Number.isFinite(num) || num < 0) {
            setFieldError(id, "Formato inválido");
            valido = false;
            precios[key] = null;
            return;
        }
        setFieldError(id, "");
        precios[key] = num;
    });
    setPriceOrderError("");

    setGroupError("stockInicialInputsContainer", "");

    const tipoIgv = obtenerTipoIgvSeleccionado();
    const tipoIgvSelect = document.getElementById("productoTipoIgvSelect");
    const tipoIgvConfirm = document.getElementById("productoTipoIgvConfirmCheck");
    const tipoIgvDisabled = !!tipoIgvSelect?.disabled;
    if (tipoIgv !== "GRAVADO" && !tipoIgvDisabled) {
        if (!tipoIgvConfirm?.checked) {
            setTipoIgvConfirmError("Debes confirmar que este producto no lleva IGV.");
            valido = false;
        } else {
            setTipoIgvConfirmError("");
        }
    } else {
        setTipoIgvConfirmError("");
    }

    const botonGuardar = document.getElementById("btnGuardarProducto");
    if (botonGuardar) {
        botonGuardar.disabled = !valido;
    }
    const general = document.getElementById("productoModalError");
    if (general) {
        general.textContent = !valido && fromSubmit ? "Corrige los campos marcados." : "";
    }
    return valido;
}

function setPriceOrderError(message) {
    const el = document.getElementById("precioOrdenError");
    if (el) {
        el.textContent = message || "";
    }
}

function mostrarError(msg, errorEl) {
    if (errorEl) errorEl.textContent = msg || "";
    if (msg && errorModal && errorModalMessage) {
        errorModalMessage.textContent = msg;
        errorModal.show();
    }
}

function mostrarErrorCompraInicial(errorEl) {
    if (!errorEl) return;
    errorEl.innerHTML = `
        Producto creado, pero falló la compra inicial. El producto quedó sin stock.
        <button type="button" class="btn btn-outline-success btn-sm ms-2" id="btnCompraInicialInline">
            Registrar compra ahora
        </button>
    `;
    const btn = document.getElementById("btnCompraInicialInline");
    btn?.addEventListener("click", () => abrirIngresoStockDesdeProducto());
    if (btn) {
        const rect = btn.getBoundingClientRect();
        const visible = rect.top >= 0
            && rect.left >= 0
            && rect.bottom <= (window.innerHeight || document.documentElement.clientHeight)
            && rect.right <= (window.innerWidth || document.documentElement.clientWidth);
        if (!visible) {
            btn.scrollIntoView({ behavior: "smooth", block: "center" });
        }
        btn.focus();
    }
}

function setRangoRapidoFecha(rango) {
    const filtroFechaInicio = document.getElementById("filtroFechaInicio");
    const filtroFechaFin = document.getElementById("filtroFechaFin");
    const filtroFechaHoy = document.getElementById("filtroFechaHoy");
    const filtroFecha30 = document.getElementById("filtroFecha30");
    const wasActive = (rango === "hoy" && filtroFechaHoy?.classList.contains("active"))
        || (rango === "30" && filtroFecha30?.classList.contains("active"));

    if (wasActive) {
        filtrosAvanzados.fechaInicio = null;
        filtrosAvanzados.fechaFin = null;
        if (filtroFechaInicio) filtroFechaInicio.value = "";
        if (filtroFechaFin) filtroFechaFin.value = "";
        if (filtroFechaHoy) filtroFechaHoy.classList.remove("active");
        if (filtroFecha30) filtroFecha30.classList.remove("active");
        resetPaginaProductos();
        cargarProductos();
        return;
    }

    const hoy = new Date();
    const inicio = new Date();
    const manana = new Date();
    manana.setDate(hoy.getDate() + 1);
    if (rango === "hoy") {
        filtrosAvanzados.fechaInicio = hoy.toISOString().slice(0, 10);
        filtrosAvanzados.fechaFin = manana.toISOString().slice(0, 10);
    } else if (rango === "30") {
        inicio.setDate(hoy.getDate() - 29);
        filtrosAvanzados.fechaInicio = inicio.toISOString().slice(0, 10);
        filtrosAvanzados.fechaFin = manana.toISOString().slice(0, 10);
    } else {
        filtrosAvanzados.fechaInicio = null;
        filtrosAvanzados.fechaFin = null;
    }
    if (filtroFechaInicio) filtroFechaInicio.value = filtrosAvanzados.fechaInicio || "";
    if (filtroFechaFin) filtroFechaFin.value = filtrosAvanzados.fechaFin || "";
    if (filtroFechaHoy) filtroFechaHoy.classList.toggle("active", rango === "hoy");
    if (filtroFecha30) filtroFecha30.classList.toggle("active", rango === "30");
    resetPaginaProductos();
    cargarProductos();
}

function ajustarFinDia(date) {
    const fin = new Date(date);
    fin.setHours(23, 59, 59, 999);
    return fin;
}

function validarRangoFechas() {
    const inicioInput = document.getElementById("filtroFechaInicio");
    const finInput = document.getElementById("filtroFechaFin");
    if (!inicioInput || !finInput) return;
    const inicioVal = inicioInput.value;
    const finVal = finInput.value;
    if (inicioVal && finVal && new Date(inicioVal) > new Date(finVal)) {
        finInput.value = inicioVal;
        filtrosAvanzados.fechaFin = inicioVal;
    }
    if (inicioVal) finInput.min = inicioVal;
    if (finVal) inicioInput.max = finVal;
}
