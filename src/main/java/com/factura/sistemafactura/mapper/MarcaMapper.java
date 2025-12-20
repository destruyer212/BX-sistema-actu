package com.factura.sistemafactura.mapper;

import com.factura.sistemafactura.dto.MarcaRequest;
import com.factura.sistemafactura.dto.MarcaResponse;
import com.factura.sistemafactura.entity.Marca;

public final class MarcaMapper {

    private MarcaMapper() {
    }

    public static MarcaResponse toResponse(Marca marca) {
        return marca == null ? null : MarcaResponse.from(marca);
    }

    public static void updateEntityFromRequest(MarcaRequest request, Marca entity) {
        if (request == null || entity == null) return;
        entity.setNombre(request.getNombre());
        entity.setDetalle(request.getDetalle());
    }
}
