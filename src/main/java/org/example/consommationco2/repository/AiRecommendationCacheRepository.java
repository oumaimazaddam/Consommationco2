package org.example.consommationco2.repository;

import org.example.consommationco2.model.AiRecommendationCache;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface AiRecommendationCacheRepository extends JpaRepository<AiRecommendationCache, Long> {
    Optional<AiRecommendationCache> findByIdVehicule(String idVehicule);
}