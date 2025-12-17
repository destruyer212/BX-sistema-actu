let notaModal;

function ensureNotaModal() {
    if (!notaModal) {
        notaModal = new bootstrap.Modal(document.getElementById("modalNotaCreditoVer"));
    }
}

function openNotaModal(btn) {
    ensureNotaModal();
    document.getElementById("modalNcCodigo").textContent = btn.dataset.nc || "-";
    document.getElementById("modalNcFecha").textContent = btn.dataset.fecha || "-";
    document.getElementById("modalNcFactura").textContent = btn.dataset.factura || "-";
    document.getElementById("modalNcCliente").textContent = btn.dataset.cliente || "-";
    document.getElementById("modalNcTotal").textContent = btn.dataset.total ? `S/ ${btn.dataset.total}` : "-";
    document.getElementById("modalNcMotivo").textContent = btn.dataset.motivo || "-";
    document.getElementById("modalNcEstado").textContent = btn.dataset.estado || "-";
    notaModal.show();
}
