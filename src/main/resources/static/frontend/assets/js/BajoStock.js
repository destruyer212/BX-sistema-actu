const UMBRAL_STOCK = 10;
let PRODUCTOS_DATA = []; // Variable global para almacenar lo que viene del servidor

document.addEventListener("DOMContentLoaded", async () => {
    if (window.httpReady) await window.httpReady;
    
    // Configurar el buscador
    const inputBusqueda = document.getElementById("buscarProducto");
    if (inputBusqueda) {
        inputBusqueda.addEventListener("input", (e) => {
            const termino = e.target.value.toLowerCase();
            aplicarFiltro(termino);
        });
    }

    cargarBajoStock();
});

/**
 * Carga inicial de datos desde la API
 */
function cargarBajoStock() {
    const bodies = {
        body1: document.getElementById("almacen1Body"),
        body2: document.getElementById("almacen2Body"),
        body3: document.getElementById("almacen3Body")
    };

    // Estado de carga inicial
    Object.values(bodies).forEach(b => {
        if (b) b.innerHTML = '<div class="bajo-stock-item bajo-stock-item--empty text-muted">Cargando...</div>';
    });

    http.get("/api/inventario/productos")
        .then(r => {
            // Guardamos los datos globalmente para poder filtrarlos luego sin volver a llamar a la API
            PRODUCTOS_DATA = Array.isArray(r.data) ? r.data : (r.data?.content || []);
            
            // Primera renderización (sin filtro)
            aplicarFiltro("");
            
            // Actualizar campanita solo si no está gestionada por el header global
            if (!window.__bxHeaderNotificationsManaged) {
                actualizarCampanita(PRODUCTOS_DATA);
            }
        })
        .catch(() => {
            Object.values(bodies).forEach(b => {
                if (b) b.innerHTML = '<div class="bajo-stock-item bajo-stock-item--empty text-danger">No se pudo cargar</div>';
            });
        });
}

/**
 * Filtra los productos globalmente y actualiza los paneles
 */
function aplicarFiltro(termino) {
    const filtrados = PRODUCTOS_DATA.filter(p => {
        const nombre = (p.nombre || "").toLowerCase();
        const codigo = (p.codigoInventario || p.codInventario || "").toLowerCase();
        return nombre.includes(termino) || codigo.includes(termino);
    });

    renderAlmacen(filtrados, "almacen1Body", "stockAlmacen1");
    renderAlmacen(filtrados, "almacen2Body", "stockAlmacen2");
    renderAlmacen(filtrados, "almacen3Body", "stockAlmacen3");
}

/**
 * Dibuja las tarjetas en el panel correspondiente
 */
function renderAlmacen(productos, tbodyId, stockKey) {
    const contenedor = document.getElementById(tbodyId);
    if (!contenedor) return;

    // Solo mostramos los que están bajo el umbral dentro del set (filtrado o total)
    const itemsBajoStock = productos.filter(p => Number(p[stockKey] || 0) < UMBRAL_STOCK);

    if (!itemsBajoStock.length) {
        contenedor.innerHTML = '<div class="bajo-stock-item bajo-stock-item--empty text-success">Sin productos bajo stock</div>';
        return;
    }

    contenedor.innerHTML = itemsBajoStock.map(p => {
        const stock = Number(p[stockKey] || 0);
        const codigo = esc(p.codigoInventario || p.codInventario || "-");
        const nombre = esc(p.nombre || "-");
        return `
            <div class="bajo-stock-item">
                <div class="bajo-stock-item-info">
                    <span class="bajo-stock-item-code">${codigo}</span>
                    <span class="bajo-stock-item-name">${nombre}</span>
                </div>
                <span class="bajo-stock-stock-pill">${fmt(stock)} uds</span>
            </div>
        `;
    }).join("");
}

/**
 * Gestiona la campanita de notificaciones
 */
function actualizarCampanita(productos) {
    const listaUI = document.getElementById('lista-alertas-container');
    const badgeUI = document.getElementById('badge-total-alertas');
    if (!listaUI || !badgeUI) return;

    let alertasHtml = "";
    let contadorTotal = 0;

    const almacenesConfig = [
        { key: 'stockAlmacen1', label: 'Almacén 1' },
        { key: 'stockAlmacen2', label: 'Almacén 2' },
        { key: 'stockAlmacen3', label: 'Almacén 3' }
    ];

    productos.forEach(p => {
        almacenesConfig.forEach(alm => {
            const stock = Number(p[alm.key] || 0);
            if (stock < UMBRAL_STOCK) {
                contadorTotal++;
                alertasHtml += `
                    <li>
                        <a class="dropdown-item p-3 border-bottom d-flex align-items-center gap-3" href="#">
                            <div class="bg-danger text-white rounded px-2 py-1">
                                <i class="bi bi-exclamation-triangle-fill"></i>
                            </div>
                            <div>
                                <small class="text-muted d-block fw-bold">${alm.label.toUpperCase()}</small>
                                <span class="fw-bold d-block text-truncate" style="max-width: 200px;">${esc(p.nombre)}</span>
                                <span class="text-danger small fw-bold">${fmt(stock)} unidades</span>
                            </div>
                        </a>
                    </li>`;
            }
        });
    });

    if (contadorTotal > 0) {
        badgeUI.innerText = contadorTotal;
        badgeUI.style.display = 'block';
        listaUI.innerHTML = alertasHtml;
    } else {
        badgeUI.style.display = 'none';
        listaUI.innerHTML = '<li class="p-3 text-center text-muted">No hay stock bajo</li>';
    }
}

// Funciones de utilidad originales
function fmt(value) {
    const n = Number(value);
    return isNaN(n) ? "-" : n.toLocaleString("es-PE");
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
