package com.factura.sistemafactura.mapper.personas;

import com.factura.sistemafactura.dto.personas.conductores.ConductorRequest;
import com.factura.sistemafactura.dto.personas.conductores.ConductorResponse;
import com.factura.sistemafactura.entity.personas.Conductor;
import com.factura.sistemafactura.entity.catalogos.TipoDocumento;
import com.factura.sistemafactura.entity.catalogos.TipoPersona;

public final class ConductorMapper {

    private ConductorMapper() {
    }

    public static ConductorResponse toResponse(Conductor entity) {
        if (entity == null) {
            return null;
        }
        ConductorResponse response = new ConductorResponse();
        response.setId(entity.getId());
        if (entity.getTipoPersona() != null) {
            response.setTipoPersonaId(entity.getTipoPersona().getId());
            response.setTipoPersonaNombre(entity.getTipoPersona().getNombre());
        }
        if (entity.getTipoDocumento() != null) {
            response.setTipoDocumentoId(entity.getTipoDocumento().getId());
            response.setTipoDocumentoNombre(entity.getTipoDocumento().getNombre());
        }
        response.setNumeroDocumento(entity.getNumeroDocumento());
        response.setRuc(entity.getRuc());
        response.setNombres(entity.getNombres());
        response.setApellidos(entity.getApellidos());
        response.setTelefono(entity.getTelefono());
        response.setCelular(entity.getCelular());
        response.setEmail(entity.getEmail());
        response.setDireccion(entity.getDireccion());
        response.setNumeroLicencia(entity.getNumeroLicencia());
        response.setCategoriaLicencia(entity.getCategoriaLicencia());
        response.setFechaEmisionLicencia(entity.getFechaEmisionLicencia());
        response.setFechaVencimientoLicencia(entity.getFechaVencimientoLicencia());
        response.setEstado(entity.getEstado() != null ? entity.getEstado().getValue() : null);
        response.setFechaBaja(entity.getFechaBaja());
        response.setFechaCreacion(entity.getFechaCreacion());
        response.setFechaActualizacion(entity.getFechaActualizacion());
        if (entity.getCreadoPor() != null) {
            response.setCreadoPorId(entity.getCreadoPor().getId());
            response.setCreadoPorNombre(entity.getCreadoPor().getPersona());
        }
        if (entity.getEditadoPor() != null) {
            response.setEditadoPorId(entity.getEditadoPor().getId());
            response.setEditadoPorNombre(entity.getEditadoPor().getPersona());
        }
        if (entity.getInactivadoPor() != null) {
            response.setInactivadoPorId(entity.getInactivadoPor().getId());
            response.setInactivadoPorNombre(entity.getInactivadoPor().getPersona());
        }
        return response;
    }

    public static void updateEntityFromRequest(ConductorRequest request,
                                               Conductor entity,
                                               TipoPersona tipoPersona,
                                               TipoDocumento tipoDocumento) {
        if (request == null || entity == null) {
            return;
        }
        entity.setTipoPersona(tipoPersona);
        entity.setTipoDocumento(tipoDocumento);
        entity.setNumeroDocumento(request.getNumeroDocumento());
        entity.setRuc(request.getRuc());
        entity.setNombres(request.getNombres());
        entity.setApellidos(request.getApellidos());
        entity.setTelefono(request.getTelefono());
        entity.setCelular(request.getCelular());
        entity.setEmail(request.getEmail());
        entity.setDireccion(request.getDireccion());
        entity.setNumeroLicencia(request.getNumeroLicencia());
        entity.setCategoriaLicencia(request.getCategoriaLicencia());
        entity.setFechaEmisionLicencia(request.getFechaEmisionLicencia());
        entity.setFechaVencimientoLicencia(request.getFechaVencimientoLicencia());
    }
}
