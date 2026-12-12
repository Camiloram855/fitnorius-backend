package com.camilo.fitnorius.config;

import com.camilo.fitnorius.model.AnatomyExercise;
import com.camilo.fitnorius.model.AnatomyMuscleGroup;
import com.camilo.fitnorius.repository.AnatomyMuscleGroupRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.ClassPathResource;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

@Configuration
@RequiredArgsConstructor
public class AnatomyGuideSeeder {

    private static final Logger log = LoggerFactory.getLogger(AnatomyGuideSeeder.class);
    private final ObjectMapper objectMapper;

    @Bean
    public CommandLineRunner seedAnatomyGuide(AnatomyMuscleGroupRepository repository) {
        return args -> {
            if (repository.count() > 0) {
                return; // idempotente: no pisa datos ya editados por admin
            }

            ClassPathResource resource = new ClassPathResource("seed/anatomy-guide.json");
            if (!resource.exists()) {
                log.warn("No se encontró seed/anatomy-guide.json; la guía anatómica quedará vacía.");
                return;
            }

            try (InputStream is = resource.getInputStream()) {
                JsonNode root = objectMapper.readTree(is);
                JsonNode groups = root.path("groups");
                if (!groups.isArray()) return;

                List<AnatomyMuscleGroup> entities = new ArrayList<>();
                for (JsonNode g : groups) {
                    AnatomyMuscleGroup group = AnatomyMuscleGroup.builder()
                            .slug(g.path("slug").asText())
                            .name(g.path("name").asText())
                            .latinName(g.path("latinName").asText(null))
                            .region(g.path("region").asText(null))
                            .description(g.path("description").asText(null))
                            .viewsJson(write(g.path("views")))
                            .primaryFunctionsJson(write(g.path("primaryFunctions")))
                            .displayOrder(g.path("displayOrder").asInt(0))
                            .exercises(new ArrayList<>())
                            .build();

                    JsonNode exercises = g.path("exercises");
                    if (exercises.isArray()) {
                        for (JsonNode ex : exercises) {
                            AnatomyExercise exercise = AnatomyExercise.builder()
                                    .muscleGroup(group)
                                    .name(ex.path("name").asText())
                                    .difficulty(ex.path("difficulty").asText(null))
                                    .setsReps(ex.path("setsReps").asText(null))
                                    .equipmentLabel(ex.path("equipmentLabel").asText(null))
                                    .equipmentIdsJson(write(ex.path("equipmentIds")))
                                    .stepsJson(write(ex.path("steps")))
                                    .commonErrorsJson(write(ex.path("commonErrors")))
                                    .displayOrder(ex.path("displayOrder").asInt(0))
                                    .build();
                            group.getExercises().add(exercise);
                        }
                    }
                    entities.add(group);
                }

                repository.saveAll(entities);
                log.info("Guía anatómica sembrada: {} grupos musculares.", entities.size());
            } catch (Exception e) {
                // No bloquear arranque por el seed; se puede reintentar con BD vacía.
                log.error("Error sembrando guía anatómica", e);
            }
        };
    }

    private String write(JsonNode node) {
        if (node == null || node.isMissingNode() || node.isNull()) return null;
        try {
            return objectMapper.writeValueAsString(objectMapper.treeToValue(node, Object.class));
        } catch (Exception e) {
            return null;
        }
    }
}
