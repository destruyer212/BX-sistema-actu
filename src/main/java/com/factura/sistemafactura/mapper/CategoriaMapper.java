package com.factura.sistemafactura.mapper;

import com.factura.sistemafactura.dto.CategoriaRequest;
import com.factura.sistemafactura.dto.CategoriaResponse;
import com.factura.sistemafactura.entity.Categoria;

public final class CategoriaMapper {

    private CategoriaMapper() {
        // Utilidad estática
    }

    public static CategoriaResponse toResponse(Categoria categoria) {
        if (categoria == null) return null;
        return CategoriaResponse.from(categoria);
    }

    public static void updateEntityFromRequest(CategoriaRequest request, Categoria entity) {
        if (request == null || entity == null) return;
        entity.setNombre(request.getNombre());
        entity.setDetalle(request.getDetalle());
    }
}
