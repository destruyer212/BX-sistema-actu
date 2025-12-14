/**
 * Lógica del Módulo Listado de Movimientos de Almacén (listado_movimientos_logic.js)
 * Proyecto: IMPORTACIONES BX
 * Tecnología: JavaScript Vanilla y Fetch API
 */

// =============================================================
// I. DECLARACIÓN DE VARIABLES Y ELEMENTOS DEL DOM
// =============================================================

const DOMElements = {
    // Filtros
    filtroTipo: document.getElementById('filtroTipo'),
    filtroFechaInicio: document.getElementById('filtroFechaInicio'),
    filtroFechaFin: document.getElementById('filtroFechaFin'),
    filtroAlmacen: document.getElementById('filtroAlmacen'),
    
    // Botones
    btnBuscar: document.getElementById('btnBuscar'),
    btnNuevo: document.getElementById('btnNuevo'),
    btnReporte: document.getElementById('btnReporte'),
    
    // Tabla y Paginación
    movimientosTableBody: document.querySelector('#movimientosTable tbody'),
    paginationInfo: document.querySelector('.d-flex.justify-content-between p'), // "Página X / Y"
    paginationNav: document.querySelector('.pagination'),
};

const API_BASE_URL = '/api/v1/almacen/movimientos'; // URL base de la API simulada
let currentPage = 1;
const pageSize = 10; // 10 resultados por página, valor fijo para la simulación

// =============================================================
// II. FUNCIONES DE UTILIDAD Y CÁLCULO
// =============================================================

/**
 * Muestra un mensaje de alerta simple (simulado).
 * @param {string} message Mensaje a mostrar.
 * @param {string} type Tipo de alerta (success, danger, warning, info).
 */
function mostrarAlerta(message, type) {
    console.warn(`[ALERTA ${type.toUpperCase()}]: ${message}`);
    // Implementación simple, se puede mejorar con Toast de Bootstrap
    alert(`[${type.toUpperCase()}] ${message}`); 
}

/**
 * Obtiene las clases CSS de Bootstrap para el badge de estado.
 * @param {string} estado 
 * @returns {string} Clases CSS.
 */
function getEstadoBadgeClass(estado) {
    switch (estado.toUpperCase()) {
        case 'APROBADA':
        case 'COMPLETADO':
            return 'bg-success';
        case 'PENDIENTE':
        case 'BORRADOR':
            return 'bg-warning text-dark';
        case 'ANULADA':
            return 'bg-danger';
        default:
            return 'bg-secondary';
    }
}

/**
 * Obtiene las clases CSS de Bootstrap para el badge de tipo de movimiento.
 * @param {string} tipo 
 * @returns {string} Clases CSS.
 */
function getTipoBadgeClass(tipo) {
    switch (tipo.toUpperCase()) {
        case 'VENTA':
            return 'bg-success';
        case 'ENTRADA':
            return 'bg-primary';
        case 'SALIDA':
            return 'bg-danger';
        case 'INVENTARIO':
            return 'bg-info text-dark';
        default:
            return 'bg-secondary';
    }
}


// =============================================================
// III. LÓGICA DE BÚSQUEDA Y RENDERIZADO
// =============================================================

/**
 * Recolecta los filtros actuales para la API.
 * @returns {object} Objeto de filtros.
 */
function recolectarFiltros() {
    return {
        tipo: DOMElements.filtroTipo.value,
        fechaInicio: DOMElements.filtroFechaInicio.value,
        fechaFin: DOMElements.filtroFechaFin.value,
        almacenId: DOMElements.filtroAlmacen.value,
        page: currentPage,
        size: pageSize
    };
}

/**
 * Realiza la llamada simulada a la API para obtener el listado.
 * @param {object} filtros Filtros de búsqueda.
 * @returns {Promise<object>} Respuesta simulada con movimientos y paginación.
 */
async function buscarMovimientos(filtros) {
    const queryParams = new URLSearchParams(filtros).toString();
    const url = `${API_BASE_URL}?${queryParams}`;
    
    console.log(`Simulando Fetch a: ${url}`);
    
    // SIMULACIÓN DE RESPUESTA DEL BACKEND
    await new Promise(resolve => setTimeout(resolve, 800)); 
    
    // Datos simulados (total de 52 movimientos, 6 en la página actual)
    const mockData = {
        content: [
            { id: 2132, tipo: 'VENTA', observacion: 'CREACIÓN DE MOVIMIENTO POR nota_pedido: 10775...', fecha: '11/12/2025', almacen: 'ALMACÉN 1', estado: 'APROBADA' },
            { id: 2131, tipo: 'ENTRADA', observacion: 'Ingreso por compra al proveedor 001', fecha: '11/12/2025', almacen: 'ALMACÉN 1', estado: 'APROBADA' },
            { id: 2130, tipo: 'VENTA', observacion: 'CREACIÓN DE MOVIMIENTO POR nota_pedido: 10900...', fecha: '11/12/2025', almacen: 'ALMACÉN 1', estado: 'APROBADA' },
            { id: 2129, tipo: 'SALIDA', observacion: 'Transferencia a Tienda Miraflores', fecha: '11/12/2025', almacen: 'ALMACÉN 1', estado: 'APROBADA' },
            { id: 2128, tipo: 'INVENTARIO', observacion: 'Ajuste de stock inicial', fecha: '11/12/2025', almacen: 'ALMACÉN 2', estado: 'PENDIENTE' },
            { id: 2127, tipo: 'VENTA', observacion: 'Movimiento de Venta - Factura 001-12', fecha: '10/12/2025', almacen: 'ALMACÉN 1', estado: 'BORRADOR' },
        ],
        totalPages: 6,
        totalElements: 52,
        number: currentPage - 1, // La API suele usar base 0
    };
    
    return mockData;
}

/**
 * Renderiza los resultados de la búsqueda en la tabla.
 * @param {Array} movimientos Lista de movimientos.
 */
function renderizarMovimientos(movimientos) {
    DOMElements.movimientosTableBody.innerHTML = '';

    if (movimientos.length === 0) {
        DOMElements.movimientosTableBody.innerHTML = `
            <tr>
                <td colspan="7" class="text-center text-muted py-4">No se encontraron movimientos con los filtros aplicados.</td>
            </tr>`;
        return;
    }

    movimientos.forEach(m => {
        const estadoClass = getEstadoBadgeClass(m.estado);
        const tipoClass = getTipoBadgeClass(m.tipo);

        const row = document.createElement('tr');
        row.innerHTML = `
            <td>${m.id}</td>
            <td><span class="badge ${tipoClass}">${m.tipo}</span></td>
            <td>${m.observacion}</td>
            <td>${m.fecha}</td>
            <td>${m.almacen}</td>
            <td><span class="badge ${estadoClass}">${m.estado}</span></td>
            <td>
                <button class="btn btn-sm btn-outline-info btn-editar" data-id="${m.id}" title="Editar Movimiento"><i class="bi bi-pencil-square"></i></button>
            </td>
        `;
        DOMElements.movimientosTableBody.appendChild(row);
    });
}

/**
 * Actualiza la paginación visual y la información.
 * @param {number} totalPages Total de páginas.
 * @param {number} totalElements Total de elementos.
 */
function actualizarPaginacion(totalPages, totalElements) {
    DOMElements.paginationInfo.textContent = `Página ${currentPage} / ${totalPages} (${totalElements} registros)`;
    
    const navUl = DOMElements.paginationNav.querySelector('ul');
    navUl.innerHTML = ''; // Limpiar paginación anterior
    
    // Botón Anterior
    const liPrev = `<li class="page-item ${currentPage === 1 ? 'disabled' : ''}"><a class="page-link" href="#" data-page="${currentPage - 1}">&lt;</a></li>`;
    navUl.insertAdjacentHTML('beforeend', liPrev);

    // Números de Página (simulación simple)
    for (let i = 1; i <= totalPages; i++) {
        const liPage = `<li class="page-item ${i === currentPage ? 'active' : ''}"><a class="page-link" href="#" data-page="${i}">${i}</a></li>`;
        navUl.insertAdjacentHTML('beforeend', liPage);
    }
    
    // Botón Siguiente
    const liNext = `<li class="page-item ${currentPage === totalPages ? 'disabled' : ''}"><a class="page-link" href="#" data-page="${currentPage + 1}">&gt;</a></li>`;
    navUl.insertAdjacentHTML('beforeend', liNext);
}

/**
 * Función principal para ejecutar la búsqueda y actualizar la vista.
 * @param {number} [page=1] La página a buscar.
 */
async function ejecutarBusqueda(page = 1) {
    currentPage = page;
    const filtros = recolectarFiltros();
    
    // Deshabilitar botones mientras se busca
    DOMElements.btnBuscar.disabled = true;
    DOMElements.btnBuscar.innerHTML = '<span class="spinner-border spinner-border-sm me-1" role="status" aria-hidden="true"></span> Buscando...';

    try {
        const respuesta = await buscarMovimientos(filtros);
        
        renderizarMovimientos(respuesta.content);
        actualizarPaginacion(respuesta.totalPages, respuesta.totalElements);

    } catch (error) {
        mostrarAlerta(`Error al cargar la lista: ${error.message}`, 'danger');
        DOMElements.movimientosTableBody.innerHTML = `<tr><td colspan="7" class="text-center text-danger py-4">Error al conectar con la API.</td></tr>`;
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

    // 2. Botón Nuevo (Redirecciona a la página de registro)
    DOMElements.btnNuevo.addEventListener('click', () => {
        // Redirigir a la URL donde se encuentra el formulario de movimiento que construimos.
        window.location.href = 'movimiento_form.html?action=new'; 
    });

    // 3. Botón Reporte (Simulación de descarga)
    DOMElements.btnReporte.addEventListener('click', () => {
        mostrarAlerta('Simulando descarga de reporte XLS con los filtros actuales...', 'info');
        // Aquí se haría una llamada Fetch a un endpoint de reporte.
    });
    
    // 4. Paginación (Delegación de eventos en el contenedor)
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

    // 5. Edición de Movimiento (Delegación de eventos en la tabla)
    DOMElements.movimientosTableBody.addEventListener('click', (e) => {
        const editButton = e.target.closest('.btn-editar');
        if (editButton) {
            const movimientoId = editButton.dataset.id;
            // Redirigir a la página de formulario con el ID para edición
            window.location.href = `movimiento_form.html?id=${movimientoId}&action=edit`; 
        }
    });
}


// =============================================================
// V. INICIALIZACIÓN
// =============================================================

function initListadoModule() {
    setupEventListeners();
    ejecutarBusqueda(1); // Cargar la primera página al iniciar
    console.log("Módulo Listado de Movimientos inicializado y búsqueda ejecutada.");
}

// Ejecutar la inicialización cuando el DOM esté completamente cargado
document.addEventListener('DOMContentLoaded', initListadoModule);