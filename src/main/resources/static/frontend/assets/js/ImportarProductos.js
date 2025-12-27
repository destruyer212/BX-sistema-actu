let importando = false;
const MAX_ERRORES_MOSTRAR = 200;

document.addEventListener("DOMContentLoaded", () => {
    const form = document.getElementById("importForm");
    const fileInput = document.getElementById("csvFile");

    if (!form || !fileInput) return;

    fileInput.addEventListener("change", () => clearFileError(fileInput));
    form.addEventListener("submit", (event) => manejarSubmit(event));
});

async function manejarSubmit(event) {
    event.preventDefault();
    if (importando) return;

    const fileInput = document.getElementById("csvFile");
    const dryRunInput = document.getElementById("dryRun");
    const file = fileInput?.files?.[0];

    clearFileError(fileInput);
    resetResultado();

    if (!file) {
        setFileError(fileInput, "Selecciona un archivo CSV para importar");
        return;
    }
    if (!isCsvFile(file)) {
        setFileError(fileInput, "El archivo debe tener extensión .csv");
        return;
    }

    const dryRun = Boolean(dryRunInput?.checked);
    const formData = new FormData();
    formData.append("file", file);

    setLoading(true);
    try {
        const http = await getHttpClient();
        if (!http) {
            throw new Error("Cliente HTTP no disponible");
        }
        const url = `/api/importacion/productos?dryRun=${dryRun ? "true" : "false"}`;
        const response = await http.post(url, formData);
        renderResultado(response?.data || {}, dryRun, file.name);
        showToastSafe(dryRun ? "Validación completada" : "Importación completada", "success");
    } catch (error) {
        const data = error?.response?.data;
        const status = error?.response?.status;
        if (data) {
            renderResultado(data, dryRun, file.name);
            showToastSafe(resolveErrorMessage(data) || "No se pudo completar la importación", "danger");
        } else {
            const fallbackMsg = buildHttpErrorMessage(status) || "No se pudo completar la importación";
            renderResultado({
                totalFilas: 0,
                insertados: 0,
                rechazados: 0,
                errores: [{ mensaje: fallbackMsg }]
            }, dryRun, file.name);
            showToastSafe(fallbackMsg, "danger");
        }
    } finally {
        setLoading(false);
    }
}

function isCsvFile(file) {
    const name = (file?.name || "").toLowerCase();
    if (name.endsWith(".csv")) return true;
    const type = (file?.type || "").toLowerCase();
    return type === "text/csv" || type === "application/vnd.ms-excel";
}

function setFileError(input, message) {
    if (!input) return;
    input.classList.add("is-invalid");
    const error = document.getElementById("csvFileError");
    if (error) {
        error.textContent = message || "Archivo inválido";
    }
}

function clearFileError(input) {
    if (!input) return;
    input.classList.remove("is-invalid");
    const error = document.getElementById("csvFileError");
    if (error) {
        error.textContent = "";
    }
}

function setLoading(state) {
    importando = state;
    const btn = document.getElementById("btnImportarCsv");
    const spinner = document.getElementById("importSpinner");
    const btnText = document.getElementById("importBtnText");
    const fileInput = document.getElementById("csvFile");
    const dryRunInput = document.getElementById("dryRun");

    if (btn) btn.disabled = state;
    if (fileInput) fileInput.disabled = state;
    if (dryRunInput) dryRunInput.disabled = state;
    if (spinner) spinner.classList.toggle("d-none", !state);
    if (btnText) btnText.textContent = state ? "Procesando..." : "Importar CSV";
}

function resetResultado() {
    const resultadoSection = document.getElementById("resultadoSection");
    if (resultadoSection) resultadoSection.classList.add("d-none");
    const erroresSection = document.getElementById("erroresSection");
    if (erroresSection) erroresSection.classList.add("d-none");
    const duplicadosAlert = document.getElementById("duplicadosAlert");
    if (duplicadosAlert) duplicadosAlert.classList.add("d-none");
    const erroresLimitNote = document.getElementById("erroresLimitNote");
    if (erroresLimitNote) erroresLimitNote.textContent = "";
}

function renderResultado(data, dryRun, fileName) {
    const resultadoSection = document.getElementById("resultadoSection");
    if (!resultadoSection) return;

    const totalFilas = toNumber(data?.totalFilas);
    const insertados = toNumber(data?.insertados);
    const rechazados = toNumber(data?.rechazados);
    const effectiveDryRun = typeof data?.dryRun === "boolean" ? data.dryRun : dryRun;
    const errores = Array.isArray(data?.errores) ? data.errores : [];
    const rowErrors = errores.filter((e) => toNumber(e?.fila) > 0);
    const fileErrors = errores.filter((e) => toNumber(e?.fila) <= 0);

    setStat("statTotal", totalFilas);
    setStat("statInsertados", insertados);
    setStat("statRechazados", rechazados);
    setStat("statDryRun", effectiveDryRun ? "true" : "false");

    const alertInfo = buildAlertMessage({ dryRun: effectiveDryRun, errores, fileErrors, fileName });
    const resultadoMensaje = document.getElementById("resultadoMensaje");
    if (resultadoMensaje) {
        resultadoMensaje.className = `alert ${alertInfo.type}`;
        resultadoMensaje.textContent = alertInfo.text;
    }

    const duplicadosAlert = document.getElementById("duplicadosAlert");
    const duplicadosArchivo = rowErrors.filter((e) => e?.codigoError === "DUPLICADO_EN_ARCHIVO");
    const duplicadosBd = rowErrors.filter((e) => e?.codigoError === "DUPLICADO_EN_BD");
    if (duplicadosAlert) {
        if (duplicadosArchivo.length || duplicadosBd.length) {
            const codigosArchivo = new Set(duplicadosArchivo.map((e) => e?.codigoInventario).filter(Boolean));
            const codigosBd = new Set(duplicadosBd.map((e) => e?.codigoInventario).filter(Boolean));
            const msgParts = [];
            if (duplicadosArchivo.length) {
                const count = codigosArchivo.size || duplicadosArchivo.length;
                msgParts.push(`${count} duplicado(s) en archivo (DUPLICADO_EN_ARCHIVO)`);
            }
            if (duplicadosBd.length) {
                const count = codigosBd.size || duplicadosBd.length;
                msgParts.push(`${count} duplicado(s) en BD (DUPLICADO_EN_BD)`);
            }
            duplicadosAlert.textContent = `Duplicados detectados: ${msgParts.join(" y ")}.`;
            duplicadosAlert.classList.remove("d-none");
        } else {
            duplicadosAlert.classList.add("d-none");
        }
    }

    renderErrores(rowErrors);
    resultadoSection.classList.remove("d-none");
}

function buildAlertMessage({ dryRun, errores, fileErrors, fileName }) {
    if (fileErrors.length) {
        const text = fileErrors.map((e) => e?.mensaje).filter(Boolean).join(" ");
        return { type: "alert-danger", text: text || "El archivo no es válido." };
    }
    if (!errores.length) {
        if (dryRun) {
            return { type: "alert-success", text: `Archivo válido${fileName ? ` (${fileName})` : ""}, listo para importar.` };
        }
        return { type: "alert-success", text: `Importación finalizada${fileName ? ` (${fileName})` : ""}.` };
    }
    return {
        type: "alert-warning",
        text: `Se detectaron ${errores.length} error(es). Revisa el detalle por fila.`
    };
}

function resolveErrorMessage(data) {
    if (!data) return "";
    if (typeof data.message === "string" && data.message.trim()) {
        return data.message.trim();
    }
    const firstError = Array.isArray(data.errores) ? data.errores[0] : null;
    if (firstError && typeof firstError.mensaje === "string") {
        return firstError.mensaje;
    }
    return "";
}

function renderErrores(rowErrors) {
    const erroresSection = document.getElementById("erroresSection");
    const erroresBody = document.getElementById("erroresBody");
    const erroresCount = document.getElementById("erroresCount");
    const erroresLimitNote = document.getElementById("erroresLimitNote");

    if (!erroresSection || !erroresBody || !erroresCount) return;

    if (!rowErrors.length) {
        erroresSection.classList.add("d-none");
        erroresBody.innerHTML = '<tr><td colspan="5" class="text-center text-muted">No hay errores</td></tr>';
        if (erroresLimitNote) erroresLimitNote.textContent = "";
        return;
    }

    const totalErrores = rowErrors.length;
    const erroresMostrados = rowErrors.slice(0, MAX_ERRORES_MOSTRAR);

    erroresSection.classList.remove("d-none");
    erroresCount.textContent = `${totalErrores} errores`;
    if (erroresLimitNote) {
        erroresLimitNote.textContent = totalErrores > MAX_ERRORES_MOSTRAR
            ? `Mostrando ${MAX_ERRORES_MOSTRAR} de ${totalErrores}`
            : "";
    }

    erroresBody.innerHTML = erroresMostrados.map((error) => {
        const fila = toNumber(error?.fila) || "-";
        const codigo = error?.codigoInventario || "-";
        const categoria = error?.categoria || "-";
        const campo = error?.campo || "-";
        const codigoError = error?.codigoError || "";
        const mensaje = error?.mensaje || "";
        const rowClass = (codigoError === "DUPLICADO_EN_ARCHIVO" || codigoError === "DUPLICADO_EN_BD")
            ? "table-warning"
            : "";
        return `
            <tr class="${rowClass}">
                <td>${esc(fila)}</td>
                <td>${esc(codigo)}</td>
                <td>${esc(categoria)}</td>
                <td>
                    ${esc(campo)}
                    ${codigoError ? `<div class="text-muted small">${esc(codigoError)}</div>` : ""}
                </td>
                <td>${esc(mensaje)}</td>
            </tr>
        `;
    }).join("");
}

function setStat(id, value) {
    const el = document.getElementById(id);
    if (el) el.textContent = value ?? 0;
}

function toNumber(value) {
    const n = Number(value);
    return Number.isFinite(n) ? n : 0;
}

function esc(value) {
    return String(value ?? "")
        .replaceAll("&", "&amp;")
        .replaceAll("<", "&lt;")
        .replaceAll(">", "&gt;")
        .replaceAll("\"", "&quot;")
        .replaceAll("'", "&#39;");
}

async function getHttpClient() {
    if (window.httpReady) {
        try {
            await window.httpReady;
        } catch (_) {
            // ignore
        }
    }
    return window.http || window.axios || null;
}

function showToastSafe(message, type) {
    if (typeof window.showToast === "function") {
        window.showToast(message, 3500, type);
    }
}

function buildHttpErrorMessage(status) {
    switch (status) {
        case 400:
            return "Solicitud inválida. Revisa el archivo y vuelve a intentar.";
        case 401:
            return "Sesión expirada. Inicia sesión nuevamente.";
        case 403:
            return "No tienes permisos para importar productos.";
        case 500:
            return "Error interno del servidor al importar.";
        default:
            return "";
    }
}
