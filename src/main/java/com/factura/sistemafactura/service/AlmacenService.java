package com.factura.sistemafactura.service;

import com.factura.sistemafactura.dto.AlmacenRequest;
import com.factura.sistemafactura.dto.AlmacenResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;

public interface AlmacenService {
    Page<AlmacenResponse> listar(String nombre, String ubicacion, String estado, Pageable pageable);
    AlmacenResponse crear(AlmacenRequest request);
    AlmacenResponse actualizar(Long id, AlmacenRequest request);
    AlmacenResponse toggleEstado(Long id);
    List<AlmacenResponse> listarActivos();
}
