package com.camilo.fitnorius.service;

import com.camilo.fitnorius.model.PromotionPopup;
import com.camilo.fitnorius.repository.PromotionPopupRepository;
import com.camilo.fitnorius.security.ImageUploadValidator;
import com.camilo.fitnorius.storage.ImageStorage;
import com.camilo.fitnorius.exception.ImageStorageException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.Optional;

@Service
public class PromotionPopupService {

    @Autowired
    private PromotionPopupRepository repository;

    @Autowired
    private ImageStorage storage;

    public PromotionPopup getCurrentPopup() {
        return repository.findFirstByOrderByIdAsc().orElse(null);
    }

    @Transactional
    public PromotionPopup savePopup(MultipartFile file, boolean active) {
        try {
            Optional<PromotionPopup> existingOptional = repository.findFirstByOrderByIdAsc();
            PromotionPopup popup = existingOptional.orElseGet(PromotionPopup::new);

            if ((file == null || file.isEmpty()) && (popup.getImageUrl() == null || popup.getImageUrl().isBlank())) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Debes subir una imagen para crear el popup promocional");
            }

            if (file != null && !file.isEmpty()) {
                ImageUploadValidator.validate(file);
                String previousPublicId = popup.getPublicId();

                ImageStorage.Stored uploadResult = storage.upload(file, "fitnorius/promotion-popup/");

                popup.setImageUrl(uploadResult.url());
                popup.setPublicId(uploadResult.id());

                if (previousPublicId != null && !previousPublicId.isBlank()) {
                    try {
                        deleteStoredImage(previousPublicId);
                    } catch (IOException ignored) {
                        // No interrumpimos el guardado si falla la limpieza del archivo anterior.
                    }
                }
            }

            popup.setActive(active);
            return repository.save(popup);
        } catch (IOException e) {
            throw new ImageStorageException("Error al guardar el popup promocional", e);
        }
    }

    @Transactional
    public PromotionPopup updateVisibility(boolean active) {
        PromotionPopup popup = repository.findFirstByOrderByIdAsc().orElseThrow(
                () -> new ResponseStatusException(HttpStatus.NOT_FOUND, "No existe un popup promocional para actualizar")
        );
        popup.setActive(active);
        return repository.save(popup);
    }

    @Transactional
    public void deletePopup() {
        repository.findFirstByOrderByIdAsc().ifPresent(popup -> {
            if (popup.getPublicId() != null && !popup.getPublicId().isBlank()) {
                try {
                    deleteStoredImage(popup.getPublicId());
                } catch (IOException e) {
                    throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Error al eliminar la imagen del popup", e);
                }
            }
            repository.delete(popup);
        });
    }

    private void deleteStoredImage(String publicId) throws IOException {
        storage.delete(publicId);
    }

}
