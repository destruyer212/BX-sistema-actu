document.addEventListener("DOMContentLoaded", function () {
    const radioNumDocumento = document.getElementById("radioNumDocumento");
    const radioNombre = document.getElementById("radioNombre");
    const formularioDocumento = document.getElementById("formularioDocumento");
    const formularioNombre = document.getElementById("formularioNombre");
    const btnGuardarAgregar = document.getElementById("btnGuardarAgregar");
    const btnAgregar = document.getElementById("btnAgregar");

    function toggleFormulario() {
        if (radioNumDocumento.checked) {
            formularioDocumento.style.display = "block";
            formularioNombre.style.display = "none";
            btnGuardarAgregar.style.display = "inline-block";
            btnAgregar.style.display = "none";
        } else if (radioNombre.checked) {
            formularioDocumento.style.display = "none";
            formularioNombre.style.display = "block";
            btnGuardarAgregar.style.display = "none";
            btnAgregar.style.display = "inline-block";
        }
    }

    toggleFormulario();
    radioNumDocumento.addEventListener("change", toggleFormulario);
    radioNombre.addEventListener("change", toggleFormulario);
});
