package com.camilo.fitnorius.service;

import lombok.*;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class StoredVideoResult {
    private String provider;
    private String providerAssetId;
    private String playbackUrl; // opcional; para DB se resuelve por endpoint
    private String contentType;
    private String format;
    private Long sizeBytes;
    private Double durationSeconds;
    private String status; // READY / PROCESSING / FAILED
}
