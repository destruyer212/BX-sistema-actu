package com.factura.sistemafactura.service.impl;

import com.factura.sistemafactura.dto.inventario.pendientes.InventarioProductoResponse;
import com.factura.sistemafactura.entity.enums.EstadoRegistro;
import com.factura.sistemafactura.entity.almacen.Producto;
import com.factura.sistemafactura.repository.almacen.ProductoRepository;
import com.factura.sistemafactura.repository.almacen.StockAlmacenRepository;
import com.factura.sistemafactura.service.almacen.InventarioService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class InventarioServiceImpl implements InventarioService {

    private final ProductoRepository productoRepository;
    private final StockAlmacenRepository stockAlmacenRepository;

    public InventarioServiceImpl(ProductoRepository productoRepository,
                                 StockAlmacenRepository stockAlmacenRepository) {
        this.productoRepository = productoRepository;
        this.stockAlmacenRepository = stockAlmacenRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public List<InventarioProductoResponse> listarInventario() {
        List<Producto> productos = productoRepository.findAll();
        return productos.stream().map(p -> {
            int stock1 = stockAlmacenRepository.findByProductoIdAndAlmacenId(p.getId(), 1L)
                    .map(s -> s.getStock() == null ? 0 : s.getStock()).orElse(0);
            int stock2 = stockAlmacenRepository.findByProductoIdAndAlmacenId(p.getId(), 2L)
                    .map(s -> s.getStock() == null ? 0 : s.getStock()).orElse(0);
            int stock3 = stockAlmacenRepository.findByProductoIdAndAlmacenId(p.getId(), 3L)
                    .map(s -> s.getStock() == null ? 0 : s.getStock()).orElse(0);
            InventarioProductoResponse dto = new InventarioProductoResponse();
            dto.setId(p.getId());
            dto.setCodigoInventario(p.getCodigoInventario());
            dto.setNombre(p.getNombre());
            dto.setCategoria(p.getCategoria() != null ? p.getCategoria().getNombre() : null);
            dto.setEstado(p.getEstado() == EstadoRegistro.ACTIVO ? "Activo" : "Inactivo");
            dto.setStockAlmacen1(stock1);
            dto.setStockAlmacen2(stock2);
            dto.setStockAlmacen3(stock3);
            dto.setStockTotal(stock1 + stock2 + stock3);
            dto.setFechaCreacion(p.getFechaCreacion());
            return dto;
        }).collect(Collectors.toList());
    }
}
