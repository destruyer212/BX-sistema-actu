package com.factura.sistemafactura.service.almacen;

import com.factura.sistemafactura.dto.almacen.productos.ProductoListadoResponse;
import com.factura.sistemafactura.dto.almacen.productos.ProductoRequest;
import com.factura.sistemafactura.dto.almacen.productos.ProductoResponse;
import com.factura.sistemafactura.dto.almacen.productos.ProductoFotoResponse;
import com.factura.sistemafactura.dto.almacen.productos.ProductoStockAjusteRequest;
import com.factura.sistemafactura.dto.almacen.productos.ProductoStockAjusteResponse;
import com.factura.sistemafactura.dto.almacen.productos.ProductoStockIngresoRequest;
import com.factura.sistemafactura.dto.almacen.productos.ProductoStockIngresoResponse;
import com.factura.sistemafactura.dto.almacen.productos.ProductoStockAlmacenResponse;
import com.factura.sistemafactura.entity.enums.EstadoRegistro;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;
import java.util.List;

public interface ProductoService {
    Page<ProductoListadoResponse> listar(String texto,
                                         Long categoriaId,
                                         Long marcaId,
                                         Long modeloId,
                                         EstadoRegistro estado,
                                         LocalDate fechaInicio,
                                         LocalDate fechaFin,
                                         String stockOperador,
                                         Integer stockValor,
                                         Pageable pageable);
    ProductoResponse obtener(Long id);
    ProductoResponse crear(ProductoRequest request);
    ProductoResponse actualizar(Long id, ProductoRequest request);
    ProductoResponse toggleEstado(Long id);
    ProductoFotoResponse actualizarFoto(Long id, MultipartFile file);
    ProductoFotoResponse obtenerFoto(Long id);
    List<ProductoStockAlmacenResponse> obtenerStockPorAlmacen(Long productoId);
    ProductoStockAjusteResponse ajustarStock(Long productoId, ProductoStockAjusteRequest request);

    ProductoStockIngresoResponse ingresarStock(Long productoId, ProductoStockIngresoRequest request);
}
