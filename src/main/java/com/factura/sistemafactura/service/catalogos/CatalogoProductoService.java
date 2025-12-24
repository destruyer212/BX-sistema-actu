package com.factura.sistemafactura.service.catalogos;

import com.factura.sistemafactura.dto.almacen.productos.ProductoCatalogoResponse;
import com.factura.sistemafactura.dto.almacen.stock.StockPorAlmacenResponse;
import com.factura.sistemafactura.entity.almacen.Almacen;
import com.factura.sistemafactura.entity.almacen.Producto;
import com.factura.sistemafactura.entity.almacen.StockAlmacen;
import com.factura.sistemafactura.repository.almacen.AlmacenRepository;
import com.factura.sistemafactura.repository.almacen.ProductoRepository;
import com.factura.sistemafactura.repository.almacen.StockAlmacenRepository;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

@Service
public class CatalogoProductoService {

    private final ProductoRepository productoRepository;
    private final StockAlmacenRepository stockAlmacenRepository;
    private final AlmacenRepository almacenRepository;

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

        List<Producto> productos = productoRepository.findAll(spec, Sort.by(Sort.Direction.ASC, "nombre"));
        List<Almacen> almacenesActivos = almacenRepository.findByEstadoIgnoreCase("ACTIVO");

        return productos.stream()
                .limit(50)
                .map(p -> mapearProducto(p, almacenesActivos))
                .collect(Collectors.toList());
    }

    private ProductoCatalogoResponse mapearProducto(Producto p, List<Almacen> almacenesActivos) {
        ProductoCatalogoResponse dto = new ProductoCatalogoResponse();
        dto.setId(p.getId());
        dto.setCodigoInventario(p.getCodigoInventario());
        dto.setNombre(p.getNombre());
        dto.setPrecioMayor(p.getPrecioMayor());
        dto.setPrecioUnitario(p.getPrecioUnitario());
        dto.setPrecioOferta(p.getPrecioOferta());
        dto.setPrecioPreferencial(p.getPrecioPreferencial());

        List<StockAlmacen> stocks = stockAlmacenRepository.findByProductoId(p.getId());
        List<StockPorAlmacenResponse> stockRes = new ArrayList<>();
        for (Almacen alm : almacenesActivos) {
            Integer stock = stocks.stream()
                    .filter(sa -> sa.getAlmacen() != null && alm.getId().equals(sa.getAlmacen().getId()))
                    .map(StockAlmacen::getStock)
                    .findFirst()
                    .orElse(0);
            stockRes.add(new StockPorAlmacenResponse(alm.getId(), alm.getNombre(), stock));
        }
        dto.setStockPorAlmacen(stockRes);
        return dto;
    }
}
