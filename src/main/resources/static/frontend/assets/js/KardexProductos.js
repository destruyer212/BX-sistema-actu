let movimientos = [];
let movimientosFiltrados = [];
let almacenes = [];
let movimientosCargados = false;
const filtros = { texto: "", almacenId: "", fechaInicio: null, fechaFin: null, tipo: "" };
let paginaActual = 1;
const pageSize = 7;

document.addEventListener("DOMContentLoaded", async () => {
    if (window.httpReady) {
        await window.httpReady;
    }
    inicializarFiltros();
    await Promise.all([cargarAlmacenes(), cargarMovimientos(true)]);
});

function inicializarFiltros() {
    const filtroTexto = document.getElementById("filtroTexto");
    const filtroAlmacen = document.getElementById("filtroAlmacen");
    const filtroFechaInicio = document.getElementById("filtroFechaInicio");
    const filtroFechaFin = document.getElementById("filtroFechaFin");
    const filtroFechaHoy = document.getElementById("filtroFechaHoy");
    const filtroFecha30 = document.getElementById("filtroFecha30");
    const btnExcel = document.getElementById("btnExcel");
    const btnLimpiar = document.getElementById("btnLimpiarFiltros");

    document.querySelectorAll(".mov-type-toggle").forEach(btn => {
        btn.addEventListener("click", () => toggleTipoMovimiento(btn.dataset.type));
    });

    filtroTexto?.addEventListener("input", () => {
        filtros.texto = (filtroTexto.value || "").trim();
        aplicarFiltrosLocales();
    });

    filtroAlmacen?.addEventListener("change", () => {
        filtros.almacenId = filtroAlmacen.value || "";
        aplicarFiltrosLocales();
    });

    filtroFechaInicio?.addEventListener("change", () => {
        filtros.fechaInicio = filtroFechaInicio.value || null;
        validarRangoFechas();
        aplicarFiltrosLocales();
    });

    filtroFechaFin?.addEventListener("change", () => {
        filtros.fechaFin = filtroFechaFin.value || null;
        validarRangoFechas();
        aplicarFiltrosLocales();
    });

    filtroFechaHoy?.addEventListener("click", () => setRangoRapidoFecha("hoy"));
    filtroFecha30?.addEventListener("click", () => setRangoRapidoFecha("30"));
    btnExcel?.addEventListener("click", exportarExcel);
    btnLimpiar?.addEventListener("click", limpiarFiltros);
}

function cargarAlmacenes() {
    return http.get("/api/almacenes")
        .then(r => {
            almacenes = r.data || [];
            const select = document.getElementById("filtroAlmacen");
            if (!select) return;
            select.innerHTML = '<option value="">Todos</option>' + almacenes.map(a =>
                `<option value="${esc(a.id)}">${esc(a.nombre || ("Almacén " + a.id))}</option>`
            ).join("");
        })
        .catch(() => {
            // mantener opción por defecto
        });
}

function cargarMovimientos(force) {
    if (movimientosCargados && !force) {
        aplicarFiltrosLocales();
        return Promise.resolve();
    }

    const tbody = document.getElementById("kardexBody");
    if (tbody) {
        tbody.innerHTML = '<tr><td colspan="9" class="text-center text-muted py-4">Cargando movimientos...</td></tr>';
    }

    const params = {};

    return http.get("/api/movimientos", { params })
        .then(r => {
            movimientos = Array.isArray(r.data) ? r.data : (r.data?.content || []);
            movimientosCargados = true;
            aplicarFiltrosLocales();
        })
        .catch(() => renderError("No se pudieron cargar los movimientos"));
}

function aplicarFiltrosLocales() {
    const texto = (filtros.texto || "").toLowerCase();
    movimientosFiltrados = movimientos.filter(mov => {
        if (filtros.almacenId && String(mov.almacenId || "") !== String(filtros.almacenId)) {
            return false;
        }
        if (filtros.tipo) {
            const slug = obtenerSlugTipo(mov.tipoMovimiento);
            if (slug !== filtros.tipo) return false;
        }
        if (filtros.fechaInicio) {
            const movDate = mov.fechaMovimiento ? new Date(mov.fechaMovimiento) : null;
            if (!movDate || movDate < new Date(filtros.fechaInicio)) return false;
        }
        if (filtros.fechaFin) {
            const movDate = mov.fechaMovimiento ? new Date(mov.fechaMovimiento) : null;
            if (!movDate || movDate > ajustarFinDia(new Date(filtros.fechaFin))) return false;
        }
        if (!texto) return true;
        const campos = [
            mov.producto,
            mov.codigoInventario,
            mov.detalle,
            mov.motivo,
            mov.tipoMovimiento,
            mov.almacen
        ].map(v => (v || "").toString().toLowerCase());
        return campos.some(c => c.includes(texto));
    });
    paginaActual = 1;
    renderTabla();
}

function renderTabla() {
    const tbody = document.getElementById("kardexBody");
    if (!tbody) return;
    if (!movimientosFiltrados.length) {
        tbody.innerHTML = '<tr><td colspan="9" class="text-center text-muted py-4">Sin movimientos para los filtros seleccionados.</td></tr>';
        renderPaginacion(0);
        return;
    }

    const totalPaginas = Math.max(1, Math.ceil(movimientosFiltrados.length / pageSize));
    if (paginaActual > totalPaginas) paginaActual = totalPaginas;
    const start = (paginaActual - 1) * pageSize;
    const pageData = movimientosFiltrados.slice(start, start + pageSize);

    tbody.innerHTML = pageData.map(mov => {
        const tipoSlug = obtenerSlugTipo(mov.tipoMovimiento);
        const entrada = mov.direccion ? mov.direccion.toLowerCase() === "entrada" : !!mov.entrada;
        const entradaCantidad = entrada ? fmtNumero(mov.cantidad) : "-";
        const salidaCantidad = entrada ? "-" : fmtNumero(mov.cantidad);
        const stockClass = mov.stockResultante == null ? "" :
            mov.stockResultante > 0 ? "text-success fw-bold" :
            mov.stockResultante < 0 ? "text-danger fw-bold" : "text-warning fw-bold";

        return `
            <tr>
                <td>
                    <div class="fw-semibold">${esc(mov.producto || "-")}</div>
                    <div class="small text-muted">${esc(mov.codigoInventario || "")}</div>
                </td>
                <td>${renderMovimientoDetalle(mov)}</td>
                <td class="text-center">
                    <span class="almacen-badge ${mov.almacenId === 2 ? "almacen-2" : "almacen-1"}">
                        ${esc(mov.almacen || "-")}
                    </span>
                </td>
                <td>${fmtFecha(mov.fechaMovimiento)}</td>
                <td>
                    <span class="mov-type-badge ${tipoSlug}">
                        ${iconoTipo(tipoSlug)}
                        <span class="mov-type-text">
                            <span class="mov-type-name">${esc(mov.tipoMovimiento || "-")}</span>
                            <small>${entrada ? "Entrante" : "Saliente"}</small>
                        </span>
                    </span>
                </td>
                <td class="text-center ${entrada ? "fw-bold text-success" : ""}">${entradaCantidad}</td>
                <td class="text-center ${entrada ? "" : "fw-bold text-danger"}">${salidaCantidad}</td>
                <td class="text-center text-muted">${mov.stockAnterior == null ? "-" : fmtNumero(mov.stockAnterior)}</td>
                <td class="text-center ${stockClass}">${mov.stockResultante == null ? "-" : fmtNumero(mov.stockResultante)}</td>
            </tr>
        `;
    }).join("");

    renderPaginacion(totalPaginas);
}

function renderError(msg) {
    const tbody = document.getElementById("kardexBody");
    if (!tbody) return;
    tbody.innerHTML = `<tr><td colspan="9" class="text-center text-danger py-4">${esc(msg || "Error")}</td></tr>`;
}

function obtenerSlugTipo(tipo) {
    const t = (tipo || "").toString().toLowerCase();
    if (t.includes("venta")) return "mov-sale";
    if (t.includes("traslado") || t.includes("transfer")) return "mov-transfer";
    if (t.includes("ajuste")) return "mov-adjust";
    if (t.includes("inventario")) return "mov-inventory";
    if (t.includes("salida") || t.includes("egreso")) return "mov-out";
    return "mov-in";
}

function iconoTipo(slug) {
    switch (slug) {
        case "mov-sale": return '<i class="bi bi-bag-check-fill"></i>';
        case "mov-transfer": return '<i class="bi bi-arrow-left-right"></i>';
        case "mov-adjust": return '<i class="bi bi-sliders"></i>';
        case "mov-inventory": return '<i class="bi bi-clipboard-check-fill"></i>';
        case "mov-out": return '<i class="bi bi-arrow-up-circle-fill"></i>';
        default: return '<i class="bi bi-arrow-down-circle-fill"></i>';
    }
}

function fmtFecha(fechaIso) {
    if (!fechaIso) return "-";
    const d = new Date(fechaIso);
    if (Number.isNaN(d.getTime())) return "-";
    return d.toLocaleDateString("es-PE");
}

function fmtNumero(valor) {
    const n = Number(valor);
    if (Number.isNaN(n)) return "-";
    return n.toLocaleString("es-PE");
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

function setRangoRapidoFecha(rango) {
    const filtroFechaInicio = document.getElementById("filtroFechaInicio");
    const filtroFechaFin = document.getElementById("filtroFechaFin");
    const filtroFechaHoy = document.getElementById("filtroFechaHoy");
    const filtroFecha30 = document.getElementById("filtroFecha30");

    const yaActivo = (rango === "hoy" && filtroFechaHoy?.classList.contains("active"))
        || (rango === "30" && filtroFecha30?.classList.contains("active"));

    if (yaActivo) {
        filtros.fechaInicio = null;
        filtros.fechaFin = null;
        if (filtroFechaInicio) filtroFechaInicio.value = "";
        if (filtroFechaFin) filtroFechaFin.value = "";
        filtroFechaHoy?.classList.remove("active");
        filtroFecha30?.classList.remove("active");
        cargarMovimientos();
        return;
    }

    const hoy = new Date();
    const inicio = new Date();
    const manana = new Date();
    manana.setDate(hoy.getDate() + 1);
    if (rango === "hoy") {
        filtros.fechaInicio = hoy.toISOString().slice(0, 10);
        filtros.fechaFin = manana.toISOString().slice(0, 10);
    } else {
        inicio.setDate(hoy.getDate() - 29);
        filtros.fechaInicio = inicio.toISOString().slice(0, 10);
        filtros.fechaFin = manana.toISOString().slice(0, 10);
    }

    if (filtroFechaInicio) filtroFechaInicio.value = filtros.fechaInicio;
    if (filtroFechaFin) filtroFechaFin.value = filtros.fechaFin;
    filtroFechaHoy?.classList.toggle("active", rango === "hoy");
    filtroFecha30?.classList.toggle("active", rango === "30");
    validarRangoFechas();
    aplicarFiltrosLocales();
}

function limpiarFiltros() {
    filtros.texto = "";
    filtros.almacenId = "";
    filtros.fechaInicio = null;
    filtros.fechaFin = null;
    filtros.tipo = "";

    const filtroTexto = document.getElementById("filtroTexto");
    const filtroAlmacen = document.getElementById("filtroAlmacen");
    const filtroFechaInicio = document.getElementById("filtroFechaInicio");
    const filtroFechaFin = document.getElementById("filtroFechaFin");
    const filtroFechaHoy = document.getElementById("filtroFechaHoy");
    const filtroFecha30 = document.getElementById("filtroFecha30");

    if (filtroTexto) filtroTexto.value = "";
    if (filtroAlmacen) filtroAlmacen.value = "";
    if (filtroFechaInicio) filtroFechaInicio.value = "";
    if (filtroFechaFin) filtroFechaFin.value = "";
    if (filtroFechaHoy) filtroFechaHoy.classList.remove("active");
    if (filtroFecha30) filtroFecha30.classList.remove("active");

    document.querySelectorAll(".mov-type-toggle").forEach(btn => btn.classList.remove("active"));
    aplicarFiltrosLocales();
}

function validarRangoFechas() {
    const inicioInput = document.getElementById("filtroFechaInicio");
    const finInput = document.getElementById("filtroFechaFin");
    if (!inicioInput || !finInput) return;
    const inicioVal = inicioInput.value;
    const finVal = finInput.value;
    if (inicioVal && finVal && new Date(inicioVal) > new Date(finVal)) {
        finInput.value = inicioVal;
        filtros.fechaFin = inicioVal;
    }
    if (inicioVal) finInput.min = inicioVal;
    if (finVal) inicioInput.max = finVal;
}

function ajustarFinDia(date) {
    const d = new Date(date);
    d.setHours(23, 59, 59, 999);
    return d;
}

function exportarExcel() {
    if (!movimientosFiltrados.length) {
        notificar("No hay datos para exportar");
        return;
    }

    const headers = ["Producto", "Código", "Movimiento", "Almacén", "Fecha", "Tipo", "Entrada", "Salida", "Stock Anterior", "Stock"];
    const filas = movimientosFiltrados.map(m => [
        m.producto || "",
        m.codigoInventario || "",
        buildMovimientoTextoExport(m),
        m.almacen || "",
        fmtFecha(m.fechaMovimiento),
        m.tipoMovimiento || "",
        m.entrada ? fmtNumero(m.cantidad) : "",
        m.entrada ? "" : fmtNumero(m.cantidad),
        m.stockAnterior == null ? "" : fmtNumero(m.stockAnterior),
        m.stockResultante == null ? "" : fmtNumero(m.stockResultante)
    ]);

    const tablaHtml = `
        <table border="1">
            <tr>${headers.map(h => `<th>${esc(h)}</th>`).join("")}</tr>
            ${filas.map(row => `<tr>${row.map(col => `<td>${esc(col ?? "")}</td>`).join("")}</tr>`).join("")}
        </table>
    `;

    const blob = new Blob(
        [`<html><head><meta charset="UTF-8"></head><body>${tablaHtml}</body></html>`],
        { type: "application/vnd.ms-excel" }
    );
    const url = URL.createObjectURL(blob);
    const link = document.createElement("a");
    link.href = url;
    link.download = "kardex.xls";
    document.body.appendChild(link);
    link.click();
    document.body.removeChild(link);
    URL.revokeObjectURL(url);
}

function toggleTipoMovimiento(slug) {
    filtros.tipo = filtros.tipo === slug ? "" : slug;
    document.querySelectorAll(".mov-type-toggle").forEach(btn => {
        btn.classList.toggle("active", btn.dataset.type === filtros.tipo);
    });
    paginaActual = 1;
    aplicarFiltrosLocales();
}

function renderMovimientoDetalle(mov) {
    const base = esc(mov.detalle || mov.motivo || "-");
    const isTraslado = obtenerSlugTipo(mov.tipoMovimiento) === "mov-transfer";
    if (!isTraslado) return `<div>${base}</div>`;
    const rol = (mov.direccion || "").toLowerCase() === "salida" ? "ORIGEN" : "DESTINO";
    const rolClass = rol === "ORIGEN" ? "rol-traslado rol-origen" : "rol-traslado rol-destino";
    return `
        <div class="d-flex flex-column gap-1">
            <span class="${rolClass}">${rol}</span>
            <span>${base}</span>
        </div>
    `;
}

function buildMovimientoTextoExport(mov) {
    const base = mov.detalle || mov.motivo || "";
    if (obtenerSlugTipo(mov.tipoMovimiento) !== "mov-transfer") return base;
    const rol = (mov.direccion || "").toLowerCase() === "salida" ? "ORIGEN" : "DESTINO";
    return `${rol}: ${base}`;
}

function renderPaginacion(totalPaginas) {
    const pag = document.getElementById("kardexPagination");
    if (!pag) return;
    if (totalPaginas <= 1) {
        pag.innerHTML = "";
        return;
    }

    const prevDisabled = paginaActual === 1 ? "disabled" : "";
    const nextDisabled = paginaActual === totalPaginas ? "disabled" : "";

    const pageItems = [];
    for (let i = 1; i <= totalPaginas; i++) {
        pageItems.push(`
            <li class="page-item ${i === paginaActual ? "active" : ""}">
                <a class="page-link" href="#" data-page="${i}">${i}</a>
            </li>
        `);
    }

    pag.innerHTML = `
        <li class="page-item ${prevDisabled}"><a class="page-link" href="#" data-page="${paginaActual - 1}">&laquo;</a></li>
        ${pageItems.join("")}
        <li class="page-item ${nextDisabled}"><a class="page-link" href="#" data-page="${paginaActual + 1}">&raquo;</a></li>
    `;

    pag.querySelectorAll("a[data-page]").forEach(a => {
        a.addEventListener("click", (e) => {
            e.preventDefault();
            const target = Number(a.dataset.page);
            if (isNaN(target) || target < 1 || target > totalPaginas || target === paginaActual) return;
            paginaActual = target;
            renderTabla();
        });
    });
}

function notificar(msg) {
    if (typeof window.showToast === "function") {
        window.showToast(msg, 4000);
    } else {
        alert(msg);
    }
}
