let modalNotaPedido;
let modalProductos;
let modalCantidad;
let modalTraslado;
let clienteSeleccionado = null;
let notaActualId = null;
let carrito = [];
let productosCache = new Map();
let productoSeleccionado = null;
let productoTraslado = null;
let almacenesActivos = [];
let clienteSearchTimer = null;
let productoSearchTimer = null;
let clienteResultadosHideTimer = null;
let direccionEditable = false;
let clientesCache = [];
let clientesCachePromise = null;
const MAX_CLIENTE_RESULTADOS = 12;

document.addEventListener("DOMContentLoaded", async () => {
    if (window.httpReady) {
        await window.httpReady;
    }
    modalNotaPedido = bootstrap.Modal.getOrCreateInstance(document.getElementById("modalNotaPedido"));
    const modalProductosEl = document.getElementById("modalProductos");
    modalProductos = modalProductosEl ? bootstrap.Modal.getOrCreateInstance(modalProductosEl, { backdrop: "static", keyboard: false }) : null;
    modalCantidad = bootstrap.Modal.getOrCreateInstance(document.getElementById("modalCantidadPrecio"));
    modalTraslado = bootstrap.Modal.getOrCreateInstance(document.getElementById("modalTraslado"));

    document.getElementById("modalNotaPedido")?.addEventListener("show.bs.modal", inicializarModalNota);
    document.getElementById("npClienteBusqueda")?.addEventListener("input", programarBusquedaCliente);
    document.getElementById("npClienteBusqueda")?.addEventListener("focus", () => {
        toggleResultadosClientes(false);
        programarBusquedaCliente();
    });
    document.getElementById("npClienteBusqueda")?.addEventListener("blur", () => {
        clienteResultadosHideTimer = setTimeout(() => toggleResultadosClientes(true), 150);
    });
    document.getElementById("btnNuevo")?.addEventListener("click", (ev) => {
        ev.preventDefault();
        openModalNotaPedido();
    });
    document.getElementById("btnAbrirPanelProductos")?.addEventListener("click", abrirPanelProductos);
    document.getElementById("btnBuscarProducto")?.addEventListener("click", buscarProductos);
    document.getElementById("btnRefrescarProductos")?.addEventListener("click", buscarProductos);
    const busquedaProductoInput = document.getElementById("busquedaProducto");
    busquedaProductoInput?.addEventListener("input", () => {
        if (productoSearchTimer) clearTimeout(productoSearchTimer);
        productoSearchTimer = setTimeout(() => buscarProductos(), 300);
    });
    busquedaProductoInput?.addEventListener("keydown", (ev) => {
        if (ev.key === "Enter") {
            ev.preventDefault();
        }
    });
    document.getElementById("btnConfirmarCantidad")?.addEventListener("click", confirmarCantidadSeleccionada);
    document.getElementById("btnConfirmarTraslado")?.addEventListener("click", confirmarTraslado);
    document.getElementById("trasladoCantidad")?.addEventListener("input", actualizarPreviewTraslado);
    document.getElementById("trasladoOrigen")?.addEventListener("change", () => {
        ajustarAlmacenesTraslado("origen");
        actualizarPreviewTraslado();
    });
    document.getElementById("trasladoDestino")?.addEventListener("change", () => {
        ajustarAlmacenesTraslado("destino");
        actualizarPreviewTraslado();
    });
    document.getElementById("btnGuardarNota")?.addEventListener("click", confirmarGuardado);
    document.getElementById("btnAprobarNota")?.addEventListener("click", () => guardarNota(true));
    document.getElementById("btnCotizacion")?.addEventListener("click", stubCotizacion);
    document.getElementById("btnEditarDireccion")?.addEventListener("click", toggleEdicionDireccion);

    modalProductosEl?.addEventListener("shown.bs.modal", () => {
        ajustarBackdropCatalogo();
        buscarProductos();
    });
    document.getElementById("modalCantidadPrecio")?.addEventListener("shown.bs.modal", () => ajustarBackdrop("modal-cantidad-backdrop"));
    document.getElementById("modalTraslado")?.addEventListener("shown.bs.modal", () => ajustarBackdrop("modal-traslado-backdrop"));

    await cargarClientesCache();
});

function toggleEdicionDireccion(event) {
    event?.preventDefault();
    setDireccionEditable(!direccionEditable);
}

function setDireccionEditable(editable) {
    direccionEditable = editable;
    const input = document.getElementById("npDireccion");
    const btn = document.getElementById("btnEditarDireccion");
    if (!input || !btn) return;
    if (editable) {
        input.removeAttribute("readonly");
        input.classList.remove("bg-light", "text-muted");
        btn.textContent = "Bloquear";
        input.focus();
    } else {
        input.setAttribute("readonly", "readonly");
        input.classList.add("bg-light", "text-muted");
        btn.textContent = "Editar";
    }
}

async function inicializarModalNota() {
    notaActualId = null;
    clienteSeleccionado = null;
    carrito = [];
    productosCache.clear();
    productoSeleccionado = null;
    productoTraslado = null;
    limpiarCliente();
    renderCarrito();
    setFechaHoy();
    setDireccionEditable(false);
    await cargarSiguienteNumero();
    if (!almacenesActivos.length) {
        await cargarAlmacenesActivos();
    }
}

function setFechaHoy() {
    const hoy = new Date();
    const fecha = hoy.toISOString().substring(0, 10);
    const inputFecha = document.getElementById("npFecha");
    if (inputFecha) inputFecha.value = fecha;
}

function programarBusquedaCliente() {
    const termino = document.getElementById("npClienteBusqueda").value || "";
    const resultados = document.getElementById("npClienteResultados");
    if (clienteSearchTimer) {
        clearTimeout(clienteSearchTimer);
    }
    if (!termino) {
        limpiarSeleccionCliente();
        if (resultados) resultados.innerHTML = "";
        return;
    }
    if (!termino || termino.length < 2) {
        if (resultados) resultados.innerHTML = "";
        return;
    }
    if (resultados) {
        resultados.innerHTML = '<div class="list-group-item text-muted">Buscando...</div>';
    }
    clienteSearchTimer = setTimeout(() => buscarClientes(), 300);
}

function toggleResultadosClientes(ocultar) {
    const cont = document.getElementById("npClienteResultados");
    if (!cont) return;
    cont.classList.toggle("d-none", !!ocultar);
}

function openModalNotaPedido() {
    if (!modalNotaPedido) {
        console.error("Modal de nota de pedido no disponible");
        return;
    }
    modalNotaPedido.show();
}

async function cargarSiguienteNumero() {
    const defaults = { serie: "C001", numero: "Pendiente" };
    document.getElementById("npSerie").value = defaults.serie;
    document.getElementById("npNumero").value = defaults.numero;
}

async function cargarAlmacenesActivos() {
    try {
        const resp = await window.http.get("/api/almacenes/activos");
        almacenesActivos = Array.isArray(resp.data) ? resp.data : [];
    } catch (e) {
        console.error("No se pudo cargar almacenes activos", e);
        almacenesActivos = [];
    }
}

async function buscarClientes() {
    const termino = document.getElementById("npClienteBusqueda").value || "";
    const resultados = document.getElementById("npClienteResultados");
    if (resultados) {
        resultados.innerHTML = '<div class="list-group-item text-muted">Buscando...</div>';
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
    const cont = document.getElementById("npClienteResultados");
    if (!cont) return;
    if (!lista.length) {
        cont.innerHTML = '<div class="list-group-item text-muted">Sin resultados</div>';
        toggleResultadosClientes(false);
        return;
    }
    cont.innerHTML = lista.map(c => {
        const nombre = resolverNombreCliente(c);
        const doc = c.ruc || c.numeroDocumento || "";
        return `<button type="button" class="list-group-item list-group-item-action" data-id="${escAttr(c.id)}" data-nombre="${escAttr(nombre)}" data-doc="${escAttr(doc)}" data-dir="${escAttr(c.direccion || "")}">${esc(nombre)} <span class="text-muted">(${esc(doc)})</span></button>`;
    }).join("");
    cont.querySelectorAll("button").forEach(btn => btn.addEventListener("mousedown", (ev) => {
        ev.preventDefault();
        seleccionarCliente(btn);
    }));
    toggleResultadosClientes(false);
}

function seleccionarCliente(btn) {
    const id = btn.getAttribute("data-id");
    clienteSeleccionado = {
        id: parseInt(id, 10),
        nombre: btn.getAttribute("data-nombre") || "",
        doc: btn.getAttribute("data-doc") || "",
        direccion: btn.getAttribute("data-dir") || ""
    };
    document.getElementById("npClienteNombre").value = clienteSeleccionado.nombre;
    document.getElementById("npClienteDoc").value = clienteSeleccionado.doc;
    const direccionInput = document.getElementById("npDireccion");
    if (direccionInput && !direccionInput.value) {
        direccionInput.value = clienteSeleccionado.direccion;
    }
    const cont = document.getElementById("npClienteResultados");
    if (cont) {
        cont.innerHTML = "";
        toggleResultadosClientes(true);
    }
}

function limpiarSeleccionCliente() {
    clienteSeleccionado = null;
    const docInput = document.getElementById("npClienteDoc");
    const nombreInput = document.getElementById("npClienteNombre");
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

function limpiarCliente() {
    document.getElementById("npClienteBusqueda").value = "";
    document.getElementById("npClienteDoc").value = "";
    document.getElementById("npClienteNombre").value = "";
    document.getElementById("npClienteResultados").innerHTML = "";
    document.getElementById("npDireccion").value = "";
}

function abrirPanelProductos() {
    if (!modalProductos) {
        console.error("Modal de productos no disponible");
        return;
    }
    modalProductos.show();
}

function ajustarBackdropCatalogo() {
    ajustarBackdrop("modal-catalogo-backdrop");
}

function ajustarBackdrop(clase) {
    const backdrops = document.querySelectorAll(".modal-backdrop");
    if (!backdrops.length) return;
    const ultimo = backdrops[backdrops.length - 1];
    ultimo.classList.add(clase);
}

async function buscarProductos() {
    const query = document.getElementById("busquedaProducto").value || "";
    if (!almacenesActivos.length) {
        await cargarAlmacenesActivos();
    }
    const tbody = document.querySelector("#tablaProductos tbody");
    const theadRow = document.getElementById("tablaProductosHead");
    const totalCols = 7 + almacenesActivos.length; // incluye Acciones
    if (theadRow) {
        const stockHeaders = almacenesActivos.map(a => `<th class="text-center">${esc(a.nombre || ("Alm " + a.id))}</th>`).join("");
        theadRow.innerHTML = `<th>SKU</th><th>Nombre</th><th class="text-center">P. Unitario</th><th class="text-center">P. Mayor</th><th class="text-center">P. Preferencial</th><th class="text-center">P. Oferta</th>${stockHeaders}<th class="text-center" style="min-width:140px;">Acciones</th>`;
    }
    if (tbody) {
        tbody.innerHTML = `<tr><td colspan="${totalCols}" class="text-center text-muted py-3">Buscando...</td></tr>`;
    }
    try {
        const resp = await window.http.get("/api/catalogo/productos", { params: { query } });
        const lista = Array.isArray(resp.data) ? resp.data : [];
        renderProductos(lista);
    } catch (e) {
        console.error("Error buscando productos", e);
        if (tbody) {
            tbody.innerHTML = `<tr><td colspan="${totalCols}" class="text-center text-danger py-3">No se pudieron cargar productos</td></tr>`;
        }
    }
}

function renderProductos(lista) {
    const tbody = document.querySelector("#tablaProductos tbody");
    productosCache.clear();
    const totalCols = 7 + almacenesActivos.length;
    if (!tbody) return;
    if (!lista.length) {
        tbody.innerHTML = `<tr><td colspan="${totalCols}" class="text-center text-muted py-3">Sin resultados</td></tr>`;
        return;
    }
    const rowsHtml = lista.map(p => {
        productosCache.set(p.id, p);
        const stockPorAlmacen = (p.stockPorAlmacen || []).reduce((acc, s) => {
            acc[s.almacenId] = s.stock;
            return acc;
        }, {});
        const stockCols = almacenesActivos.map(a => `<td class="text-center">${stockPorAlmacen[a.id] ?? 0}</td>`).join("");
        const prefVal = p.precioPreferencial != null ? p.precioPreferencial : "";
        const ofertaBase = p.precioOferta != null ? p.precioOferta : prefVal;
        const rowHtml = `
            <tr data-id="${p.id}">
                <td>${esc(p.codigoInventario || "")}</td>
                <td>${esc(p.nombre || "")}</td>
                <td class="text-center">${renderPrecioBtn(p, p.precioUnitario)}</td>
                <td class="text-center">${renderPrecioBtn(p, p.precioMayor)}</td>
                <td class="text-center">
                    <div class="input-group input-group-sm">
                        <input type="number" class="form-control form-control-sm input-pref" value="${prefVal || ""}" placeholder="Pref.">
                        <button class="btn btn-success btn-sm btn-preferencial" ${prefVal === "" ? "disabled" : ""}>Usar</button>
                    </div>
                </td>
                <td class="text-center">
                    ${renderOfertaInput(ofertaBase)}
                </td>
                ${stockCols}
                <td class="text-center td-acciones" style="min-width: 140px; white-space: nowrap;">
                  <button type="button"
                          class="btn btn-sm btn-outline-secondary btn-trasladar w-100"
                          data-producto-id="${p.id}"
                          data-sku="${esc(p.codigoInventario || "")}"
                          data-nombre="${esc(p.nombre || "")}"
                          data-stocks='${JSON.stringify(p.stockPorAlmacen || [])}'
                          onclick="abrirModalTrasladoDesdeFila(this)">
                    Trasladar
                  </button>
                </td>
            </tr>
        `;
        console.log("ROW HTML (catalogo):", rowHtml);
        return rowHtml;
    }).join("");
    tbody.innerHTML = rowsHtml;
    tbody.querySelectorAll("tr").forEach(tr => {
        console.log("TD count (catalogo):", tr.querySelectorAll("td").length);
    });

    tbody.querySelectorAll(".btn-precio").forEach(btn => {
        btn.addEventListener("click", () => seleccionarPrecio(btn));
    });
    tbody.querySelectorAll(".btn-preferencial").forEach(btn => {
        btn.addEventListener("click", () => seleccionarPreferencial(btn));
    });
    tbody.querySelectorAll(".btn-oferta").forEach(btn => {
        btn.addEventListener("click", () => seleccionarOferta(btn));
    });
    tbody.querySelectorAll(".input-pref").forEach(input => {
        input.addEventListener("input", (ev) => {
            const row = ev.target.closest("tr");
            updatePreferencialButtonState(row);
            syncOfertaWithPreferencial(row);
        });
    });
    tbody.querySelectorAll(".input-oferta").forEach(input => {
        input.addEventListener("input", (ev) => {
            const row = ev.target.closest("tr");
            ev.target.dataset.editado = "true";
            updateOfertaButtonState(row);
        });
    });
    tbody.querySelectorAll(".btn-trasladar").forEach(btn => {
        btn.addEventListener("click", () => abrirModalTrasladoDesdeFila(btn));
    });
    // estado inicial de botones
    tbody.querySelectorAll("tr").forEach(row => {
        updatePreferencialButtonState(row);
        updateOfertaButtonState(row);
    });
}

// expone función para onclick inline en catálogo
window.abrirModalTrasladoDesdeFila = function (btn) {
    const productoId = Number(btn?.dataset?.productoId);
    const nombre = btn?.dataset?.nombre || "";
    let stocks = [];
    try {
        stocks = JSON.parse(btn?.dataset?.stocks || "[]") || [];
    } catch (e) {
        stocks = [];
    }
    if (!stocks.length && almacenesActivos.length) {
        const tds = Array.from(btn.closest("tr")?.querySelectorAll("td") || []);
        const stockCells = tds.slice(6, 6 + almacenesActivos.length);
        stocks = stockCells.map((cell, idx) => ({
            almacenId: almacenesActivos[idx]?.id,
            stock: Number((cell.textContent || "0").trim()) || 0,
            almacen: almacenesActivos[idx]?.nombre
        }));
    }
    let producto = productosCache.get(productoId);
    if (!producto) {
        producto = { id: productoId, nombre, stockPorAlmacen: stocks };
        productosCache.set(productoId, producto);
    } else if (!producto.stockPorAlmacen || !producto.stockPorAlmacen.length) {
        producto.stockPorAlmacen = stocks;
    }
    const row = btn.closest("tr");
    if (row) {
        console.log("td count (catalogo inline):", row.querySelectorAll("td").length);
    }
    abrirTraslado({ target: btn, currentTarget: row });
};

function renderPrecioBtn(producto, precio) {
    if (precio == null) {
        return `<button class="btn btn-light btn-sm" disabled>-</button>`;
    }
    const valor = Number(precio).toFixed(2);
    return `<button class="btn btn-outline-dark btn-sm btn-precio" data-id="${producto.id}" data-precio="${valor}">S/. ${valor}</button>`;
}

function renderOfertaInput(valor) {
    const tieneValor = valor !== null && valor !== undefined && valor !== "";
    return `
        <div class="input-group input-group-sm">
            <input type="number" class="form-control form-control-sm input-oferta" value="${tieneValor ? valor : ""}" placeholder="Oferta" data-editado="false">
            <button class="btn btn-primary btn-sm btn-oferta" ${tieneValor ? "" : "disabled"}>Usar</button>
        </div>
    `;
}

function seleccionarPrecio(btn) {
    const productoId = btn.getAttribute("data-id");
    const precio = parseFloat(btn.getAttribute("data-precio"));
    const producto = productosCache.get(Number(productoId));
    if (!producto) return;
    abrirModalCantidad(producto, precio, false);
}

function seleccionarPreferencial(btn) {
    const row = btn.closest("tr");
    if (!row) return;
    const productoId = row.getAttribute("data-id");
    const input = row.querySelector(".input-pref");
    const precio = input ? parseFloat(input.value) : null;
    const producto = productosCache.get(Number(productoId));
    if (!producto || isNaN(precio) || precio <= 0) return;
    abrirModalCantidad(producto, precio, true);
}

function seleccionarOferta(btn) {
    const row = btn.closest("tr");
    if (!row) return;
    const productoId = row.getAttribute("data-id");
    const input = row.querySelector(".input-oferta");
    const precio = input ? parseFloat(input.value) : null;
    const producto = productosCache.get(Number(productoId));
    if (!producto || isNaN(precio) || precio <= 0) return;
    abrirModalCantidad(producto, precio, true);
}

function abrirModalCantidad(producto, precio, editable) {
    productoSeleccionado = {
        id: producto.id,
        nombre: producto.nombre,
        precio: precio,
        editable: editable
    };
    const nombreEl = document.getElementById("modalCantidadNombre");
    const precioInput = document.getElementById("modalCantidadPrecioValor");
    if (!nombreEl || !precioInput) {
        console.error("Modal cantidad no encontrado: modalCantidadNombre o modalCantidadPrecioValor es null");
        toast("No se pudo abrir el modal de cantidad");
        return;
    }
    nombreEl.textContent = producto.nombre;
    precioInput.value = precio.toFixed(2);
    if (editable) {
        precioInput.removeAttribute("readonly");
    } else {
        precioInput.setAttribute("readonly", "readonly");
    }
    renderAlmacenesModal(producto);
    recalcularModalCantidad();
    modalCantidad.show();
}

function renderAlmacenesModal(producto) {
    const tbody = document.getElementById("modalAlmacenesBody");
    if (!tbody) return;
    if (!almacenesActivos.length) {
        tbody.innerHTML = '<tr><td colspan="3" class="text-center text-muted">No hay almacenes activos</td></tr>';
        return;
    }
    const stockPorAlmacen = (producto.stockPorAlmacen || []).reduce((acc, s) => {
        acc[s.almacenId] = s.stock;
        return acc;
    }, {});
    tbody.innerHTML = almacenesActivos.map(a => {
        const stock = stockPorAlmacen[a.id] ?? 0;
        return `
            <tr data-almacen="${a.id}">
                <td>${esc(a.nombre || `Almacén ${a.id}`)}</td>
                <td class="text-center">${stock}</td>
                <td class="text-center">
                    <input type="number" class="form-control form-control-sm modal-retiro" min="0" value="0" data-stock="${stock}" data-almacen="${a.id}">
                </td>
            </tr>
        `;
    }).join("");
    tbody.querySelectorAll(".modal-retiro").forEach(input => {
        input.addEventListener("input", () => recalcularModalCantidad());
    });
}

function recalcularModalCantidad() {
    const precioInput = document.getElementById("modalCantidadPrecioValor");
    const totalLabel = document.getElementById("modalTotalRetiro");
    const subtotalLabel = document.getElementById("modalSubtotal");
    const errLabel = document.getElementById("modalCantidadError");
    const btn = document.getElementById("btnConfirmarCantidad");
    if (!precioInput || !totalLabel || !subtotalLabel || !errLabel) {
        console.warn("Elementos del modal de cantidad no encontrados");
        return;
    }
    const inputs = document.querySelectorAll(".modal-retiro");
    const precio = parseFloat(precioInput.value) || 0;
    let total = 0;
    let error = false;
    inputs.forEach(input => {
        const stock = Number(input.dataset.stock) || 0;
        let val = parseInt(input.value, 10);
        if (isNaN(val) || val < 0) val = 0;
        if (val > stock) {
            input.classList.add("is-invalid");
            error = true;
        } else {
            input.classList.remove("is-invalid");
        }
        total += val;
    });
    const subtotal = total * precio;
    totalLabel.textContent = total;
    subtotalLabel.textContent = "S/ " + subtotal.toFixed(2);
    if (total <= 0) {
        errLabel.textContent = "Ingresa una cantidad mayor a cero";
        errLabel.classList.remove("d-none");
        error = true;
    } else if (error) {
        errLabel.textContent = "Cantidad supera stock en algún almacén";
        errLabel.classList.remove("d-none");
    } else {
        errLabel.textContent = "";
        errLabel.classList.add("d-none");
    }
    if (btn) btn.disabled = error;
}

function updatePreferencialButtonState(row) {
    if (!row) return;
    const input = row.querySelector(".input-pref");
    const btn = row.querySelector(".btn-preferencial");
    if (!input || !btn) return;
    const val = parseFloat(input.value);
    const habil = !isNaN(val) && val > 0;
    btn.disabled = !habil;
}

function updateOfertaButtonState(row) {
    if (!row) return;
    const input = row.querySelector(".input-oferta");
    const btn = row.querySelector(".btn-oferta");
    if (!input || !btn) return;
    const val = parseFloat(input.value);
    const habil = !isNaN(val) && val > 0;
    btn.disabled = !habil;
}

function syncOfertaWithPreferencial(row) {
    if (!row) return;
    const prefInput = row.querySelector(".input-pref");
    const ofertaInput = row.querySelector(".input-oferta");
    if (!prefInput || !ofertaInput) return;
    const editado = ofertaInput.dataset.editado === "true";
    if (!editado) {
        ofertaInput.value = prefInput.value;
    }
    updateOfertaButtonState(row);
}

function confirmarCantidadSeleccionada() {
    if (!productoSeleccionado) return;
    const precio = parseFloat(document.getElementById("modalCantidadPrecioValor").value);
    if (isNaN(precio) || precio <= 0) {
        toast("Ingresa un precio válido");
        return;
    }
    const inputs = document.querySelectorAll(".modal-retiro");
    const retiros = [];
    let total = 0;
    let error = false;
    inputs.forEach(input => {
        const stock = Number(input.dataset.stock) || 0;
        const almId = Number(input.dataset.almacen);
        let val = parseInt(input.value, 10);
        if (isNaN(val) || val < 0) val = 0;
        if (val > stock) {
            error = true;
        }
        if (val > 0) {
            retiros.push({ almacenId: almId, cantidad: val });
            total += val;
        }
    });
    if (error || total <= 0) {
        toast("Revisa las cantidades por almacén");
        return;
    }
    agregarAlCarrito({
        productoId: productoSeleccionado.id,
        nombre: productoSeleccionado.nombre,
        cantidad: total,
        precioUnitario: precio,
        editablePrecio: productoSeleccionado.editable,
        retiros
    });
    modalCantidad.hide();
}

function agregarAlCarrito(item) {
    const existente = carrito.find(c => c.productoId === item.productoId);
    if (existente) {
        existente.cantidad += item.cantidad;
        if (item.editablePrecio) {
            existente.precioUnitario = item.precioUnitario;
            existente.editablePrecio = true;
        }
        if (item.retiros) {
            existente.retiros = mergeRetiros(existente.retiros, item.retiros);
        }
    } else {
        if (item.retiros == null) {
            item.retiros = [];
        }
        carrito.push(item);
    }
    renderCarrito();
}

function mergeRetiros(actuales, nuevos) {
    const mapa = new Map();
    (actuales || []).forEach(r => mapa.set(r.almacenId, r.cantidad));
    (nuevos || []).forEach(r => {
        const prev = mapa.get(r.almacenId) || 0;
        mapa.set(r.almacenId, prev + r.cantidad);
    });
    return Array.from(mapa.entries()).map(([almacenId, cantidad]) => ({ almacenId, cantidad }));
}

function renderCarrito() {
    const tbody = document.querySelector("#npTablaCarrito tbody");
    if (!tbody) return;
    if (!carrito.length) {
        tbody.innerHTML = '<tr><td colspan="5" class="text-center text-muted">Agrega productos para continuar</td></tr>';
        actualizarTotales();
        return;
    }
    tbody.innerHTML = carrito.map(item => {
        const total = (item.cantidad * item.precioUnitario).toFixed(2);
        const disabled = item.editablePrecio ? "" : "readonly";
        return `
            <tr data-id="${item.productoId}">
                <td><input type="number" class="form-control form-control-sm input-cant" value="${item.cantidad}" min="1"></td>
                <td>${esc(item.nombre || "")}</td>
                <td><input type="number" class="form-control form-control-sm input-precio" value="${item.precioUnitario.toFixed(2)}" step="0.01" ${disabled}></td>
                <td class="text-end fw-semibold">S/ ${total}</td>
                <td class="text-center"><button class="btn btn-sm btn-outline-danger btn-quitar">✕</button></td>
            </tr>
        `;
    }).join("");

    tbody.querySelectorAll(".input-cant").forEach(input => {
        input.addEventListener("input", (ev) => actualizarCantidad(ev));
    });
    tbody.querySelectorAll(".input-precio").forEach(input => {
        input.addEventListener("input", (ev) => actualizarPrecio(ev));
    });
    tbody.querySelectorAll(".btn-quitar").forEach(btn => {
        btn.addEventListener("click", (ev) => quitarDelCarrito(ev));
    });
    actualizarTotales();
}

function actualizarCantidad(ev) {
    const row = ev.target.closest("tr");
    const id = Number(row.getAttribute("data-id"));
    const valor = parseInt(ev.target.value, 10);
    const item = carrito.find(c => c.productoId === id);
    if (!item) return;
    if (!valor || valor < 1) {
        ev.target.value = item.cantidad;
        return;
    }
    item.cantidad = valor;
    renderCarrito();
}

function actualizarPrecio(ev) {
    const row = ev.target.closest("tr");
    const id = Number(row.getAttribute("data-id"));
    const valor = parseFloat(ev.target.value);
    const item = carrito.find(c => c.productoId === id);
    if (!item || !item.editablePrecio) {
        ev.target.value = item ? item.precioUnitario.toFixed(2) : "";
        return;
    }
    if (isNaN(valor) || valor < 0) {
        ev.target.value = item.precioUnitario.toFixed(2);
        return;
    }
    item.precioUnitario = valor;
    renderCarrito();
}

function quitarDelCarrito(ev) {
    const row = ev.target.closest("tr");
    const id = Number(row.getAttribute("data-id"));
    carrito = carrito.filter(c => c.productoId !== id);
    renderCarrito();
}

function actualizarTotales() {
    const subtotal = carrito.reduce((acc, item) => acc + item.cantidad * item.precioUnitario, 0);
    const igv = subtotal * 0.18;
    const total = subtotal + igv;
    document.getElementById("npSubtotal").textContent = "S/ " + subtotal.toFixed(2);
    document.getElementById("npIgv").textContent = "S/ " + igv.toFixed(2);
    document.getElementById("npTotal").textContent = "S/ " + total.toFixed(2);
    return { subtotal, igv, total };
}

async function guardarNota(aprobar) {
    if (!clienteSeleccionado?.id) {
        toast("Selecciona un cliente");
        return;
    }
    if (!carrito.length) {
        toast("Agrega al menos un producto");
        return;
    }
    const payload = {
        clienteId: clienteSeleccionado.id,
        detalles: carrito.map(item => ({
            productoId: item.productoId,
            cantidad: item.cantidad,
            precioUnitario: item.precioUnitario
        })),
        aprobar: Boolean(aprobar),
        direccion: document.getElementById("npDireccion").value || null
    };
    try {
        const resp = await window.http.post("/api/nota-pedido", payload);
        notaActualId = resp.data?.id;
        const msg = aprobar ? "Nota aprobada correctamente" : "Nota de pedido guardada exitosamente";
        toast(msg);
        if (aprobar && notaActualId) {
            await window.http.post(`/api/nota-pedido/${notaActualId}/aprobar`);
            toast("Nota confirmada");
        }
        modalNotaPedido.hide();
    } catch (e) {
        console.error("Error guardando nota", e);
        toast("No se pudo guardar la nota");
    }
}

function stubCotizacion() {
    toast("Generación de PDF pendiente de implementar.");
}

function confirmarGuardado() {
    const ok = window.confirm("¿Deseas guardar la Nota de Pedido?");
    if (!ok) return;
    guardarNota(false);
}

function abrirTraslado(ev) {
    const row = ev.target.closest("tr");
    if (!row) return;
    const productoId = Number(row.getAttribute("data-id"));
    const producto = productosCache.get(productoId);
    if (!producto) return;
    productoTraslado = producto;
    document.getElementById("trasladoProductoNombre").textContent = producto.nombre || "";
    const selectOrigen = document.getElementById("trasladoOrigen");
    const selectDestino = document.getElementById("trasladoDestino");
    selectOrigen.innerHTML = almacenesActivos.map(a => `<option value="${a.id}">${esc(a.nombre || ("Almacén " + a.id))}</option>`).join("");
    selectDestino.innerHTML = selectOrigen.innerHTML;
    selectDestino.selectedIndex = almacenesActivos.length > 1 ? 1 : 0;
    ajustarAlmacenesTraslado();
    actualizarPreviewTraslado();
    modalTraslado.show();
}

function ajustarAlmacenesTraslado(campo) {
    const origenSel = document.getElementById("trasladoOrigen");
    const destinoSel = document.getElementById("trasladoDestino");
    if (!origenSel || !destinoSel) return;
    const origen = origenSel.value;
    const destino = destinoSel.value;
    const findOtro = (select, valorActual) => {
        const otra = Array.from(select.options).find(o => o.value !== valorActual);
        return otra ? otra.value : valorActual;
    };
    if (campo === "origen") {
        if (origen === destino) {
            destinoSel.value = findOtro(destinoSel, origen);
        } else if (origen === "1") {
            destinoSel.value = "2";
        } else if (origen === "2") {
            destinoSel.value = destino === "2" ? findOtro(destinoSel, "2") : destinoSel.value;
        }
    } else if (campo === "destino") {
        if (destino === origen) {
            origenSel.value = findOtro(origenSel, destino);
        } else if (destino === "1") {
            origenSel.value = "2";
        } else if (destino === "2") {
            origenSel.value = origen === "2" ? findOtro(origenSel, "2") : origenSel.value;
        }
    } else {
        if (origen === destino) {
            destinoSel.value = findOtro(destinoSel, origen);
        }
    }
}

function obtenerStockProductoEnAlmacen(productoId, almacenId) {
    const producto = productosCache.get(Number(productoId));
    if (!producto || !producto.stockPorAlmacen) return 0;
    const registro = producto.stockPorAlmacen.find(s => s.almacenId === Number(almacenId));
    return registro ? (registro.stock || 0) : 0;
}

function actualizarPreviewTraslado() {
    const origenId = Number(document.getElementById("trasladoOrigen").value);
    const destinoId = Number(document.getElementById("trasladoDestino").value);
    const cantidad = parseInt(document.getElementById("trasladoCantidad").value, 10) || 0;
    const stockOrigen = obtenerStockProductoEnAlmacen(productoTraslado?.id, origenId);
    const stockDestino = obtenerStockProductoEnAlmacen(productoTraslado?.id, destinoId);
    document.getElementById("trasladoStockOrigen").textContent = stockOrigen;
    document.getElementById("trasladoStockDestino").textContent = stockDestino;
    const finalOrigen = stockOrigen - cantidad;
    const finalDestino = stockDestino + cantidad;
    document.getElementById("trasladoFinalOrigen").textContent = finalOrigen;
    document.getElementById("trasladoFinalDestino").textContent = finalDestino;
    const finalOrigenEl = document.getElementById("trasladoFinalOrigen");
    if (finalOrigenEl) {
        finalOrigenEl.classList.toggle("text-danger", finalOrigen < 0);
    }
    validarTrasladoUI(origenId, destinoId, cantidad);
}

async function confirmarTraslado() {
    if (!productoTraslado) return;
    const origenId = Number(document.getElementById("trasladoOrigen").value);
    const destinoId = Number(document.getElementById("trasladoDestino").value);
    const cantidad = parseInt(document.getElementById("trasladoCantidad").value, 10) || 0;
    if (!validarTrasladoUI(origenId, destinoId, cantidad)) return;
    const stockOrigen = obtenerStockProductoEnAlmacen(productoTraslado.id, origenId);
    const stockDestino = obtenerStockProductoEnAlmacen(productoTraslado.id, destinoId);
    const payload = {
        almacenOrigenId: origenId,
        almacenDestinoId: destinoId,
        productoId: productoTraslado.id,
        cantidad
    };
    try {
        const resp = await window.http.post("/api/stock/traslado", payload);
        toast("Traslado realizado");
        const origenStockVal = resp.data?.stockOrigen ?? (stockOrigen - cantidad);
        const destinoStockVal = resp.data?.stockDestino ?? (stockDestino + cantidad);
        if (productoTraslado.stockPorAlmacen) {
            const origenReg = productoTraslado.stockPorAlmacen.find(s => s.almacenId === origenId);
            const destReg = productoTraslado.stockPorAlmacen.find(s => s.almacenId === destinoId);
            if (origenReg) origenReg.stock = origenStockVal;
            if (destReg) {
                destReg.stock = destinoStockVal;
            } else {
                productoTraslado.stockPorAlmacen.push({ almacenId: destinoId, stock: destinoStockVal, almacen: almacenesActivos.find(a => a.id === destinoId)?.nombre });
            }
        }
        productosCache.set(productoTraslado.id, productoTraslado);
        renderProductos(Array.from(productosCache.values()));
        modalTraslado.hide();
    } catch (e) {
        console.error("Error trasladando stock", e);
        toast("No se pudo completar el traslado");
    }
}

function validarTrasladoUI(origenId, destinoId, cantidad) {
    const stockOrigen = obtenerStockProductoEnAlmacen(productoTraslado?.id, origenId);
    const btn = document.getElementById("btnConfirmarTraslado");
    const errorStock = cantidad > stockOrigen;
    const errorCantidad = cantidad < 1;
    const errorAlmacen = origenId === destinoId;
    const hayError = errorStock || errorCantidad || errorAlmacen;
    if (btn) btn.disabled = hayError;
    const errorLabel = document.getElementById("trasladoErrorMsg");
    if (errorLabel) {
        if (hayError) {
            if (errorStock) {
                errorLabel.textContent = "Stock insuficiente en almacén origen";
            } else if (errorCantidad) {
                errorLabel.textContent = "Cantidad inválida";
            } else if (errorAlmacen) {
                errorLabel.textContent = "El almacén origen y destino deben ser distintos";
            }
            errorLabel.classList.remove("d-none");
        } else {
            errorLabel.textContent = "";
            errorLabel.classList.add("d-none");
        }
    }
    return !hayError;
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
