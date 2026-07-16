package org.example.consommationco2.repository;

import org.example.consommationco2.model.VehicleCo2Result;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface VehicleCo2ResultRepository extends JpaRepository<VehicleCo2Result, Long> {
    List<VehicleCo2Result> findByIdVehicule(String idVehicule);
}