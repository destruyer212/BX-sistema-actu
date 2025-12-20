package com.factura.sistemafactura.mapper;

import com.factura.sistemafactura.dto.ModeloRequest;
import com.factura.sistemafactura.dto.ModeloResponse;
import com.factura.sistemafactura.entity.Modelo;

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
