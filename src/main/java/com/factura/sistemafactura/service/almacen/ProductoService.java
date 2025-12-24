package com.factura.sistemafactura.service.almacen;

import com.factura.sistemafactura.dto.almacen.productos.ProductoRequest;
import com.factura.sistemafactura.dto.almacen.productos.ProductoResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface ProductoService {
    Page<ProductoResponse> listar(Pageable pageable);
    ProductoResponse crear(ProductoRequest request);
    ProductoResponse actualizar(Long id, ProductoRequest request);
    ProductoResponse toggleEstado(Long id);
}
