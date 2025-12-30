package com.factura.sistemafactura.service.catalogos;

import com.factura.sistemafactura.dto.almacen.productos.ProductoCatalogoResponse;
import com.factura.sistemafactura.dto.almacen.stock.StockPorAlmacenResponse;
import com.factura.sistemafactura.entity.almacen.Almacen;
import com.factura.sistemafactura.entity.almacen.Producto;
import com.factura.sistemafactura.entity.almacen.StockAlmacen;
import com.factura.sistemafactura.repository.almacen.AlmacenRepository;
import com.factura.sistemafactura.repository.almacen.ProductoRepository;
import com.factura.sistemafactura.repository.almacen.StockAlmacenRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class CatalogoProductoService {

    private final ProductoRepository productoRepository;
    private final StockAlmacenRepository stockAlmacenRepository;
    private final AlmacenRepository almacenRepository;
    private static final int DEFAULT_LIMIT = 50;
    private static final Sort DEFAULT_SORT = Sort.by(Sort.Order.asc("nombre"), Sort.Order.asc("id"));

    public CatalogoProductoService(ProductoRepository productoRepository,
            StockAlmacenRepository stockAlmacenRepository,
            AlmacenRepository almacenRepository) {
        this.productoRepository = productoRepository;
        this.stockAlmacenRepository = stockAlmacenRepository;
        this.almacenRepository = almacenRepository;
    }

    @Transactional(readOnly = true)
    public List<ProductoCatalogoResponse> buscar(String query) {
        Specification<Producto> spec = Specification.where(null);
        if (query != null && !query.isBlank()) {
            String q = query.toLowerCase(Locale.ROOT);
            spec = spec.and((root, cq, cb) -> cb.or(
                    cb.like(cb.lower(root.get("nombre")), "%" + q + "%"),
                    cb.like(cb.lower(root.get("codigoInventario")), "%" + q + "%")
            ));
        }
        List<Producto> productos = productoRepository.findAll(spec, DEFAULT_SORT);
        if (productos.size() > DEFAULT_LIMIT) {
            productos = productos.subList(0, DEFAULT_LIMIT);
        }
        List<Almacen> almacenesActivos = almacenRepository.findByEstadoIgnoreCase("ACTIVO");
        return mapearProductos(productos, almacenesActivos);
    }

    @Transactional(readOnly = true)
    public Page<ProductoCatalogoResponse> buscar(String query, Long categoriaId, Pageable pageable) {
        Pageable resolvedPageable = pageable != null ? pageable : PageRequest.of(0, DEFAULT_LIMIT, DEFAULT_SORT);
        Specification<Producto> spec = Specification.where(null);
        if (query != null && !query.isBlank()) {
            String q = query.toLowerCase(Locale.ROOT);
            spec = spec.and((root, cq, cb) -> cb.or(
                    cb.like(cb.lower(root.get("nombre")), "%" + q + "%"),
                    cb.like(cb.lower(root.get("codigoInventario")), "%" + q + "%")
            ));
        }
        if (categoriaId != null) {
            spec = spec.and((root, cq, cb) -> cb.equal(root.get("categoria").get("id"), categoriaId));
        }

        List<Almacen> almacenesActivos = almacenRepository.findByEstadoIgnoreCase("ACTIVO");
        Page<Producto> page;
        if (almacenesActivos.isEmpty()) {
            page = productoRepository.findAll(spec, resolvedPageable);
        } else {
            List<Long> almacenIds = almacenesActivos.stream().map(Almacen::getId).collect(Collectors.toList());
            page = productoRepository.findCatalogoPage(query, categoriaId, almacenIds, resolvedPageable);
        }
        List<Producto> productos = page.getContent();
        List<ProductoCatalogoResponse> content = mapearProductos(productos, almacenesActivos);
        return new PageImpl<>(content, resolvedPageable, page.getTotalElements());
    }

    private List<ProductoCatalogoResponse> mapearProductos(List<Producto> productos, List<Almacen> almacenesActivos) {
        if (productos == null || productos.isEmpty()) {
            return List.of();
        }
        List<Long> productoIds = productos.stream().map(Producto::getId).collect(Collectors.toList());
        List<Long> almacenIds = almacenesActivos.stream().map(Almacen::getId).collect(Collectors.toList());
        Map<Long, Map<Long, Integer>> stockIndex = new HashMap<>();
        if (!productoIds.isEmpty() && !almacenIds.isEmpty()) {
            List<StockAlmacen> stocks = stockAlmacenRepository.findByProductoIdInAndAlmacenIdIn(productoIds, almacenIds);
            for (StockAlmacen stock : stocks) {
                Long prodId = stock.getProducto().getId();
                Long almId = stock.getAlmacen().getId();
                stockIndex.computeIfAbsent(prodId, key -> new HashMap<>()).put(almId, stock.getStock());
            }
        }
        return productos.stream()
                .map(p -> mapearProducto(p, almacenesActivos, stockIndex.get(p.getId())))
                .collect(Collectors.toList());
    }

    private ProductoCatalogoResponse mapearProducto(Producto p,
                                                    List<Almacen> almacenesActivos,
                                                    Map<Long, Integer> stockPorAlmacen) {
        ProductoCatalogoResponse dto = new ProductoCatalogoResponse();
        dto.setId(p.getId());
        dto.setCodigoInventario(p.getCodigoInventario());
        dto.setNombre(p.getNombre());
        dto.setPrecioMayor(p.getPrecioMayor());
        dto.setPrecioUnitario(p.getPrecioUnitario());
        dto.setPrecioOferta(p.getPrecioOferta());
        dto.setPrecioPreferencial(p.getPrecioPreferencial());
        dto.setPrecioR(p.getPrecioR());

        List<StockPorAlmacenResponse> stockRes = new ArrayList<>();
        for (Almacen alm : almacenesActivos) {
            Integer stock = stockPorAlmacen != null ? stockPorAlmacen.get(alm.getId()) : null;
            stockRes.add(new StockPorAlmacenResponse(alm.getId(), alm.getNombre(), stock != null ? stock : 0));
        }
        dto.setStockPorAlmacen(stockRes);
        return dto;
    }
}
