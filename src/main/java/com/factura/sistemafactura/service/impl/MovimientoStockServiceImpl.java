package com.factura.sistemafactura.service.impl;

import com.factura.sistemafactura.dto.KardexMovimientoResponse;
import com.factura.sistemafactura.dto.MovimientoRequest;
import com.factura.sistemafactura.entity.Almacen;
import com.factura.sistemafactura.entity.DireccionMovimiento;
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
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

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

        String detalle = request.getDetalle() != null ? request.getDetalle() : request.getMotivo();
        int ajuste = calcularAjuste(tipo, request.getCantidad(), request.getSalida(), detalle);
        StockAlmacen stock = stockAlmacenRepository.findByProductoIdAndAlmacenId(producto.getId(), almacen.getId())
                .orElseGet(() -> {
                    StockAlmacen s = new StockAlmacen();
                    s.setProducto(producto);
                    s.setAlmacen(almacen);
                    s.setStock(0);
                    return s;
                });
        int stockAnterior = stock.getStock();
        int nuevoStock = stockAnterior + ajuste;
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
        mov.setDetalle(detalle);
        mov.setDireccion(ajuste >= 0 ? DireccionMovimiento.ENTRADA : DireccionMovimiento.SALIDA);
        mov.setStockAnterior(stockAnterior);
        mov.setStockAcumulado(nuevoStock);
        mov.setFechaMovimiento(LocalDateTime.now());
        return movimientoStockRepository.save(mov);
    }

    @Override
    @Transactional(readOnly = true)
    public List<KardexMovimientoResponse> listar(String texto, Long almacenId, LocalDate fechaInicio,
            LocalDate fechaFin) {
        LocalDate inicio = fechaInicio;
        LocalDate fin = fechaFin;
        if (inicio != null && fin != null && fin.isBefore(inicio)) {
            LocalDate tmp = inicio;
            inicio = fin;
            fin = tmp;
        }

        Specification<MovimientoStock> spec = Specification.where(null);

        if (texto != null && !texto.isBlank()) {
            String buscado = texto.toLowerCase(Locale.ROOT);
            spec = spec.and((root, query, cb) -> {
                var producto = root.join("producto");
                return cb.or(
                        cb.like(cb.lower(producto.get("nombre")), "%" + buscado + "%"),
                        cb.like(cb.lower(producto.get("codigoInventario")), "%" + buscado + "%"));
            });
        }

        if (almacenId != null) {
            spec = spec.and((root, query, cb) -> cb.equal(root.get("almacen").get("id"), almacenId));
        }

        if (inicio != null) {
            LocalDateTime desde = inicio.atStartOfDay();
            spec = spec.and((root, query, cb) -> cb.greaterThanOrEqualTo(root.get("fechaMovimiento"), desde));
        }

        if (fin != null) {
            LocalDateTime hasta = fin.atTime(23, 59, 59);
            spec = spec.and((root, query, cb) -> cb.lessThanOrEqualTo(root.get("fechaMovimiento"), hasta));
        }

        List<MovimientoStock> movimientos = movimientoStockRepository.findAll(
                spec, Sort.by(Sort.Direction.DESC, "fechaMovimiento", "id"));

        Map<Long, Integer> saldoDespuesPorMovimiento = calcularSaldoDespuesDeMovimiento(movimientos);

        return movimientos.stream()
                .map(mov -> mapearKardexResponse(mov, saldoDespuesPorMovimiento.get(mov.getId())))
                .collect(Collectors.toList());
    }

    private int calcularAjuste(TipoMovimiento tipo, Integer cantidad, Boolean salidaFlag, String detalle) {
        boolean resta = salidaFlag != null ? salidaFlag : esSalida(tipo, detalle);
        int q = cantidad == null ? 0 : cantidad;
        return resta ? -q : q;
    }

    private KardexMovimientoResponse mapearKardexResponse(MovimientoStock mov, Integer stock) {
        String detalle = mov.getDetalle() != null ? mov.getDetalle() : mov.getMotivo();
        boolean entrada = mov.getDireccion() != null
                ? mov.getDireccion() == DireccionMovimiento.ENTRADA
                : !esSalida(mov.getTipoMovimiento(), detalle);
        KardexMovimientoResponse dto = new KardexMovimientoResponse();
        dto.setId(mov.getId());
        dto.setProductoId(mov.getProducto() != null ? mov.getProducto().getId() : null);
        dto.setCodigoInventario(mov.getProducto() != null ? mov.getProducto().getCodigoInventario() : null);
        dto.setProducto(mov.getProducto() != null ? mov.getProducto().getNombre() : null);
        dto.setAlmacenId(mov.getAlmacen() != null ? mov.getAlmacen().getId() : null);
        dto.setAlmacen(mov.getAlmacen() != null ? mov.getAlmacen().getNombre() : null);
        dto.setTipoMovimiento(mov.getTipoMovimiento() != null ? mov.getTipoMovimiento().getNombre() : null);
        dto.setEntrada(entrada);
        dto.setCantidad(mov.getCantidad());
        dto.setMotivo(mov.getMotivo());
        dto.setDetalle(mov.getDetalle());
        dto.setDireccion(mov.getDireccion() != null ? mov.getDireccion().name().toLowerCase(Locale.ROOT)
                : (entrada ? "entrada" : "salida"));
        dto.setFechaMovimiento(mov.getFechaMovimiento());
        dto.setStockAnterior(mov.getStockAnterior());
        dto.setStockResultante(mov.getStockAcumulado() != null ? mov.getStockAcumulado() : stock);
        return dto;
    }

    private Map<Long, Integer> calcularSaldoDespuesDeMovimiento(List<MovimientoStock> movimientosFiltrados) {
        Map<Long, Integer> resultado = new HashMap<>();
        if (movimientosFiltrados.isEmpty()) {
            return resultado;
        }

        Map<String, Integer> stockActualPorClave = new HashMap<>();
        for (MovimientoStock mov : movimientosFiltrados) {
            Long prodId = mov.getProducto() != null ? mov.getProducto().getId() : null;
            Long almId = mov.getAlmacen() != null ? mov.getAlmacen().getId() : null;
            if (prodId == null || almId == null) {
                continue;
            }
            String key = clave(prodId, almId);
            stockActualPorClave.computeIfAbsent(key,
                    k -> stockAlmacenRepository.findByProductoIdAndAlmacenId(prodId, almId)
                            .map(sa -> sa.getStock() == null ? 0 : sa.getStock())
                            .orElse(0));
        }

        for (Map.Entry<String, Integer> entry : stockActualPorClave.entrySet()) {
            long[] ids = parseClave(entry.getKey());
            List<MovimientoStock> historial = movimientoStockRepository
                    .findByProductoIdAndAlmacenIdOrderByFechaMovimientoDescIdDesc(ids[0], ids[1]);
            int saldo = entry.getValue();
            for (MovimientoStock mov : historial) {
                resultado.put(mov.getId(), saldo);
                String detalle = mov.getDetalle() != null ? mov.getDetalle() : mov.getMotivo();
                Boolean salidaFlag = mov.getDireccion() != null ? mov.getDireccion() == DireccionMovimiento.SALIDA
                        : null;
                saldo = saldo - calcularAjuste(mov.getTipoMovimiento(), mov.getCantidad(), salidaFlag, detalle);
            }
        }
        return resultado;
    }

    private boolean esSalida(TipoMovimiento tipo, String detalle) {
        String nombre = tipo != null && tipo.getNombre() != null ? tipo.getNombre().toLowerCase(Locale.ROOT) : "";
        boolean salidaBasica = nombre.contains("salida") || nombre.contains("venta") || nombre.contains("egreso");
        if (nombre.contains("traslado")) {
            String det = detalle != null ? detalle.toLowerCase(Locale.ROOT) : "";
            if (det.contains("destino") || det.contains("entrada") || det.contains("recibe")) {
                return false;
            }
            if (det.contains("origen") || det.contains("salida") || det.contains("envia")) {
                return true;
            }
        }
        return salidaBasica;
    }

    private String clave(Long productoId, Long almacenId) {
        return productoId + ":" + almacenId;
    }

    private long[] parseClave(String clave) {
        String[] parts = clave.split(":");
        if (parts.length != 2) {
            return new long[] { 0L, 0L };
        }
        return new long[] { Long.parseLong(parts[0]), Long.parseLong(parts[1]) };
    }
}
