const SUNAT_LISTA_ESTADO = "EMITIDA";
const ESTADOS_ANULADOS = new Set(["ANULADO_POR_BAJA", "ANULADO_POR_NC"]);
const sunatCache = new Map();
const sunatRowLoading = new Set();
let sunatDebugModal;
let sunatDebugState = { id: null, data: null };
let bajaModalInstance;
let bajaContext = null;

document.addEventListener("DOMContentLoaded", () => {
  const refreshBtn = document.getElementById("sunatRefreshBtn");
  if (refreshBtn) {
    refreshBtn.addEventListener("click", cargarSunat);
  }
  const exportBtn = document.getElementById("sunatExportPdfBtn");
  if (exportBtn) {
    exportBtn.addEventListener("click", exportarSunatPdf);
  }
  const modalEl = document.getElementById("sunatDebugModal");
  if (modalEl && window.bootstrap?.Modal) {
    sunatDebugModal = new bootstrap.Modal(modalEl);
  }
  const bajaModalEl = document.getElementById("bajaSunatModal");
  if (bajaModalEl && window.bootstrap?.Modal) {
    bajaModalInstance = bootstrap.Modal.getOrCreateInstance(bajaModalEl);
  }
  document.getElementById("bajaConfirmBtn")?.addEventListener("click", enviarBajaDesdeModal);
  cargarSunat();
});

async function cargarSunat() {
  const estadoEl = document.getElementById("sunatEstado");
  const grid = document.getElementById("sunatCardGrid");
  if (!grid) return;
  estadoEl.textContent = "Cargando documentos SUNAT...";
  grid.innerHTML = '<div class="sunat-item-card sunat-item-card--empty text-muted text-center">Cargando...</div>';
  try {
    const [compResult, ncResult, ndResult] = await Promise.allSettled([
      window.http.get("/api/comprobantes"),
      window.http.get("/api/notas-credito"),
      window.http.get("/api/notas-debito")
    ]);
    const comprobantes = extractList(compResult);
    const notasCredito = extractList(ncResult);
    const notasDebito = extractList(ndResult);
    console.info("[SUNAT] NC size", notasCredito.length, notasCredito[0]);
    console.info("[SUNAT] ND size", notasDebito.length, notasDebito[0]);
    const normalizados = [
      ...normalizarComprobantes(comprobantes),
      ...normalizarNotas(notasCredito, "NOTA_CREDITO"),
      ...normalizarNotas(notasDebito, "NOTA_DEBITO")
    ];
    normalizados.sort((a, b) => {
      const da = new Date(a.fechaEnvioSunat || a.fechaEmisionReal || a.fechaEmision || 0).getTime();
      const db = new Date(b.fechaEnvioSunat || b.fechaEmisionReal || b.fechaEmision || 0).getTime();
      if (da !== db) return db - da;
      return (b.id || 0) - (a.id || 0);
    });
    console.info("[SUNAT] rows final", normalizados.length);
    renderSunatTabla(normalizados);
    estadoEl.textContent = normalizados.length ? "" : "Sin documentos emitidos.";
  } catch (e) {
    console.error("Error cargando SUNAT", e?.response || e);
    estadoEl.textContent = e?.response?.data?.message || "No se pudieron cargar los documentos";
    grid.innerHTML = '<div class="sunat-item-card sunat-item-card--empty text-danger text-center">Error al cargar</div>';
  }
}

function extractList(result) {
  if (result.status !== "fulfilled") return [];
  const data = result.value?.data;
  if (Array.isArray(data)) return data;
  if (Array.isArray(data?.content)) return data.content;
  if (Array.isArray(data?.data)) return data.data;
  console.warn("[SUNAT] payload shape inesperado:", data);
  return [];
}

function normalizarComprobantes(lista) {
  return lista
    .map(item => ({
      key: buildKey(item?.id, item?.tipo || "COMPROBANTE"),
      id: item?.id,
      tipoDocumento: item?.tipo || null,
      tipo: item?.tipo || null,
      numero: item?.numero,
      serie: item?.serie,
      correlativo: item?.correlativo,
      fechaEmision: item?.fechaEmisionReal || item?.fechaEmision,
      clienteNombre: item?.clienteNombre,
      clienteDocTipo: item?.clienteDocTipo,
      clienteDocNro: item?.clienteDocNro || item?.clienteDocumento,
      sunatEstado: item?.sunatEstado,
      sunatMensaje: item?.sunatMensaje,
      fechaEnvioSunat: item?.fechaEnvioSunat,
      fechaRespuestaSunat: item?.fechaRespuestaSunat,
      sunatBajaEstado: item?.sunatBajaEstado,
      sunatBajaTicket: item?.sunatBajaTicket,
      sunatBajaMensaje: item?.sunatBajaMensaje,
      fechaEnvioBaja: item?.fechaEnvioBaja,
      fechaRespuestaBaja: item?.fechaRespuestaBaja,
      total: item?.total,
      estado: item?.estado
    }));
}

function normalizarNotas(lista, tipoDocumento) {
  return lista
    .map(item => ({
      key: buildKey(item?.id, tipoDocumento),
      id: item?.id,
      tipoDocumento,
      tipo: tipoDocumento,
      numero: item?.numero,
      serie: item?.serie,
      correlativo: item?.correlativo,
      fechaEmision: item?.fechaEmision,
      clienteNombre: item?.clienteNombre,
      clienteDocTipo: item?.clienteDocTipo,
      clienteDocNro: item?.clienteDocNro || item?.clienteDocumento,
      sunatEstado: item?.sunatEstado,
      sunatMensaje: item?.sunatMensaje,
      fechaEnvioSunat: item?.fechaEnvioSunat,
      fechaRespuestaSunat: item?.fechaRespuestaSunat,
      total: item?.total,
      estado: item?.estado
    }));
}

function buildKey(id, tipoDocumento) {
  if (id == null) return "";
  return `${tipoDocumento}:${id}`;
}

function renderSunatTabla(lista) {
  const grid = document.getElementById("sunatCardGrid");
  if (!grid) return;
  if (!lista.length) {
    grid.innerHTML = '<div class="sunat-item-card sunat-item-card--empty text-muted text-center">Sin comprobantes</div>';
    return;
  }
  sunatCache.clear();
  lista.forEach(item => {
    if (item?.key) {
      sunatCache.set(item.key, item);
    }
  });
  grid.innerHTML = lista.map(item => {
    const numero = obtenerNumeroDisplay(item);
    const fechaEmision = formatearFechaHora(item.fechaEmisionReal || item.fechaEmision);
    const estado = renderSunatEstado(item.sunatEstado);
    const estadoEnvio = renderEstadoEnvio(item);
    const baja = renderBajaCell(item);
    const mensaje = truncarTexto(item.sunatMensaje, 40);
    const envio = formatearFechaHora(item.fechaEnvioSunat);
    const respuesta = formatearFechaHora(item.fechaRespuestaSunat);
    const accion = renderAccionSunat(item);
    const cliente = renderClienteSunat(item);
    const tipo = esc(item.tipoDocumento || item.tipo || "-");
    return `
      <div class="sunat-item-card" data-key="${item.key}">
        <div class="sunat-item-header">
          <div class="sunat-item-heading">
            <div class="sunat-item-number">${esc(numero)}</div>
            <div class="sunat-item-subtitle">${tipo} · ${esc(fechaEmision)}</div>
          </div>
          <div class="sunat-item-badges">
            <div data-sunat-field="estado">${estado}</div>
            <div data-sunat-field="estado-envio">${estadoEnvio}</div>
          </div>
        </div>
        <div class="sunat-item-meta">
          <div class="sunat-meta-row sunat-meta-row--full">
            <span class="sunat-meta-label">Cliente</span>
            <div class="sunat-meta-value">${cliente}</div>
          </div>
          <div class="sunat-meta-row sunat-meta-row--full">
            <span class="sunat-meta-label">Baja SUNAT</span>
            <div class="sunat-meta-value sunat-meta-rich" data-sunat-field="baja">${baja}</div>
          </div>
          <div class="sunat-meta-row sunat-meta-row--full">
            <span class="sunat-meta-label">Mensaje SUNAT</span>
            <div class="sunat-meta-value sunat-meta-message" data-sunat-field="mensaje" title="${esc(mensaje.full)}">${esc(mensaje.short)}</div>
          </div>
          <div class="sunat-meta-row">
            <span class="sunat-meta-label">Fecha envío</span>
            <div class="sunat-meta-value" data-sunat-field="fecha-envio">${esc(envio)}</div>
          </div>
          <div class="sunat-meta-row">
            <span class="sunat-meta-label">Fecha respuesta</span>
            <div class="sunat-meta-value" data-sunat-field="fecha-respuesta">${esc(respuesta)}</div>
          </div>
        </div>
        <div class="sunat-item-actions" data-sunat-field="acciones">${accion}</div>
      </div>
    `;
  }).join("");
}

function renderAccionSunat(item) {
  const numero = esc(obtenerNumeroDisplay(item));
  const tipoDocumento = item.tipoDocumento || item.tipo;
  const esNota = tipoDocumento === "NOTA_CREDITO" || tipoDocumento === "NOTA_DEBITO";
  const estadoDoc = String(item.estado || "").toUpperCase();
  const sunatEstado = String(item.sunatEstado || "").toUpperCase();
  const estadoEnvio = resolveEstadoEnvio(item);

  if (estadoEnvio === "ANULADA") {
    return `<span class="badge bg-secondary">Anulado</span>`;
  }
  if (estadoEnvio === "BORRADOR") {
    return `<span class="text-muted" title="Primero emite">-</span>`;
  }

  const enviarLabel = estadoEnvio === "RECHAZADA" ? "Reintentar" : "Enviar a SUNAT";
  const enviarBtn = `
    <button class="btn btn-sm btn-outline-warning me-1" onclick="enviarSunat('${item.key}', '${tipoDocumento}', ${item.id}, this)" data-numero="${numero}">
      <span class="sunat-btn-text">${enviarLabel}</span>
    </button>
  `;
  const verBtn = `
    <button class="btn btn-sm btn-outline-primary me-1" onclick="verSunat(${item.id})" title="Ver SUNAT">
      <i class="bi bi-eye"></i>
    </button>
  `;

  const bajaEstado = String(item.sunatBajaEstado || "").toUpperCase();
  const bajaTicket = item.sunatBajaTicket || "";
  const bajaPendiente = bajaEstado === "PENDIENTE" || (!bajaEstado && bajaTicket);
  const bajaRechazada = bajaEstado === "RECHAZADA";
  const bajaAceptada = bajaEstado === "ACEPTADA";
  const puedeBaja = !esNota && estadoDoc === SUNAT_LISTA_ESTADO && sunatEstado === "ACEPTADA" && !bajaPendiente && !bajaAceptada;
  const bajaBtn = puedeBaja
    ? `<button class="btn btn-sm btn-outline-danger me-1" onclick="abrirBajaModal('${item.key}')" title="Dar de baja">
        <i class="bi bi-x-circle"></i>
      </button>`
    : "";
  const bajaConsultarBtn = !esNota && bajaTicket && (bajaPendiente || bajaRechazada)
    ? `<button class="btn btn-sm btn-outline-warning me-1" onclick="consultarBajaSunat('${item.key}', this)" title="Consultar BAJA">
        <i class="bi bi-clock-history"></i>
      </button>`
    : "";
  const bajaCdrBtn = !esNota && bajaAceptada
    ? `<button class="btn btn-sm btn-outline-success me-1" onclick="descargarBajaCdr('${item.key}', this)" title="Descargar CDR baja">
        <i class="bi bi-download"></i>
      </button>`
    : "";
  const bajaXmlBtn = !esNota && bajaTicket
    ? `<button class="btn btn-sm btn-outline-secondary me-1" onclick="descargarBajaXml('${item.key}', this)" title="Descargar XML baja">
        <i class="bi bi-filetype-xml"></i>
      </button>`
    : "";
  const bajaZipBtn = !esNota && bajaTicket
    ? `<button class="btn btn-sm btn-outline-secondary me-1" onclick="descargarBajaZip('${item.key}', this)" title="Descargar ZIP baja">
        <i class="bi bi-file-earmark-zip"></i>
      </button>`
    : "";

  if (estadoEnvio === "ENVIADA") {
    return `<span class="badge bg-warning text-dark">Pendiente</span>`;
  }
  if (estadoEnvio === "LISTA_PARA_ENVIAR") {
    return enviarBtn;
  }
  if (estadoEnvio === "RECHAZADA") {
    return esNota ? enviarBtn : `${verBtn}${enviarBtn}`;
  }
  if (estadoEnvio === "ACEPTADA") {
    if (esNota) {
      return "-";
    }
    return `${verBtn}${bajaConsultarBtn}${bajaCdrBtn}${bajaXmlBtn}${bajaZipBtn}${bajaBtn}` || "-";
  }
  return "<span class=\"text-muted\">-</span>";
}

function resolveSunatEndpoint(tipoDocumento, id) {
  if (tipoDocumento === "NOTA_CREDITO") {
    return `/api/notas-credito/${id}/enviar-sunat`;
  }
  if (tipoDocumento === "NOTA_DEBITO") {
    return `/api/notas-debito/${id}/enviar-sunat`;
  }
  return `/api/comprobantes/${id}/enviar-sunat`;
}

function normalizarRespuestaSunat(data, tipoDocumento) {
  return {
    tipoDocumento,
    tipo: tipoDocumento,
    numero: data?.numero,
    serie: data?.serie,
    correlativo: data?.correlativo,
    sunatEstado: data?.sunatEstado,
    sunatMensaje: data?.sunatMensaje,
    fechaEnvioSunat: data?.fechaEnvioSunat,
    fechaRespuestaSunat: data?.fechaRespuestaSunat
  };
}

async function enviarSunat(key, tipoDocumento, id, btn) {
  const numero = btn?.dataset?.numero || id;
  const ok = await uiConfirm({
    title: "Enviar a SUNAT",
    message: `¿Enviar a SUNAT el comprobante ${numero}?`,
    confirmText: "Enviar",
    cancelText: "Cancelar",
    variant: "warning"
  });
  if (!ok) return;
  if (btn) {
    btn.disabled = true;
    btn.innerHTML = '<span class="spinner-border spinner-border-sm me-1"></span>Enviando';
  }
  try {
    const token = window.AuthGuard?.getToken ? AuthGuard.getToken() : localStorage.getItem("AUTH_TOKEN");
    const config = token ? { headers: { Authorization: `Bearer ${token}` } } : undefined;
    const endpoint = resolveSunatEndpoint(tipoDocumento, id);
    const resp = await window.http.post(endpoint, null, config);
    const data = resp.data || {};
    if (data.sunatEstado === "ACEPTADA") {
      toastSuccess("Enviado y ACEPTADO por SUNAT");
    } else {
      toastError(`SUNAT rechazó: ${data.sunatMensaje || "Error"}`);
    }
    actualizarFilaSunat(key, normalizarRespuestaSunat(data, tipoDocumento));
  } catch (e) {
    console.error("Error enviando SUNAT", e?.response || e);
    const msg = e?.response?.data?.message
      || "Error al enviar a SUNAT (500). Revisa el log del servidor.";
    toastError(msg);
  } finally {
    if (btn) {
      btn.disabled = false;
      btn.innerHTML = '<span class="sunat-btn-text">Enviar a SUNAT</span>';
    }
  }
}

function actualizarFilaSunat(key, data) {
  const card = document.querySelector(`.sunat-item-card[data-key="${key}"]`);
  if (!card) {
    cargarSunat();
    return;
  }
  const existente = sunatCache.get(key) || {};
  const merged = { ...existente, ...data, key };
  sunatCache.set(key, merged);
  const estadoCell = card.querySelector('[data-sunat-field="estado"]');
  const estadoEnvioCell = card.querySelector('[data-sunat-field="estado-envio"]');
  const bajaCell = card.querySelector('[data-sunat-field="baja"]');
  const mensajeCell = card.querySelector('[data-sunat-field="mensaje"]');
  const envioCell = card.querySelector('[data-sunat-field="fecha-envio"]');
  const respuestaCell = card.querySelector('[data-sunat-field="fecha-respuesta"]');
  const accionCell = card.querySelector('[data-sunat-field="acciones"]');

  if (estadoCell) estadoCell.innerHTML = renderSunatEstado(merged.sunatEstado);
  if (estadoEnvioCell) estadoEnvioCell.innerHTML = renderEstadoEnvio(merged);
  if (bajaCell) bajaCell.innerHTML = renderBajaCell(merged);
  if (mensajeCell) {
    const mensaje = truncarTexto(merged.sunatMensaje, 40);
    mensajeCell.textContent = mensaje.short;
    mensajeCell.title = mensaje.full;
  }
  if (envioCell) envioCell.textContent = formatearFechaHora(merged.fechaEnvioSunat);
  if (respuestaCell) respuestaCell.textContent = formatearFechaHora(merged.fechaRespuestaSunat);
  if (accionCell) accionCell.innerHTML = renderAccionSunat(merged);
}

function abrirBajaModal(key) {
  const item = sunatCache.get(key);
  if (!item) {
    toastError("No se encontró el comprobante.");
    return;
  }
  if (!bajaModalInstance && window.bootstrap?.Modal) {
    const modalEl = document.getElementById("bajaSunatModal");
    if (modalEl) {
      bajaModalInstance = bootstrap.Modal.getOrCreateInstance(modalEl);
    }
  }
  bajaContext = {
    key,
    id: item.id,
    numero: obtenerNumeroDisplay(item)
  };
  limpiarBajaModal();
  const label = document.getElementById("bajaComprobanteLabel");
  if (label) {
    label.textContent = bajaContext.numero || `#${bajaContext.id}`;
  }
  bajaModalInstance?.show();
}

function limpiarBajaModal() {
  const motivo = document.getElementById("bajaMotivo");
  const error = document.getElementById("bajaMotivoError");
  const general = document.getElementById("bajaModalError");
  const check = document.getElementById("bajaConfirmCheck");
  if (motivo) motivo.value = "";
  if (error) error.textContent = "";
  if (general) general.textContent = "";
  if (check) check.checked = false;
}

async function enviarBajaDesdeModal() {
  if (!bajaContext?.id) return;
  const motivoInput = document.getElementById("bajaMotivo");
  const error = document.getElementById("bajaMotivoError");
  const general = document.getElementById("bajaModalError");
  const check = document.getElementById("bajaConfirmCheck");
  const btn = document.getElementById("bajaConfirmBtn");
  if (error) error.textContent = "";
  if (general) general.textContent = "";
  const motivo = (motivoInput?.value || "").trim();
  if (!motivo) {
    if (error) error.textContent = "Motivo es obligatorio.";
    return;
  }
  if (motivo.length < 5) {
    if (error) error.textContent = "Motivo debe tener al menos 5 caracteres.";
    return;
  }
  if (motivo.length > 255) {
    if (error) error.textContent = "Motivo supera 255 caracteres.";
    return;
  }
  if (!check?.checked) {
    if (general) general.textContent = "Confirma la baja antes de continuar.";
    return;
  }
  if (btn) {
    btn.disabled = true;
    btn.innerHTML = '<span class="spinner-border spinner-border-sm me-1"></span>Enviando';
  }
  setRowLoading(bajaContext.key, true);
  try {
    const resp = await window.http.post(`/api/sunat/comprobantes/${bajaContext.id}/baja`, { motivo });
    const data = resp.data || {};
    actualizarFilaSunat(bajaContext.key, normalizarRespuestaBaja(data));
    const numero = data.numero || bajaContext.numero || bajaContext.id;
    if (data.sunatBajaTicket) {
      toastSuccess(`Baja enviada. Ticket: ${data.sunatBajaTicket}`);
    } else {
      toastSuccess(`Baja enviada: ${numero}`);
    }
    bajaModalInstance?.hide();
  } catch (e) {
    console.error("Error dando de baja comprobante", e?.response || e);
    const msg = e?.response?.data?.message || "No se pudo dar de baja el comprobante";
    if (general) {
      general.textContent = msg;
    } else {
      toastError(msg);
    }
  } finally {
    setRowLoading(bajaContext.key, false);
    if (btn) {
      btn.disabled = false;
      btn.innerHTML = "Dar de baja";
    }
  }
}

async function consultarBajaSunat(key, btn) {
  const item = sunatCache.get(key);
  if (!item?.id) return;
  const originalHtml = btn?.innerHTML || "";
  if (btn) {
    btn.disabled = true;
    btn.innerHTML = '<span class="spinner-border spinner-border-sm me-1"></span>Consultando';
  }
  setRowLoading(key, true);
  try {
    const resp = await window.http.post(`/api/sunat/baja/${item.id}/consultar`);
    const data = resp.data || {};
    actualizarFilaSunat(key, normalizarRespuestaBaja(data));
    const estado = String(data.sunatBajaEstado || "").toUpperCase();
    if (estado === "ACEPTADA") {
      toastSuccess("SUNAT ACEPTÓ la baja");
    } else if (estado === "RECHAZADA") {
      toastError(`SUNAT rechazó la baja: ${data.sunatBajaMensaje || "Sin detalle"}`);
    } else {
      toastSuccess("SUNAT aún en proceso (PENDIENTE)");
    }
  } catch (e) {
    console.error("Error consultando baja SUNAT", e?.response || e);
    const msg = e?.response?.data?.message || "No se pudo consultar la baja";
    toastError(msg);
    if (btn) {
      btn.innerHTML = originalHtml;
    }
  } finally {
    setRowLoading(key, false);
    if (btn) {
      btn.disabled = false;
      btn.innerHTML = originalHtml || "Consultar BAJA";
    }
  }
}

async function descargarBajaCdr(key, btn) {
  const item = sunatCache.get(key);
  if (!item?.id) return;
  const originalHtml = btn?.innerHTML || "";
  if (btn) {
    btn.disabled = true;
    btn.innerHTML = '<span class="spinner-border spinner-border-sm me-1"></span>Descargando';
  }
  setRowLoading(key, true);
  try {
    const resp = await window.http.get(`/api/sunat/baja/${item.id}/cdr`, { responseType: "blob" });
    const blob = new Blob([resp.data], { type: "application/zip" });
    const url = URL.createObjectURL(blob);
    const link = document.createElement("a");
    const fileName = resolveDownloadFileName(resp.headers, item);
    link.href = url;
    link.download = fileName;
    document.body.appendChild(link);
    link.click();
    link.remove();
    URL.revokeObjectURL(url);
  } catch (e) {
    console.error("Error descargando CDR baja", e?.response || e);
    const msg = e?.response?.data?.message || "No se pudo descargar CDR de baja";
    toastError(msg);
  } finally {
    setRowLoading(key, false);
    if (btn) {
      btn.disabled = false;
      btn.innerHTML = originalHtml || "Descargar CDR";
    }
  }
}

async function descargarBajaXml(key, btn) {
  await descargarBajaArchivo(key, btn, "xml");
}

async function descargarBajaZip(key, btn) {
  await descargarBajaArchivo(key, btn, "zip");
}

async function descargarBajaArchivo(key, btn, tipo) {
  const item = sunatCache.get(key);
  if (!item?.id) return;
  const originalHtml = btn?.innerHTML || "";
  if (btn) {
    btn.disabled = true;
    btn.innerHTML = '<span class="spinner-border spinner-border-sm me-1"></span>Descargando';
  }
  setRowLoading(key, true);
  try {
    const resp = await window.http.get(`/api/sunat/baja/${item.id}/${tipo}`, { responseType: "blob" });
    const contentType = tipo === "xml" ? "application/xml" : "application/zip";
    const blob = new Blob([resp.data], { type: contentType });
    const url = URL.createObjectURL(blob);
    const link = document.createElement("a");
    const fallbackName = tipo === "xml" ? "baja.xml" : "baja.zip";
    link.href = url;
    link.download = resolveDownloadFileName(resp.headers, item, fallbackName);
    document.body.appendChild(link);
    link.click();
    link.remove();
    URL.revokeObjectURL(url);
  } catch (e) {
    console.error("Error descargando archivo baja", e?.response || e);
    const msg = e?.response?.data?.message || "No se pudo descargar archivo de baja";
    toastError(msg);
  } finally {
    setRowLoading(key, false);
    if (btn) {
      btn.disabled = false;
      btn.innerHTML = originalHtml || "Descargar";
    }
  }
}

function resolveDownloadFileName(headers, item, fallbackName) {
  const disposition = headers?.["content-disposition"] || headers?.["Content-Disposition"];
  if (disposition) {
    const match = /filename="([^"]+)"/i.exec(disposition);
    if (match && match[1]) {
      return match[1];
    }
  }
  if (fallbackName) {
    return fallbackName;
  }
  return `R-${(item?.sunatBajaTicket || "baja")}.zip`;
}

function normalizarRespuestaBaja(data) {
  return {
    sunatBajaEstado: data?.sunatBajaEstado,
    sunatBajaTicket: data?.sunatBajaTicket,
    sunatBajaMensaje: data?.sunatBajaMensaje,
    fechaEnvioBaja: data?.fechaEnvioBaja,
    fechaRespuestaBaja: data?.fechaRespuestaBaja,
    estado: data?.estado
  };
}

function setRowLoading(key, loading) {
  if (!key) return;
  const card = document.querySelector(`.sunat-item-card[data-key="${key}"]`);
  if (!card) return;
  if (loading) {
    sunatRowLoading.add(key);
  } else {
    sunatRowLoading.delete(key);
  }
  card.querySelectorAll("button").forEach(button => {
    button.disabled = loading;
  });
}

async function verSunat(id) {
  const loader = document.getElementById("sunatDebugLoader");
  const content = document.getElementById("sunatDebugContent");
  const errorBox = document.getElementById("sunatDebugError");
  if (loader) loader.classList.remove("d-none");
  if (content) content.classList.add("d-none");
  if (errorBox) {
    errorBox.classList.add("d-none");
    errorBox.textContent = "";
  }
  sunatDebugState = { id, data: null };
  if (sunatDebugModal) {
    sunatDebugModal.show();
  }
  let ok = false;
  try {
    const config = getAuthConfig();
    const resp = await window.http.get(`/api/comprobantes/${id}/sunat-debug`, config);
    sunatDebugState = { id, data: resp.data || {} };
    renderSunatDebugModal(resp.data || {});
    ok = true;
  } catch (e) {
    const status = e?.response?.status;
    if (errorBox) {
      errorBox.classList.remove("d-none");
      if (status === 403) {
        errorBox.textContent = "SUNAT debug disabled";
      } else if (status === 409) {
        errorBox.textContent = e?.response?.data?.message || "No hay UBL guardado para este comprobante";
      } else {
        errorBox.textContent = "No se pudo cargar el detalle SUNAT";
      }
    }
  } finally {
    if (loader) loader.classList.add("d-none");
    if (content) content.classList.toggle("d-none", !ok);
  }
}

function renderSunatDebugModal(data) {
  const ubl = data.ubl || {};
  const header = ubl.header || {};
  const supplier = header.supplier || {};
  const customer = header.customer || {};
  const totals = ubl.totals || {};
  const paymentTerms = Array.isArray(ubl.paymentTerms) ? ubl.paymentTerms : [];

  setText("sunatTipoValue", header.invoiceTypeCode || "-");
  setText("sunatSerieCorrelativoValue", header.id || "-");
  setText("sunatFechaEmisionValue", header.issueDate || "-");
  setText("sunatHoraEmisionValue", header.issueTime || "-");
  setText("sunatMonedaValue", header.currency || "-");
  setText("sunatRucEmisorValue", formatDoc(supplier.docType, supplier.docNumber));
  setText("sunatClienteValue", formatDoc(customer.docType, customer.docNumber));
  setText("sunatClienteNombreValue", customer.name || "-");
  setText("sunatClienteDireccionValue", formatAddress(customer.address));

  setText("sunatSubtotalValue", formatearMonto(totals.lineExtensionAmount));
  setText("sunatIgvValue", formatearMonto(totals.taxAmount));
  setText("sunatTotalValue", formatearMonto(totals.payableAmount));

  renderPaymentTerms(paymentTerms);
  renderItems(Array.isArray(ubl.items) ? ubl.items : []);

}

function renderPaymentTerms(terms) {
  const section = document.getElementById("sunatCuotasSection");
  const tbody = document.getElementById("sunatCuotasBody");
  if (!section || !tbody) return;
  if (!Array.isArray(terms) || !terms.length) {
    section.classList.add("d-none");
    tbody.innerHTML = "";
    return;
  }
  section.classList.remove("d-none");
  tbody.innerHTML = terms.map(t => `
    <tr>
      <td>${esc(t.id || "-")}</td>
      <td>${esc(t.paymentMeansId || "-")}</td>
      <td>${formatearMonto(t.amount)}</td>
      <td>${esc(t.dueDate || "-")}</td>
    </tr>
  `).join("");
}

function renderItems(items) {
  const tbody = document.getElementById("sunatItemsBody");
  const skuHeader = document.getElementById("sunatSkuHeader");
  if (!tbody) return;
  if (!Array.isArray(items) || !items.length) {
    if (skuHeader) {
      skuHeader.classList.add("d-none");
    }
    tbody.innerHTML = '<tr><td colspan="5" class="text-center text-muted">Sin items</td></tr>';
    return;
  }
  const hasSku = items.some(it => Boolean(it.itemId));
  if (skuHeader) {
    skuHeader.classList.toggle("d-none", !hasSku);
  }
  const skuCell = (value) => hasSku ? `<td class="sunat-sku-col">${esc(value || "-")}</td>` : "";
  tbody.innerHTML = items.map(it => `
    <tr>
      <td>${esc(it.lineId || "-")}</td>
      ${skuCell(it.itemId)}
      <td>${esc(it.description || "-")}</td>
      <td>${esc(it.quantity || 0)}</td>
      <td>${formatearMonto(it.lineExtensionAmount)}</td>
      <td>${formatearMonto(it.taxAmount)}</td>
    </tr>
  `).join("");
  if (!hasSku) {
    const rows = tbody.querySelectorAll(".sunat-sku-col");
    rows.forEach(el => el.classList.add("d-none"));
  }
}

function exportarSunatPdf() {
  if (!window.jspdf?.jsPDF) {
    toastError("No se pudo cargar jsPDF");
    return;
  }
  const data = sunatDebugState.data || {};
  const ubl = data.ubl || {};
  if (!ubl || !Object.keys(ubl).length) {
    toastError("No hay datos para exportar");
    return;
  }
  const header = ubl.header || {};
  const totals = ubl.totals || {};
  const doc = new window.jspdf.jsPDF();
  let y = 12;
  const addLine = (text) => {
    const lines = doc.splitTextToSize(text, 180);
    lines.forEach(line => {
      doc.text(line, 14, y);
      y += 6;
      if (y > 280) {
        doc.addPage();
        y = 12;
      }
    });
  };
  addLine("SUNAT - Detalle de comprobante");
  addLine(`Tipo: ${header.invoiceTypeCode || "-"}`);
  addLine(`ID: ${header.id || "-"}`);
  addLine(`Fecha emision: ${header.issueDate || "-"}`);
  addLine(`Hora emision: ${header.issueTime || "-"}`);
  addLine(`Moneda: ${header.currency || "-"}`);
  addLine(`RUC emisor: ${formatDoc(header.supplier?.docType, header.supplier?.docNumber)}`);
  addLine(`Receptor: ${formatDoc(header.customer?.docType, header.customer?.docNumber)}`);
  addLine(`Razon social receptor: ${header.customer?.name || "-"}`);
  addLine(`Direccion receptor: ${formatAddress(header.customer?.address)}`);
  addLine(`Totales: Subtotal ${formatearMonto(totals.lineExtensionAmount)} | IGV ${formatearMonto(totals.taxAmount)} | Total ${formatearMonto(totals.payableAmount)}`);

  if (Array.isArray(ubl.paymentTerms) && ubl.paymentTerms.length) {
    addLine("PaymentTerms:");
    ubl.paymentTerms.forEach(t => {
      addLine(`- ${t.id || "-"} | ${t.paymentMeansId || "-"} | ${formatearMonto(t.amount)} | ${t.dueDate || "-"}`);
    });
  }

  if (Array.isArray(ubl.items) && ubl.items.length) {
    addLine("Items:");
    ubl.items.forEach(it => {
      const sku = it.itemId ? ` | SKU ${it.itemId}` : "";
      addLine(`- Linea ${it.lineId || "-"}${sku} | ${it.description || "-"} | Cant ${it.quantity || 0} | Subtotal ${formatearMonto(it.lineExtensionAmount)} | IGV ${formatearMonto(it.taxAmount)}`);
    });
  }

  const nombre = header.id ? `sunat_${header.id.replace("-", "_")}.pdf` : "sunat_debug.pdf";
  doc.save(nombre);
}

function formatDoc(docType, docNumber) {
  if (!docType && !docNumber) return "-";
  if (!docType) return docNumber || "-";
  if (!docNumber) return docType;
  return `${docType}-${docNumber}`;
}

function formatAddress(address) {
  if (!address) return "-";
  const parts = [
    address.street,
    address.district,
    address.city,
    address.region,
    address.country,
    address.ubigeo ? `UBIGEO ${address.ubigeo}` : null
  ].filter(Boolean);
  return parts.length ? parts.join(", ") : "-";
}

function renderSunatEstado(estado) {
  const value = (estado || "PENDIENTE").toUpperCase();
  if (value === "ACEPTADA") {
    return `<span class="badge bg-success">ACEPTADA</span>`;
  }
  if (value === "RECHAZADA") {
    return `<span class="badge bg-danger">RECHAZADA</span>`;
  }
  if (value === "OBSERVADA") {
    return `<span class="badge bg-warning text-dark">OBSERVADA</span>`;
  }
  if (value === "ERROR") {
    return `<span class="badge bg-danger-subtle text-danger">ERROR</span>`;
  }
  return `<span class="badge bg-secondary">PENDIENTE</span>`;
}

function resolveEstadoEnvio(item) {
  const estado = String(item?.estado || "").toUpperCase();
  const sunatEstado = String(item?.sunatEstado || "").toUpperCase();
  const envio = item?.fechaEnvioSunat;
  if (estado === "ANULADO_POR_BAJA" || estado === "ANULADO_POR_NC" || estado === "ANULADA") {
    return "ANULADA";
  }
  if (estado === "BORRADOR") {
    return "BORRADOR";
  }
  if (sunatEstado === "ACEPTADA") {
    return "ACEPTADA";
  }
  if (sunatEstado === "RECHAZADA") {
    return "RECHAZADA";
  }
  if (estado === "EMITIDA" && envio && sunatEstado === "PENDIENTE") {
    return "ENVIADA";
  }
  if (estado === "EMITIDA" && !envio) {
    return "LISTA_PARA_ENVIAR";
  }
  return sunatEstado || estado || "PENDIENTE";
}

function renderEstadoEnvio(item) {
  const value = resolveEstadoEnvio(item);
  const label = value.replace(/_/g, " ");
  if (value === "ACEPTADA") {
    return `<span class="badge bg-success">${label}</span>`;
  }
  if (value === "RECHAZADA") {
    return `<span class="badge bg-danger">${label}</span>`;
  }
  if (value === "ENVIADA") {
    return `<span class="badge bg-warning text-dark">${label}</span>`;
  }
  if (value === "LISTA_PARA_ENVIAR") {
    return `<span class="badge bg-info text-dark">${label}</span>`;
  }
  if (value === "ANULADA") {
    return `<span class="badge bg-secondary">${label}</span>`;
  }
  return `<span class="badge bg-secondary">${label}</span>`;
}

function renderBajaCell(item) {
  const estado = String(item?.sunatBajaEstado || "").toUpperCase();
  const ticket = item?.sunatBajaTicket || "";
  const mensaje = item?.sunatBajaMensaje || "";
  const envio = item?.fechaEnvioBaja ? formatearFechaHora(item.fechaEnvioBaja) : "";
  const respuesta = item?.fechaRespuestaBaja ? formatearFechaHora(item.fechaRespuestaBaja) : "";
  if (!estado && !ticket && !mensaje && !envio && !respuesta) {
    return '<span class="text-muted">-</span>';
  }
  const badge = estado ? renderEstadoBadge(estado) : '<span class="text-muted">-</span>';
  const title = mensaje ? ` title="${esc(mensaje)}"` : "";
  const envioLine = envio ? `<div class="small text-muted">Envio: ${envio}</div>` : "";
  const respuestaLine = respuesta ? `<div class="small text-muted">Resp: ${respuesta}</div>` : "";
  const cdrLine = estado === "ACEPTADA"
    ? `<div class="small text-success">CDR baja: disponible</div>`
    : "";
  return `
    <div${title}>
      ${badge}
      <div class="small text-muted">Ticket: ${ticket ? esc(ticket) : "-"}</div>
      ${envioLine}
      ${respuestaLine}
      ${cdrLine}
    </div>
  `;
}

function renderEstadoBadge(estado) {
  const value = (estado || "").toUpperCase();
  if (!value) {
    return '<span class="text-muted">-</span>';
  }
  if (value === "ACEPTADA") {
    return `<span class="badge bg-success">ACEPTADA</span>`;
  }
  if (value === "RECHAZADA") {
    return `<span class="badge bg-danger">RECHAZADA</span>`;
  }
  if (value === "OBSERVADA") {
    return `<span class="badge bg-warning text-dark">OBSERVADA</span>`;
  }
  if (value === "ERROR") {
    return `<span class="badge bg-danger-subtle text-danger">ERROR</span>`;
  }
  return `<span class="badge bg-secondary">PENDIENTE</span>`;
}

function formatearFechaHora(valor) {
  if (window.DateUtils?.formatDateTime) {
    return window.DateUtils.formatDateTime(valor, true) || "-";
  }
  if (!valor) return "-";
  return String(valor);
}

function truncarTexto(texto, max) {
  const full = texto || "-";
  if (full.length <= max) return { full, short: full };
  return { full, short: `${full.slice(0, max)}...` };
}

function obtenerNumeroDisplay(item) {
  const numero = (item?.numero || "").trim();
  if (numero && numero !== "-" && numero !== "—") {
    return numero;
  }
  const serie = item?.serie || "";
  const corr = item?.correlativo;
  if (!serie || !corr) return "Pendiente";
  return `${serie}-${String(corr).padStart(8, "0")}`;
}

function renderClienteSunat(item) {
  const nombre = (item?.clienteNombre || "").trim();
  const docTipo = (item?.clienteDocTipo || "").trim();
  const docNro = (item?.clienteDocNro || item?.clienteDocumento || "").trim();
  const docLabel = [docTipo, docNro].filter(Boolean).join(" ");
  const base = nombre || docLabel || "-";
  const docLine = nombre && docLabel ? `<div class="small text-muted">${esc(docLabel)}</div>` : "";
  return `<div>${esc(base)}</div>${docLine}`;
}

function esc(value) {
  if (value === null || value === undefined) return "";
  return String(value)
    .replace(/&/g, "&amp;")
    .replace(/</g, "&lt;")
    .replace(/>/g, "&gt;")
    .replace(/\"/g, "&quot;")
    .replace(/'/g, "&#39;");
}

function setText(id, value) {
  const el = document.getElementById(id);
  if (el) el.textContent = value == null || value === "" ? "-" : value;
}

function formatearMonto(valor) {
  if (valor == null || valor === "") return "-";
  const num = Number(valor);
  if (Number.isNaN(num)) return valor;
  return `S/ ${num.toFixed(2)}`;
}

function getAuthConfig() {
  const token = window.AuthGuard?.getToken ? AuthGuard.getToken() : localStorage.getItem("AUTH_TOKEN");
  return token ? { headers: { Authorization: `Bearer ${token}` } } : undefined;
}

function uiConfirm(options) {
  const { title, message, confirmText, cancelText, variant } = options || {};
  if (!window.bootstrap?.Modal) {
    return Promise.resolve(window.confirm(message || "¿Confirmar?"));
  }
  return new Promise((resolve) => {
    const modal = ensureConfirmModal();
    const titleEl = modal.querySelector(".bx-confirm-title");
    const messageEl = modal.querySelector(".bx-confirm-message");
    const cancelBtn = modal.querySelector(".bx-confirm-cancel");
    const confirmBtn = modal.querySelector(".bx-confirm-accept");

    titleEl.textContent = title || "Confirmar";
    messageEl.textContent = message || "¿Confirmar?";
    cancelBtn.textContent = cancelText || "Cancelar";
    confirmBtn.textContent = confirmText || "Aceptar";

    confirmBtn.classList.remove("btn-primary", "btn-warning", "btn-danger");
    if (variant === "warning") {
      confirmBtn.classList.add("btn-warning");
    } else if (variant === "danger") {
      confirmBtn.classList.add("btn-danger");
    } else {
      confirmBtn.classList.add("btn-primary");
    }

    const instance = window.bootstrap.Modal.getOrCreateInstance(modal);
    let resolved = false;

    const cleanup = () => {
      confirmBtn.removeEventListener("click", onConfirm);
      cancelBtn.removeEventListener("click", onCancel);
      modal.removeEventListener("hidden.bs.modal", onHidden);
    };

    const resolveOnce = (value) => {
      if (resolved) return;
      resolved = true;
      cleanup();
      resolve(value);
    };

    const onConfirm = () => {
      instance.hide();
      resolveOnce(true);
    };
    const onCancel = () => {
      instance.hide();
      resolveOnce(false);
    };
    const onHidden = () => resolveOnce(false);

    confirmBtn.addEventListener("click", onConfirm);
    cancelBtn.addEventListener("click", onCancel);
    modal.addEventListener("hidden.bs.modal", onHidden, { once: true });

    instance.show();
  });
}

function ensureConfirmModal() {
  let modal = document.getElementById("bxConfirmModal");
  if (modal) return modal;

  modal = document.createElement("div");
  modal.className = "modal fade";
  modal.id = "bxConfirmModal";
  modal.tabIndex = -1;
  modal.setAttribute("aria-hidden", "true");
  modal.innerHTML = `
    <div class="modal-dialog modal-dialog-centered">
      <div class="modal-content">
        <div class="modal-header">
          <h5 class="modal-title bx-confirm-title">Confirmar</h5>
          <button type="button" class="btn-close" data-bs-dismiss="modal" aria-label="Cerrar"></button>
        </div>
        <div class="modal-body">
          <p class="mb-0 bx-confirm-message"></p>
        </div>
        <div class="modal-footer">
          <button type="button" class="btn btn-outline-secondary bx-confirm-cancel" data-bs-dismiss="modal">Cancelar</button>
          <button type="button" class="btn btn-primary bx-confirm-accept">Aceptar</button>
        </div>
      </div>
    </div>
  `;
  document.body.appendChild(modal);
  return modal;
}

function toastSuccess(message) {
  const texto = message || "Operación exitosa";
  if (typeof window.showToast === "function") {
    window.showToast(texto, "success");
    return;
  }
  if (typeof window.toast === "function") {
    window.toast(texto, "success");
    return;
  }
  if (typeof window.toastSuccess === "function" && window.toastSuccess !== toastSuccess) {
    window.toastSuccess(texto);
    return;
  }
  alert(texto);
}

function toastError(message) {
  const texto = message || "Ocurrió un error";
  if (typeof window.showToast === "function") {
    window.showToast(texto, "error");
    return;
  }
  if (typeof window.toast === "function") {
    window.toast(texto, "error");
    return;
  }
  if (typeof window.toastError === "function" && window.toastError !== toastError) {
    window.toastError(texto);
    return;
  }
  alert(texto);
}
