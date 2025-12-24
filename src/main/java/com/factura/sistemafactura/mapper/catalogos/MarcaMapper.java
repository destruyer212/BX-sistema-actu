package com.factura.sistemafactura.mapper.catalogos;

import com.factura.sistemafactura.dto.catalogos.MarcaRequest;
import com.factura.sistemafactura.dto.catalogos.MarcaResponse;
import com.factura.sistemafactura.entity.catalogos.Marca;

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
