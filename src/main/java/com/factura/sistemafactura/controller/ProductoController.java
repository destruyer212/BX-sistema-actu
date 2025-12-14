package com.factura.sistemafactura.controller;

import com.factura.sistemafactura.dto.ProductoResponse;
import com.factura.sistemafactura.entity.Producto;
import com.factura.sistemafactura.repository.ProductoRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/productos")
public class ProductoController {

    private final ProductoRepository productoRepository;

    public ProductoController(ProductoRepository productoRepository) {
        this.productoRepository = productoRepository;
    }

    @GetMapping
    public ResponseEntity<Page<ProductoResponse>> listarProductos(
            @RequestParam(value = "descripcion", required = false) String descripcion,
            @RequestParam(value = "estado", required = false) String estado,
            @RequestParam(value = "categoria", required = false) String categoria,
            Pageable pageable) {

        Specification<Producto> spec = Specification.where(null);

        if (descripcion != null && !descripcion.isBlank()) {
            String text = descripcion.toLowerCase(Locale.ROOT);
            spec = spec.and((root, query, cb) ->
                    cb.or(
                            cb.like(cb.lower(root.get("descripcion")), "%" + text + "%"),
                            cb.like(cb.lower(root.get("codInventario")), "%" + text + "%")
                    ));
        }

        if (estado != null && !estado.isBlank()) {
            String estadoLower = estado.toLowerCase(Locale.ROOT);
            spec = spec.and((root, query, cb) ->
                    cb.equal(cb.lower(root.get("estado")), estadoLower));
        }

        if (categoria != null && !categoria.isBlank()) {
            String catLower = categoria.toLowerCase(Locale.ROOT);
            spec = spec.and((root, query, cb) ->
                    cb.equal(cb.lower(root.get("categoria")), catLower));
        }

        Page<Producto> page = productoRepository.findAll(spec, pageable);
        List<ProductoResponse> dtoList = page.getContent()
                .stream()
                .map(ProductoResponse::from)
                .collect(Collectors.toList());

        Page<ProductoResponse> dtoPage = new PageImpl<>(dtoList, pageable, page.getTotalElements());
        return ResponseEntity.ok(dtoPage);
    }
}
