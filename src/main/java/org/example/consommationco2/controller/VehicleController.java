package org.example.consommationco2.controller;

import org.example.consommationco2.model.VehicleCo2Result;
import org.example.consommationco2.model.VehicleUsageResult;
import org.example.consommationco2.repository.VehicleCo2ResultRepository;
import org.example.consommationco2.repository.VehicleUsageResultRepository;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/vehicules")
@CrossOrigin(origins = "http://localhost:4200")
public class VehicleController {

    private final VehicleCo2ResultRepository co2ResultRepository;
    private final VehicleUsageResultRepository usageResultRepository;

    public VehicleController(VehicleCo2ResultRepository co2ResultRepository,
                             VehicleUsageResultRepository usageResultRepository) {
        this.co2ResultRepository = co2ResultRepository;
        this.usageResultRepository = usageResultRepository;
    }

    @GetMapping("/co2")
    public List<VehicleCo2Result> getAllCo2() {
        return co2ResultRepository.findAll();
    }

    @GetMapping("/co2/{idVehicule}")
    public List<VehicleCo2Result> getCo2ForVehicle(@PathVariable String idVehicule) {
        return co2ResultRepository.findByIdVehicule(idVehicule);
    }

    @GetMapping("/usage")
    public List<VehicleUsageResult> getAllUsage() {
        return usageResultRepository.findAll();
    }

    @GetMapping("/co2/total")
    public double getTotalCo2() {
        return co2ResultRepository.findAll().stream()
                .mapToDouble(VehicleCo2Result::getCo2Kg)
                .sum();
    }
}