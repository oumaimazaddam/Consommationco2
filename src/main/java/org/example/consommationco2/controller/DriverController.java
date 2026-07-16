package org.example.consommationco2.controller;

import org.example.consommationco2.model.DriverCo2Result;
import org.example.consommationco2.repository.DriverCo2ResultRepository;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/chauffeurs")
@CrossOrigin(origins = "http://localhost:4200")
public class DriverController {

    private final DriverCo2ResultRepository driverCo2ResultRepository;

    public DriverController(DriverCo2ResultRepository driverCo2ResultRepository) {
        this.driverCo2ResultRepository = driverCo2ResultRepository;
    }

    @GetMapping("/co2")
    public List<DriverCo2Result> getAllDriversCo2() {
        return driverCo2ResultRepository.findAll();
    }

    @GetMapping("/co2/total")
    public double getTotalCo2ByDrivers() {
        return driverCo2ResultRepository.findAll().stream()
                .mapToDouble(DriverCo2Result::getCo2Kg)
                .sum();
    }
}