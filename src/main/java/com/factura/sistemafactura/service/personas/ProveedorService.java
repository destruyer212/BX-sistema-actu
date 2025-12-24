package com.factura.sistemafactura.service.personas;

import com.factura.sistemafactura.dto.personas.proveedores.ProveedorCatalogosResponse;
import com.factura.sistemafactura.dto.personas.proveedores.ProveedorRequest;
import com.factura.sistemafactura.dto.personas.proveedores.ProveedorExportResponse;
import com.factura.sistemafactura.dto.personas.proveedores.ProveedorResponse;

import java.util.List;

public interface ProveedorService {
    List<ProveedorResponse> listar(String termino, String estado);
    ProveedorCatalogosResponse obtenerCatalogos();
    ProveedorResponse crear(ProveedorRequest request);
    ProveedorResponse actualizar(Long id, ProveedorRequest request);
    ProveedorResponse toggleEstado(Long id);

    List<ProveedorExportResponse> exportar();
}
