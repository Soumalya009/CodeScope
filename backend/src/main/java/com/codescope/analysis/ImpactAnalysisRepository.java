package com.codescope.analysis;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ImpactAnalysisRepository extends JpaRepository<ImpactAnalysis, UUID> {
    Page<ImpactAnalysis> findByUserIdOrderByCreatedAtDesc(UUID userId, Pageable page);
    Optional<ImpactAnalysis> findByIdAndUserId(UUID id, UUID userId);
}
