package com.camilo.fitnorius.repository;

import com.camilo.fitnorius.model.AnatomyMuscleGroup;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface AnatomyMuscleGroupRepository extends JpaRepository<AnatomyMuscleGroup, Long> {
    Optional<AnatomyMuscleGroup> findBySlug(String slug);
    List<AnatomyMuscleGroup> findAllByOrderByDisplayOrderAscIdAsc();
    boolean existsBySlug(String slug);

    @Query("select distinct g from AnatomyMuscleGroup g left join fetch g.exercises e left join fetch e.video order by g.displayOrder asc, g.id asc")
    List<AnatomyMuscleGroup> findAllWithExercises();
}
