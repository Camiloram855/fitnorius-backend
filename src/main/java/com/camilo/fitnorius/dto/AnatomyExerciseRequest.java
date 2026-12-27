package com.camilo.fitnorius.dto;

import lombok.*;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AnatomyExerciseRequest {
    private String name;
    private String difficulty;
    private String setsReps;
    private String equipmentLabel;
    private List<String> equipmentIds;
    private List<String> steps;
    private List<String> commonErrors;
    private Integer displayOrder;
}
