package com.camilo.fitnorius.storage;

import com.cloudinary.Cloudinary;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

@Service
@ConditionalOnProperty(name="image.storage", havingValue="cloudinary", matchIfMissing=true)
public record CloudinaryImages(Cloudinary client) implements ImageStorage {
    public Stored upload(MultipartFile file, String folder) throws IOException {
        Map<String,Object> options = new HashMap<>();
        if (!folder.isEmpty()) options.put("folder", folder);
        if (folder.equals("fitnorius/banner/")) options.put("transformation", "c_fit,w_1920,h_720");
        if (folder.equals("fitnorius/promo-banner/") || folder.equals("fitnorius/promotion-popup/"))
            options.put("transformation", "c_limit,w_1600,q_auto,f_auto");
        Map<?,?> result = client.uploader().upload(file.getBytes(), options);
        return new Stored((String) result.get("secure_url"), (String) result.get("public_id"),
                (String) result.get("format"), (Integer) result.get("width"), (Integer) result.get("height"),
                file.getSize(), (String) result.get("created_at"));
    }

    public void delete(String id) throws IOException {
        if (!id.startsWith("r2:")) client.uploader().destroy(id, Map.of());
    }
}
