function aprobarNotaPedido() {

    const filas = document.querySelectorAll("#detalle tbody tr");

    if (filas.length === 0) {
        alert("Debe agregar al menos un producto.");
        return;
    }

    let total = document.getElementById("total").innerText;
    total = parseFloat(total.replace("S/", ""));

    if (total <= 0) {
        alert("El total debe ser mayor a 0.");
        return;
    }

    // Cambiar estado
    const estadoSelect = document.getElementById("estado");
    estadoSelect.value = "APROBADO";
    estadoSelect.disabled = true;

    // Bloquear todo
    document.querySelectorAll("input, select, textarea, button")
        .forEach(el => el.disabled = true);

    alert("Nota de Pedido APROBADA correctamente.");
}
