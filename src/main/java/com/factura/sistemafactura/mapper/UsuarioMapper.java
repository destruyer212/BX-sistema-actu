package com.factura.sistemafactura.mapper;

import com.factura.sistemafactura.dto.UsuarioRequest;
import com.factura.sistemafactura.dto.UsuarioResponse;
import com.factura.sistemafactura.entity.Usuario;
import com.factura.sistemafactura.entity.EstadoRegistro;

/**
 * Conversión entre entidad Usuario y sus DTOs.
 */
public final class UsuarioMapper {

    private UsuarioMapper() {
        // Utilidad estática
    }

    public static UsuarioResponse toResponse(Usuario u) {
        if (u == null) return null;
        return UsuarioResponse.from(u);
    }

    public static void updateEntityFromRequest(UsuarioRequest request, Usuario entity) {
        if (request == null || entity == null) return;
        entity.setUsuario(request.getUsuario());
        entity.setPersona(request.getPersona());
        entity.setEstado(request.getEstado());
        // La contraseña se setea fuera con el encoder en el servicio.
    }
}
