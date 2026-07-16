package org.example.consommationco2.repository;

import org.example.consommationco2.model.VehicleUsageResult;
import org.springframework.data.jpa.repository.JpaRepository;

public interface VehicleUsageResultRepository extends JpaRepository<VehicleUsageResult, Long> {
}