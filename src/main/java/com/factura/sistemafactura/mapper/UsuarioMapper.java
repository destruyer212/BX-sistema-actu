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
        UsuarioResponse dto = new UsuarioResponse();
        dto.setId(u.getId());
        dto.setUsuario(u.getUsuario());
        dto.setPersona(u.getPersona());
        dto.setRol(u.getRol());
        dto.setEstado(u.getEstado());
        dto.setFechaCreacion(u.getFechaCreacion() != null ? u.getFechaCreacion() : u.getUltimoLogin());
        dto.setFechaActualizacion(u.getFechaActualizacion() != null ? u.getFechaActualizacion() : u.getUltimaActividad());
        dto.setFechaBaja(u.getFechaBaja());
        return dto;
    }

    public static void updateEntityFromRequest(UsuarioRequest request, Usuario entity) {
        if (request == null || entity == null) return;
        entity.setUsuario(request.getUsuario());
        entity.setPersona(request.getPersona());
        entity.setRol(request.getRol());
        entity.setEstado(request.getEstado());
        // La contraseña se setea fuera con el encoder en el servicio.
    }
}
