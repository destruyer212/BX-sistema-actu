package com.factura.sistemafactura.controller.almacen;

import com.factura.sistemafactura.service.almacen.CloudinaryService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/upload")
public class UploadController {

    private static final long MAX_BYTES = 5 * 1024 * 1024; // 5MB
    private static final List<String> ALLOWED_MIME = List.of(
            "image/jpeg",
            "image/jpg",
            "image/png",
            "image/webp"
    );
    private final CloudinaryService cloudinaryService;

    public UploadController(CloudinaryService cloudinaryService) {
        this.cloudinaryService = cloudinaryService;
    }

    @PostMapping("/foto")
    @PreAuthorize("hasAnyAuthority('PRODUCTO_CREAR','PRODUCTO_EDITAR')")
    public ResponseEntity<?> uploadFoto(@RequestParam("file") MultipartFile file,
                                        @RequestParam(value = "folder", required = false) String folder) {
        if (file == null || file.isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of("message", "No se envió archivo"));
        }
        if (file.getSize() > MAX_BYTES) {
            return ResponseEntity.status(HttpStatus.PAYLOAD_TOO_LARGE)
                    .body(Map.of("message", "El archivo supera el límite de 5MB"));
        }
        String carpeta = StringUtils.hasText(folder) ? folder : "productos/imagenes";
        try {
            String url = cloudinaryService.upload(file, carpeta);
            Map<String, Object> resp = new HashMap<>();
            resp.put("url", url);
            return ResponseEntity.ok(resp);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("message", "No se pudo subir la imagen"));
        }
    }

    @PostMapping("/evidencia")
    @PreAuthorize("hasAuthority('MOVIMIENTO_CREAR')")
    public ResponseEntity<?> uploadEvidencia(@RequestParam("file") MultipartFile file,
                                             @RequestParam(value = "folder", required = false) String folder) {
        if (file == null || file.isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of("message", "No se envió archivo"));
        }
        if (file.getSize() > MAX_BYTES) {
            return ResponseEntity.status(HttpStatus.PAYLOAD_TOO_LARGE)
                    .body(Map.of("message", "El archivo supera el límite de 5MB"));
        }
        String contentType = file.getContentType() != null ? file.getContentType().toLowerCase() : "";
        if (!ALLOWED_MIME.contains(contentType)) {
            return ResponseEntity.badRequest().body(Map.of("message", "Solo se permiten imagenes jpg/png/webp"));
        }
        String carpeta = StringUtils.hasText(folder) ? folder : "deudas/evidencias";
        try {
            String url = cloudinaryService.upload(file, carpeta);
            Map<String, Object> resp = new HashMap<>();
            resp.put("url", url);
            return ResponseEntity.ok(resp);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("message", "No se pudo subir la imagen"));
        }
    }
}
