package com.camilo.fitnorius.repository;

import com.camilo.fitnorius.model.AnatomyExerciseVideo;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface AnatomyExerciseVideoRepository extends JpaRepository<AnatomyExerciseVideo, Long> {
    Optional<AnatomyExerciseVideo> findByExerciseId(Long exerciseId);
}
