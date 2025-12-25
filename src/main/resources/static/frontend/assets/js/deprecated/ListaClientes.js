document.addEventListener("DOMContentLoaded", () => {
    const clienteModalEl = document.getElementById("clienteModal");
    if (clienteModalEl) {
        clienteModalEl.addEventListener("show.bs.modal", (event) => {
            const button = event.relatedTarget;
            const modo = button?.getAttribute("data-modo") || "nuevo";
            const modalTitle = document.getElementById("clienteModalLabel");

            const inpId = document.getElementById("cliId");
            const inpNombres = document.getElementById("cliNombres");
            const inpDoc = document.getElementById("cliNumDoc");
            const inpTipo = document.getElementById("cliTipoCliente");
            const form = document.getElementById("formCliente");

            if (modo === "editar") {
                modalTitle.innerHTML = '<i class="bi bi-pencil-square me-2"></i> EDITAR CLIENTE';
                modalTitle.parentElement.classList.remove("bg-success");
                modalTitle.parentElement.classList.add("bg-primary");

                inpId.value = button.getAttribute("data-id") || "";
                inpNombres.value = button.getAttribute("data-nombre") || "";
                inpDoc.value = button.getAttribute("data-doc") || "";
                inpTipo.value = button.getAttribute("data-tipo") || "";
            } else {
                modalTitle.innerHTML = '<i class="bi bi-person-plus-fill me-2"></i> REGISTRAR CLIENTE';
                modalTitle.parentElement.classList.remove("bg-primary");
                modalTitle.parentElement.classList.add("bg-success");

                form?.reset();
                inpId.value = "0";
            }
        });
    }

    const reporteModal = document.getElementById("reporteModal");
    if (reporteModal) {
        reporteModal.addEventListener("show.bs.modal", (event) => {
            const button = event.relatedTarget;
            const nombreCliente = button?.getAttribute("data-nombre");
            const tituloModal = document.getElementById("reporteClienteTitulo");
            if (nombreCliente && tituloModal) {
                tituloModal.textContent = nombreCliente;
            }
        });
    }
});
