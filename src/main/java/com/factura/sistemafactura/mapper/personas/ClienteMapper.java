package com.factura.sistemafactura.mapper.personas;

import com.factura.sistemafactura.dto.personas.clientes.ClienteRequest;
import com.factura.sistemafactura.dto.personas.clientes.ClienteResponse;
import com.factura.sistemafactura.entity.personas.Cliente;
import com.factura.sistemafactura.entity.ubigeo.Departamento;
import com.factura.sistemafactura.entity.ubigeo.Distrito;
import com.factura.sistemafactura.entity.ubigeo.Provincia;
import com.factura.sistemafactura.entity.enums.Sexo;
import com.factura.sistemafactura.entity.catalogos.TipoCliente;
import com.factura.sistemafactura.entity.catalogos.TipoDocumento;
import com.factura.sistemafactura.entity.catalogos.TipoPersona;

import java.util.Optional;

public final class ClienteMapper {

    private ClienteMapper() {
    }

    public static ClienteResponse toResponse(Cliente cliente) {
        if (cliente == null) {
            return null;
        }
        ClienteResponse response = new ClienteResponse();
        response.setId(cliente.getId());
        Optional.ofNullable(cliente.getTipoCliente()).ifPresent(tipo -> {
            response.setTipoClienteId(tipo.getId());
            response.setTipoClienteNombre(tipo.getNombre());
        });
        Optional.ofNullable(cliente.getTipoPersona()).ifPresent(tipo -> {
            response.setTipoPersonaId(tipo.getId());
            response.setTipoPersonaNombre(tipo.getNombre());
            response.setTipoPersonaCodigo(tipo.getCodigo());
        });
        Optional.ofNullable(cliente.getTipoDocumento()).ifPresent(tipo -> {
            response.setTipoDocumentoId(tipo.getId());
            response.setTipoDocumentoNombre(tipo.getNombre());
        });
        response.setNumeroDocumento(cliente.getNumeroDocumento());
        response.setRuc(cliente.getRuc());
        response.setRepresentanteDni(cliente.getRepresentanteDni());
        response.setRepresentanteNombres(cliente.getRepresentanteNombres());
        response.setRazonSocial(cliente.getRazonSocial());
        response.setApellidoPaterno(cliente.getApellidoPaterno());
        response.setApellidoMaterno(cliente.getApellidoMaterno());
        response.setNombres(cliente.getNombres());
        response.setSexo(cliente.getSexo() != null ? cliente.getSexo().name() : null);
        response.setFechaNacimiento(cliente.getFechaNacimiento());
        Optional.ofNullable(cliente.getDepartamento()).ifPresent(departamento -> {
            response.setDepartamentoId(departamento.getId());
            response.setDepartamentoNombre(departamento.getNombre());
        });
        Optional.ofNullable(cliente.getProvincia()).ifPresent(provincia -> {
            response.setProvinciaId(provincia.getId());
            response.setProvinciaNombre(provincia.getNombre());
        });
        Optional.ofNullable(cliente.getDistrito()).ifPresent(distrito -> {
            response.setDistritoId(distrito.getId());
            response.setDistritoNombre(distrito.getNombre());
        });
        response.setDireccion(cliente.getDireccion());
        response.setTelefono(cliente.getTelefono());
        response.setCelular(cliente.getCelular());
        response.setEmail(cliente.getEmail());
        response.setEstado(cliente.getEstado() != null ? cliente.getEstado().getValue() : null);
        response.setFechaCreacion(cliente.getFechaCreacion());
        response.setFechaEdicion(cliente.getFechaEdicion());
        return response;
    }

    public static void updateEntityFromRequest(ClienteRequest request,
                                               Cliente entity,
                                               TipoCliente tipoCliente,
                                               TipoPersona tipoPersona,
                                               TipoDocumento tipoDocumento,
                                               Departamento departamento,
                                               Provincia provincia,
                                               Distrito distrito) {
        if (request == null || entity == null) {
            return;
        }
        entity.setTipoCliente(tipoCliente);
        entity.setTipoPersona(tipoPersona);
        entity.setTipoDocumento(tipoDocumento);
        entity.setDepartamento(departamento);
        entity.setProvincia(provincia);
        entity.setDistrito(distrito);
        entity.setNumeroDocumento(request.getNumeroDocumento());
        entity.setRuc(request.getRuc());
        entity.setRepresentanteDni(request.getRepresentanteDni());
        entity.setRepresentanteNombres(request.getRepresentanteNombres());
        entity.setRazonSocial(request.getRazonSocial());
        entity.setApellidoPaterno(request.getApellidoPaterno());
        entity.setApellidoMaterno(request.getApellidoMaterno());
        entity.setNombres(request.getNombres());
        entity.setSexo(Sexo.from(request.getSexo()));
        entity.setFechaNacimiento(request.getFechaNacimiento());
        entity.setDireccion(request.getDireccion());
        entity.setTelefono(request.getTelefono());
        entity.setCelular(request.getCelular());
        entity.setEmail(request.getEmail());
    }

}
