package com.factura.sistemafactura.controller.almacen;

import com.factura.sistemafactura.dto.almacen.productos.ProductoListadoResponse;
import com.factura.sistemafactura.dto.almacen.productos.ProductoRequest;
import com.factura.sistemafactura.dto.almacen.productos.ProductoResponse;
import com.factura.sistemafactura.dto.almacen.productos.ProductoFotoResponse;
import com.factura.sistemafactura.dto.almacen.productos.ProductoStockAlmacenResponse;
import com.factura.sistemafactura.dto.almacen.productos.ProductoStockAjusteRequest;
import com.factura.sistemafactura.dto.almacen.productos.ProductoStockAjusteResponse;
import com.factura.sistemafactura.dto.almacen.productos.ProductoStockIngresoRequest;
import com.factura.sistemafactura.dto.almacen.productos.ProductoStockIngresoResponse;
import com.factura.sistemafactura.dto.common.PageResponse;
import com.factura.sistemafactura.entity.enums.EstadoRegistro;
import com.factura.sistemafactura.service.almacen.ProductoService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;
import java.util.Locale;
import java.util.List;

@RestController
@RequestMapping("/api/productos")
public class ProductoController {

    private static final int DEFAULT_PAGE_SIZE = 20;
    private static final int MAX_PAGE_SIZE = 200;

    private final ProductoService productoService;

    public ProductoController(ProductoService productoService) {
        this.productoService = productoService;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('PRODUCTO_VER')")
    public ResponseEntity<PageResponse<ProductoListadoResponse>> listar(
            @RequestParam(required = false) String texto,
            @RequestParam(required = false) Long categoriaId,
            @RequestParam(required = false) Long marcaId,
            @RequestParam(required = false) Long modeloId,
            @RequestParam(required = false) String estado,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaInicio,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaFin,
            @RequestParam(required = false) String stockOperador,
            @RequestParam(required = false) Integer stockValor,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size,
            @RequestParam(required = false) String sort) {
        int safePage = page != null && page >= 0 ? page : 0;
        int safeSize = size != null && size > 0 ? Math.min(size, MAX_PAGE_SIZE) : DEFAULT_PAGE_SIZE;
        Sort sortSpec = resolveSort(sort);
        Page<ProductoListadoResponse> result = productoService.listar(
                texto,
                categoriaId,
                marcaId,
                modeloId,
                parseEstado(estado),
                fechaInicio,
                fechaFin,
                stockOperador,
                stockValor,
                PageRequest.of(safePage, safeSize, sortSpec)
        );
        return ResponseEntity.ok(PageResponse.from(result));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('PRODUCTO_VER')")
    public ResponseEntity<ProductoResponse> obtener(@PathVariable Long id) {
        return ResponseEntity.ok(productoService.obtener(id));
    }

    @GetMapping("/{id}/stock-por-almacen")
    @PreAuthorize("hasAuthority('PRODUCTO_VER')")
    public ResponseEntity<List<ProductoStockAlmacenResponse>> stockPorAlmacen(@PathVariable Long id) {
        return ResponseEntity.ok(productoService.obtenerStockPorAlmacen(id));
    }

    @PostMapping("/{id}/ajustar-stock")
    @PreAuthorize("hasAuthority('MOVIMIENTO_CREAR')")
    public ResponseEntity<ProductoStockAjusteResponse> ajustarStock(@PathVariable Long id,
                                                                    @RequestBody ProductoStockAjusteRequest request) {
        return ResponseEntity.ok(productoService.ajustarStock(id, request));
    }

    @PostMapping("/{id}/ingresar-stock")
    @PreAuthorize("hasAuthority('MOVIMIENTO_CREAR')")
    public ResponseEntity<ProductoStockIngresoResponse> ingresarStock(@PathVariable Long id,
                                                                      @RequestBody ProductoStockIngresoRequest request) {
        return ResponseEntity.ok(productoService.ingresarStock(id, request));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('PRODUCTO_CREAR')")
    public ResponseEntity<ProductoResponse> crear(@Validated @RequestBody ProductoRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(productoService.crear(request));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('PRODUCTO_EDITAR')")
    public ResponseEntity<ProductoResponse> actualizar(@PathVariable Long id,
                                                       @Validated @RequestBody ProductoRequest request) {
        return ResponseEntity.ok(productoService.actualizar(id, request));
    }

    @PostMapping("/{id}/toggle-estado")
    @PreAuthorize("hasAuthority('PRODUCTO_INACTIVAR')")
    public ResponseEntity<ProductoResponse> toggleEstado(@PathVariable Long id) {
        return ResponseEntity.ok(productoService.toggleEstado(id));
    }

    @PostMapping("/{id}/foto")
    @PreAuthorize("hasAnyAuthority('PRODUCTO_EDITAR','PRODUCTO_CREAR')")
    public ResponseEntity<ProductoFotoResponse> subirFoto(@PathVariable Long id,
                                                          @RequestParam("file") MultipartFile file) {
        return ResponseEntity.ok(productoService.actualizarFoto(id, file));
    }

    @GetMapping("/{id}/foto")
    @PreAuthorize("hasAuthority('PRODUCTO_VER')")
    public ResponseEntity<ProductoFotoResponse> obtenerFoto(@PathVariable Long id) {
        return ResponseEntity.ok(productoService.obtenerFoto(id));
    }

    private EstadoRegistro parseEstado(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            return EstadoRegistro.from(raw.trim());
        } catch (IllegalArgumentException ex) {
            return null;
        }
    }

    private Sort resolveSort(String sort) {
        if (sort == null || sort.isBlank()) {
            return Sort.by(Sort.Order.desc("fechaCreacion"), Sort.Order.desc("id"));
        }
        String[] parts = sort.trim().split(",");
        String field = parts.length > 0 ? parts[0].trim() : "fechaCreacion";
        if (!isSortableField(field)) {
            field = "fechaCreacion";
        }
        field = normalizeSortField(field);
        Sort.Direction dir = Sort.Direction.DESC;
        if (parts.length > 1) {
            try {
                dir = Sort.Direction.fromString(parts[1].trim());
            } catch (IllegalArgumentException ex) {
                dir = Sort.Direction.DESC;
            }
        }
        return Sort.by(new Sort.Order(dir, field), Sort.Order.desc("id"));
    }

    private boolean isSortableField(String field) {
        if (field == null) {
            return false;
        }
        String normalized = field.trim().toLowerCase(Locale.ROOT);
        return "nombre".equals(normalized)
                || "codigoinventario".equals(normalized)
                || "codigo_inventario".equals(normalized)
                || "fechacreacion".equals(normalized)
                || "fecha_creacion".equals(normalized)
                || "id".equals(normalized);
    }

    private String normalizeSortField(String field) {
        if (field == null) {
            return "fechaCreacion";
        }
        String normalized = field.trim().toLowerCase(Locale.ROOT);
        if ("codigo_inventario".equals(normalized) || "codigoinventario".equals(normalized)) {
            return "codigoInventario";
        }
        if ("fecha_creacion".equals(normalized) || "fechacreacion".equals(normalized)) {
            return "fechaCreacion";
        }
        if ("nombre".equals(normalized)) {
            return "nombre";
        }
        if ("id".equals(normalized)) {
            return "id";
        }
        return field;
    }
}
