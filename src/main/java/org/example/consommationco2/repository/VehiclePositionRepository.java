package org.example.consommationco2.repository;

import org.example.consommationco2.model.VehiclePosition;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface VehiclePositionRepository extends JpaRepository<VehiclePosition, Long> {
    List<VehiclePosition> findByIdVehiculeOrderByDateReceptionAsc(String idVehicule);
}