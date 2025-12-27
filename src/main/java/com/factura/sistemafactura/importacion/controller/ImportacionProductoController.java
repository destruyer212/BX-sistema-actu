package com.factura.sistemafactura.importacion.controller;

import com.factura.sistemafactura.importacion.dto.ImportacionErrorCodigo;
import com.factura.sistemafactura.importacion.dto.ImportacionProductosResponse;
import com.factura.sistemafactura.importacion.service.ImportacionProductoService;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/importacion")
public class ImportacionProductoController {

    private final ImportacionProductoService importacionProductoService;

    public ImportacionProductoController(ImportacionProductoService importacionProductoService) {
        this.importacionProductoService = importacionProductoService;
    }

    @PostMapping(value = "/productos", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAnyAuthority('PRODUCTO_CREAR','PRODUCTO_EDITAR')")
    public ResponseEntity<ImportacionProductosResponse> importarProductos(
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "dryRun", required = false, defaultValue = "false") boolean dryRun) {
        ImportacionProductosResponse response = importacionProductoService.importar(file, dryRun);
        if (archivoInvalido(response)) {
            return ResponseEntity.badRequest().body(response);
        }
        return ResponseEntity.ok(response);
    }

    private boolean archivoInvalido(ImportacionProductosResponse response) {
        return response.getTotalFilas() == 0 && response.getErrores().stream().anyMatch(error ->
                ImportacionErrorCodigo.CSV_INVALIDO.name().equals(error.getCodigoError())
                        || ImportacionErrorCodigo.COLUMNA_FALTANTE.name().equals(error.getCodigoError()));
    }
}
