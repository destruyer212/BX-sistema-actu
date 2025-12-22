const SUNAT_LISTA_ESTADO = "EMITIDA";

document.addEventListener("DOMContentLoaded", () => {
  const refreshBtn = document.getElementById("sunatRefreshBtn");
  if (refreshBtn) {
    refreshBtn.addEventListener("click", cargarSunat);
  }
  cargarSunat();
});

async function cargarSunat() {
  const estadoEl = document.getElementById("sunatEstado");
  const tbody = document.getElementById("sunatBody");
  if (!tbody) return;
  estadoEl.textContent = "Cargando comprobantes emitidos...";
  try {
    const resp = await window.http.get(`/api/comprobantes?estado=${SUNAT_LISTA_ESTADO}`);
    const datos = Array.isArray(resp.data) ? resp.data : [];
    renderSunatTabla(datos);
    estadoEl.textContent = datos.length ? "" : "Sin comprobantes emitidos.";
  } catch (e) {
    console.error("Error cargando SUNAT", e?.response || e);
    estadoEl.textContent = e?.response?.data?.message || "No se pudieron cargar los comprobantes";
    tbody.innerHTML = '<tr><td colspan="7" class="text-center text-danger py-4">Error al cargar</td></tr>';
  }
}

function renderSunatTabla(lista) {
  const tbody = document.getElementById("sunatBody");
  if (!tbody) return;
  if (!lista.length) {
    tbody.innerHTML = '<tr><td colspan="7" class="text-center text-muted py-4">Sin comprobantes</td></tr>';
    return;
  }
  tbody.innerHTML = lista.map(item => {
    const numero = obtenerNumeroDisplay(item);
    const estado = renderSunatEstado(item.sunatEstado);
    const mensaje = truncarTexto(item.sunatMensaje, 40);
    const envio = formatearFechaHora(item.fechaEnvioSunat);
    const respuesta = formatearFechaHora(item.fechaRespuestaSunat);
    const accion = renderAccionSunat(item);
    return `
      <tr data-id="${item.id}">
        <td>${esc(numero)}</td>
        <td>${esc(item.tipo) || "-"}</td>
        <td>${estado}</td>
        <td title="${esc(mensaje.full)}">${esc(mensaje.short)}</td>
        <td>${envio}</td>
        <td>${respuesta}</td>
        <td>${accion}</td>
      </tr>
    `;
  }).join("");
}

function renderAccionSunat(item) {
  const estado = (item.sunatEstado || "").toUpperCase();
  if (estado === "ACEPTADA") {
    return `<span class="badge bg-success-subtle text-success">Enviado</span>`;
  }
  const label = estado === "RECHAZADA" ? "Reintentar" : "Enviar a SUNAT";
  return `
    <button class="btn btn-sm btn-outline-warning" onclick="enviarSunat(${item.id}, this)" data-numero="${esc(obtenerNumeroDisplay(item))}">
      <span class="sunat-btn-text">${label}</span>
    </button>
  `;
}

async function enviarSunat(id, btn) {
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
    const token = localStorage.getItem("AUTH_TOKEN");
    const config = token ? { headers: { Authorization: `Bearer ${token}` } } : undefined;
    const resp = await window.http.post(`/api/comprobantes/${id}/enviar-sunat`, null, config);
    const data = resp.data || {};
    if (data.sunatEstado === "ACEPTADA") {
      toastSuccess("Enviado y ACEPTADO por SUNAT");
    } else {
      toastError(`SUNAT rechazó: ${data.sunatMensaje || "Error"}`);
    }
    actualizarFilaSunat(id, data);
  } catch (e) {
    const msg = e?.response?.data?.message || "No se pudo enviar a SUNAT.";
    toastError(msg);
  } finally {
    if (btn) {
      btn.disabled = false;
      btn.innerHTML = '<span class="sunat-btn-text">Enviar a SUNAT</span>';
    }
  }
}

function actualizarFilaSunat(id, data) {
  const row = document.querySelector(`tr[data-id="${id}"]`);
  if (!row) {
    cargarSunat();
    return;
  }
  const estadoCell = row.children[2];
  const mensajeCell = row.children[3];
  const envioCell = row.children[4];
  const respuestaCell = row.children[5];
  const accionCell = row.children[6];

  if (estadoCell) estadoCell.innerHTML = renderSunatEstado(data.sunatEstado);
  if (mensajeCell) {
    const mensaje = truncarTexto(data.sunatMensaje, 40);
    mensajeCell.textContent = mensaje.short;
    mensajeCell.title = mensaje.full;
  }
  if (envioCell) envioCell.textContent = formatearFechaHora(data.fechaEnvioSunat);
  if (respuestaCell) respuestaCell.textContent = formatearFechaHora(data.fechaRespuestaSunat);
  if (accionCell) accionCell.innerHTML = renderAccionSunat({ ...data, id });
}

function renderSunatEstado(estado) {
  const value = (estado || "PENDIENTE").toUpperCase();
  if (value === "ACEPTADA") {
    return `<span class="badge bg-success">ACEPTADA</span>`;
  }
  if (value === "RECHAZADA") {
    return `<span class="badge bg-danger">RECHAZADA</span>`;
  }
  return `<span class="badge bg-secondary">PENDIENTE</span>`;
}

function formatearFechaHora(valor) {
  if (!valor) return "-";
  const date = new Date(valor);
  if (Number.isNaN(date.getTime())) return "-";
  const dia = String(date.getDate()).padStart(2, "0");
  const mes = String(date.getMonth() + 1).padStart(2, "0");
  const anio = date.getFullYear();
  const hora = String(date.getHours()).padStart(2, "0");
  const minutos = String(date.getMinutes()).padStart(2, "0");
  return `${dia}/${mes}/${anio} ${hora}:${minutos}`;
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

function esc(value) {
  if (value === null || value === undefined) return "";
  return String(value)
    .replace(/&/g, "&amp;")
    .replace(/</g, "&lt;")
    .replace(/>/g, "&gt;")
    .replace(/\"/g, "&quot;")
    .replace(/'/g, "&#39;");
}
