package com.camilo.fitnorius.service;

import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

/**
 * Contrato de almacenamiento de video. Permite cambiar de proveedor
 * (DB ahora, Cloudflare Stream/R2 después) sin tocar controladores ni modelo.
 */
public interface VideoStorageProvider {
    String providerName();

    StoredVideoResult store(MultipartFile file) throws IOException;

    void delete(String providerAssetId);

    /**
     * Contenido para streaming cuando el proveedor es local/DB.
     * Para proveedores externos (Cloudflare) normalmente se usará playbackUrl/redirect.
     */
    default VideoContent loadContent(String providerAssetId) {
        throw new UnsupportedOperationException("Este proveedor no sirve contenido directo");
    }
}
