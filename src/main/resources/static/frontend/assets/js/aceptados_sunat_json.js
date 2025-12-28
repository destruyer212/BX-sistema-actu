document.addEventListener("DOMContentLoaded", () => {
  const copyBtn = document.getElementById("copyJsonBtn");
  const pre = document.getElementById("jsonContent");
  const statusEl = document.getElementById("jsonStatus");

  if (copyBtn) {
    copyBtn.addEventListener("click", async () => {
      const text = pre?.textContent || "";
      if (!text.trim()) return;
      try {
        await navigator.clipboard.writeText(text);
        if (statusEl) statusEl.textContent = "Copiado";
      } catch (e) {
        fallbackCopy(text, statusEl);
      }
    });
  }

  loadJson(pre, statusEl);
});

function getComprobanteId() {
  const parts = window.location.pathname.split("/").filter(Boolean);
  const idx = parts.indexOf("aceptados-sunat");
  if (idx === -1 || parts.length <= idx + 1) return null;
  return parts[idx + 1];
}

async function loadJson(pre, statusEl) {
  const id = getComprobanteId();
  if (!id) {
    if (pre) pre.textContent = "JSON no disponible";
    if (statusEl) statusEl.textContent = "No se encontro el comprobante";
    if (pre) pre.classList.add("json-error");
    return;
  }
  try {
    await window.httpReady;
    const resp = await window.http.get(`/api/comprobantes/${id}/sunat-evidence/signed-xml/json`, {
      responseType: "text"
    });
    const json = resp?.data || "";
    if (pre) pre.textContent = json || "";
    if (statusEl) statusEl.textContent = json ? "" : "JSON vacio";
  } catch (e) {
    let message = "Error cargando JSON";
    if (typeof e?.response?.data === "string" && e.response.data.trim()) {
      message = e.response.data.trim();
    } else if (e?.response?.status === 404) {
      message = "XML no disponible (evidencia no guardada o no aceptada)";
    }
    if (pre) {
      pre.textContent = message;
      pre.classList.add("json-error");
    }
    if (statusEl) statusEl.textContent = "";
  }
}

function fallbackCopy(text, statusEl) {
  const textarea = document.createElement("textarea");
  textarea.value = text;
  textarea.style.position = "fixed";
  textarea.style.left = "-9999px";
  document.body.appendChild(textarea);
  textarea.focus();
  textarea.select();
  try {
    document.execCommand("copy");
    if (statusEl) statusEl.textContent = "Copiado";
  } catch (e) {
    if (statusEl) statusEl.textContent = "No se pudo copiar";
  } finally {
    document.body.removeChild(textarea);
  }
}
