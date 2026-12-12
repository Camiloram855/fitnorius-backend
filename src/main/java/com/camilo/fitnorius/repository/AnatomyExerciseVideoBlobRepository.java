package com.camilo.fitnorius.repository;

import com.camilo.fitnorius.model.AnatomyExerciseVideoBlob;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface AnatomyExerciseVideoBlobRepository extends JpaRepository<AnatomyExerciseVideoBlob, Long> {
    Optional<AnatomyExerciseVideoBlob> findByVideoId(Long videoId);
    void deleteByVideoId(Long videoId);
}
