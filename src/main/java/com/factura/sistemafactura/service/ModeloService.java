package com.factura.sistemafactura.service;

import com.factura.sistemafactura.dto.ModeloRequest;
import com.factura.sistemafactura.dto.ModeloResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface ModeloService {
    Page<ModeloResponse> listar(String nombre, String estado, Long marcaId, Pageable pageable);
    ModeloResponse crear(ModeloRequest request);
    ModeloResponse actualizar(Long id, ModeloRequest request);
    ModeloResponse toggleEstado(Long id);
}
