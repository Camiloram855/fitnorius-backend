package com.camilo.fitnorius.model;

import jakarta.persistence.*;
import lombok.*;

/**
 * Almacenamiento temporal del binario de video en BD (proveedor DB).
 * Tabla separada para evitar cargar el BLOB al listar la guía.
 * Se elimina/reemplaza cuando se migre a Cloudflare.
 */
@Entity
@Table(name = "anatomy_exercise_video_blobs")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AnatomyExerciseVideoBlob {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "video_id", nullable = false, unique = true)
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    private AnatomyExerciseVideo video;

    @Lob
    @Basic(fetch = FetchType.LAZY)
    @Column(name = "data", nullable = false, columnDefinition = "LONGBLOB")
    private byte[] data;
}
