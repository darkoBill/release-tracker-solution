package com.neon.releasetracker.repository;

import com.neon.releasetracker.domain.entity.Release;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface ReleaseRepository extends JpaRepository<Release, UUID>, JpaSpecificationExecutor<Release> {
    
    @Query("SELECT r FROM Release r WHERE LOWER(r.name) = LOWER(:name)")
    Optional<Release> findByNameIgnoreCase(@Param("name") String name);
    
    @Query("SELECT CASE WHEN COUNT(r) > 0 THEN true ELSE false END FROM Release r WHERE LOWER(r.name) = LOWER(:name) AND r.id <> :id")
    boolean existsByNameIgnoreCaseAndIdNot(@Param("name") String name, @Param("id") UUID id);
}