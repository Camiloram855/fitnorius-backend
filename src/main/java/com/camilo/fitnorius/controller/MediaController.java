package com.camilo.fitnorius.controller;

import com.camilo.fitnorius.storage.R2Images;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import software.amazon.awssdk.services.s3.model.NoSuchKeyException;
import java.time.Duration;

@RestController
@ConditionalOnProperty(name="image.storage", havingValue="r2")
public record MediaController(R2Images images) {
    @GetMapping("/api/media/{*path}")
    public ResponseEntity<byte[]> image(@PathVariable String path) {
        if (path.isEmpty()) return ResponseEntity.notFound().build();
        String key = path.substring(1);
        if (!R2Images.validKey(key)) return ResponseEntity.notFound().build();
        try {
            String format = key.substring(key.lastIndexOf('.') + 1);
            return ResponseEntity.ok().cacheControl(CacheControl.maxAge(Duration.ofDays(30)).cachePublic().immutable())
                    .contentType(new MediaType("image", format.equals("jpg") ? "jpeg" : format))
                    .body(images.read(key));
        } catch (NoSuchKeyException missing) {
            return ResponseEntity.notFound().build();
        }
    }
}
