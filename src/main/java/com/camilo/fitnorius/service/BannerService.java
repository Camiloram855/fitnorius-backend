package com.camilo.fitnorius.service;

import com.camilo.fitnorius.model.Banner;
import com.camilo.fitnorius.repository.BannerRepository;
import com.camilo.fitnorius.security.ImageUploadValidator;
import com.camilo.fitnorius.storage.ImageStorage;
import com.camilo.fitnorius.exception.ImageStorageException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

@Service
public class BannerService {

    @Autowired
    private BannerRepository bannerRepository;

    @Autowired
    private ImageStorage storage;

    // Compatibilidad con cliente existente
    public Banner getCurrentBanner() {
        Optional<Banner> banner = bannerRepository.findAll().stream().findFirst();
        return banner.orElse(new Banner(""));
    }

    // Lista completa para carrusel
    public List<Banner> getAllBanners() {
        List<Banner> banners = bannerRepository.findAll();
        if (banners.isEmpty()) {
            return Collections.singletonList(
                    new Banner("")
            );
        }
        return banners;
    }

    // Sube una nueva imagen a almacenamiento y la guarda como slide
    public Banner saveBanner(MultipartFile file) {
        ImageUploadValidator.validate(file);
        try {
            ImageStorage.Stored uploadResult = storage.upload(file, "fitnorius/banner/");

            String imageUrl = uploadResult.url();

            Banner banner = new Banner();
            banner.setImageUrl(imageUrl);
            bannerRepository.save(banner);

            return banner;
        } catch (IOException e) {
            throw new ImageStorageException("Error al subir el banner", e);
        }
    }

    public void resetBanner() {
        bannerRepository.deleteAll();
    }

    // Borra una sola imagen del carrusel sin afectar las demás.
    public void deleteBannerById(Long id) {
        if (!bannerRepository.existsById(id)) {
            throw new RuntimeException("Banner no encontrado con ID: " + id);
        }
        bannerRepository.deleteById(id);
    }
}
