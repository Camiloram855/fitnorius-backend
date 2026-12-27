package com.camilo.fitnorius.model;

import jakarta.persistence.*;
import lombok.*;

import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "anatomy_muscle_groups")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AnatomyMuscleGroup {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Slug estable usado por el frontend (ej: "pectorales"). */
    @Column(nullable = false, unique = true, length = 80)
    private String slug;

    @Column(nullable = false, length = 120)
    private String name;

    @Column(name = "latin_name", length = 200)
    private String latinName;

    @Column(length = 120)
    private String region;

    @Column(columnDefinition = "TEXT")
    private String description;

    /** JSON array de vistas: ["front","back"]. */
    @Column(name = "views_json", columnDefinition = "TEXT")
    private String viewsJson;

    /** JSON array de funciones principales. */
    @Column(name = "primary_functions_json", columnDefinition = "TEXT")
    private String primaryFunctionsJson;

    @Column(name = "display_order", nullable = false)
    private Integer displayOrder = 0;

    @OneToMany(mappedBy = "muscleGroup", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("displayOrder ASC, id ASC")
    @Builder.Default
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    private List<AnatomyExercise> exercises = new ArrayList<>();
}
