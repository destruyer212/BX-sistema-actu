document.getElementById("buscarDoc")?.addEventListener("change", function () {
    document.getElementById("divBuscarDocumento").classList.remove("hidden");
    document.getElementById("divBuscarNombre").classList.add("hidden");
});

document.getElementById("buscarNombre")?.addEventListener("change", function () {
    document.getElementById("divBuscarNombre").classList.remove("hidden");
    document.getElementById("divBuscarDocumento").classList.add("hidden");
});
