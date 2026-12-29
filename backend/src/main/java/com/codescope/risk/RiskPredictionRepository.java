package com.codescope.risk;

import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RiskPredictionRepository extends JpaRepository<RiskPrediction, UUID> {
}
