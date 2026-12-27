package com.camilo.fitnorius.dto;

import lombok.*;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AnatomyMuscleGroupDTO {
    private Long id;
    private String slug;
    private String name;
    private String latinName;
    private String region;
    private String description;
    private List<String> views;
    private List<String> primaryFunctions;
    private Integer displayOrder;
    private List<AnatomyExerciseDTO> exercises;
}
