package com.camilo.fitnorius.storage;

import com.camilo.fitnorius.model.Banner;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ImageUrlsTest {
    @Test
    void rewritesOnlyMigratedUrlsWithoutChangingRecords() throws Exception {
        var urls = new ImageUrls("", "api.example.org", "8080", "demo");
        var mapper = new ObjectMapper().registerModule(urls);
        String root = "https://res.cloudinary.com/demo/image/upload/v123/";
        String key = "fitnorius/banner/a1zrp6eurmuqgdtiqdnk.jpg";
        Banner banner = new Banner(root + key);
        assertEquals("https://api.example.org/api/media/" + key, mapper.valueToTree(banner).get("imageUrl").asText());
        assertEquals(root + key, banner.getImageUrl());
        assertEquals(root + "missing.png", urls.resolve(root + "missing.png"));
        assertEquals("https://api.example.org/api/media/" + key, urls.resolve("/api/media/" + key));
        assertFalse(R2Images.validKey("fitnorius/products/../secret.png"));
        assertTrue(R2Images.validKey(key));
    }
}
