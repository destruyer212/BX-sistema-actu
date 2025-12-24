package com.factura.sistemafactura.service.almacen;

import com.factura.sistemafactura.dto.almacen.stock.AlmacenRequest;
import com.factura.sistemafactura.dto.almacen.stock.AlmacenResponse;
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
