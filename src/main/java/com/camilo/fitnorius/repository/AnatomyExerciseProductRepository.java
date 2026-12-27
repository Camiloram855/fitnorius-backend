package com.camilo.fitnorius.repository;

import com.camilo.fitnorius.model.AnatomyExerciseProduct;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface AnatomyExerciseProductRepository extends JpaRepository<AnatomyExerciseProduct, Long> {

    @Query("""
            select aep from AnatomyExerciseProduct aep
            join fetch aep.product p
            left join fetch p.category
            where aep.exercise.id = :exerciseId
            order by aep.displayOrder asc, aep.id asc
            """)
    List<AnatomyExerciseProduct> findByExerciseIdWithProduct(@Param("exerciseId") Long exerciseId);

    @Query("""
            select aep from AnatomyExerciseProduct aep
            join fetch aep.exercise e
            join fetch aep.product p
            left join fetch p.category
            where e.muscleGroup.slug = :slug
            order by e.displayOrder asc, e.id asc, aep.displayOrder asc, aep.id asc
            """)
    List<AnatomyExerciseProduct> findByMuscleSlugWithProduct(@Param("slug") String slug);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("delete from AnatomyExerciseProduct aep where aep.exercise.id = :exerciseId")
    void deleteByExerciseId(@Param("exerciseId") Long exerciseId);
}