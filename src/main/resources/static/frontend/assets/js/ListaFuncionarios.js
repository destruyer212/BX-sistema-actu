document.addEventListener("DOMContentLoaded", () => {
    const funcionarioModalEl = document.getElementById("funcionarioModal");
    if (funcionarioModalEl) {
        funcionarioModalEl.addEventListener("show.bs.modal", (event) => {
            const button = event.relatedTarget;
            const modo = button?.getAttribute("data-modo") || "nuevo";
            const modalTitle = document.getElementById("funcionarioModalLabel");

            const inpId = document.getElementById("funcId");
            const inpPaterno = document.getElementById("funcPaterno");
            const inpMaterno = document.getElementById("funcMaterno");
            const inpNombres = document.getElementById("funcNombres");
            const inpCargo = document.getElementById("funcCargo");
            const form = document.getElementById("formFuncionario");

            if (modo === "editar") {
                modalTitle.innerHTML = '<i class="bi bi-pencil-square me-2"></i> EDITAR FUNCIONARIO';
                modalTitle.parentElement.classList.remove("bg-success");
                modalTitle.parentElement.classList.add("bg-primary");

                inpId.value = button.getAttribute("data-id") || "";
                inpPaterno.value = button.getAttribute("data-paterno") || "";
                inpMaterno.value = button.getAttribute("data-materno") || "";
                inpNombres.value = button.getAttribute("data-nombres") || "";
                inpCargo.value = button.getAttribute("data-cargo") || "";
            } else {
                modalTitle.innerHTML = '<i class="bi bi-person-plus-fill me-2"></i> REGISTRAR FUNCIONARIO';
                modalTitle.parentElement.classList.remove("bg-primary");
                modalTitle.parentElement.classList.add("bg-success");

                form?.reset();
                inpId.value = "0";
            }
        });
    }

    const btnLimpiar = document.getElementById("btnLimpiar");
    if (btnLimpiar) {
        btnLimpiar.addEventListener("click", () => {
            const persona = document.getElementById("filtroPersona");
            const fIni = document.getElementById("filtroFechaInicio");
            const fFin = document.getElementById("filtroFechaFin");
            if (persona) persona.value = "";
            if (fIni) fIni.value = "";
            if (fFin) fFin.value = "";
        });
    }
});
