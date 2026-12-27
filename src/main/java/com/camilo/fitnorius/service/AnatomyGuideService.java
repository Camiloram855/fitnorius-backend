package com.camilo.fitnorius.service;

import com.camilo.fitnorius.dto.*;
import com.camilo.fitnorius.model.AnatomyExercise;
import com.camilo.fitnorius.model.AnatomyExerciseProduct;
import com.camilo.fitnorius.model.AnatomyExerciseVideo;
import com.camilo.fitnorius.model.AnatomyMuscleGroup;
import com.camilo.fitnorius.model.Product;
import com.camilo.fitnorius.repository.AnatomyExerciseProductRepository;
import com.camilo.fitnorius.repository.AnatomyExerciseRepository;
import com.camilo.fitnorius.repository.AnatomyMuscleGroupRepository;
import com.camilo.fitnorius.repository.ProductRepository;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.server.ResponseStatusException;

import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AnatomyGuideService {

    private final AnatomyMuscleGroupRepository muscleGroupRepository;
    private final AnatomyExerciseRepository exerciseRepository;
    private final AnatomyExerciseProductRepository exerciseProductRepository;
    private final ProductRepository productRepository;
    private final VideoStorageService videoStorageService;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Transactional(readOnly = true)
    public AnatomyGuideResponse getGuide() {
        List<AnatomyMuscleGroup> groups = muscleGroupRepository.findAllByOrderByDisplayOrderAscIdAsc();
        List<AnatomyMuscleGroupDTO> dtos = groups.stream().map(group -> {
            List<AnatomyExercise> exercises = exerciseRepository.findByMuscleGroupSlugOrderByDisplayOrderAscIdAsc(group.getSlug());
            Map<Long, List<AnatomyRecommendedProductDTO>> productsByExercise = loadRecommendedProductsBySlug(group.getSlug(), false);
            return mapGroup(group, exercises, productsByExercise);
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
        Map<Long, List<AnatomyRecommendedProductDTO>> productsByExercise = loadRecommendedProductsBySlug(slug, false);
        return mapGroup(group, exercises, productsByExercise);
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
        Map<Long, List<AnatomyRecommendedProductDTO>> productsByExercise = loadRecommendedProductsBySlug(slug, false);
        return mapGroup(group, exercises, productsByExercise);
    }

    @Transactional
    public AnatomyExerciseDTO createExercise(String slug, AnatomyExerciseRequest request) {
        AnatomyMuscleGroup group = muscleGroupRepository.findBySlug(slug)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Grupo muscular no encontrado"));
        validateExercise(request);

        int nextOrder = exerciseRepository.findByMuscleGroupSlugOrderByDisplayOrderAscIdAsc(slug)
                .stream().map(AnatomyExercise::getDisplayOrder).filter(Objects::nonNull)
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

        AnatomyExercise saved = exerciseRepository.save(exercise);
        return mapExercise(saved, List.of());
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

        AnatomyExercise saved = exerciseRepository.save(exercise);
        return mapExercise(saved, loadRecommendedProductsByExerciseIds(List.of(saved.getId()), false).getOrDefault(saved.getId(), List.of()));
    }

    @Transactional
    public void deleteExercise(Long id) {
        AnatomyExercise exercise = exerciseRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Ejercicio no encontrado"));
        exerciseProductRepository.deleteByExerciseId(id);
        exerciseRepository.delete(exercise);
    }

    @Transactional(readOnly = true)
    public AnatomyExercise getExerciseEntity(Long id) {
        return exerciseRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Ejercicio no encontrado"));
    }

    @Transactional(readOnly = true)
    public List<AnatomyRecommendedProductDTO> getRecommendedProductsByExercise(Long exerciseId, boolean includeAgotado) {
        exerciseRepository.findById(exerciseId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Ejercicio no encontrado"));
        return exerciseProductRepository.findByExerciseIdWithProduct(exerciseId).stream()
                .map(AnatomyExerciseProduct::getProduct)
                .filter(p -> includeAgotado || !p.isAgotado())
                .map(this::mapRecommendedProduct)
                .toList();
    }

    @Transactional
    public List<AnatomyRecommendedProductDTO> setExerciseProducts(Long exerciseId, List<Long> productIds) {
        AnatomyExercise exercise = exerciseRepository.findById(exerciseId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Ejercicio no encontrado"));

        exerciseProductRepository.deleteByExerciseId(exerciseId);

        if (productIds == null || productIds.isEmpty()) {
            return List.of();
        }

        // dedup conservando orden
        List<Long> uniqueIds = new ArrayList<>();
        for (Long pid : productIds) {
            if (pid != null && !uniqueIds.contains(pid)) uniqueIds.add(pid);
        }

        List<Product> products = productRepository.findAllById(uniqueIds);
        Map<Long, Product> byId = products.stream().collect(Collectors.toMap(Product::getId, p -> p));

        List<AnatomyExerciseProduct> links = new ArrayList<>();
        int order = 0;
        for (Long pid : uniqueIds) {
            Product product = byId.get(pid);
            if (product == null) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Producto no encontrado: " + pid);
            }
            links.add(AnatomyExerciseProduct.builder()
                    .exercise(exercise)
                    .product(product)
                    .displayOrder(order++)
                    .build());
        }

        exerciseProductRepository.saveAll(links);
        return getRecommendedProductsByExercise(exerciseId, true);
    }

    private void validateExercise(AnatomyExerciseRequest request) {
        if (request == null || !StringUtils.hasText(request.getName())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El nombre del ejercicio es obligatorio");
        }
    }

    private Map<Long, List<AnatomyRecommendedProductDTO>> loadRecommendedProductsBySlug(String slug, boolean includeAgotado) {
        List<AnatomyExerciseProduct> links = exerciseProductRepository.findByMuscleSlugWithProduct(slug);
        Map<Long, List<AnatomyRecommendedProductDTO>> map = new LinkedHashMap<>();
        for (AnatomyExerciseProduct link : links) {
            Product product = link.getProduct();
            if (!includeAgotado && product.isAgotado()) continue;
            map.computeIfAbsent(link.getExercise().getId(), k -> new ArrayList<>()).add(mapRecommendedProduct(product));
        }
        return map;
    }

    private Map<Long, List<AnatomyRecommendedProductDTO>> loadRecommendedProductsByExerciseIds(List<Long> exerciseIds, boolean includeAgotado) {
        if (exerciseIds == null || exerciseIds.isEmpty()) return Map.of();
        // simple: query per exercise is not ideal for many ids; for single-id use it's fine.
        // For bulk, caller should use slug query.
        Map<Long, List<AnatomyRecommendedProductDTO>> map = new LinkedHashMap<>();
        for (Long id : exerciseIds) {
            map.put(id, exerciseProductRepository.findByExerciseIdWithProduct(id).stream()
                    .map(AnatomyExerciseProduct::getProduct)
                    .filter(p -> includeAgotado || !p.isAgotado())
                    .map(this::mapRecommendedProduct)
                    .toList());
        }
        return map;
    }

    private AnatomyMuscleGroupDTO mapGroup(AnatomyMuscleGroup group, List<AnatomyExercise> exercises,
                                           Map<Long, List<AnatomyRecommendedProductDTO>> productsByExercise) {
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
                .exercises(exercises.stream()
                        .map(ex -> mapExercise(ex, productsByExercise.getOrDefault(ex.getId(), List.of())))
                        .toList())
                .build();
    }

    public AnatomyExerciseDTO mapExercise(AnatomyExercise exercise) {
        return mapExercise(exercise, loadRecommendedProductsByExerciseIds(List.of(exercise.getId()), false).getOrDefault(exercise.getId(), List.of()));
    }

    public AnatomyExerciseDTO mapExercise(AnatomyExercise exercise, List<AnatomyRecommendedProductDTO> recommendedProducts) {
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
                .recommendedProducts(recommendedProducts)
                .build();
    }

    private AnatomyRecommendedProductDTO mapRecommendedProduct(Product p) {
        return AnatomyRecommendedProductDTO.builder()
                .id(p.getId())
                .name(p.getName())
                .price(p.getPrice())
                .oldPrice(p.getOldPrice())
                .discount(p.getDiscount())
                .imageUrl(p.getImageUrl())
                .categoryName(p.getCategory() != null ? p.getCategory().getName() : null)
                .agotado(p.isAgotado())
                .description(p.getDescription())
                .build();
    }

    private AnatomyVideoDTO mapVideo(AnatomyExerciseVideo video) {
        if (video == null) return null;
        String playbackUrl = video.getId() == null ? null : "/api/anatomy/videos/" + video.getId() + "/content";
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
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "No se pudo procesar la información");
        }
    }
}