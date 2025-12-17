document.addEventListener("DOMContentLoaded", () => {
    const proveedorModalEl = document.getElementById("proveedorModal");
    if (proveedorModalEl) {
        proveedorModalEl.addEventListener("show.bs.modal", (event) => {
            const button = event.relatedTarget;
            const modo = button?.getAttribute("data-modo") || "nuevo";
            const modalTitle = document.getElementById("proveedorModalLabel");

            const inpId = document.getElementById("provId");
            const inpNombre = document.getElementById("provNombre");
            const inpTipoDoc = document.getElementById("provTipoDoc");
            const inpNumDoc = document.getElementById("provNumDoc");
            const inpTipoPersona = document.getElementById("provTipoPersona");
            const inpDireccion = document.getElementById("provDireccion");
            const inpTelefono = document.getElementById("provTelefono");
            const inpCelular = document.getElementById("provCelular");
            const inpCorreo = document.getElementById("provCorreo");
            const inpWeb = document.getElementById("provWeb");
            const inpResponsable = document.getElementById("provResponsable");
            const inpDiasCredito = document.getElementById("provDiasCredito");
            const inpTipoProv = document.getElementById("provTipo");
            const inpEstado = document.getElementById("provEstado");

            if (modo === "editar") {
                modalTitle.textContent = "EDITAR PROVEEDOR";
                inpId.value = button.getAttribute("data-id") || "";
                inpNombre.value = button.getAttribute("data-nombre") || "";
                inpTelefono.value = button.getAttribute("data-tel") || "";
                inpCelular.value = button.getAttribute("data-cel") || "";
                inpResponsable.value = button.getAttribute("data-resp") || "";
                // Rellenar campos adicionales con valores por defecto
                if (inpEstado) inpEstado.value = "A";
            } else {
                modalTitle.textContent = "NUEVO PROVEEDOR";
                resetFormProveedor();
                if (inpId) inpId.value = "0";
            }

            function resetFormProveedor() {
                const form = document.getElementById("formProveedor");
                if (form) form.reset();
                if (inpTipoDoc) inpTipoDoc.value = "DNI";
                if (inpTipoPersona) inpTipoPersona.value = "NATURAL";
                if (inpDiasCredito) inpDiasCredito.value = "0";
                if (inpTipoProv) inpTipoProv.value = "GENERICO";
                if (inpEstado) inpEstado.value = "A";
                if (inpDireccion) inpDireccion.value = "";
                if (inpNumDoc) inpNumDoc.value = "";
                if (inpCorreo) inpCorreo.value = "";
                if (inpWeb) inpWeb.value = "";
                if (inpTelefono) inpTelefono.value = "";
                if (inpCelular) inpCelular.value = "";
                if (inpResponsable) inpResponsable.value = "";
            }
        });
    }

    const btnLimpiar = document.getElementById("btnLimpiar");
    if (btnLimpiar) {
        btnLimpiar.addEventListener("click", () => {
            const descripcion = document.getElementById("descripcion");
            if (descripcion) descripcion.value = "";
        });
    }
});
