package com.factura.sistemafactura.service.impl;

import com.factura.sistemafactura.dto.MovimientoRequest;
import com.factura.sistemafactura.entity.Almacen;
import com.factura.sistemafactura.entity.MovimientoStock;
import com.factura.sistemafactura.entity.Producto;
import com.factura.sistemafactura.entity.StockAlmacen;
import com.factura.sistemafactura.entity.TipoMovimiento;
import com.factura.sistemafactura.repository.AlmacenRepository;
import com.factura.sistemafactura.repository.MovimientoStockRepository;
import com.factura.sistemafactura.repository.ProductoRepository;
import com.factura.sistemafactura.repository.StockAlmacenRepository;
import com.factura.sistemafactura.repository.TipoMovimientoRepository;
import com.factura.sistemafactura.service.MovimientoStockService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
public class MovimientoStockServiceImpl implements MovimientoStockService {

    private final MovimientoStockRepository movimientoStockRepository;
    private final ProductoRepository productoRepository;
    private final AlmacenRepository almacenRepository;
    private final TipoMovimientoRepository tipoMovimientoRepository;
    private final StockAlmacenRepository stockAlmacenRepository;

    public MovimientoStockServiceImpl(MovimientoStockRepository movimientoStockRepository,
                                      ProductoRepository productoRepository,
                                      AlmacenRepository almacenRepository,
                                      TipoMovimientoRepository tipoMovimientoRepository,
                                      StockAlmacenRepository stockAlmacenRepository) {
        this.movimientoStockRepository = movimientoStockRepository;
        this.productoRepository = productoRepository;
        this.almacenRepository = almacenRepository;
        this.tipoMovimientoRepository = tipoMovimientoRepository;
        this.stockAlmacenRepository = stockAlmacenRepository;
    }

    @Override
    @Transactional
    public MovimientoStock registrarMovimiento(MovimientoRequest request) {
        Producto producto = productoRepository.findById(request.getProductoId())
                .orElseThrow(() -> new IllegalArgumentException("Producto no encontrado"));
        Almacen almacen = almacenRepository.findById(request.getAlmacenId())
                .orElseThrow(() -> new IllegalArgumentException("Almacén no encontrado"));
        TipoMovimiento tipo = tipoMovimientoRepository.findById(request.getTipoMovimientoId())
                .orElseThrow(() -> new IllegalArgumentException("Tipo de movimiento no encontrado"));

        int ajuste = calcularAjuste(tipo, request.getCantidad());
        StockAlmacen stock = stockAlmacenRepository.findByProductoIdAndAlmacenId(producto.getId(), almacen.getId())
                .orElseGet(() -> {
                    StockAlmacen s = new StockAlmacen();
                    s.setProducto(producto);
                    s.setAlmacen(almacen);
                    s.setStock(0);
                    return s;
                });
        int nuevoStock = stock.getStock() + ajuste;
        if (nuevoStock < 0) {
            throw new IllegalArgumentException("Stock insuficiente");
        }
        stock.setStock(nuevoStock);
        stockAlmacenRepository.save(stock);

        MovimientoStock mov = new MovimientoStock();
        mov.setProducto(producto);
        mov.setAlmacen(almacen);
        mov.setCantidad(request.getCantidad());
        mov.setTipoMovimiento(tipo);
        mov.setMotivo(request.getMotivo());
        mov.setReferencia(request.getReferencia());
        mov.setDetalleVenta(request.getDetalleVenta());
        mov.setFechaMovimiento(LocalDateTime.now());
        return movimientoStockRepository.save(mov);
    }

    private int calcularAjuste(TipoMovimiento tipo, Integer cantidad) {
        String nombre = tipo.getNombre() == null ? "" : tipo.getNombre().toLowerCase();
        boolean resta = nombre.contains("salida") || nombre.contains("venta") || nombre.contains("egreso");
        int q = cantidad == null ? 0 : cantidad;
        return resta ? -q : q;
    }
}
