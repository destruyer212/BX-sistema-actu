package com.factura.sistemafactura.mapper.catalogos;

import com.factura.sistemafactura.dto.catalogos.ModeloRequest;
import com.factura.sistemafactura.dto.catalogos.ModeloResponse;
import com.factura.sistemafactura.entity.catalogos.Modelo;

public final class ModeloMapper {

    private ModeloMapper() {
    }

    public static ModeloResponse toResponse(Modelo modelo) {
        return modelo == null ? null : ModeloResponse.from(modelo);
    }

    public static void updateEntityFromRequest(ModeloRequest request, Modelo entity) {
        if (request == null || entity == null) return;
        entity.setNombre(request.getNombre());
        entity.setDetalle(request.getDetalle());
    }
}
