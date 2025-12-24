package com.factura.sistemafactura.mapper.catalogos;

import com.factura.sistemafactura.dto.catalogos.CategoriaRequest;
import com.factura.sistemafactura.dto.catalogos.CategoriaResponse;
import com.factura.sistemafactura.entity.catalogos.Categoria;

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
