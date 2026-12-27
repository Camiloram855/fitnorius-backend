package com.camilo.fitnorius.dto;

import lombok.*;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AnatomyVideoDTO {
    private Long id;
    private String provider;
    private String playbackUrl;      // URL estable (backend) para el frontend
    private String originalFilename;
    private String contentType;
    private String format;
    private Long sizeBytes;
    private Double durationSeconds;
    private String status;
}
