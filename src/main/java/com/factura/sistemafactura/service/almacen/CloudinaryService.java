package com.factura.sistemafactura.service.almacen;

import org.springframework.web.multipart.MultipartFile;

public interface CloudinaryService {

    /**
     * Sube un archivo a Cloudinary y devuelve la URL segura.
     */
    String upload(MultipartFile file, String carpeta);
}
