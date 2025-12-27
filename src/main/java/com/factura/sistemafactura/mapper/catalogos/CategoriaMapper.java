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
        String nombre = request.getNombre();
        entity.setNombre(nombre != null ? nombre.trim() : null);
        String detalle = request.getDetalle();
        entity.setDetalle(detalle != null ? detalle.trim() : null);
    }
}
