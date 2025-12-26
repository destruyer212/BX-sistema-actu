package com.factura.sistemafactura.controller.almacen;

import com.factura.sistemafactura.dto.almacen.productos.ProductoRequest;
import com.factura.sistemafactura.dto.almacen.productos.ProductoResponse;
import com.factura.sistemafactura.dto.almacen.productos.ProductoFotoResponse;
import com.factura.sistemafactura.service.almacen.ProductoService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/productos")
public class ProductoController {

    private final ProductoService productoService;

    public ProductoController(ProductoService productoService) {
        this.productoService = productoService;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('PRODUCTO_VER')")
    public ResponseEntity<Page<ProductoResponse>> listar(Pageable pageable) {
        return ResponseEntity.ok(productoService.listar(pageable));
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
        String url = productoService.obtenerFotoUrl(id);
        if (url == null || url.isBlank()) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(new ProductoFotoResponse(url, true));
    }
}
