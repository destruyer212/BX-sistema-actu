package com.factura.sistemafactura.service;

import com.factura.sistemafactura.dto.MarcaRequest;
import com.factura.sistemafactura.dto.MarcaResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface MarcaService {
    Page<MarcaResponse> listar(String nombre, String estado, Pageable pageable);
    MarcaResponse crear(MarcaRequest request);
    MarcaResponse actualizar(Long id, MarcaRequest request);
    MarcaResponse toggleEstado(Long id);
}
