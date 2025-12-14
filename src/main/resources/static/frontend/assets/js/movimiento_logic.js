/**
 * Lógica del Módulo Movimiento de Almacén (movimiento_logic.js)
 * Proyecto: IMPORTACIONES BX
 * Tecnología: JavaScript Vanilla y Fetch API
 */

// =============================================================
// I. DECLARACIÓN DE VARIABLES Y ELEMENTOS DEL DOM
// =============================================================

const DOMElements = {
    form: document.getElementById('movimientoForm'),
    tipoMovimiento: document.getElementById('tipoMovimiento'),
    almacenOrigen: document.getElementById('almacenOrigen'),
    almacenDestino: document.getElementById('almacenDestino'),
    detalleTableBody: document.querySelector('#detalleTable tbody'),
    btnAddItem: document.getElementById('btnAddItem'),
    btnGuardar: document.getElementById('btnGuardar'),
    btnCompletar: document.getElementById('btnCompletar'),
    btnCancelar: document.getElementById('btnCancelar'),
    estadoInput: document.getElementById('estado')
};

let productosCargados = []; // Array para almacenar los productos disponibles
let detalleMovimiento = []; // Array para almacenar los productos añadidos a la tabla

// =============================================================
// II. FUNCIONES DE UTILIDAD
// =============================================================

/**
 * Simula la carga de productos disponibles para el select/modal.
 * @returns {Promise<Array>} Lista de productos simulados.
 */
async function cargarProductos() {
    console.log("Simulando carga de productos desde la API...");
    // Simulamos la respuesta de la API con un pequeño retraso
    return new Promise(resolve => {
        setTimeout(() => {
            resolve([
                { id: 1, codigo: 'LPT101', nombre: 'Laptop XYZ', stockActual: 15, costoUnitario: 850.00 },
                { id: 2, codigo: 'MON024', nombre: 'Monitor 24"', stockActual: 30, costoUnitario: 120.50 },
                { id: 3, codigo: 'TKLM-R', nombre: 'Teclado Mecánico RGB', stockActual: 50, costoUnitario: 45.00 },
            ]);
        }, 500);
    });
}

/**
 * Muestra un mensaje de alerta simple (simulado).
 * @param {string} message Mensaje a mostrar.
 * @param {string} type Tipo de alerta (success, danger, warning).
 */
function mostrarAlerta(message, type) {
    // Implementar aquí la lógica para mostrar alertas de Bootstrap (p. ej., Toast o Alert dinámico)
    console.warn(`[ALERTA ${type.toUpperCase()}]: ${message}`);
    alert(`[${type.toUpperCase()}] ${message}`); // Temporal
}

// =============================================================
// III. MANEJO DE LA TABLA DE DETALLE
// =============================================================

/**
 * Agrega una fila de detalle a la tabla del formulario.
 * (Esta es la versión simple, luego se integrará con el modal de búsqueda)
 */
function agregarFilaDetalle() {
    // Usaremos el producto 1 simulado por ahora
    const productoEjemplo = productosCargados.find(p => p.id === 1) || { id: Date.now(), codigo: 'NEW', nombre: 'Producto Nuevo', stockActual: 10, costoUnitario: 0.00 };
    
    // Asignar un ID temporal para eliminar la fila
    const rowId = `row-${Date.now()}`;
    
    const newRow = DOMElements.detalleTableBody.insertRow();
    newRow.id = rowId;
    
    const rowContent = `
        <td>${DOMElements.detalleTableBody.rows.length}</td>
        <td>
            <input type="hidden" name="productoId" value="${productoEjemplo.id}">
            ${productoEjemplo.nombre} <small class="text-muted">(Cód: ${productoEjemplo.codigo})</small>
        </td>
        <td><input type="text" class="form-control form-control-sm text-center stock-actual" value="${productoEjemplo.stockActual}" disabled></td>
        <td><input type="number" name="cantidad" class="form-control form-control-sm text-center cantidad-input" min="1" required></td>
        <td><input type="number" name="costo" class="form-control form-control-sm costo-input" min="0" step="0.01" value="${productoEjemplo.costoUnitario.toFixed(2)}" required></td>
        <td>
            <button type="button" class="btn btn-sm btn-outline-danger btn-remove" data-row-id="${rowId}"><i class="bi bi-trash"></i></button>
        </td>
    `;
    
    newRow.innerHTML = rowContent;
    
    // Actualizar el arreglo de detalle (se puede hacer en este punto o al guardar)
    // Para simplificar, actualizaremos el array al final (función guardarMovimiento)
}

/**
 * Elimina una fila de detalle de la tabla.
 * @param {string} rowId ID de la fila a eliminar.
 */
function eliminarFilaDetalle(rowId) {
    const row = document.getElementById(rowId);
    if (row) {
        if (confirm('¿Está seguro de eliminar este ítem?')) {
            row.remove();
            // Re-numerar las filas
            actualizarNumeracionFilas();
        }
    }
}

/**
 * Recorre las filas de la tabla de detalle y actualiza la numeración.
 */
function actualizarNumeracionFilas() {
    Array.from(DOMElements.detalleTableBody.rows).forEach((row, index) => {
        row.cells[0].textContent = index + 1;
    });
}


// =============================================================
// IV. LÓGICA DE GUARDADO Y ENVÍO (FETCH)
// =============================================================

/**
 * Recolecta todos los datos del formulario y el detalle de la tabla.
 * @returns {object} Objeto con los datos del movimiento.
 */
function recolectarDatos(estado) {
    const detalle = Array.from(DOMElements.detalleTableBody.rows).map(row => {
        const inputs = row.querySelectorAll('input');
        return {
            productoId: inputs[0].value,
            cantidad: parseFloat(inputs[2].value),
            costoUnitario: parseFloat(inputs[3].value),
        };
    }).filter(item => item.cantidad > 0); // Solo ítems con cantidad válida

    return {
        movimientoId: DOMElements.form.movimientoId.value,
        tipoMovimiento: DOMElements.tipoMovimiento.value,
        almacenOrigen: DOMElements.almacenOrigen.value,
        almacenDestino: DOMElements.almacenDestino.value,
        referencia: DOMElements.form.referencia.value,
        fechaMovimiento: DOMElements.form.fechaMovimiento.value,
        observaciones: DOMElements.form.observaciones.value,
        estado: estado,
        detalle: detalle
    };
}

/**
 * Simula el envío de datos al backend (Spring Boot)
 * @param {object} datos Movimiento a guardar.
 */
async function enviarMovimiento(datos) {
    const urlAPI = '/api/v1/almacen/movimientos'; // URL simulada de la API
    
    console.log(`Enviando movimiento en estado: ${datos.estado}`);
    console.log("Datos a enviar:", datos);
    
    // Simulación de Fetch API
    try {
        // En una implementación real, aquí iría el fetch:
        // const response = await fetch(urlAPI, {
        //     method: 'POST',
        //     headers: { 'Content-Type': 'application/json' },
        //     body: JSON.stringify(datos)
        // });
        
        // if (!response.ok) {
        //     throw new Error('Error al guardar el movimiento en el servidor.');
        // }
        
        // const resultado = await response.json();
        
        // Simulación de respuesta exitosa
        await new Promise(resolve => setTimeout(resolve, 800)); 
        
        if (datos.estado === 'COMPLETADO') {
            DOMElements.estadoInput.value = 'COMPLETADO';
            mostrarAlerta('Movimiento completado y Stock actualizado con éxito.', 'success');
        } else {
            DOMElements.estadoInput.value = 'BORRADOR';
            mostrarAlerta('Movimiento guardado como borrador.', 'success');
        }
        
    } catch (error) {
        mostrarAlerta(`Error: ${error.message}`, 'danger');
    }
}


// =============================================================
// V. MANEJADORES DE EVENTOS
// =============================================================

function setupEventListeners() {
    
    // 1. Manejador para agregar un item
    DOMElements.btnAddItem.addEventListener('click', () => {
        // Por ahora, solo agrega el producto de ejemplo
        agregarFilaDetalle(); 
        // Cuando se integre el modal, aquí se abriría el modal.
    });
    
    // 2. Manejador para eliminar un item (delegación de eventos)
    DOMElements.detalleTableBody.addEventListener('click', (e) => {
        if (e.target.closest('.btn-remove')) {
            const rowId = e.target.closest('.btn-remove').dataset.rowId;
            eliminarFilaDetalle(rowId);
        }
    });

    // 3. Manejador para Guardar Borrador
    DOMElements.btnGuardar.addEventListener('click', (e) => {
        e.preventDefault();
        const datos = recolectarDatos('BORRADOR');
        enviarMovimiento(datos);
    });

    // 4. Manejador para Completar Movimiento
    DOMElements.btnCompletar.addEventListener('click', (e) => {
        e.preventDefault();
        
        // 4.1 Validación básica
        if (!DOMElements.form.checkValidity()) {
             DOMElements.form.classList.add('was-validated'); // Muestra feedback de Bootstrap
             mostrarAlerta('Por favor, complete todos los campos requeridos antes de completar el movimiento.', 'warning');
             return;
        }

        const datos = recolectarDatos('COMPLETADO');
        
        if (datos.detalle.length === 0) {
            mostrarAlerta('Debe agregar al menos un producto al detalle.', 'warning');
            return;
        }
        
        enviarMovimiento(datos);
    });

    // 5. Manejador para Cancelar
    DOMElements.btnCancelar.addEventListener('click', () => {
        if (confirm('¿Está seguro de cancelar? Se perderán los cambios no guardados.')) {
            // Implementar redirección o limpieza del formulario
            DOMElements.form.reset();
            DOMElements.estadoInput.value = 'BORRADOR'; // Restaurar estado
            DOMElements.detalleTableBody.innerHTML = ''; // Limpiar tabla
            DOMElements.form.classList.remove('was-validated');
            mostrarAlerta('Formulario cancelado y reseteado.', 'info');
        }
    });
    
    // 6. Manejador para actualizar los almacenes según el Tipo de Movimiento
    DOMElements.tipoMovimiento.addEventListener('change', () => {
        const tipo = DOMElements.tipoMovimiento.value;
        if (tipo === 'ENTRADA') {
            DOMElements.almacenOrigen.value = ''; // Origen nulo (proveedor, etc.)
            DOMElements.almacenOrigen.disabled = true;
            DOMElements.almacenDestino.disabled = false;
        } else if (tipo === 'SALIDA') {
            DOMElements.almacenOrigen.disabled = false;
            DOMElements.almacenDestino.disabled = false; // Podría ser obligatorio Origen != Destino
        }
    });
}


// =============================================================
// VI. INICIALIZACIÓN DEL MÓDULO
// =============================================================

async function initMovimientoModule() {
    // 1. Cargar datos necesarios
    productosCargados = await cargarProductos();
    
    // 2. Configurar escuchadores
    setupEventListeners();
    
    // 3. Inicializar tabla con un producto (opcional, para testear)
    // agregarFilaDetalle(); 
    
    console.log("Módulo Movimiento de Almacén inicializado.");
}

// Ejecutar la inicialización cuando el DOM esté completamente cargado
document.addEventListener('DOMContentLoaded', initMovimientoModule);