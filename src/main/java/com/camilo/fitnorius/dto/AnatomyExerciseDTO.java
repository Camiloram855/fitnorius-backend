package com.camilo.fitnorius.dto;

import lombok.*;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AnatomyExerciseDTO {
    private Long id;
    private String muscleSlug;
    private String name;
    private String difficulty;
    private String setsReps;
    private String equipmentLabel;
    private List<String> equipmentIds;
    private List<String> steps;
    private List<String> commonErrors;
    private Integer displayOrder;
    private AnatomyVideoDTO video;
    private List<AnatomyRecommendedProductDTO> recommendedProducts;
}