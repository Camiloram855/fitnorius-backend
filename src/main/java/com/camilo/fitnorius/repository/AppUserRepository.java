package com.camilo.fitnorius.repository;

import com.camilo.fitnorius.model.AppUser;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface AppUserRepository extends JpaRepository<AppUser, Long> {

    @Modifying
    @Query("update AppUser u set u.lastLoginAt = :when where u.id = :id")
    void updateLastLogin(@Param("id") Long id, @Param("when") Instant when);

    Optional<AppUser> findByEmail(String email);

    boolean existsByEmail(String email);

    List<AppUser> findAllByOrderByCreatedAtAsc();
}
