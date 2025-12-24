package com.factura.sistemafactura.service.personas;

import com.factura.sistemafactura.dto.catalogos.CatalogoItemResponse;
import com.factura.sistemafactura.dto.personas.conductores.ConductorRequest;
import com.factura.sistemafactura.dto.personas.conductores.ConductorResponse;

import java.util.List;

public interface ConductorService {
    List<ConductorResponse> listar();
    List<ConductorResponse> listarActivos();
    ConductorResponse obtener(Long id);
    ConductorResponse crear(ConductorRequest request);
    ConductorResponse actualizar(Long id, ConductorRequest request);
    ConductorResponse inactivar(Long id);
    ConductorResponse activar(Long id);
    List<CatalogoItemResponse> listarTiposPersona();
    List<CatalogoItemResponse> listarTiposDocumento();
}
