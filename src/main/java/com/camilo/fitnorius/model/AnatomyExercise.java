package com.camilo.fitnorius.model;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "anatomy_exercises")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AnatomyExercise {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "muscle_group_id", nullable = false)
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    private AnatomyMuscleGroup muscleGroup;

    @Column(nullable = false, length = 180)
    private String name;

    @Column(length = 40)
    private String difficulty;

    @Column(name = "sets_reps", length = 180)
    private String setsReps;

    @Column(name = "equipment_label", length = 300)
    private String equipmentLabel;

    /** JSON array de ids de implementos del catálogo local. */
    @Column(name = "equipment_ids_json", columnDefinition = "TEXT")
    private String equipmentIdsJson;

    /** JSON array de pasos de ejecución. */
    @Column(name = "steps_json", columnDefinition = "TEXT")
    private String stepsJson;

    /** JSON array de errores comunes. */
    @Column(name = "common_errors_json", columnDefinition = "TEXT")
    private String commonErrorsJson;

    @Column(name = "display_order", nullable = false)
    private Integer displayOrder = 0;

    /**
     * Video asociado (metadatos). El binario vive según el proveedor configurado.
     */
    @OneToOne(mappedBy = "exercise", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    private AnatomyExerciseVideo video;

    public void setVideo(AnatomyExerciseVideo video) {
        this.video = video;
        if (video != null) {
            video.setExercise(this);
        }
    }
}
