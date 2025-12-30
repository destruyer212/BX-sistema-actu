package com.factura.sistemafactura.controller.almacen;

import com.factura.sistemafactura.dto.almacen.compra.ProductoCompraHistorialPageResponse;
import com.factura.sistemafactura.dto.almacen.compra.ProductoCompraHistorialResponse;
import com.factura.sistemafactura.dto.almacen.compra.ProductoCompraInfoResponse;
import com.factura.sistemafactura.dto.almacen.compra.ProductoCompraResumenResponse;
import com.factura.sistemafactura.service.almacen.CompraProductoService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/almacen/compras")
public class CompraProductoController {

    private final CompraProductoService compraProductoService;

    public CompraProductoController(CompraProductoService compraProductoService) {
        this.compraProductoService = compraProductoService;
    }

    @GetMapping("/productos")
    @PreAuthorize("hasAuthority('MOVIMIENTO_VER')")
    public ResponseEntity<List<ProductoCompraResumenResponse>> listarProductos(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaInicio,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaFin,
            @RequestParam(required = false) Long proveedorId,
            @RequestParam(required = false) String origen,
            @RequestParam(required = false) Boolean soloPendientesHistorial) {
        return ResponseEntity.ok(compraProductoService.listarProductos(
                fechaInicio, fechaFin, proveedorId, origen, soloPendientesHistorial));
    }

    @GetMapping("/productos/{productoId}/historial")
    @PreAuthorize("hasAuthority('MOVIMIENTO_VER')")
    public ResponseEntity<ProductoCompraHistorialResponse> historialProducto(
            @PathVariable Long productoId,
            @RequestParam(required = false) Integer limit,
            @RequestParam(required = false) Integer offset) {
        return ResponseEntity.ok(compraProductoService.obtenerHistorial(productoId, limit, offset));
    }

    @GetMapping("/productos/{productoId}/historial-detalle")
    @PreAuthorize("hasAuthority('MOVIMIENTO_VER')")
    public ResponseEntity<ProductoCompraHistorialPageResponse> historialProductoDetalle(
            @PathVariable Long productoId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaInicio,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaFin,
            @RequestParam(required = false) Long proveedorId,
            @RequestParam(required = false) String origen,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size) {
        return ResponseEntity.ok(compraProductoService.obtenerHistorialDetalle(
                productoId, fechaInicio, fechaFin, proveedorId, origen, page, size));
    }

    @GetMapping("/productos/{productoId}/info")
    @PreAuthorize("hasAuthority('MOVIMIENTO_VER')")
    public ResponseEntity<ProductoCompraInfoResponse> infoProducto(@PathVariable Long productoId) {
        return ResponseEntity.ok(compraProductoService.obtenerProductoInfo(productoId));
    }
}
