let verModal;
let notaModal;

function ensureModals() {
    if (!verModal) {
        verModal = new bootstrap.Modal(document.getElementById("modalVerComprobante"));
    }
    if (!notaModal) {
        notaModal = new bootstrap.Modal(document.getElementById("modalNotaCredito"));
    }
}

function openVerModal(btn) {
    ensureModals();
    document.getElementById("verComprobanteTitulo").textContent = btn.dataset.comprobante || "Comprobante";
    document.getElementById("verComprobanteTipo").textContent = btn.dataset.tipo || "-";
    document.getElementById("verComprobanteSerie").textContent = btn.dataset.serie || "-";
    document.getElementById("verComprobanteNumero").textContent = btn.dataset.numero || "-";
    document.getElementById("verComprobanteFecha").textContent = btn.dataset.fecha || "-";
    document.getElementById("verComprobanteCliente").textContent = btn.dataset.cliente || "-";
    document.getElementById("verComprobanteDocTipo").textContent = btn.dataset.docTipo || "-";
    document.getElementById("verComprobanteDocNumero").textContent = btn.dataset.docNumero || "-";
    document.getElementById("verComprobanteDireccion").textContent = btn.dataset.direccion || "-";
    document.getElementById("verComprobanteSubtotal").textContent = btn.dataset.subtotal ? `S/ ${btn.dataset.subtotal}` : "-";
    document.getElementById("verComprobanteIgv").textContent = btn.dataset.igv ? `S/ ${btn.dataset.igv}` : "-";
    document.getElementById("verComprobanteTotal").textContent = btn.dataset.total ? `S/ ${btn.dataset.total}` : "-";
    document.getElementById("verComprobanteEstado").textContent = btn.dataset.estado || "-";
    verModal.show();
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
