/**
 * Lógica del Módulo Listado de Productos (listado_productos_logic.js)
 * Proyecto: IMPORTACIONES BX
 * Tecnología: JavaScript Vanilla y Fetch API
 */

// =============================================================
// I. DECLARACIÓN DE VARIABLES Y ELEMENTOS DEL DOM
// =============================================================

const DOMElements = {
    // Filtros
    filtroDescripcion: document.getElementById('filtroDescripcion'),
    filtroEstado: document.getElementById('filtroEstado'),
    filtroCategoria: document.getElementById('filtroCategoria'),
    
    // Botones
    btnBuscar: document.getElementById('btnBuscar'),
    btnLimpiar: document.getElementById('btnLimpiar'),
    btnNuevo: document.getElementById('btnNuevo'),
    btnExcel: document.getElementById('btnExcel'),
    btnPDF: document.getElementById('btnPDF'),
    
    // Tabla y Paginación
    productosTableBody: document.getElementById('productosTableBody'),
    paginationInfo: document.getElementById('paginationInfo'),
    paginationNav: document.getElementById('paginationNav'),

    // Modal Producto
    modalCodigo: document.getElementById('modalCodigo'),
    modalCategoria: document.getElementById('modalCategoria'),
    modalDescripcion: document.getElementById('modalDescripcion'),
    modalPrecioUnitario: document.getElementById('modalPrecioUnitario'),
    modalPrecioCompra: document.getElementById('modalPrecioCompra'),
    modalPrecioMayor: document.getElementById('modalPrecioMayor'),
    modalStock: document.getElementById('modalStock'),
    modalEstado: document.getElementById('modalEstado'),
    modalCreado: document.getElementById('modalCreado'),
    modalProducto: document.getElementById('modalProducto')
};

const API_BASE_URL = '/api/productos'; // Endpoint real
let currentPage = 1;
const pageSize = 20; // 20 resultados por página (ejemplo)

// =============================================================
// II. FUNCIONES DE UTILIDAD
// =============================================================

/**
 * Muestra un mensaje de alerta simple (simulado).
 */
function mostrarAlerta(message, type) {
    console.warn(`[ALERTA ${type.toUpperCase()}]: ${message}`);
    alert(`[${type.toUpperCase()}] ${message}`); 
}

/**
 * Recolecta los filtros actuales.
 * @returns {object} Objeto de filtros.
 */
function recolectarFiltros() {
    return {
        descripcion: DOMElements.filtroDescripcion.value,
        estado: DOMElements.filtroEstado.value,
        categoriaId: DOMElements.filtroCategoria.value,
        page: currentPage,
        size: pageSize
    };
}

// =============================================================
// III. LÓGICA DE BÚSQUEDA Y RENDERIZADO
// =============================================================

/**
 * Obtiene el listado de productos desde el backend real.
 */
async function buscarProductos(filtros) {
    const params = new URLSearchParams();
    if (filtros.descripcion) params.append('descripcion', filtros.descripcion);
    if (filtros.estado) params.append('estado', filtros.estado);
    if (filtros.categoriaId) params.append('categoria', filtros.categoriaId);
    params.append('page', Math.max(currentPage - 1, 0));
    params.append('size', pageSize);

    const token = localStorage.getItem("token") || sessionStorage.getItem("token");
    const res = await fetch(`${API_BASE_URL}?${params.toString()}`, {
        headers: {
            "Content-Type": "application/json",
            Authorization: token ? `Bearer ${token}` : "",
        },
    });

    if (res.status === 401) {
        sessionStorage.setItem("flashMessage", "Tu sesión expiró. Ingresa nuevamente.");
        window.location.href = "/frontend/auth/login.html";
        return;
    }

    if (!res.ok) {
        throw new Error("No se pudo obtener el listado de productos.");
    }

    return res.json();
}

function formatearFecha(fechaIso) {
    if (!fechaIso) return '-';
    const fecha = new Date(fechaIso);
    if (Number.isNaN(fecha.getTime())) return '-';
    return fecha.toLocaleDateString('es-PE');
}

/**
 * Renderiza los resultados de la búsqueda en la tabla.
 */
function renderizarProductos(productos) {
    DOMElements.productosTableBody.innerHTML = '';

    if (productos.length === 0) {
        DOMElements.productosTableBody.innerHTML = `
            <tr>
                <td colspan="8" class="text-center text-muted py-4">No se encontraron productos con los filtros aplicados.</td>
            </tr>`;
        return;
    }

    productos.forEach(p => {
        const estadoClass = p.estado?.toUpperCase() === 'ACTIVO' ? 'bg-success bg-opacity-10 text-success' : 'bg-danger bg-opacity-10 text-danger';

        const row = document.createElement('tr');
        row.innerHTML = `
            <td><span class="fw-semibold">${p.codInventario || '-'}</span></td>
            <td>${p.descripcion || '-'}</td>
            <td><span class="badge bg-primary bg-opacity-10 text-primary">${p.categoria || '-'}</span></td>
            <td class="text-end">S/ ${(Number(p.precioUnitario ?? 0)).toFixed(2)}</td>
            <td class="text-end">${p.stock ?? 0}</td>
            <td><span class="badge ${estadoClass}">${p.estado || '-'}</span></td>
            <td>${formatearFecha(p.createdAt)}</td>
            <td class="text-center">
                <div class="btn-group btn-group-sm" role="group">
                    <button class="btn btn-outline-primary btn-detalle"
                        data-bs-toggle="modal" data-bs-target="#modalProducto"
                        data-cod="${p.codInventario || ''}"
                        data-cat="${p.categoria || ''}"
                        data-desc="${p.descripcion || ''}"
                        data-pu="${(Number(p.precioUnitario ?? 0)).toFixed(2)}"
                        data-pc="${(Number(p.precioCompra ?? 0)).toFixed(2)}"
                        data-pm="${(Number(p.precioMayor ?? 0)).toFixed(2)}"
                        data-stock="${p.stock ?? 0}"
                        data-estado="${p.estado || ''}"
                        data-creado="${formatearFecha(p.createdAt)}">
                        <i class="bi bi-eye"></i>
                    </button>
                    <button class="btn btn-outline-secondary btn-editar"
                        data-bs-toggle="modal" data-bs-target="#modalProducto"
                        data-cod="${p.codInventario || ''}"
                        data-cat="${p.categoria || ''}"
                        data-desc="${p.descripcion || ''}"
                        data-pu="${(Number(p.precioUnitario ?? 0)).toFixed(2)}"
                        data-pc="${(Number(p.precioCompra ?? 0)).toFixed(2)}"
                        data-pm="${(Number(p.precioMayor ?? 0)).toFixed(2)}"
                        data-stock="${p.stock ?? 0}"
                        data-estado="${p.estado || ''}"
                        data-creado="${formatearFecha(p.createdAt)}">
                        <i class="bi bi-pencil"></i>
                    </button>
                    <button class="btn btn-outline-danger btn-eliminar"
                        data-bs-toggle="modal" data-bs-target="#modalConfirmar"
                        data-id="${p.id}">
                        <i class="bi bi-trash"></i>
                    </button>
                </div>
            </td>
        `;
        DOMElements.productosTableBody.appendChild(row);
    });
}

/**
 * Carga los datos del producto en el modal.
 */
function cargarModalProducto(data) {
    if (!DOMElements.modalProducto) return;
    if (DOMElements.modalCodigo) DOMElements.modalCodigo.value = data.cod || '';
    if (DOMElements.modalCategoria) DOMElements.modalCategoria.value = data.cat || '';
    if (DOMElements.modalDescripcion) DOMElements.modalDescripcion.value = data.desc || '';
    if (DOMElements.modalPrecioUnitario) DOMElements.modalPrecioUnitario.value = data.pu || '';
    if (DOMElements.modalPrecioCompra) DOMElements.modalPrecioCompra.value = data.pc || '';
    if (DOMElements.modalPrecioMayor) DOMElements.modalPrecioMayor.value = data.pm || '';
    if (DOMElements.modalStock) DOMElements.modalStock.value = data.stock || '';
    if (DOMElements.modalEstado) DOMElements.modalEstado.value = data.estado || '';
    if (DOMElements.modalCreado) DOMElements.modalCreado.value = data.creado || '';
}

/**
 * Actualiza la paginación visual.
 */
function actualizarPaginacion(totalPages, totalElements) {
    const safeTotalPages = Math.max(totalPages, 1);
    DOMElements.paginationInfo.textContent = `Página ${Math.min(currentPage, safeTotalPages)} / ${safeTotalPages} (${totalElements} registros)`;
    
    // Lógica de paginación similar a la del listado de movimientos
    const navUl = DOMElements.paginationNav.querySelector('ul');
    navUl.innerHTML = ''; 
    
    const liPrev = `<li class="page-item ${currentPage === 1 ? 'disabled' : ''}"><a class="page-link" href="#" data-page="${currentPage - 1}">&lt;</a></li>`;
    navUl.insertAdjacentHTML('beforeend', liPrev);

    for (let i = 1; i <= safeTotalPages; i++) {
        const liPage = `<li class="page-item ${i === currentPage ? 'active' : ''}"><a class="page-link" href="#" data-page="${i}">${i}</a></li>`;
        navUl.insertAdjacentHTML('beforeend', liPage);
    }
    
    const liNext = `<li class="page-item ${currentPage === safeTotalPages ? 'disabled' : ''}"><a class="page-link" href="#" data-page="${currentPage + 1}">&gt;</a></li>`;
    navUl.insertAdjacentHTML('beforeend', liNext);
}

/**
 * Función principal para ejecutar la búsqueda.
 */
async function ejecutarBusqueda(page = 1) {
    currentPage = page;
    const filtros = recolectarFiltros();
    
    // Deshabilitar botones mientras se busca
    DOMElements.btnBuscar.disabled = true;
    DOMElements.btnBuscar.innerHTML = '<span class="spinner-border spinner-border-sm me-1" role="status" aria-hidden="true"></span> BUSCANDO...';

    try {
        const respuesta = await buscarProductos(filtros);
        if (!respuesta) return;
        renderizarProductos(respuesta.content || []);
        actualizarPaginacion(respuesta.totalPages || 0, respuesta.totalElements || 0);

    } catch (error) {
        mostrarAlerta(`Error al cargar la lista de productos: ${error.message}`, 'danger');
        DOMElements.productosTableBody.innerHTML = `<tr><td colspan="13" class="text-center text-danger py-4">Error al conectar con la API.</td></tr>`;
    } finally {
        DOMElements.btnBuscar.disabled = false;
        DOMElements.btnBuscar.innerHTML = '<i class="bi bi-search me-1"></i> BUSCAR';
    }
}


// =============================================================
// IV. MANEJADORES DE EVENTOS
// =============================================================

function setupEventListeners() {
    
    // 1. Botón Buscar
    DOMElements.btnBuscar.addEventListener('click', () => {
        ejecutarBusqueda(1); // Siempre que se usa el botón buscar, ir a la página 1
    });

    // 2. Botón Limpiar
    DOMElements.btnLimpiar.addEventListener('click', () => {
        // Resetea todos los campos de filtro
        if (DOMElements.filtroDescripcion) DOMElements.filtroDescripcion.value = '';
        if (DOMElements.filtroEstado) DOMElements.filtroEstado.value = '';
        if (DOMElements.filtroCategoria) DOMElements.filtroCategoria.value = '';
        ejecutarBusqueda(1);
    });

    // 3. Botón Nuevo (Redirecciona a la página de registro de producto, que haremos después)
    DOMElements.btnNuevo.addEventListener('click', () => {
        // URL hipotética para el formulario de registro de producto
        window.location.href = 'producto_form.html?action=new'; 
    });

    // 4. Botones de Reporte (Excel/PDF)
    DOMElements.btnExcel.addEventListener('click', () => {
        mostrarAlerta('Generando Reporte de Productos en formato Excel...', 'info');
    });
     DOMElements.btnPDF.addEventListener('click', () => {
        mostrarAlerta('Generando Reporte de Productos en formato PDF...', 'info');
    });
    
    // 5. Paginación (Delegación de eventos)
    DOMElements.paginationNav.addEventListener('click', (e) => {
        const pageLink = e.target.closest('.page-link');
        if (pageLink) {
            e.preventDefault();
            const newPage = parseInt(pageLink.dataset.page);
            if (!isNaN(newPage) && newPage !== currentPage) {
                ejecutarBusqueda(newPage);
            }
        }
    });

    // 6. Acciones sobre filas (Delegación de eventos en el cuerpo de la tabla)
    DOMElements.productosTableBody.addEventListener('click', (e) => {
        const btnDetalle = e.target.closest('.btn-detalle');
        const btnEditar = e.target.closest('.btn-editar');
        const btnEliminar = e.target.closest('.btn-eliminar');

        const btn = btnDetalle || btnEditar;
        if (btn && DOMElements.modalProducto) {
            cargarModalProducto(btn.dataset);
        }

        if (btnEliminar) {
            // Aquí podrías setear el id en un hidden o similar
            console.log(`Eliminar producto id: ${btnEliminar.dataset.id}`);
        }
    });
}


// =============================================================
// V. INICIALIZACIÓN
// =============================================================

function initListadoModule() {
    setupEventListeners();
    ejecutarBusqueda(1); // Cargar la primera página al iniciar
    console.log("Módulo Listado de Productos inicializado y búsqueda ejecutada.");
}

// Ejecutar la inicialización cuando el DOM esté completamente cargado
document.addEventListener('DOMContentLoaded', initListadoModule);
