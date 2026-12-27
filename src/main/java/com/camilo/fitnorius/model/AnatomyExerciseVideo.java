package com.camilo.fitnorius.model;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;

@Entity
@Table(name = "anatomy_exercise_videos")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AnatomyExerciseVideo {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "exercise_id", nullable = false, unique = true)
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    private AnatomyExercise exercise;

    /**
     * Proveedor de almacenamiento. Ej: DB, CLOUDFLARE_STREAM, CLOUDFLARE_R2.
     * Permite migrar de proveedor sin cambiar el modelo de negocio.
     */
    @Column(nullable = false, length = 40)
    private String provider;

    /** Id/clave del asset en el proveedor (id interno DB, uid Stream, key R2, etc). */
    @Column(name = "provider_asset_id", length = 300)
    private String providerAssetId;

    /** URL de reproducción externa cuando el proveedor la entrega (Cloudflare). */
    @Column(name = "playback_url", length = 1000)
    private String playbackUrl;

    @Column(name = "original_filename", length = 255)
    private String originalFilename;

    @Column(name = "content_type", length = 120)
    private String contentType;

    @Column(length = 20)
    private String format;

    @Column(name = "size_bytes")
    private Long sizeBytes;

    @Column(name = "duration_seconds")
    private Double durationSeconds;

    private Integer width;
    private Integer height;

    /** READY / PROCESSING / FAILED. */
    @Column(nullable = false, length = 30)
    private String status;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @PrePersist
    void onCreate() {
        Instant now = Instant.now();
        this.createdAt = now;
        this.updatedAt = now;
        if (this.status == null) this.status = "READY";
    }

    @PreUpdate
    void onUpdate() {
        this.updatedAt = Instant.now();
    }
}
