package com.camilo.fitnorius.service;

import com.camilo.fitnorius.model.AnatomyExercise;
import com.camilo.fitnorius.model.AnatomyExerciseVideo;
import com.camilo.fitnorius.model.AnatomyExerciseVideoBlob;
import com.camilo.fitnorius.repository.AnatomyExerciseRepository;
import com.camilo.fitnorius.repository.AnatomyExerciseVideoBlobRepository;
import com.camilo.fitnorius.repository.AnatomyExerciseVideoRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class VideoStorageService {

    private static final Set<String> ALLOWED_CONTENT_TYPES = Set.of(
            "video/mp4", "video/webm", "video/quicktime", "video/x-m4v"
    );
    private static final Set<String> ALLOWED_EXTENSIONS = Set.of("mp4", "webm", "mov", "m4v");

    private final AnatomyExerciseRepository exerciseRepository;
    private final AnatomyExerciseVideoRepository videoRepository;
    private final AnatomyExerciseVideoBlobRepository blobRepository;

    @Value("${app.media.video.provider:DB}")
    private String configuredProvider;

    @Value("${app.media.video.max-bytes:52428800}") // 50MB por defecto
    private long maxBytes;

    public String activeProvider() {
        return normalizeProvider(configuredProvider);
    }

    @Transactional
    public AnatomyExerciseVideo storeForExercise(Long exerciseId, MultipartFile file) throws IOException {
        validate(file);
        String provider = activeProvider();

        AnatomyExercise exercise = exerciseRepository.findById(exerciseId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Ejercicio no encontrado"));

        // Reemplazo: elimina video anterior (y blob/proveedor anterior)
        AnatomyExerciseVideo existing = videoRepository.findByExerciseId(exerciseId).orElse(null);
        if (existing != null) {
            deleteVideoRecord(existing);
        }

        AnatomyExerciseVideo video = AnatomyExerciseVideo.builder()
                .exercise(exercise)
                .provider(provider)
                .originalFilename(safeFilename(file.getOriginalFilename()))
                .contentType(normalizeContentType(file.getContentType(), file.getOriginalFilename()))
                .format(extractFormat(file.getOriginalFilename(), file.getContentType()))
                .sizeBytes(file.getSize())
                .status("READY")
                .build();

        if ("DB".equals(provider)) {
            video.setProviderAssetId(UUID.randomUUID().toString());
            AnatomyExerciseVideo saved = videoRepository.save(video);
            AnatomyExerciseVideoBlob blob = AnatomyExerciseVideoBlob.builder()
                    .video(saved)
                    .data(file.getBytes())
                    .build();
            blobRepository.save(blob);
            return saved;
        }

        // Futuro: CLOUDFLARE_STREAM / CLOUDFLARE_R2
        // StoredVideoResult result = providerImpl.upload(file);
        // video.setProviderAssetId(result.getProviderAssetId());
        // video.setPlaybackUrl(result.getPlaybackUrl()); ...
        throw new ResponseStatusException(HttpStatus.NOT_IMPLEMENTED,
                "Proveedor de video no implementado: " + provider
                        + ". Configura app.media.video.provider=DB o agrega el adaptador Cloudflare.");
    }

    @Transactional
    public void deleteForExercise(Long exerciseId) {
        videoRepository.findByExerciseId(exerciseId).ifPresent(this::deleteVideoRecord);
    }

    @Transactional(readOnly = true)
    public VideoContent loadContent(Long videoId) {
        AnatomyExerciseVideo video = videoRepository.findById(videoId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Video no encontrado"));

        if (!"DB".equals(normalizeProvider(video.getProvider()))) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "El video no está almacenado en BD; usa la URL de reproducción del proveedor.");
        }

        AnatomyExerciseVideoBlob blob = blobRepository.findByVideoId(videoId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Contenido de video no encontrado"));

        return VideoContent.builder()
                .data(blob.getData())
                .contentType(video.getContentType() != null ? video.getContentType() : "video/mp4")
                .sizeBytes(video.getSizeBytes())
                .filename(video.getOriginalFilename())
                .build();
    }

    @Transactional(readOnly = true)
    public AnatomyExerciseVideo getById(Long videoId) {
        return videoRepository.findById(videoId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Video no encontrado"));
    }

    private void deleteVideoRecord(AnatomyExerciseVideo video) {
        String provider = normalizeProvider(video.getProvider());
        if ("DB".equals(provider)) {
            blobRepository.deleteByVideoId(video.getId());
        }
        // Futuro: si es Cloudflare, llamar al adaptador para borrar el asset remoto.
        videoRepository.delete(video);
    }

    private void validate(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El archivo de video es obligatorio");
        }
        if (file.getSize() > maxBytes) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "El video excede el tamaño máximo permitido de " + (maxBytes / (1024 * 1024)) + " MB");
        }

        String contentType = normalizeContentType(file.getContentType(), file.getOriginalFilename());
        String ext = extractFormat(file.getOriginalFilename(), contentType);
        boolean typeOk = contentType != null && ALLOWED_CONTENT_TYPES.contains(contentType.toLowerCase(Locale.ROOT));
        boolean extOk = ext != null && ALLOWED_EXTENSIONS.contains(ext.toLowerCase(Locale.ROOT));
        if (!typeOk && !extOk) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Formato de video no permitido. Usa MP4, WEBM o MOV.");
        }
    }

    private String normalizeProvider(String provider) {
        if (!StringUtils.hasText(provider)) return "DB";
        return provider.trim().toUpperCase(Locale.ROOT);
    }

    private String normalizeContentType(String contentType, String filename) {
        if (StringUtils.hasText(contentType)) return contentType.trim().toLowerCase(Locale.ROOT);
        String ext = extractFormat(filename, null);
        if (ext == null) return "application/octet-stream";
        return switch (ext.toLowerCase(Locale.ROOT)) {
            case "mp4", "m4v" -> "video/mp4";
            case "webm" -> "video/webm";
            case "mov" -> "video/quicktime";
            default -> "application/octet-stream";
        };
    }

    private String extractFormat(String filename, String contentType) {
        if (StringUtils.hasText(filename) && filename.contains(".")) {
            return filename.substring(filename.lastIndexOf('.') + 1).toLowerCase(Locale.ROOT);
        }
        if (StringUtils.hasText(contentType) && contentType.contains("/")) {
            return contentType.substring(contentType.lastIndexOf('/') + 1).toLowerCase(Locale.ROOT);
        }
        return null;
    }

    private String safeFilename(String filename) {
        if (!StringUtils.hasText(filename)) return "video";
        String clean = filename.replaceAll("[^a-zA-Z0-9._-]", "_");
        return clean.length() > 200 ? clean.substring(clean.length() - 200) : clean;
    }
}
