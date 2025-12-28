package com.factura.sistemafactura.controller.mantenimiento;

import com.factura.sistemafactura.dto.almacen.productos.ProductoCatalogoResponse;
import com.factura.sistemafactura.dto.common.PageResponse;
import com.factura.sistemafactura.service.catalogos.CatalogoProductoService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/catalogo/productos")
public class CatalogoProductoController {

    private final CatalogoProductoService catalogoProductoService;
    private static final int DEFAULT_PAGE_SIZE = 30;
    private static final int MAX_PAGE_SIZE = 200;
    private static final Sort DEFAULT_SORT = Sort.by(Sort.Order.asc("nombre"), Sort.Order.asc("id"));

    public CatalogoProductoController(CatalogoProductoService catalogoProductoService) {
        this.catalogoProductoService = catalogoProductoService;
    }

    @GetMapping
    public ResponseEntity<?> buscar(@RequestParam(value = "query", required = false) String query,
                                    @RequestParam(value = "page", required = false) Integer page,
                                    @RequestParam(value = "size", required = false) Integer size,
                                    @RequestParam(value = "categoriaId", required = false) Long categoriaId) {
        if (page == null && size == null) {
            return ResponseEntity.ok(catalogoProductoService.buscar(query));
        }
        int safePage = page != null && page >= 0 ? page : 0;
        int safeSize = size != null && size > 0 ? size : DEFAULT_PAGE_SIZE;
        if (safeSize > MAX_PAGE_SIZE) {
            safeSize = MAX_PAGE_SIZE;
        }
        Page<ProductoCatalogoResponse> result = catalogoProductoService.buscar(query, categoriaId,
                PageRequest.of(safePage, safeSize, DEFAULT_SORT));
        return ResponseEntity.ok(PageResponse.from(result));
    }
}
