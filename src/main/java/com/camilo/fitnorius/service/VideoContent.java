package com.camilo.fitnorius.service;

import lombok.*;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class VideoContent {
    private byte[] data;
    private String contentType;
    private Long sizeBytes;
    private String filename;
}
