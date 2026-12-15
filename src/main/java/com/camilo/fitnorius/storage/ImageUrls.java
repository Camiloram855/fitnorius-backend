package com.camilo.fitnorius.storage;

import com.fasterxml.jackson.core.JsonGenerator;
import com.fasterxml.jackson.databind.*;
import com.fasterxml.jackson.databind.module.SimpleModule;
import com.fasterxml.jackson.databind.ser.BeanPropertyWriter;
import com.fasterxml.jackson.databind.ser.BeanSerializerModifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.*;

@Component
@ConditionalOnProperty(name="image.storage", havingValue="r2")
public class ImageUrls extends SimpleModule {
    private final Set<String> migrated;
    private final String base;
    private final String legacyPrefix;

    public ImageUrls(@Value("${R2_PUBLIC_URL:}") String publicUrl,
                     @Value("${RAILWAY_PUBLIC_DOMAIN:}") String domain,
                     @Value("${server.port:8080}") String port,
                     @Value("${cloudinary.cloud_name:}") String cloud) throws IOException {
        String origin = domain.isBlank() ? "http://localhost:" + port : "https://" + domain;
        base = publicUrl.isBlank() ? origin + "/api/media/" : publicUrl.replaceAll("/+$", "") + "/";
        legacyPrefix = "https://res.cloudinary.com/" + cloud.trim() + "/image/upload/";
        migrated = Set.copyOf(new ClassPathResource("r2-images.txt")
                .getContentAsString(StandardCharsets.UTF_8).lines().toList());
        // Only rewrite image fields on output. The original Cloudinary links remain recoverable.
        setSerializerModifier(new BeanSerializerModifier() {
            @Override
            public List<BeanPropertyWriter> changeProperties(SerializationConfig config, BeanDescription bean,
                                                             List<BeanPropertyWriter> properties) {
                if (!bean.getBeanClass().getPackageName().startsWith("com.camilo.fitnorius.")) return properties;
                for (var property : properties) {
                    if (property.getType().hasRawClass(String.class)
                            && Set.of("imageUrl", "secureUrl", "url").contains(property.getName())) {
                        property.assignSerializer(new JsonSerializer<>() {
                            @Override
                            public void serialize(Object value, JsonGenerator gen, SerializerProvider provider) throws IOException {
                                gen.writeString(resolve((String) value));
                            }
                        });
                    }
                }
                return properties;
            }
        });
    }

    String resolve(String url) {
        if (url.startsWith("/api/media/fitnorius/")) return base + url.substring("/api/media/".length());
        if (!url.startsWith(legacyPrefix)) return url;
        String path = url.substring(legacyPrefix.length()).replaceFirst("^v[0-9]+/", "");
        String key = path.startsWith("fitnorius/") ? path : "fitnorius/" + path;
        return migrated.contains(key) ? base + key : url;
    }
}
