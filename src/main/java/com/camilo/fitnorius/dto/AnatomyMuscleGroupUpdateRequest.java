package com.camilo.fitnorius.dto;

import lombok.*;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AnatomyMuscleGroupUpdateRequest {
    private String name;
    private String latinName;
    private String region;
    private String description;
    private List<String> views;
    private List<String> primaryFunctions;
}
