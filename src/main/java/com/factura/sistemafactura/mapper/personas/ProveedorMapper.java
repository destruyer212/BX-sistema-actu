package com.factura.sistemafactura.mapper.personas;

import com.factura.sistemafactura.dto.catalogos.CuentaBancariaResponse;
import com.factura.sistemafactura.dto.personas.proveedores.ProveedorRequest;
import com.factura.sistemafactura.dto.personas.proveedores.ProveedorResponse;
import com.factura.sistemafactura.entity.personas.Proveedor;
import com.factura.sistemafactura.entity.catalogos.TipoDocumento;
import com.factura.sistemafactura.entity.catalogos.TipoPersona;
import com.factura.sistemafactura.entity.catalogos.TipoProveedor;

import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

public final class ProveedorMapper {

    private ProveedorMapper() {
    }

    public static ProveedorResponse toResponse(Proveedor proveedor) {
        if (proveedor == null) {
            return null;
        }
        ProveedorResponse response = new ProveedorResponse();
        response.setId(proveedor.getId());
        if (proveedor.getTipoProveedor() != null) {
            response.setTipoProveedorId(proveedor.getTipoProveedor().getId());
            response.setTipoProveedorNombre(proveedor.getTipoProveedor().getNombre());
        }
        if (proveedor.getTipoPersona() != null) {
            response.setTipoPersonaId(proveedor.getTipoPersona().getId());
            response.setTipoPersonaNombre(proveedor.getTipoPersona().getNombre());
        }
        if (proveedor.getTipoDocumento() != null) {
            response.setTipoDocumentoId(proveedor.getTipoDocumento().getId());
            response.setTipoDocumentoNombre(proveedor.getTipoDocumento().getNombre());
        }
        response.setNumeroDocumento(proveedor.getNumeroDocumento());
        response.setNombre(proveedor.getNombre());
        response.setDireccion(proveedor.getDireccion());
        response.setTelefono(proveedor.getTelefono());
        response.setCelular(proveedor.getCelular());
        response.setCorreo(proveedor.getCorreo());
        response.setPaginaWeb(proveedor.getPaginaWeb());
        response.setResponsable(proveedor.getResponsable());
        response.setEstado(proveedor.getEstado() != null ? proveedor.getEstado().getValue() : null);
        response.setFechaCreacion(proveedor.getFechaCreacion());
        response.setFechaEdicion(proveedor.getFechaEdicion());
        response.setCuentas(buildCuentas(proveedor));
        return response;
    }

    private static List<CuentaBancariaResponse> buildCuentas(Proveedor proveedor) {
        if (proveedor == null || proveedor.getCuentas() == null) {
            return Collections.emptyList();
        }
        return proveedor.getCuentas().stream()
                .map(c -> {
                    CuentaBancariaResponse cuenta = new CuentaBancariaResponse();
                    if (c.getBanco() != null) {
                        cuenta.setBancoId(c.getBanco().getId());
                        cuenta.setBancoNombre(c.getBanco().getNombre());
                    }
                    cuenta.setNumeroCuenta(c.getNumeroCuenta());
                    cuenta.setNumeroCci(c.getNumeroCci());
                    return cuenta;
                })
                .collect(Collectors.toList());
    }

    public static void updateEntityFromRequest(ProveedorRequest request,
                                               Proveedor entity,
                                               TipoProveedor tipoProveedor,
                                               TipoPersona tipoPersona,
                                               TipoDocumento tipoDocumento) {
        if (request == null || entity == null) {
            return;
        }
        entity.setTipoProveedor(tipoProveedor);
        entity.setTipoPersona(tipoPersona);
        entity.setTipoDocumento(tipoDocumento);
        entity.setNumeroDocumento(request.getNumeroDocumento());
        entity.setNombre(request.getNombre());
        entity.setDireccion(request.getDireccion());
        entity.setTelefono(request.getTelefono());
        entity.setCelular(request.getCelular());
        entity.setCorreo(request.getCorreo());
        entity.setPaginaWeb(request.getPaginaWeb());
        entity.setResponsable(request.getResponsable());
        // Mantener estado existente; el servicio se encarga de asignarlo
    }
}
