package com.camilo.fitnorius.service;

import com.camilo.fitnorius.model.ImagesCloud;
import com.camilo.fitnorius.repository.ImagesCloudRepository;
import com.camilo.fitnorius.security.ImageUploadValidator;
import com.camilo.fitnorius.storage.ImageStorage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class ImagesCloudService {

    private final ImageStorage storage;
    private final ImagesCloudRepository repository;

    // ✅ Subir imagen a almacenamiento
    public ImagesCloud upload(MultipartFile file) throws IOException {
        ImageUploadValidator.validate(file);

        try {
            ImageStorage.Stored uploadResult = storage.upload(file, "");

            ImagesCloud image = ImagesCloud.builder()
                    .publicId(uploadResult.id())
                    .secureUrl(uploadResult.url())
                    .format(uploadResult.format())
                    .width(uploadResult.width())
                    .height(uploadResult.height())
                    .bytes(uploadResult.bytes())
                    .createdAt(uploadResult.createdAt())
                    .build();

            log.debug("Imagen subida a almacenamiento: {}", image.getSecureUrl());

            return repository.save(image);

        } catch (IOException e) {
            log.error("Error subiendo imagen a almacenamiento", e);
            throw e; // ⚠️ se mantiene el contrato del método
        }
    }

    // ✅ Eliminar imagen
    public void delete(String publicId) throws IOException {

        try {
            var image = repository.findByPublicId(publicId);
            if (image.isEmpty()) return;
            storage.delete(publicId);
            repository.delete(image.get());

            log.info("Imagen eliminada correctamente: {}", publicId);

        } catch (IOException e) {
            log.error("Error eliminando imagen con publicId {}", publicId, e);
            throw e;
        }
    }

    // ✅ Listar imágenes
    public List<ImagesCloud> findAll() {
        return repository.findAll();
    }
}
