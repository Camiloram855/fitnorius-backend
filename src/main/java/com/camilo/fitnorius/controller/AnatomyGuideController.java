package com.camilo.fitnorius.controller;

import com.camilo.fitnorius.dto.*;
import com.camilo.fitnorius.service.AnatomyGuideService;
import com.camilo.fitnorius.service.VideoContent;
import com.camilo.fitnorius.service.VideoStorageService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;

@RestController
@RequiredArgsConstructor
public class AnatomyGuideController {

    private final AnatomyGuideService guideService;
    private final VideoStorageService videoStorageService;

    // ===================== ACCESO A LA GUÍA =====================

    @GetMapping("/api/anatomy/guide")
    public ResponseEntity<AnatomyGuideResponse> getGuide() {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(guideService.getGuide());
    }

    @GetMapping("/api/anatomy/exercises/{id}/products")
    public ResponseEntity<List<AnatomyRecommendedProductDTO>> getExerciseProducts(
            @PathVariable Long id,
            @RequestParam(defaultValue = "false") boolean includeAgotado) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .body(guideService.getRecommendedProductsByExercise(id, includeAgotado));
    }

    /**
     * Endpoint estable de reproducción. Para proveedor DB sirve bytes (con Range).
     */
    @GetMapping("/api/anatomy/videos/{videoId}/content")
    public ResponseEntity<byte[]> getVideoContent(
            @PathVariable Long videoId,
            @RequestHeader(value = "Range", required = false) String rangeHeader) {

        VideoContent content = videoStorageService.loadContent(videoId);
        byte[] data = content.getData();
        String contentType = content.getContentType() != null ? content.getContentType() : "video/mp4";
        long total = data.length;

        if (rangeHeader != null && rangeHeader.startsWith("bytes=")) {
            try {
                String[] ranges = rangeHeader.replace("bytes=", "").split("-", 2);
                long start = ranges[0].isEmpty() ? 0 : Long.parseLong(ranges[0]);
                long end = (ranges.length < 2 || ranges[1].isEmpty()) ? total - 1 : Long.parseLong(ranges[1]);
                if (end >= total) end = total - 1;
                if (start > end || start >= total) {
                    return ResponseEntity.status(HttpStatus.REQUESTED_RANGE_NOT_SATISFIABLE)
                            .cacheControl(CacheControl.noStore())
                            .header(HttpHeaders.CONTENT_RANGE, "bytes */" + total)
                            .build();
                }
                int len = (int) (end - start + 1);
                byte[] slice = new byte[len];
                System.arraycopy(data, (int) start, slice, 0, len);
                return ResponseEntity.status(HttpStatus.PARTIAL_CONTENT)
                        .cacheControl(CacheControl.noStore())
                        .contentType(MediaType.parseMediaType(contentType))
                        .header(HttpHeaders.ACCEPT_RANGES, "bytes")
                        .header(HttpHeaders.CONTENT_RANGE, "bytes " + start + "-" + end + "/" + total)
                        .contentLength(len)
                        .body(slice);
            } catch (NumberFormatException ignored) {
                // cae a respuesta completa
            }
        }

        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .contentType(MediaType.parseMediaType(contentType))
                .header(HttpHeaders.ACCEPT_RANGES, "bytes")
                .contentLength(total)
                .body(data);
    }

    // ===================== ADMIN =====================

    @PutMapping("/api/admin/anatomy/muscles/{slug}")
    public ResponseEntity<AnatomyMuscleGroupDTO> updateMuscle(
            @PathVariable String slug,
            @RequestBody AnatomyMuscleGroupUpdateRequest request) {
        return ResponseEntity.ok(guideService.updateGroup(slug, request));
    }

    @PostMapping("/api/admin/anatomy/muscles/{slug}/exercises")
    public ResponseEntity<AnatomyExerciseDTO> createExercise(
            @PathVariable String slug,
            @RequestBody AnatomyExerciseRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(guideService.createExercise(slug, request));
    }

    @PutMapping("/api/admin/anatomy/exercises/{id}")
    public ResponseEntity<AnatomyExerciseDTO> updateExercise(
            @PathVariable Long id,
            @RequestBody AnatomyExerciseRequest request) {
        return ResponseEntity.ok(guideService.updateExercise(id, request));
    }

    @DeleteMapping("/api/admin/anatomy/exercises/{id}")
    public ResponseEntity<Void> deleteExercise(@PathVariable Long id) {
        videoStorageService.deleteForExercise(id);
        guideService.deleteExercise(id);
        return ResponseEntity.noContent().build();
    }

    @PutMapping("/api/admin/anatomy/exercises/{id}/products")
    public ResponseEntity<List<AnatomyRecommendedProductDTO>> setExerciseProducts(
            @PathVariable Long id,
            @RequestBody List<Long> productIds) {
        return ResponseEntity.ok(guideService.setExerciseProducts(id, productIds));
    }

    @PostMapping(value = "/api/admin/anatomy/exercises/{id}/video", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<AnatomyExerciseDTO> uploadVideo(
            @PathVariable Long id,
            @RequestPart("video") MultipartFile video) throws IOException {
        videoStorageService.storeForExercise(id, video);
        return ResponseEntity.ok(guideService.mapExercise(guideService.getExerciseEntity(id)));
    }

    @DeleteMapping("/api/admin/anatomy/exercises/{id}/video")
    public ResponseEntity<AnatomyExerciseDTO> deleteVideo(@PathVariable Long id) {
        videoStorageService.deleteForExercise(id);
        return ResponseEntity.ok(guideService.mapExercise(guideService.getExerciseEntity(id)));
    }
}