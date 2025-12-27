package com.factura.sistemafactura.controller.almacen;

import com.factura.sistemafactura.service.storage.StorageService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/upload")
public class UploadController {

    private final StorageService storageService;
    private final long maxBytes;
    private final Set<String> allowedMime;

    public UploadController(StorageService storageService,
                            @Value("${upload.maxFileSizeBytes:5242880}") long maxBytes,
                            @Value("${upload.allowedMimeTypes:image/jpeg,image/jpg,image/png,image/webp}") String allowedMimeTypes) {
        this.storageService = storageService;
        this.maxBytes = maxBytes;
        this.allowedMime = parseMimeTypes(allowedMimeTypes);
    }

    @PostMapping("/foto")
    @PreAuthorize("hasAnyAuthority('PRODUCTO_CREAR','PRODUCTO_EDITAR')")
    public ResponseEntity<?> uploadFoto(@RequestParam("file") MultipartFile file,
                                        @RequestParam(value = "folder", required = false) String folder) {
        if (file == null || file.isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of("message", "No se envió archivo"));
        }
        if (file.getSize() > maxBytes) {
            return ResponseEntity.status(HttpStatus.PAYLOAD_TOO_LARGE)
                    .body(Map.of("message", "El archivo supera el límite de 5MB"));
        }
        String carpeta = StringUtils.hasText(folder) ? folder : "productos/imagenes";
        try {
            String url = storageService.upload(file, carpeta);
            String key = extractKeyFromUrl(url);
            Map<String, Object> resp = new HashMap<>();
            resp.put("url", url);
            resp.put("key", key);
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
        if (file.getSize() > maxBytes) {
            return ResponseEntity.status(HttpStatus.PAYLOAD_TOO_LARGE)
                    .body(Map.of("message", "El archivo supera el límite de 5MB"));
        }
        String contentType = file.getContentType() != null ? file.getContentType().toLowerCase() : "";
        if (!allowedMime.contains(contentType)) {
            return ResponseEntity.badRequest().body(Map.of("message", "Solo se permiten imagenes jpg/png/webp"));
        }
        String carpeta = StringUtils.hasText(folder) ? folder : "deudas/evidencias";
        try {
            String url = storageService.upload(file, carpeta);
            String key = extractKeyFromUrl(url);
            Map<String, Object> resp = new HashMap<>();
            resp.put("url", url);
            resp.put("key", key);
            return ResponseEntity.ok(resp);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("message", "No se pudo subir la imagen"));
        }
    }

    private Set<String> parseMimeTypes(String raw) {
        if (!StringUtils.hasText(raw)) {
            return Set.of();
        }
        return List.of(raw.split(","))
                .stream()
                .map(value -> value.trim().toLowerCase(Locale.ROOT))
                .filter(StringUtils::hasText)
                .collect(Collectors.toSet());
    }

    private String extractKeyFromUrl(String url) {
        if (!StringUtils.hasText(url)) {
            return null;
        }
        String trimmed = url.trim();
        if (!trimmed.startsWith("http://") && !trimmed.startsWith("https://") && !trimmed.startsWith("s3://")) {
            return trimmed.startsWith("/") ? trimmed.substring(1) : trimmed;
        }
        try {
            URI uri = URI.create(trimmed);
            String path = uri.getPath();
            if (!StringUtils.hasText(path)) {
                return trimmed;
            }
            String decoded = URLDecoder.decode(path, StandardCharsets.UTF_8);
            return decoded.startsWith("/") ? decoded.substring(1) : decoded;
        } catch (Exception ex) {
            return trimmed;
        }
    }
}
