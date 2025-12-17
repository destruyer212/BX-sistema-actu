function goBackToComprobantes() {
    const fallback = "/frontend/pages/facturacion/comprobantes/FacturasBoletas.html";
    const ref = document.referrer || "";
    if (ref && ref.startsWith(window.location.origin)) {
        history.back();
    } else {
        window.location.href = fallback;
    }
}
