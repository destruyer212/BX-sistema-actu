let productos = [];
let categorias = [];
let productoModal;
let productoActual = null;
let modalEsEdicion = false;
let ingresoStockModal;
let productoIngresoSeleccionado = null;
let ocultarResultadosTimeout = null;
let trasladoModal;
let productoTrasladoSeleccionado = null;
let ocultarResultadosTrasladoTimeout = null;
let categoriaRapidaModal;
let categoriaPendienteSeleccion = null;
let errorModal;
let errorModalMessage;
let verFotoToastTimer = null;
let proveedores = [];
let ultimoProveedorSeleccionado = "";
const filtros = { texto: "", categoria: "", estado: "" };
const filtrosAvanzados = { fechaInicio: null, fechaFin: null, stockOperador: null, stockValor: null };
let paginaProductos = 1;
const pageSizeProductos = 13;
let fotoSeleccionada = null; // URL existente o última subida
let fotoSeleccionadaFile = null;
let fotoPreviewUrl = null;
let verTablaCooldownUntil = 0;
const UPLOAD_ENDPOINT = "/api/upload/foto";
const UPLOAD_FOLDER = "productos/imagenes";
const opcionesTipoMovimientoEntrada = '<option value="entrada">Entrada</option>';
const opcionesTipoMovimientoAjuste = '<option value="ajuste">Ajuste</option>';
const opcionesTipoMovimientoCompleto = `
    <option value="entrada">Entrada</option>
    <option value="traslado">Traslado</option>
    <option value="ajuste">Ajuste</option>
`;
const opcionesDetalleMovimientoCreacion = {
    entrada: [
        "Ingreso inicial",
        "Compra a proveedor"
    ]
};
const opcionesDetalleMovimiento = {
    entrada: [
        "Ingreso inicial",
        "Compra a proveedor",
        "Devolución de cliente",
        "Reposición de stock"
    ],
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
const MOVIMIENTO_IDS = { venta: 1, ajuste: 2, traslado: 3, entrada: 4, salida: 5 };

document.addEventListener("DOMContentLoaded", async () => {
    productoModal = new bootstrap.Modal(document.getElementById("productoModal"));
    ingresoStockModal = new bootstrap.Modal(document.getElementById("ingresoStockModal"));
    trasladoModal = new bootstrap.Modal(document.getElementById("trasladoModal"));
    categoriaRapidaModal = new bootstrap.Modal(document.getElementById("categoriaRapidaModal"));
    errorModal = new bootstrap.Modal(document.getElementById("errorModal"));
    errorModalMessage = document.getElementById("errorModalMessage");
    const btnNuevoProducto = document.getElementById("btnNuevoProducto");
    if (btnNuevoProducto) {
        btnNuevoProducto.disabled = false;
        btnNuevoProducto.classList.remove("disabled");
    }
    await cargarCategorias();
    await cargarProductos();
    inicializarFiltros();
    inicializarIngresoStockModal();
    await cargarProveedores();
});

function inicializarIngresoStockModal() {
    const proveedorSelect = document.getElementById("ingresoProveedorSelect");
    if (proveedorSelect) {
        proveedorSelect.addEventListener("change", (event) => {
            ultimoProveedorSeleccionado = event.target.value || "";
        });
    }
}

function inicializarFiltros() {
    const inputTexto = document.getElementById("filtroTexto");
    const selectCategoria = document.getElementById("filtroCategoria");
    const selectEstado = document.getElementById("filtroEstado");
    const btnLimpiar = document.getElementById("btnLimpiar");
    const btnPdf = document.getElementById("btnPdf");
    const btnExcelWin = document.getElementById("btnExcelWin");
    const tipoMovimiento = document.getElementById("tipoMovimientoSelect");
    const almacenOrigen = document.getElementById("almacenOrigenSelect");
    const almacenDestino = document.getElementById("almacenDestinoSelect");
    const almacenStockSelect = document.getElementById("almacenStockSelect");
    const fotoInput = document.getElementById("fotoInput");
    const detalleMovimientoSelect = document.getElementById("detalleMovimientoSelect");
    const busquedaIngresoInput = document.getElementById("busquedaIngresoInput");
    const almacenIngresoSelect = document.getElementById("almacenIngresoSelect");
    const busquedaResultados = document.getElementById("busquedaIngresoResultados");
    const detalleIngresoSelect = document.getElementById("detalleIngresoSelect");
    const detalleIngresoInput = document.getElementById("detalleIngresoInput");
    const detallePresetSelect = document.getElementById("detallePresetSelect");
    const detalleNumeroInput = document.getElementById("detalleNumeroInput");
    const busquedaTrasladoInput = document.getElementById("busquedaTrasladoInput");
    const busquedaTrasladoResultados = document.getElementById("busquedaTrasladoResultados");
    const almacenTrasladoOrigenSelect = document.getElementById("almacenTrasladoOrigenSelect");
    const almacenTrasladoDestinoSelect = document.getElementById("almacenTrasladoDestinoSelect");
    const detalleTrasladoSelect = document.getElementById("detalleTrasladoSelect");
    const detalleTrasladoInput = document.getElementById("detalleTrasladoInput");
    const stockInicialInput = document.getElementById("stockInicialInput");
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
        filtros.texto = (inputTexto.value || "").trim().toLowerCase();
        renderTabla();
    });
    selectCategoria?.addEventListener("change", () => {
        filtros.categoria = (selectCategoria.value || "").toLowerCase();
        renderTabla();
    });
    selectEstado?.addEventListener("change", () => {
        filtros.estado = (selectEstado.value || "").toLowerCase();
        renderTabla();
    });
    btnLimpiar?.addEventListener("click", limpiarFiltros);
    btnPdf?.addEventListener("click", exportarPDF);
    btnExcelWin?.addEventListener("click", exportarExcelWindows);
    fotoInput?.addEventListener("change", handleFotoSeleccion);
    tipoMovimiento?.addEventListener("change", toggleTrasladoCampos);
    almacenStockSelect?.addEventListener("change", () => {
        if (document.getElementById("tipoMovimientoSelect")?.value === "ajuste") {
            syncStockAjuste();
        }
    });
    almacenOrigen?.addEventListener("change", () => syncAlmacenes("origen"));
    almacenDestino?.addEventListener("change", () => syncAlmacenes("destino"));
    detalleMovimientoSelect?.addEventListener("change", handleDetalleMovimientoChange);
    busquedaIngresoInput?.addEventListener("input", () => renderResultadosBusqueda(busquedaIngresoInput.value));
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
    busquedaTrasladoInput?.addEventListener("input", () => renderResultadosTraslado(busquedaTrasladoInput.value));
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
        renderTabla();
    });
    filtroFechaFin?.addEventListener("change", () => {
        filtrosAvanzados.fechaFin = filtroFechaFin.value || null;
        validarRangoFechas();
        renderTabla();
    });
    filtroFechaHoy?.addEventListener("click", () => setRangoRapidoFecha("hoy"));
    filtroFecha30?.addEventListener("click", () => setRangoRapidoFecha("30"));
    filtroStockOperador?.addEventListener("change", () => {
        filtrosAvanzados.stockOperador = filtroStockOperador.value || null;
        renderTabla();
    });
    filtroStockValor?.addEventListener("input", () => {
        filtrosAvanzados.stockValor = filtroStockValor.value ? Number(filtroStockValor.value) : null;
        renderTabla();
    });
    sanitizeEnteroInput(stockInicialInput, true);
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


function cargarCategorias() {
    return http.get("/api/categorias")
        .then(r => {
            const data = r.data || {};
            categorias = data.content || [];
            renderCategoriasSelects();
        })
        .catch(() => {
            categorias = [];
            renderCategoriasSelects();
        });
}

function renderCategoriasSelects() {
    const options = ['<option value="">Todas</option>'].concat(
        categorias.map(c => `<option value="${esc(c.nombre)}">${esc(c.nombre)}</option>`)
    ).join("");
    const filtro = document.getElementById("filtroCategoria");
    if (filtro) filtro.innerHTML = options;

    const modalSelect = document.getElementById("categoriaInput");
    if (modalSelect) {
        modalSelect.innerHTML = categorias.map(c => `<option value="${c.id}">${esc(c.nombre)}</option>`).join("");
        if (categoriaPendienteSeleccion) {
            modalSelect.value = categoriaPendienteSeleccion;
            categoriaPendienteSeleccion = null;
        }
    }
}

function cargarProveedores() {
    return http.get("/api/proveedores")
        .then(r => {
            const data = Array.isArray(r.data) ? r.data : (r.data?.content || []);
            proveedores = data;
            renderProveedorSelects();
        })
        .catch(() => {
            proveedores = [];
            renderProveedorSelects();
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

function cargarProductos() {
    return http.get("/api/productos")
        .then(r => {
            const data = r.data || {};
            productos = data.content || [];
            renderTabla();
        })
        .catch(() => renderError("No se pudieron cargar los productos"));
}

function renderTabla() {
    const tbody = document.getElementById("productosBody");
    if (!tbody) return;
    const enCooldownTabla = Date.now() < verTablaCooldownUntil;
    const lista = getProductosFiltrados();
    if (!lista.length) {
        tbody.innerHTML = '<tr><td colspan="13" class="text-center text-muted">No hay productos</td></tr>';
        renderPaginacionProductos(0);
        return;
    }

    const totalPaginas = Math.max(1, Math.ceil(lista.length / pageSizeProductos));
    if (paginaProductos > totalPaginas) paginaProductos = totalPaginas;
    const start = (paginaProductos - 1) * pageSizeProductos;
    const pageData = lista.slice(start, start + pageSizeProductos);

    tbody.innerHTML = pageData.map(p => `
        <tr>
            <td data-label="Código">${esc(p.codigoInventario || p.codInventario || "-")}</td>
            <td data-label="Producto">${esc(p.nombre || "-")}</td>
            <td data-label="Detalle">${esc(p.detalle || "-")}</td>
            <td data-label="P. Unit" class="numeric-col">${fmtPrecio(p.precioUnitario)}</td>
            <td data-label="P. Compra" class="numeric-col">${fmtPrecio(p.precioCompra)}</td>
            <td data-label="P. Mayor" class="numeric-col">${fmtPrecio(p.precioMayor)}</td>
            <td data-label="P. Preferencial" class="numeric-col">${fmtPrecio(p.precioPreferencial)}</td>
            <td data-label="P. Oferta" class="numeric-col">${fmtPrecio(p.precioOferta)}</td>
            <td data-label="Almacén 1" class="stock-col">${fmt(p.stockAlmacen1)}</td>
            <td data-label="Almacén 2" class="stock-col">${fmt(p.stockAlmacen2)}</td>
            <td data-label="Almacén 3" class="stock-col">${fmt(p.stockAlmacen3)}</td>
            <td data-label="Total" class="stock-col fw-bold">${fmt(p.stockTotal)}</td>
            <td data-label="Acciones" class="d-flex bx-card-actions">
              <button class="btn btn-sm btn-outline-primary btn-accion-table ${enCooldownTabla ? "disabled" : ""}"
                      ${enCooldownTabla ? "disabled aria-disabled=\"true\"" : ""}
                      onclick="verFotoDesdeTabla('${escAttr(p.foto || "")}')"
                      title="${enCooldownTabla ? "Espera unos segundos para ver la imagen" : "Ver foto"}">VER</button>
              <button class="btn btn-sm btn-outline-info btn-accion-table" onclick="editarProducto(${p.id})">EDITAR</button>
              <button class="btn btn-sm btn-toggle-estado ${normalize(p.estado) === 'activo' ? 'btn-danger' : 'btn-success'}"
                      onclick="toggleProducto(${p.id}, '${p.estado}')">
                ${normalize(p.estado) === 'activo' ? 'INACTIVAR' : 'ACTIVAR'}
              </button>
            </td>
        </tr>
    `).join("");

    renderPaginacionProductos(totalPaginas);
}

function getProductosFiltrados() {
    return productos.filter((p) => {
        const texto = filtros.texto;
        const matchTexto = !texto
            || (p.nombre || "").toLowerCase().includes(texto)
            || (p.codigoInventario || p.codInventario || "").toLowerCase().includes(texto);
        const matchCategoria = !filtros.categoria || normalize(p.categoriaNombre || p.categoria) === filtros.categoria;
        const matchEstado = !filtros.estado || normalize(p.estado) === filtros.estado;
        const fechaCreacion = p.fechaCreacion ? new Date(p.fechaCreacion) : null;
        const desde = filtrosAvanzados.fechaInicio ? new Date(filtrosAvanzados.fechaInicio) : null;
        const hasta = filtrosAvanzados.fechaFin ? new Date(filtrosAvanzados.fechaFin) : null;
        const matchFecha = (!desde || (fechaCreacion && fechaCreacion >= desde))
            && (!hasta || (fechaCreacion && fechaCreacion <= ajustarFinDia(hasta)));
        const stockTotal = Number(p.stockTotal ?? 0);
        const stockVal = filtrosAvanzados.stockValor;
        const op = filtrosAvanzados.stockOperador;
        const matchStock = !stockVal || (op === "menor" ? stockTotal < stockVal : op === "mayor" ? stockTotal > stockVal : true);
        return matchTexto && matchCategoria && matchEstado && matchFecha && matchStock;
    });
}

function renderPaginacionProductos(totalPaginas) {
    const pag = document.getElementById("productosPagination");
    if (!pag) return;
    if (totalPaginas <= 1) {
        pag.innerHTML = "";
        return;
    }

    const prevDisabled = paginaProductos === 1 ? "disabled" : "";
    const nextDisabled = paginaProductos === totalPaginas ? "disabled" : "";

    const pageItems = [];
    for (let i = 1; i <= totalPaginas; i++) {
        pageItems.push(`
            <li class="page-item ${i === paginaProductos ? "active" : ""}">
                <a class="page-link" href="#" data-page="${i}">${i}</a>
            </li>
        `);
    }

    pag.innerHTML = `
        <li class="page-item ${prevDisabled}"><a class="page-link" href="#" data-page="${paginaProductos - 1}">&laquo;</a></li>
        ${pageItems.join("")}
        <li class="page-item ${nextDisabled}"><a class="page-link" href="#" data-page="${paginaProductos + 1}">&raquo;</a></li>
    `;

    pag.querySelectorAll("a[data-page]").forEach(a => {
        a.addEventListener("click", (e) => {
            e.preventDefault();
            const target = Number(a.dataset.page);
            if (isNaN(target)) return;
            const total = totalPaginas;
            if (target < 1 || target > total || target === paginaProductos) return;
            paginaProductos = target;
            renderTabla();
        });
    });
}

function limpiarFiltros() {
    const inputTexto = document.getElementById("filtroTexto");
    const selectCategoria = document.getElementById("filtroCategoria");
    const selectEstado = document.getElementById("filtroEstado");
    const filtroFechaInicio = document.getElementById("filtroFechaInicio");
    const filtroFechaFin = document.getElementById("filtroFechaFin");
    const filtroFechaHoy = document.getElementById("filtroFechaHoy");
    const filtroFecha30 = document.getElementById("filtroFecha30");
    if (inputTexto) inputTexto.value = "";
    if (selectCategoria) selectCategoria.value = "";
    if (selectEstado) selectEstado.value = "";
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
    filtros.estado = "";
    filtrosAvanzados.fechaInicio = null;
    filtrosAvanzados.fechaFin = null;
    filtrosAvanzados.stockOperador = null;
    filtrosAvanzados.stockValor = null;
    renderTabla();
}

function openProductoModal(producto) {
    productoActual = producto || null;
    modalEsEdicion = !!producto;
    document.getElementById("productoModalError").textContent = "";
    document.getElementById("productoForm").reset();
    const proveedorSelect = document.getElementById("productoProveedorSelect");
    if (proveedorSelect) {
        proveedorSelect.value = ultimoProveedorSeleccionado || "";
    }
    document.getElementById("productoId").value = producto?.id || "";
    document.getElementById("codigoInput").value = producto?.codigoInventario || producto?.codInventario || "";
    document.getElementById("nombreInput").value = producto?.nombre || "";
    inicializarDetalleProducto(producto?.detalle || "");
    document.getElementById("categoriaInput").value = producto?.categoriaId || "";
    document.getElementById("precioUnitarioInput").value = producto?.precioUnitario ?? "";
    document.getElementById("precioCompraInput").value = producto?.precioCompra ?? "";
    document.getElementById("precioMayorInput").value = producto?.precioMayor ?? "";
    document.getElementById("precioPreferencialInput").value = producto?.precioPreferencial ?? "";
    document.getElementById("precioOfertaInput").value = producto?.precioOferta ?? "";
    resetFotoSeleccion();
    const fotoInput = document.getElementById("fotoInput");
    if (fotoInput) fotoInput.value = "";
    fotoSeleccionada = producto?.foto || null;
    const almacenes = {
        "1": Number(producto?.stockAlmacen1 ?? 0),
        "2": Number(producto?.stockAlmacen2 ?? 0),
        "3": Number(producto?.stockAlmacen3 ?? 0)
    };
    const almacenConMasStock = Object.keys(almacenes).reduce((max, key) => {
        return almacenes[key] >= almacenes[max] ? key : max;
    }, "1");
    document.getElementById("almacenStockSelect").value = almacenConMasStock;
    document.getElementById("stockInicialInput").value = "";
    const tipoMovimientoSelect = document.getElementById("tipoMovimientoSelect");
    if (tipoMovimientoSelect) {
        if (producto) {
            tipoMovimientoSelect.innerHTML = opcionesTipoMovimientoAjuste;
            tipoMovimientoSelect.disabled = true;
            tipoMovimientoSelect.value = "ajuste";
        } else {
            tipoMovimientoSelect.innerHTML = opcionesTipoMovimientoEntrada;
            tipoMovimientoSelect.value = "entrada";
            tipoMovimientoSelect.disabled = true;
        }
    }
    renderDetalleMovimientoOpciones(tipoMovimientoSelect?.value, !producto);
    document.getElementById("almacenOrigenSelect").value = "";
    document.getElementById("almacenDestinoSelect").value = "";
    document.getElementById("stockNuevoInput").value = "";
    document.getElementById("stockActualInput").value = obtenerStockActualSeleccionado(almacenConMasStock);
    toggleTrasladoCampos();
    document.getElementById("productoModalTitle").textContent = producto ? "Editar Producto" : "Crear Producto";
    productoModal.show();
}

function openIngresoStockModal() {
    productoIngresoSeleccionado = null;
    document.getElementById("ingresoStockError").textContent = "";
    const buscador = document.getElementById("busquedaIngresoInput");
    const productoSelect = document.getElementById("productoIngresoSeleccion");
    const codigo = document.getElementById("ingresoCodigo");
    const nombre = document.getElementById("ingresoNombre");
    const categoria = document.getElementById("ingresoCategoria");
    const stockActual = document.getElementById("ingresoStockActual");
    const stockFinal = document.getElementById("ingresoStockFinal");
    const cantidad = document.getElementById("cantidadIngresoInput");
    const detalle = document.getElementById("detalleIngresoInput");
    const detalleSelect = document.getElementById("detalleIngresoSelect");
    const almacenSelect = document.getElementById("almacenIngresoSelect");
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
    if (stockActual) stockActual.value = "";
    if (stockFinal) stockFinal.value = "";
    if (cantidad) {
        cantidad.value = "";
        cantidad.disabled = true;
    }
    if (detalle) detalle.value = "";
    if (detalleSelect) detalleSelect.value = "";
    if (almacenSelect) almacenSelect.value = "1";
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
    const stockActual = document.getElementById("ingresoStockActual");
    const stockFinal = document.getElementById("ingresoStockFinal");
    const cantidad = document.getElementById("cantidadIngresoInput");
    const detalle = document.getElementById("detalleIngresoInput");
    const detalleSelect = document.getElementById("detalleIngresoSelect");
    const almacenSelect = document.getElementById("almacenIngresoSelect");
    const btnIngresar = document.getElementById("btnIngresarStock");
    const hintCantidad = document.getElementById("ingresoCantidadHint");
    const hintDetalle = document.getElementById("ingresoDetalleHint");
    if (buscador) {
        buscador.value = "";
        buscador.readOnly = false;
    }
    if (productoSelect) productoSelect.value = "";
    if (codigo) codigo.value = "";
    if (nombre) nombre.value = "";
    if (categoria) categoria.value = "";
    if (stockActual) stockActual.value = "";
    if (stockFinal) stockFinal.value = "";
    if (cantidad) {
        cantidad.value = "";
        cantidad.disabled = true;
    }
    if (detalle) {
        detalle.value = "";
        detalle.disabled = true;
        detalle.placeholder = "Escribe otro detalle";
    }
    if (detalleSelect) detalleSelect.value = "";
    if (almacenSelect) almacenSelect.value = "1";
    if (btnIngresar) btnIngresar.disabled = true;
    if (hintCantidad) hintCantidad.textContent = "";
    if (hintDetalle) hintDetalle.textContent = "";
    if (keepModalOpen === false) {
        toggleResultadosBusqueda(true);
    }
}

function openTrasladoModal() {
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
    if (origenSelect) origenSelect.value = "1";
    if (destinoSelect) destinoSelect.value = "2";
    if (btnTrasladar) btnTrasladar.disabled = true;
    if (hintCantidad) hintCantidad.textContent = "";
    if (hintDetalle) hintDetalle.textContent = "";
    renderResultadosTraslado("");
    trasladoModal.show();
}

function renderResultadosBusqueda(filtro) {
    clearTimeout(ocultarResultadosTimeout);
    const contenedor = document.getElementById("busquedaIngresoResultados");
    const input = document.getElementById("busquedaIngresoInput");
    if (!contenedor) return;
    const texto = (filtro || "").toLowerCase().trim();
    const lista = productos.filter(p => {
        const nombre = (p.nombre || "").toLowerCase();
        const codigo = (p.codigoInventario || p.codInventario || "").toLowerCase();
        return !texto || nombre.includes(texto) || codigo.includes(texto);
    }).slice(0, 20);
    if (!lista.length) {
        contenedor.innerHTML = '<div class="list-group-item text-muted small">Sin resultados</div>';
    } else {
        contenedor.innerHTML = lista.map(p => `
            <button type="button" class="list-group-item list-group-item-action" data-id="${p.id}">
                <div class="fw-semibold">${esc(p.nombre || "")}</div>
                <div class="small text-muted">${esc(p.codigoInventario || p.codInventario || "-")} · ${esc(p.categoriaNombre || "Sin categoría")}</div>
            </button>
        `).join("");
    }
    toggleResultadosBusqueda(false);
    if (input) {
        input.setAttribute("aria-expanded", "true");
    }
}

function toggleResultadosBusqueda(ocultar) {
    const contenedor = document.getElementById("busquedaIngresoResultados");
    if (!contenedor) return;
    contenedor.classList.toggle("d-none", !!ocultar);
}

function seleccionarProductoIngreso(id) {
    const inputBusqueda = document.getElementById("busquedaIngresoInput");
    clearTimeout(ocultarResultadosTimeout);
    const seleccionado = productos.find(p => p.id === id);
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
    const stockActual = document.getElementById("ingresoStockActual");
    const almacenSelect = document.getElementById("almacenIngresoSelect");
    if (!stockActual || !almacenSelect || !productoIngresoSeleccionado) return;
    const almacen = almacenSelect.value || "1";
    const stock = obtenerStockPorAlmacen(productoIngresoSeleccionado, almacen);
    stockActual.value = fmt(stock);
    actualizarResumenIngreso();
    actualizarValidacionIngreso();
}

function actualizarResumenIngreso() {
    const stockFinal = document.getElementById("ingresoStockFinal");
    const almacenSelect = document.getElementById("almacenIngresoSelect");
    const cantidadInput = document.getElementById("cantidadIngresoInput");
    if (!stockFinal || !almacenSelect) return;
    if (!productoIngresoSeleccionado) {
        stockFinal.value = "";
        return;
    }
    const almacen = almacenSelect.value || "1";
    const stockActual = obtenerStockPorAlmacen(productoIngresoSeleccionado, almacen);
    const cantidadRaw = cantidadInput?.value ?? "";
    if (!cantidadRaw) {
        stockFinal.value = "";
        return;
    }
    const cantidad = parseEntero(cantidadRaw, false);
    if (cantidad == null) {
        stockFinal.value = "";
        return;
    }
    stockFinal.value = fmt(Number(stockActual || 0) + cantidad);
}

function actualizarValidacionIngreso() {
    actualizarResumenIngreso();
    const btnIngresar = document.getElementById("btnIngresarStock");
    const hintCantidad = document.getElementById("ingresoCantidadHint");
    const hintDetalle = document.getElementById("ingresoDetalleHint");
    const cantidadInput = document.getElementById("cantidadIngresoInput");
    const detalleSelect = document.getElementById("detalleIngresoSelect");
    const detalleInput = document.getElementById("detalleIngresoInput");
    let mensajeCantidad = "";
    let mensajeDetalle = "";
    let disabled = false;

    if (!productoIngresoSeleccionado) {
        disabled = true;
    } else {
        const cantidadRaw = cantidadInput?.value ?? "";
        const cantidad = parseEntero(cantidadRaw, false);
        if (!cantidadRaw) {
            disabled = true;
        } else if (cantidad == null || cantidad <= 0) {
            mensajeCantidad = "Ingresa una cantidad válida.";
            disabled = true;
        }
        const detalle = obtenerDetalleConOpcional(detalleSelect, detalleInput);
        if (!detalle) {
            mensajeDetalle = "Selecciona detalle.";
            disabled = true;
        }
    }

    if (hintCantidad) hintCantidad.textContent = mensajeCantidad;
    if (hintDetalle) hintDetalle.textContent = mensajeDetalle;
    if (btnIngresar) btnIngresar.disabled = disabled;
}

function renderResultadosTraslado(filtro) {
    clearTimeout(ocultarResultadosTrasladoTimeout);
    const contenedor = document.getElementById("busquedaTrasladoResultados");
    const input = document.getElementById("busquedaTrasladoInput");
    if (!contenedor) return;
    const texto = (filtro || "").toLowerCase().trim();
    const lista = productos.filter(p => {
        const nombre = (p.nombre || "").toLowerCase();
        const codigo = (p.codigoInventario || p.codInventario || "").toLowerCase();
        return !texto || nombre.includes(texto) || codigo.includes(texto);
    }).slice(0, 20);
    if (!lista.length) {
        contenedor.innerHTML = '<div class="list-group-item text-muted small">Sin resultados</div>';
    } else {
        contenedor.innerHTML = lista.map(p => `
            <button type="button" class="list-group-item list-group-item-action" data-id="${p.id}">
                <div class="fw-semibold">${esc(p.nombre || "")}</div>
                <div class="small text-muted">${esc(p.codigoInventario || p.codInventario || "-")} · ${esc(p.categoriaNombre || "Sin categoría")}</div>
            </button>
        `).join("");
    }
    toggleResultadosTraslado(false);
    if (input) {
        input.setAttribute("aria-expanded", "true");
    }
}

function toggleResultadosTraslado(ocultar) {
    const contenedor = document.getElementById("busquedaTrasladoResultados");
    if (!contenedor) return;
    contenedor.classList.toggle("d-none", !!ocultar);
}

function seleccionarProductoTraslado(id) {
    const inputBusqueda = document.getElementById("busquedaTrasladoInput");
    clearTimeout(ocultarResultadosTrasladoTimeout);
    const seleccionado = productos.find(p => p.id === id);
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

    const prodId = productoTrasladoSeleccionado.id;
    const detalleSalida = `Traslado de almacén ${origen} a ${destino} - ${detalleMovimiento}`;
    const detalleEntrada = `Recepción traslado desde almacén ${origen} - ${detalleMovimiento}`;

    registrarMovimientoStock({
        productoId: prodId,
        almacenId: Number(origen),
        cantidad,
        tipoMovimientoId: MOVIMIENTO_IDS.traslado,
        motivo: detalleMovimiento,
        detalle: detalleSalida,
        salida: true
    }).then(() => registrarMovimientoStock({
        productoId: prodId,
        almacenId: Number(destino),
        cantidad,
        tipoMovimientoId: MOVIMIENTO_IDS.traslado,
        motivo: detalleMovimiento,
        detalle: detalleEntrada,
        salida: false
    }))
        .then(() => {
            trasladoModal.hide();
            cargarProductos();
            notificarSuccess("Traslado registrado con éxito.");
        })
        .catch(() => {
            mostrarError("Error al trasladar stock", error);
        });
}

function ingresarStock() {
    const error = document.getElementById("ingresoStockError");
    mostrarError("", error);
    if (!productoIngresoSeleccionado) {
        mostrarError("Selecciona un producto", error);
        return;
    }
    const almacenSelect = document.getElementById("almacenIngresoSelect");
    const cantidadInput = document.getElementById("cantidadIngresoInput");
    const detalleInput = document.getElementById("detalleIngresoInput");
    const detalleSelect = document.getElementById("detalleIngresoSelect");
    const proveedorSelect = document.getElementById("ingresoProveedorSelect");
    const cantidad = parseEntero(cantidadInput?.value, false);
    const almacen = almacenSelect?.value || "1";
    if (cantidad == null || cantidad <= 0) {
        mostrarError("Ingresa una cantidad válida", error);
        return;
    }
    const detalleMovimiento = obtenerDetalleConOpcional(detalleSelect, detalleInput);
    if (!detalleMovimiento) {
        mostrarError("Selecciona o escribe un detalle", error);
        return;
    }
    const proveedorId = proveedorSelect?.value ? Number(proveedorSelect.value) : null;
    ultimoProveedorSeleccionado = proveedorSelect?.value || "";
    const costoInput = document.getElementById("ingresoCostoUnitario");
    const costo = Number(costoInput?.value);
    registrarMovimientoStock({
        productoId: productoIngresoSeleccionado.id,
        almacenId: Number(almacen),
        cantidad,
        tipoMovimientoId: MOVIMIENTO_IDS.entrada,
        motivo: detalleMovimiento,
        detalle: `Ingreso al almacén ${almacen} - ${detalleMovimiento}`,
        proveedorId: proveedorId || undefined,
        costoUnitario: Number.isFinite(costo) ? costo : undefined
    })
        .then(() => {
            ingresoStockModal.hide();
            cargarProductos();
        })
        .catch(() => {
            mostrarError("Error al ingresar stock", error);
        });
}

function editarProducto(id) {
    const p = productos.find(x => x.id === id);
    if (!p) return;
    openProductoModal(p);
}

function guardarProducto() {
    const error = document.getElementById("productoModalError");
    mostrarError("", error);
    const btnGuardar = document.querySelector("#productoModal .btn-warning");
    btnGuardar.disabled = true;
    btnGuardar.innerHTML = '<span class="spinner-border spinner-border-sm me-1"></span>Guardando...';

    const almacenSeleccionado = document.getElementById("almacenStockSelect").value;
    const stockInicialVal = document.getElementById("stockInicialInput").value;
    const stockInicial = parseEntero(stockInicialVal, true);
    const tipoMovimiento = document.getElementById("tipoMovimientoSelect").value;
    const esTraslado = tipoMovimiento === "traslado";
    const esAjuste = tipoMovimiento === "ajuste";
    const almacenOrigen = document.getElementById("almacenOrigenSelect").value;
    const almacenDestino = document.getElementById("almacenDestinoSelect").value;
    const stockNuevoValor = document.getElementById("stockNuevoInput").value;
    const stockNuevoIngresado = esAjuste && stockNuevoValor !== "";
    const stockActualSeleccionado = obtenerStockActualSeleccionado(almacenSeleccionado);
    const stockAjustado = esAjuste
        ? (stockNuevoIngresado ? parseEntero(stockNuevoValor, true) : stockActualSeleccionado)
        : null;
    const stockAlmacen1Actual = Number(productoActual?.stockAlmacen1 ?? 0);
    const stockAlmacen2Actual = Number(productoActual?.stockAlmacen2 ?? 0);
    const stockAlmacen3Actual = Number(productoActual?.stockAlmacen3 ?? 0);
    const detalleProducto = document.getElementById("detalleInput").value.trim();
    const detalleMovimientoSelect = document.getElementById("detalleMovimientoSelect");
    const detalleMovimientoInput = document.getElementById("detalleMovimientoInput");
    const proveedorSelect = document.getElementById("productoProveedorSelect");
    const proveedorIdProducto = proveedorSelect?.value ? Number(proveedorSelect.value) : null;
    if (proveedorSelect?.value) {
        ultimoProveedorSeleccionado = proveedorSelect.value;
    }
    const costoUnitarioProducto = Number(document.getElementById("precioCompraInput")?.value);
    const detalleMovimiento = obtenerDetalleConOpcional(detalleMovimientoSelect, detalleMovimientoInput);
    const esNuevo = !document.getElementById("productoId").value;

    const payload = {
        codigoInventario: document.getElementById("codigoInput").value.trim(),
        nombre: document.getElementById("nombreInput").value.trim(),
        detalle: document.getElementById("detalleInput").value.trim(),
        categoriaId: document.getElementById("categoriaInput").value,
        precioUnitario: Number(document.getElementById("precioUnitarioInput").value),
        precioCompra: Number(document.getElementById("precioCompraInput").value) || 0,
        precioMayor: Number(document.getElementById("precioMayorInput").value) || 0,
        precioPreferencial: Number(document.getElementById("precioPreferencialInput").value) || 0,
        precioOferta: Number(document.getElementById("precioOfertaInput").value) || 0,
        stockAlmacen1: esTraslado ? 0 : stockAlmacen1Actual,
        stockAlmacen2: esTraslado ? 0 : stockAlmacen2Actual,
        stockAlmacen3: esTraslado ? 0 : stockAlmacen3Actual,
        foto: ""
    };

    if (!payload.codigoInventario || !payload.nombre || !payload.categoriaId || payload.precioUnitario == null || isNaN(payload.precioUnitario)) {
        mostrarError("Completa los campos obligatorios", error);
        resetBtn();
        return;
    }
    if (!detalleProducto) {
        mostrarError("Ingresa el detalle del producto", error);
        resetBtn();
        return;
    }
    if (!detalleMovimiento) {
        mostrarError("Selecciona o escribe el detalle del movimiento", error);
        resetBtn();
        return;
    }
    if (!detalleProducto) {
        mostrarError("Ingresa el detalle del producto", error);
        resetBtn();
        return;
    }
    if (!esTraslado && !esAjuste && stockInicialVal !== "" && stockInicial == null) {
        mostrarError("El stock inicial debe ser un número entero", error);
        resetBtn();
        return;
    }
    if (esAjuste) {
        if (stockNuevoIngresado && (stockAjustado == null || stockAjustado < 0)) {
            mostrarError("Ingresa el stock ajustado", error);
            resetBtn();
            return;
        }
        payload.stockAlmacen1 = stockAlmacen1Actual;
        payload.stockAlmacen2 = stockAlmacen2Actual;
        payload.stockAlmacen3 = stockAlmacen3Actual;
    } else if (!esTraslado) {
        payload.stockAlmacen1 = almacenSeleccionado === "1" ? (esNuevo ? 0 : stockAlmacen1Actual) : stockAlmacen1Actual;
        payload.stockAlmacen2 = almacenSeleccionado === "2" ? (esNuevo ? 0 : stockAlmacen2Actual) : stockAlmacen2Actual;
        payload.stockAlmacen3 = almacenSeleccionado === "3" ? (esNuevo ? 0 : stockAlmacen3Actual) : stockAlmacen3Actual;
    }
    if (esTraslado) {
        if (!almacenOrigen || !almacenDestino || almacenOrigen === almacenDestino) {
            mostrarError("Selecciona origen y destino distintos para traslado", error);
            resetBtn();
            return;
        }
    }
    if (esAjuste && stockNuevoIngresado && stockAjustado === stockActualSeleccionado) {
        mostrarError("El stock ajustado debe ser distinto al stock inicial", error);
        resetBtn();
        return;
    }

    const id = document.getElementById("productoId").value;
    const method = id ? "put" : "post";
    const endpoint = id ? `/api/productos/${id}` : "/api/productos";

    uploadFotoSeleccionada()
        .then((fotoUrl) => {
            payload.foto = fotoUrl || fotoSeleccionada || productoActual?.foto || "";
            return http[method](endpoint, payload);
        })
        .then((res) => {
            const productoResp = res?.data || {};
            const prodId = productoResp.id || id;
            const movimientos = [];

            if (esNuevo && !esTraslado && !esAjuste && stockInicial) {
                movimientos.push(registrarMovimientoStock({
                    productoId: prodId,
                    almacenId: Number(almacenSeleccionado || "1"),
                    cantidad: stockInicial,
                    tipoMovimientoId: MOVIMIENTO_IDS.entrada,
                    motivo: detalleMovimiento,
                    detalle: `Ingreso inicial almacén ${almacenSeleccionado || "1"} - ${detalleMovimiento}`,
                    proveedorId: proveedorIdProducto || undefined,
                    costoUnitario: Number.isFinite(costoUnitarioProducto) ? costoUnitarioProducto : undefined,
                    salida: false
                }));
            }

            if (!esNuevo && esAjuste && stockNuevoIngresado && stockAjustado != null && stockActualSeleccionado != null) {
                const delta = stockAjustado - stockActualSeleccionado;
                if (delta !== 0) {
                    movimientos.push(registrarMovimientoStock({
                        productoId: prodId,
                        almacenId: Number(almacenSeleccionado || "1"),
                        cantidad: Math.abs(delta),
                        tipoMovimientoId: MOVIMIENTO_IDS.ajuste,
                        motivo: detalleMovimiento,
                        detalle: `Ajuste almacén ${almacenSeleccionado || "1"} - ${detalleMovimiento}`,
                        salida: delta < 0
                    }));
                }
            }

            return (movimientos.length ? Promise.all(movimientos) : Promise.resolve()).then(() => {
                activarCooldownTablaVer();
                productoModal.hide();
                resetFotoSeleccion();
                cargarProductos();
            });
        })
        .catch((err) => {
            const msg = err?.__uploadError
                ? err.message
                : err?.response?.data?.message || "Error al guardar el producto";
            mostrarError(msg, error);
        })
        .finally(resetBtn);

    function resetBtn() {
        btnGuardar.disabled = false;
        btnGuardar.innerHTML = '<i class="bi bi-arrow-repeat"></i> GUARDAR';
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
    if (grupoAlmacenInicial) grupoAlmacenInicial.classList.toggle("d-none", esTraslado);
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

function obtenerStockPorAlmacen(producto, almacenSeleccionado) {
    if (almacenSeleccionado === "2") {
        return Number(producto?.stockAlmacen2 ?? 0);
    }
    if (almacenSeleccionado === "3") {
        return Number(producto?.stockAlmacen3 ?? 0);
    }
    return Number(producto?.stockAlmacen1 ?? 0);
}

function obtenerStockActualSeleccionado(almacenSeleccionado) {
    return obtenerStockPorAlmacen(productoActual, almacenSeleccionado);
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
    const opciones = source[tipoMovimiento] || [];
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
            return cargarCategorias();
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
    const activar = normalize(estadoActual) === "inactivo";
    const msg = activar ? "¿Activar este producto?" : "¿Inactivar este producto?";
    mostrarConfirmacionEstado(msg, () => {
        http.post(`/api/productos/${id}/toggle-estado`)
            .then(() => cargarProductos())
            .catch(() => alert("Error al actualizar estado"));
    });
}

function renderError(msg) {
    const tbody = document.getElementById("productosBody");
    if (tbody) {
        tbody.innerHTML = `<tr><td colspan="13" class="text-center text-danger">${msg || "Error al cargar"}</td></tr>`;
    }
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
        let d;
        if (Array.isArray(date)) {
            d = new Date(date[0], (date[1] || 1) - 1, date[2] || 1, date[3] || 0, date[4] || 0, date[5] || 0);
        } else {
            d = new Date(date);
        }
        return isNaN(d.getTime()) ? "-" : d.toLocaleString("es-PE", { timeZone: "America/Lima" });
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

function handleFotoSeleccion(e) {
    const file = e.target?.files?.[0];
    resetFotoSeleccion();
    if (!file) {
        fotoSeleccionada = productoActual?.foto || null;
        return;
    }
    fotoSeleccionadaFile = file;
    fotoPreviewUrl = URL.createObjectURL(file);
}

function verFoto() {
    if (modalEsEdicion) {
        const urlEdicion = productoActual?.foto || fotoSeleccionada || fotoPreviewUrl;
        if (!urlEdicion) return notificar("No hay foto para mostrar");
        return mostrarFotoEnModal(urlEdicion);
    }
    const urlCreacion = fotoPreviewUrl;
    if (!urlCreacion) return notificar("Selecciona una imagen para previsualizar");
    mostrarFotoEnModal(urlCreacion);
}

function uploadFotoSeleccionada() {
    if (!fotoSeleccionadaFile) {
        return Promise.resolve(fotoSeleccionada || productoActual?.foto || "");
    }
    const formData = new FormData();
    formData.append("file", fotoSeleccionadaFile);
    if (UPLOAD_FOLDER) formData.append("folder", UPLOAD_FOLDER);

    return fetch(UPLOAD_ENDPOINT, {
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
            const url = data.url;
            if (!url) throw { __uploadError: true, message: "El servicio de subida no devolvió la URL de la imagen." };
            fotoSeleccionada = url;
            fotoSeleccionadaFile = null;
            limpiarPreviewFoto();
            return url;
        })
        .catch((err) => {
            if (err?.__uploadError) throw err;
            throw { __uploadError: true, message: "Error al subir la foto." };
        });
}

function verFotoDesdeTabla(url) {
    const ahora = Date.now();
    if (ahora < verTablaCooldownUntil) {
        const restante = Math.ceil((verTablaCooldownUntil - ahora) / 1000);
        return notificar(`Espera ${restante}s para ver la imagen.`);
    }
    if (!url) return notificar("No hay foto para mostrar");
    mostrarFotoEnModal(url);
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
                  <div class="modal-body d-flex justify-content-center align-items-center">
                    <img id="fotoModalImg" src="" alt="Foto" style="max-width:100%; max-height:70vh;" class="shadow-sm rounded">
                  </div>
                </div>
              </div>
            </div>`;
        document.body.insertAdjacentHTML("beforeend", modalHtml);
        modalEl = document.getElementById("fotoModal");
    }
    const imgEl = document.getElementById("fotoModalImg");
    if (imgEl) imgEl.src = url;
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
                        <th>Código</th><th>Producto</th><th>Detalle</th><th>P. Unit</th><th>P. Compra</th><th>P. Mayor</th><th>P. Preferencial</th><th>P. Oferta</th><th>Almacén 1</th><th>Almacén 2</th><th>Almacén 3</th><th>Total</th>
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
    const headers = ["Código","Producto","Detalle","P. Unit","P. Compra","P. Mayor","P. Preferencial","P. Oferta","Almacén 1","Almacén 2","Almacén 3","Total"];
    const filas = data.map(p => [
        p.codigoInventario || p.codInventario || "",
        p.nombre || "",
        p.detalle || "",
        fmtPrecio(p.precioUnitario),
        fmtPrecio(p.precioCompra),
        fmtPrecio(p.precioMayor),
        fmtPrecio(p.precioPreferencial),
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
        return;
    }
    if (verFotoToastTimer) {
        clearTimeout(verFotoToastTimer);
        verFotoToastTimer = null;
    }
    let toast = document.getElementById("toast-ver-foto");
    if (!toast) {
        toast = document.createElement("div");
        toast.id = "toast-ver-foto";
        toast.style.position = "fixed";
        toast.style.bottom = "20px";
        toast.style.right = "20px";
        toast.style.zIndex = "3000";
        toast.style.padding = "10px 14px";
        toast.style.borderRadius = "6px";
        toast.style.background = "#28a745";
        toast.style.color = "#fff";
        toast.style.boxShadow = "0 2px 8px rgba(0,0,0,0.2)";
        toast.style.fontSize = "14px";
        document.body.appendChild(toast);
    }
    toast.textContent = msg;
    toast.style.opacity = "1";
    verFotoToastTimer = setTimeout(() => {
        toast.style.opacity = "0";
    }, 4000);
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

function registrarMovimientoStock({ productoId, almacenId, cantidad, tipoMovimientoId, motivo, detalle, salida }) {
    const payload = {
        productoId,
        almacenId,
        tipoMovimientoId,
        cantidad,
        motivo,
        detalle,
        salida,
    };
    return http.post("/api/movimientos", payload);
}

function mostrarError(msg, errorEl) {
    if (errorEl) errorEl.textContent = msg || "";
    if (msg && errorModal && errorModalMessage) {
        errorModalMessage.textContent = msg;
        errorModal.show();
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
        renderTabla();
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
    renderTabla();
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
