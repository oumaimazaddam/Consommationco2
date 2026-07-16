package org.example.consommationco2.repository;

import org.example.consommationco2.model.DailyCo2Result;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;

public interface DailyCo2ResultRepository extends JpaRepository<DailyCo2Result, Long> {
    List<DailyCo2Result> findByJourBetween(LocalDate debut, LocalDate fin);
}