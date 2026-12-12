package com.camilo.fitnorius.dto;

import lombok.*;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AnatomyGuideResponse {
    private List<AnatomyMuscleGroupDTO> groups;
    private String videoProvider; // provider activo (informativo)
}
