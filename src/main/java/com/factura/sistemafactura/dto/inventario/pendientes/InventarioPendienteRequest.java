package com.factura.sistemafactura.dto.inventario.pendientes;

import javax.validation.Valid;
import javax.validation.constraints.NotEmpty;
import java.util.List;

public class InventarioPendienteRequest {
    @Valid
    @NotEmpty
    private List<InventarioPendienteItemRequest> items;

    public List<InventarioPendienteItemRequest> getItems() {
        return items;
    }

    public void setItems(List<InventarioPendienteItemRequest> items) {
        this.items = items;
    }
}
