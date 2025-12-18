package com.factura.sistemafactura.mapper;

import com.factura.sistemafactura.dto.AlmacenRequest;
import com.factura.sistemafactura.dto.AlmacenResponse;
import com.factura.sistemafactura.entity.Almacen;

public final class AlmacenMapper {

    private AlmacenMapper() {
        // Utilidad estática
    }

    public static AlmacenResponse toResponse(Almacen almacen) {
        if (almacen == null) return null;
        return AlmacenResponse.from(almacen);
    }

    public static void updateEntityFromRequest(AlmacenRequest request, Almacen entity) {
        if (request == null || entity == null) return;
        entity.setUbicacion(request.getUbicacion());
    }
}
