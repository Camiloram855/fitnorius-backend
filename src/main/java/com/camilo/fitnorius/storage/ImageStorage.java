package com.camilo.fitnorius.storage;

import org.springframework.web.multipart.MultipartFile;
import java.io.IOException;

public interface ImageStorage {
    record Stored(String url, String id, String format, Integer width, Integer height, long bytes, String createdAt) {}
    Stored upload(MultipartFile file, String folder) throws IOException;
    void delete(String id) throws IOException;
}
