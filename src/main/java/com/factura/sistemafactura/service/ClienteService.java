package com.factura.sistemafactura.service;

import com.factura.sistemafactura.dto.ClienteCatalogosResponse;
import com.factura.sistemafactura.dto.ClienteRequest;
import com.factura.sistemafactura.dto.ClienteResponse;

import java.util.List;

public interface ClienteService {
    List<ClienteResponse> listar(String termino, String estado);
    ClienteResponse obtener(Long id);
    ClienteCatalogosResponse obtenerCatalogos();
    ClienteResponse crear(ClienteRequest request);
    ClienteResponse actualizar(Long id, ClienteRequest request);
    ClienteResponse toggleEstado(Long id);
}
