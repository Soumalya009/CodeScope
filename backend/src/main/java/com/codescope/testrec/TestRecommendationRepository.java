package com.codescope.testrec;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TestRecommendationRepository extends JpaRepository<TestRecommendation, UUID> {
    List<TestRecommendation> findByAnalysisIdOrderByPosition(UUID analysisId);
}
