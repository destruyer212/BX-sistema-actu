package com.factura.sistemafactura.service.catalogos;

import com.factura.sistemafactura.dto.catalogos.CategoriaRequest;
import com.factura.sistemafactura.dto.catalogos.CategoriaResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface CategoriaService {
    Page<CategoriaResponse> listar(String nombre, String estado, Pageable pageable);
    CategoriaResponse crear(CategoriaRequest request);
    CategoriaResponse actualizar(Long id, CategoriaRequest request);
    CategoriaResponse toggleEstado(Long id);
    boolean existeNombre(String nombre, Long excludeId);
}
