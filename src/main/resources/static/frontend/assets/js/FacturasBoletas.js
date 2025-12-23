let verModal;
let notaModal;
let fbHttp;

function ensureModals() {
    if (!verModal) {
        verModal = new bootstrap.Modal(document.getElementById("modalVerComprobante"));
    }
    if (!notaModal) {
        notaModal = new bootstrap.Modal(document.getElementById("modalNotaCredito"));
    }
    if (!fbHttp) {
        fbHttp = window.http || window.axios || axios;
    }
}

function openVerModal(btn) {
    ensureModals();
    const id = btn?.dataset?.id;
    setVerComprobanteFields({
        tipo: btn.dataset.tipo,
        serie: btn.dataset.serie,
        numero: btn.dataset.numero,
        fechaEmision: btn.dataset.fecha,
        clienteNombre: btn.dataset.cliente,
        clienteDocumento: btn.dataset.docNumero || btn.dataset.doc,
        direccion: btn.dataset.direccion,
        subtotal: btn.dataset.subtotal,
        igv: btn.dataset.igv,
        total: btn.dataset.total,
        estado: btn.dataset.estado,
        comprobante: btn.dataset.comprobante
    });
    renderAjusteResumen({});
    if (id) {
        fbHttp.get(`/api/comprobante-venta/${id}`)
            .then(resp => {
                const data = resp?.data || {};
                setVerComprobanteFields(data);
                renderAjusteResumen(data);
            })
            .catch(() => {
                renderAjusteResumen({});
            });
    }
    verModal.show();
}

function renderAjusteResumen(data) {
    const block = document.getElementById("verComprobanteAjusteBlock");
    if (!block) return;
    const monto = Number(data?.ajusteMonto || 0);
    if (!monto) {
        block.classList.add("d-none");
        return;
    }
    const tipo = String(data.ajusteTipo || "").toUpperCase();
    const forma = String(data.ajusteForma || "").toUpperCase();
    const valor = data.ajusteValor != null
        ? (forma === "PORCENTAJE"
            ? `${Number(data.ajusteValor).toFixed(0)}%`
            : `S/ ${Number(data.ajusteValor).toFixed(2)}`)
        : "-";
    const montoFmt = `${monto >= 0 ? "+" : "-"}S/ ${Math.abs(monto).toFixed(2)}`;
    document.getElementById("verComprobanteAjusteTipo").textContent = tipo || "-";
    document.getElementById("verComprobanteAjusteForma").textContent = forma || "-";
    document.getElementById("verComprobanteAjusteValor").textContent = valor;
    document.getElementById("verComprobanteAjusteMonto").textContent = montoFmt;
    block.classList.remove("d-none");
}

function setVerComprobanteFields(data) {
    const comprobante = data?.comprobante || data?.numero || "Comprobante";
    document.getElementById("verComprobanteTitulo").textContent = comprobante;
    document.getElementById("verComprobanteTipo").textContent = data?.tipo || "-";
    document.getElementById("verComprobanteSerie").textContent = data?.serie || "-";
    document.getElementById("verComprobanteNumero").textContent = data?.numero || "-";
    document.getElementById("verComprobanteFecha").textContent = data?.fechaEmision || data?.fecha || "-";
    document.getElementById("verComprobanteCliente").textContent = data?.clienteNombre || "-";
    document.getElementById("verComprobanteDocTipo").textContent = data?.docTipo || "-";
    document.getElementById("verComprobanteDocNumero").textContent = data?.clienteDocumento || data?.docNumero || "-";
    document.getElementById("verComprobanteDireccion").textContent = data?.direccion || "-";
    document.getElementById("verComprobanteSubtotal").textContent = data?.subtotal != null ? `S/ ${Number(data.subtotal).toFixed(2)}` : "-";
    document.getElementById("verComprobanteIgv").textContent = data?.igv != null ? `S/ ${Number(data.igv).toFixed(2)}` : "-";
    document.getElementById("verComprobanteTotal").textContent = data?.total != null ? `S/ ${Number(data.total).toFixed(2)}` : "-";
    document.getElementById("verComprobanteEstado").textContent = data?.estado || "-";
}

function openNotaCreditoModal(btn) {
    ensureModals();
    document.getElementById("notaCreditoSerie").textContent = "NC01";
    document.getElementById("notaCreditoNumero").textContent = "AUTO";
    document.getElementById("notaCreditoFecha").textContent = document.getElementById("verComprobanteFecha").textContent || "-";
    document.getElementById("notaCreditoReferencia").textContent = btn.dataset.comprobante || "-";
    document.getElementById("notaCreditoCliente").textContent = btn.dataset.cliente || "-";
    document.getElementById("notaCreditoDocTipo").textContent = btn.dataset.docTipo || "-";
    document.getElementById("notaCreditoDocNumero").textContent = btn.dataset.docNumero || "-";
    const subtotal = btn.dataset.subtotal ? `S/ -${btn.dataset.subtotal}` : "-";
    const igv = btn.dataset.igv ? `S/ -${btn.dataset.igv}` : "-";
    const total = btn.dataset.total ? `S/ -${btn.dataset.total}` : "-";
    document.getElementById("notaCreditoSubtotal").textContent = subtotal;
    document.getElementById("notaCreditoIgv").textContent = igv;
    document.getElementById("notaCreditoTotal").textContent = total;
    notaModal.show();
}
