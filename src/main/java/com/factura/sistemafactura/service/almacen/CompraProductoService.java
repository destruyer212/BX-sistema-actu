package com.factura.sistemafactura.service.almacen;

import com.factura.sistemafactura.dto.almacen.compra.ProductoCompraHistorialItemResponse;
import com.factura.sistemafactura.dto.almacen.compra.ProductoCompraHistorialPageResponse;
import com.factura.sistemafactura.dto.almacen.compra.ProductoCompraHistorialResponse;
import com.factura.sistemafactura.dto.almacen.compra.ProductoCompraInfoResponse;
import com.factura.sistemafactura.dto.almacen.compra.ProductoCompraResumenResponse;
import com.factura.sistemafactura.entity.almacen.MovimientoCompraPrecio;
import com.factura.sistemafactura.entity.almacen.Producto;
import com.factura.sistemafactura.entity.enums.DireccionMovimiento;
import com.factura.sistemafactura.entity.enums.EstadoMovimiento;
import com.factura.sistemafactura.entity.enums.OperacionCompraOrigen;
import com.factura.sistemafactura.repository.almacen.MovimientoCompraPrecioRepository;
import com.factura.sistemafactura.repository.almacen.MovimientoStockRepository;
import com.factura.sistemafactura.repository.almacen.ProductoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

@Service
public class CompraProductoService {

    private static final List<Long> TIPOS_COMPRA = List.of(1L, 4L);
    private static final int DEFAULT_LIMIT = 20;
    private static final int MAX_LIMIT = 200;

    private final MovimientoStockRepository movimientoStockRepository;
    private final MovimientoCompraPrecioRepository movimientoCompraPrecioRepository;
    private final ProductoRepository productoRepository;

    public CompraProductoService(MovimientoStockRepository movimientoStockRepository,
            MovimientoCompraPrecioRepository movimientoCompraPrecioRepository,
            ProductoRepository productoRepository) {
        this.movimientoStockRepository = movimientoStockRepository;
        this.movimientoCompraPrecioRepository = movimientoCompraPrecioRepository;
        this.productoRepository = productoRepository;
    }

    @Transactional(readOnly = true)
    public List<ProductoCompraResumenResponse> listarProductos(LocalDate fechaInicio, LocalDate fechaFin,
            Long proveedorId, String origen, Boolean soloPendientesHistorial) {
        LocalDateTime desde = fechaInicio != null ? fechaInicio.atStartOfDay() : null;
        LocalDateTime hasta = fechaFin != null ? fechaFin.atTime(23, 59, 59) : null;
        OperacionCompraOrigen origenFiltro = parseOrigen(origen);

        List<ProductoCompraResumenResponse> resumen = movimientoStockRepository.fetchResumenProductosCompra(
                EstadoMovimiento.APROBADO, DireccionMovimiento.ENTRADA, TIPOS_COMPRA,
                desde, hasta, origenFiltro, proveedorId);

        if (resumen.isEmpty()) {
            return resumen;
        }

        List<Long> productoIds = resumen.stream()
                .map(ProductoCompraResumenResponse::getProductoId)
                .filter(Objects::nonNull)
                .collect(Collectors.toList());

        Map<Long, MovimientoCompraPrecio> ultimoPorProducto = movimientoCompraPrecioRepository
                .findUltimosPorProducto(productoIds, proveedorId, desde, hasta)
                .stream()
                .collect(Collectors.toMap(mcp -> mcp.getProducto().getId(), mcp -> mcp));

        for (ProductoCompraResumenResponse item : resumen) {
            MovimientoCompraPrecio ultimo = ultimoPorProducto.get(item.getProductoId());
            if (ultimo != null) {
                item.setUltimoCosto(ultimo.getPrecio());
                if (ultimo.getProveedor() != null) {
                    item.setUltimoProveedorId(ultimo.getProveedor().getId());
                    item.setUltimoProveedorNombre(ultimo.getProveedor().getNombre());
                }
                item.setFechaUltimaCompra(ultimo.getFecha());
                item.setEstadoHistorial("Con historial");
            } else {
                item.setEstadoHistorial("Sin historial");
            }
        }

        if (Boolean.TRUE.equals(soloPendientesHistorial)) {
            return resumen.stream()
                    .filter(item -> "Sin historial".equalsIgnoreCase(item.getEstadoHistorial()))
                    .collect(Collectors.toList());
        }

        return resumen;
    }

    @Transactional(readOnly = true)
    public ProductoCompraHistorialResponse obtenerHistorial(Long productoId, Integer limit, Integer offset) {
        if (productoId == null) {
            throw new IllegalArgumentException("Producto invalido");
        }
        int safeLimit = limit == null || limit <= 0 ? DEFAULT_LIMIT : Math.min(limit, MAX_LIMIT);
        int safeOffset = offset == null || offset < 0 ? 0 : offset;

        int queryLimit = Math.min(safeLimit + 1, MAX_LIMIT + 1);
        List<MovimientoCompraPrecioRepository.ProductoCompraHistorialAgrupadoProjection> result =
                movimientoCompraPrecioRepository.fetchHistorialAgrupado(
                        productoId, null, null, null, null, queryLimit, safeOffset);

        boolean hasMore = result.size() > safeLimit;
        if (hasMore) {
            result = result.subList(0, safeLimit);
        }

        List<ProductoCompraHistorialItemResponse> items = new ArrayList<>();
        for (MovimientoCompraPrecioRepository.ProductoCompraHistorialAgrupadoProjection row : result) {
            ProductoCompraHistorialItemResponse item = new ProductoCompraHistorialItemResponse();
            item.setOperacionCompraId(row.getOperacionCompraId());
            item.setOrigen(row.getOrigen());
            item.setFecha(row.getFecha());
            item.setProveedorId(row.getProveedorId());
            item.setProveedorNombre(row.getProveedorNombre());
            item.setPrecio(row.getPrecio());
            item.setRegistradoPorId(row.getRegistradoPorId());
            item.setRegistradoPorNombre(row.getRegistradoPorNombre());
            item.setObservacion(row.getObservacion());
            item.setMovimientoIds(row.getMovimientoIds());
            item.setAlmacenes(row.getAlmacenes());
            item.setCantidadTotal(row.getCantidadTotal());
            items.add(item);
        }

        ProductoCompraHistorialResponse response = new ProductoCompraHistorialResponse();
        response.setProductoId(productoId);
        response.setLimit(safeLimit);
        response.setOffset(safeOffset);
        response.setHasMore(hasMore);
        response.setItems(items);
        return response;
    }

    @Transactional(readOnly = true)
    public ProductoCompraHistorialPageResponse obtenerHistorialDetalle(Long productoId, LocalDate fechaInicio,
            LocalDate fechaFin, Long proveedorId, String origen, Integer page, Integer size) {
        if (productoId == null) {
            throw new IllegalArgumentException("Producto invalido");
        }
        int safePage = page == null || page < 0 ? 0 : page;
        int safeSize = size == null || size <= 0 ? DEFAULT_LIMIT : Math.min(size, MAX_LIMIT);
        int offset = safePage * safeSize;
        LocalDateTime desde = fechaInicio != null ? fechaInicio.atStartOfDay() : null;
        LocalDateTime hasta = fechaFin != null ? fechaFin.atTime(23, 59, 59) : null;
        OperacionCompraOrigen origenFiltro = parseOrigen(origen);
        String origenValue = origenFiltro != null ? origenFiltro.name() : null;

        long total = movimientoCompraPrecioRepository.countHistorialAgrupado(
                productoId, proveedorId, desde, hasta, origenValue);
        int totalPages = safeSize > 0 ? (int) Math.ceil((double) total / safeSize) : 0;

        List<MovimientoCompraPrecioRepository.ProductoCompraHistorialAgrupadoProjection> rows =
                movimientoCompraPrecioRepository.fetchHistorialAgrupado(
                        productoId, proveedorId, desde, hasta, origenValue, safeSize, offset);

        List<ProductoCompraHistorialItemResponse> items = new ArrayList<>();
        for (MovimientoCompraPrecioRepository.ProductoCompraHistorialAgrupadoProjection row : rows) {
            ProductoCompraHistorialItemResponse item = new ProductoCompraHistorialItemResponse();
            item.setOperacionCompraId(row.getOperacionCompraId());
            item.setOrigen(row.getOrigen());
            item.setFecha(row.getFecha());
            item.setProveedorId(row.getProveedorId());
            item.setProveedorNombre(row.getProveedorNombre());
            item.setPrecio(row.getPrecio());
            item.setRegistradoPorId(row.getRegistradoPorId());
            item.setRegistradoPorNombre(row.getRegistradoPorNombre());
            item.setObservacion(row.getObservacion());
            item.setMovimientoIds(row.getMovimientoIds());
            item.setAlmacenes(row.getAlmacenes());
            item.setCantidadTotal(row.getCantidadTotal());
            items.add(item);
        }

        ProductoCompraHistorialPageResponse response = new ProductoCompraHistorialPageResponse();
        response.setProductoId(productoId);
        response.setPage(safePage);
        response.setSize(safeSize);
        response.setTotal(total);
        response.setTotalPages(totalPages);
        response.setItems(items);
        return response;
    }

    @Transactional(readOnly = true)
    public ProductoCompraInfoResponse obtenerProductoInfo(Long productoId) {
        if (productoId == null) {
            throw new IllegalArgumentException("Producto invalido");
        }
        Producto producto = productoRepository.findById(productoId)
                .orElseThrow(() -> new IllegalArgumentException("Producto no encontrado"));
        ProductoCompraInfoResponse response = new ProductoCompraInfoResponse();
        response.setProductoId(producto.getId());
        response.setCodigoInventario(producto.getCodigoInventario());
        response.setNombre(producto.getNombre());
        response.setCategoria(producto.getCategoria() != null ? producto.getCategoria().getNombre() : null);
        response.setModelo(producto.getModelo() != null ? producto.getModelo().getNombre() : null);
        return response;
    }

    private OperacionCompraOrigen parseOrigen(String origen) {
        if (origen == null || origen.isBlank()) {
            return null;
        }
        String value = origen.trim().toUpperCase(Locale.ROOT);
        if ("ALL".equals(value)) {
            return null;
        }
        try {
            return OperacionCompraOrigen.valueOf(value);
        } catch (IllegalArgumentException ex) {
            return null;
        }
    }
}
