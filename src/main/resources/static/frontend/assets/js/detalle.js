function agregarFila() {
    const tbody = document.querySelector("#detalle tbody");

    const fila = document.createElement("tr");

    fila.innerHTML = `
        <td>
            <input type="number" class="form-control cantidad"
                   value="1" min="1" oninput="calcularTotales()">
        </td>

        <td>
            <input class="form-control descripcion"
                   placeholder="Producto">
        </td>

        <td>
            <input type="number" class="form-control precio"
                   value="0" min="0" step="0.01"
                   oninput="calcularTotales()">
        </td>

        <td class="subtotal-item text-end">S/ 0.00</td>

        <td class="text-center">
            <button class="btn btn-danger btn-sm"
                    onclick="eliminarFila(this)">X</button>
        </td>
    `;

    tbody.appendChild(fila);
}

function eliminarFila(btn) {
    const fila = btn.closest("tr");
    fila.remove();
    calcularTotales();
}
