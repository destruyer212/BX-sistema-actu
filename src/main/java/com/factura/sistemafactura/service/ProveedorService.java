package com.factura.sistemafactura.service;

import com.factura.sistemafactura.dto.ProveedorCatalogosResponse;
import com.factura.sistemafactura.dto.ProveedorRequest;
import com.factura.sistemafactura.dto.ProveedorExportResponse;
import com.factura.sistemafactura.dto.ProveedorResponse;

import java.util.List;

public interface ProveedorService {
    List<ProveedorResponse> listar(String termino, String estado);
    ProveedorCatalogosResponse obtenerCatalogos();
    ProveedorResponse crear(ProveedorRequest request);
    ProveedorResponse actualizar(Long id, ProveedorRequest request);
    ProveedorResponse toggleEstado(Long id);

    List<ProveedorExportResponse> exportar();
}
