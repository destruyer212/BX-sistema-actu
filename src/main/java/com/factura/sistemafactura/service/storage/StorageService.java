package com.factura.sistemafactura.service.storage;

import org.springframework.web.multipart.MultipartFile;

public interface StorageService {

    /**
     * Sube un archivo a storage y devuelve la URL utilizable.
     */
    String upload(MultipartFile file, String folder);

    /**
     * Genera una URL firmada de lectura para una key.
     */
    String presignGetUrl(String key, int durationMinutes);

    /**
     * Valida si un objeto existe y es accesible en storage.
     */
    void headObject(String key);

    /**
     * Elimina un objeto de storage.
     */
    void deleteObject(String key);
}
