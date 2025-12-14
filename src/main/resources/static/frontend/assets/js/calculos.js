const IGV_PORCENTAJE = 0.18;

function calcularFila(fila) {
    const cantidad = parseFloat(fila.querySelector(".cantidad").value) || 0;
    const precio = parseFloat(fila.querySelector(".precio").value) || 0;

    const subtotal = cantidad * precio;
    fila.querySelector(".subtotal-item").innerText = "S/ " + subtotal.toFixed(2);

    return subtotal;
}

function calcularTotales() {
    let subtotalGeneral = 0;

    document.querySelectorAll("#detalle tbody tr").forEach(fila => {
        subtotalGeneral += calcularFila(fila);
    });

    const igv = subtotalGeneral * IGV_PORCENTAJE;
    const total = subtotalGeneral + igv;

    document.getElementById("subtotal-general").innerText = "S/ " + subtotalGeneral.toFixed(2);
    document.getElementById("igv").innerText = "S/ " + igv.toFixed(2);
    document.getElementById("total").innerText = "S/ " + total.toFixed(2);
}
