package com.factura.sistemafactura.service;

import com.factura.sistemafactura.dto.CategoriaRequest;
import com.factura.sistemafactura.dto.CategoriaResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface CategoriaService {
    Page<CategoriaResponse> listar(String nombre, String estado, Pageable pageable);
    CategoriaResponse crear(CategoriaRequest request);
    CategoriaResponse actualizar(Long id, CategoriaRequest request);
    CategoriaResponse toggleEstado(Long id);
}
