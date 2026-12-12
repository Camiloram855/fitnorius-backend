package com.camilo.fitnorius.service;

import com.camilo.fitnorius.dto.*;
import com.camilo.fitnorius.model.AnatomyExercise;
import com.camilo.fitnorius.model.AnatomyExerciseVideo;
import com.camilo.fitnorius.model.AnatomyMuscleGroup;
import com.camilo.fitnorius.repository.AnatomyExerciseRepository;
import com.camilo.fitnorius.repository.AnatomyMuscleGroupRepository;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.server.ResponseStatusException;

import java.util.Comparator;
import java.util.List;

@Service
@RequiredArgsConstructor
public class AnatomyGuideService {

    private final AnatomyMuscleGroupRepository muscleGroupRepository;
    private final AnatomyExerciseRepository exerciseRepository;
    private final VideoStorageService videoStorageService;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Transactional(readOnly = true)
    public AnatomyGuideResponse getGuide() {
        List<AnatomyMuscleGroup> groups = muscleGroupRepository.findAllByOrderByDisplayOrderAscIdAsc();
        // carga ejercicios por grupo (evita problemas de fetch mÃºltiple bag)
        List<AnatomyMuscleGroupDTO> dtos = groups.stream().map(group -> {
            List<AnatomyExercise> exercises = exerciseRepository.findByMuscleGroupSlugOrderByDisplayOrderAscIdAsc(group.getSlug());
            return mapGroup(group, exercises);
        }).toList();

        return AnatomyGuideResponse.builder()
                .groups(dtos)
                .videoProvider(videoStorageService.activeProvider())
                .build();
    }

    @Transactional(readOnly = true)
    public AnatomyMuscleGroupDTO getGroup(String slug) {
        AnatomyMuscleGroup group = muscleGroupRepository.findBySlug(slug)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Grupo muscular no encontrado"));
        List<AnatomyExercise> exercises = exerciseRepository.findByMuscleGroupSlugOrderByDisplayOrderAscIdAsc(slug);
        return mapGroup(group, exercises);
    }

    @Transactional
    public AnatomyMuscleGroupDTO updateGroup(String slug, AnatomyMuscleGroupUpdateRequest request) {
        AnatomyMuscleGroup group = muscleGroupRepository.findBySlug(slug)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Grupo muscular no encontrado"));

        if (StringUtils.hasText(request.getName())) group.setName(request.getName().trim());
        if (request.getLatinName() != null) group.setLatinName(request.getLatinName().trim());
        if (request.getRegion() != null) group.setRegion(request.getRegion().trim());
        if (request.getDescription() != null) group.setDescription(request.getDescription().trim());
        if (request.getViews() != null) group.setViewsJson(writeJson(request.getViews()));
        if (request.getPrimaryFunctions() != null) group.setPrimaryFunctionsJson(writeJson(request.getPrimaryFunctions()));

        muscleGroupRepository.save(group);
        List<AnatomyExercise> exercises = exerciseRepository.findByMuscleGroupSlugOrderByDisplayOrderAscIdAsc(slug);
        return mapGroup(group, exercises);
    }

    @Transactional
    public AnatomyExerciseDTO createExercise(String slug, AnatomyExerciseRequest request) {
        AnatomyMuscleGroup group = muscleGroupRepository.findBySlug(slug)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Grupo muscular no encontrado"));
        validateExercise(request);

        int nextOrder = exerciseRepository.findByMuscleGroupSlugOrderByDisplayOrderAscIdAsc(slug)
                .stream().map(AnatomyExercise::getDisplayOrder).filter(o -> o != null)
                .max(Comparator.naturalOrder()).orElse(-1) + 1;

        AnatomyExercise exercise = AnatomyExercise.builder()
                .muscleGroup(group)
                .name(request.getName().trim())
                .difficulty(request.getDifficulty())
                .setsReps(request.getSetsReps())
                .equipmentLabel(request.getEquipmentLabel())
                .equipmentIdsJson(writeJson(request.getEquipmentIds()))
                .stepsJson(writeJson(request.getSteps()))
                .commonErrorsJson(writeJson(request.getCommonErrors()))
                .displayOrder(request.getDisplayOrder() != null ? request.getDisplayOrder() : nextOrder)
                .build();

        return mapExercise(exerciseRepository.save(exercise));
    }

    @Transactional
    public AnatomyExerciseDTO updateExercise(Long id, AnatomyExerciseRequest request) {
        AnatomyExercise exercise = exerciseRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Ejercicio no encontrado"));
        validateExercise(request);

        exercise.setName(request.getName().trim());
        exercise.setDifficulty(request.getDifficulty());
        exercise.setSetsReps(request.getSetsReps());
        exercise.setEquipmentLabel(request.getEquipmentLabel());
        exercise.setEquipmentIdsJson(writeJson(request.getEquipmentIds()));
        exercise.setStepsJson(writeJson(request.getSteps()));
        exercise.setCommonErrorsJson(writeJson(request.getCommonErrors()));
        if (request.getDisplayOrder() != null) exercise.setDisplayOrder(request.getDisplayOrder());

        return mapExercise(exerciseRepository.save(exercise));
    }

    @Transactional
    public void deleteExercise(Long id) {
        AnatomyExercise exercise = exerciseRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Ejercicio no encontrado"));
        exerciseRepository.delete(exercise);
    }

    @Transactional(readOnly = true)
    public AnatomyExercise getExerciseEntity(Long id) {
        return exerciseRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Ejercicio no encontrado"));
    }

    private void validateExercise(AnatomyExerciseRequest request) {
        if (request == null || !StringUtils.hasText(request.getName())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El nombre del ejercicio es obligatorio");
        }
    }

    private AnatomyMuscleGroupDTO mapGroup(AnatomyMuscleGroup group, List<AnatomyExercise> exercises) {
        return AnatomyMuscleGroupDTO.builder()
                .id(group.getId())
                .slug(group.getSlug())
                .name(group.getName())
                .latinName(group.getLatinName())
                .region(group.getRegion())
                .description(group.getDescription())
                .views(readStringList(group.getViewsJson()))
                .primaryFunctions(readStringList(group.getPrimaryFunctionsJson()))
                .displayOrder(group.getDisplayOrder())
                .exercises(exercises.stream().map(this::mapExercise).toList())
                .build();
    }

    public AnatomyExerciseDTO mapExercise(AnatomyExercise exercise) {
        return AnatomyExerciseDTO.builder()
                .id(exercise.getId())
                .muscleSlug(exercise.getMuscleGroup() != null ? exercise.getMuscleGroup().getSlug() : null)
                .name(exercise.getName())
                .difficulty(exercise.getDifficulty())
                .setsReps(exercise.getSetsReps())
                .equipmentLabel(exercise.getEquipmentLabel())
                .equipmentIds(readStringList(exercise.getEquipmentIdsJson()))
                .steps(readStringList(exercise.getStepsJson()))
                .commonErrors(readStringList(exercise.getCommonErrorsJson()))
                .displayOrder(exercise.getDisplayOrder())
                .video(mapVideo(exercise.getVideo()))
                .build();
    }

    private AnatomyVideoDTO mapVideo(AnatomyExerciseVideo video) {
        if (video == null) return null;
        String playbackUrl = video.getPlaybackUrl();
        // URL estable del backend (sirve para DB y como fallback; para Cloudflare puede redirigir)
        if (!StringUtils.hasText(playbackUrl) && video.getId() != null) {
            playbackUrl = "/api/anatomy/videos/" + video.getId() + "/content";
        }
        return AnatomyVideoDTO.builder()
                .id(video.getId())
                .provider(video.getProvider())
                .playbackUrl(playbackUrl)
                .originalFilename(video.getOriginalFilename())
                .contentType(video.getContentType())
                .format(video.getFormat())
                .sizeBytes(video.getSizeBytes())
                .durationSeconds(video.getDurationSeconds())
                .status(video.getStatus())
                .build();
    }

    private List<String> readStringList(String json) {
        if (!StringUtils.hasText(json)) return List.of();
        try {
            return objectMapper.readValue(json, new TypeReference<List<String>>() {});
        } catch (Exception e) {
            return List.of();
        }
    }

    private String writeJson(Object value) {
        if (value == null) return null;
        try {
            return objectMapper.writeValueAsString(value);
        } catch (Exception e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "No se pudo procesar la informaciÃ³n");
        }
    }
}
