package org.example.consommationco2.controller;

import org.example.consommationco2.model.DailyCo2Result;
import org.example.consommationco2.repository.DailyCo2ResultRepository;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/co2/daily")
@CrossOrigin(origins = "http://localhost:4200")
public class DailyCo2Controller {

    private final DailyCo2ResultRepository repository;

    public DailyCo2Controller(DailyCo2ResultRepository repository) {
        this.repository = repository;
    }

    @GetMapping
    public List<DailyCo2Result> getByPeriod(@RequestParam String periode) {
        return filtrerParPeriode(periode);
    }

    @GetMapping("/chauffeurs")
    public List<Map<String, Object>> getTopDriversByPeriod(@RequestParam String periode) {
        List<DailyCo2Result> data = filtrerParPeriode(periode);

        Map<String, double[]> parChauffeur = new HashMap<>();

        for (DailyCo2Result r : data) {
            if ("INCONNU".equals(r.getIdChauffeur())) continue;

            parChauffeur.computeIfAbsent(r.getIdChauffeur(), k -> new double[2]);
            parChauffeur.get(r.getIdChauffeur())[0] += r.getDistanceKm();
            parChauffeur.get(r.getIdChauffeur())[1] += r.getCo2Kg();
        }

        return parChauffeur.entrySet().stream()
                .map(e -> {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("idChauffeur", e.getKey());
                    m.put("distanceKm", e.getValue()[0]);
                    m.put("co2Kg", e.getValue()[1]);
                    return m;
                })
                .sorted((a, b) -> Double.compare((double) b.get("co2Kg"), (double) a.get("co2Kg")))
                .limit(10)
                .collect(Collectors.toList());
    }



    private List<DailyCo2Result> filtrerParPeriode(String periode) {
        Optional<LocalDate> maxJour = repository.findAll().stream()
                .map(DailyCo2Result::getJour)
                .max(LocalDate::compareTo);

        if (maxJour.isEmpty()) return List.of();

        LocalDate finReference = maxJour.get();
        LocalDate debut = switch (periode) {
            case "semaine" -> finReference.minusDays(7);
            case "mois" -> finReference.minusMonths(1);
            case "annee" -> finReference.minusYears(1);
            default -> finReference.minusDays(7);
        };

        return repository.findByJourBetween(debut, finReference);
    }
}