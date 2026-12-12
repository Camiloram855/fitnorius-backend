package com.camilo.fitnorius.repository;

import com.camilo.fitnorius.model.AnatomyExercise;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface AnatomyExerciseRepository extends JpaRepository<AnatomyExercise, Long> {
    List<AnatomyExercise> findByMuscleGroupSlugOrderByDisplayOrderAscIdAsc(String slug);
    Optional<AnatomyExercise> findByIdAndMuscleGroupSlug(Long id, String slug);
}
