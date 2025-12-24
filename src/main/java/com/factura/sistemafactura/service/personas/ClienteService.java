package com.factura.sistemafactura.service.personas;

import com.factura.sistemafactura.dto.personas.clientes.ClienteCatalogosResponse;
import com.factura.sistemafactura.dto.personas.clientes.ClienteRequest;
import com.factura.sistemafactura.dto.personas.clientes.ClienteResponse;

import java.util.List;

public interface ClienteService {
    List<ClienteResponse> listar(String termino, String estado);
    ClienteResponse obtener(Long id);
    ClienteCatalogosResponse obtenerCatalogos();
    ClienteResponse crear(ClienteRequest request);
    ClienteResponse actualizar(Long id, ClienteRequest request);
    ClienteResponse toggleEstado(Long id);
}
