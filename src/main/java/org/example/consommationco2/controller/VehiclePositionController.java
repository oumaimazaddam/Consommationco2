package org.example.consommationco2.controller;

import org.example.consommationco2.model.VehicleCo2Result;
import org.example.consommationco2.model.VehiclePosition;
import org.example.consommationco2.repository.VehicleCo2ResultRepository;
import org.example.consommationco2.repository.VehiclePositionRepository;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/positions")
@CrossOrigin(origins = "http://localhost:4200")
public class VehiclePositionController {

    private final VehiclePositionRepository positionRepository;
    private final VehicleCo2ResultRepository co2ResultRepository;

    public VehiclePositionController(VehiclePositionRepository positionRepository,
                                     VehicleCo2ResultRepository co2ResultRepository) {
        this.positionRepository = positionRepository;
        this.co2ResultRepository = co2ResultRepository;
    }

    @GetMapping("/{idVehicule}")
    public List<VehiclePosition> getPositions(@PathVariable String idVehicule) {
        return positionRepository.findByIdVehiculeOrderByDateReceptionAsc(idVehicule);
    }

    @GetMapping("/vehicules-disponibles")
    public List<String> getVehiculesDisponibles() {
        Set<String> avecPositions = positionRepository.findAll().stream()
                .map(VehiclePosition::getIdVehicule)
                .collect(Collectors.toSet());

        // On exige un CO2 STRICTEMENT positif, pas juste une ligne existante
        Set<String> avecCo2Valide = co2ResultRepository.findAll().stream()
                .filter(v -> v.getCo2Kg() > 0 && v.getDistanceKm() > 0)
                .map(VehicleCo2Result::getIdVehicule)
                .collect(Collectors.toSet());

        return avecPositions.stream()
                .filter(avecCo2Valide::contains)
                .sorted()
                .toList();
    }
}