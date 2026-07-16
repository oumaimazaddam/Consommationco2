package org.example.consommationco2.util;

import org.example.consommationco2.model.Telemetry;

import java.util.*;
import java.util.stream.Collectors;

public class DatasetDiagnostic {

    /**
     * Vue d'ensemble générale du dataset chargé.
     */
    public static void overview(List<Telemetry> data) {
        System.out.println("\n=== Vue d'ensemble ===");
        System.out.println("Total lignes : " + data.size());

        long vehicules = data.stream().map(Telemetry::getIdVehicule).distinct().count();
        System.out.println("Véhicules distincts : " + vehicules);

        long datesNulles = data.stream().filter(t -> t.getDateReception() == null).count();
        System.out.println("Dates non parsées (null) : " + datesNulles);

        long gpsNuls = data.stream()
                .filter(t -> t.getLat() == null || t.getLon() == null
                        || (t.getLat() == 0 && t.getLon() == 0))
                .count();
        System.out.println("GPS manquant/à (0,0) : " + gpsNuls);

        Set<String> etats = data.stream().map(Telemetry::getEtat).collect(Collectors.toSet());
        System.out.println("Valeurs distinctes de 'etat' : " + etats);

        Set<String> types = data.stream().map(Telemetry::getType).collect(Collectors.toSet());
        System.out.println("Valeurs distinctes de 'type' : " + types);
    }

    /**
     * Diagnostic détaillé kilométrage + vitesse pour un véhicule donné.
     */
    public static void diagnoseVehicle(List<Telemetry> data, String vehiculeId, int limit) {
        List<Telemetry> lignes = data.stream()
                .filter(t -> vehiculeId.equals(t.getIdVehicule()))
                .filter(t -> t.getDateReception() != null && t.getKilometrage() != null)
                .sorted(Comparator.comparing(Telemetry::getDateReception))
                .collect(Collectors.toList());

        System.out.println("\n=== Diagnostic véhicule " + vehiculeId + " ===");
        System.out.println("Nombre total de lignes : " + lignes.size());

        Double previousKm = null;
        for (Telemetry t : lignes.stream().limit(limit).collect(Collectors.toList())) {
            double delta = previousKm == null ? 0 : t.getKilometrage() - previousKm;
            System.out.printf("date=%s | km=%.2f | delta=%.2f | vitesse=%.1f | rpm=%.1f | fuel=%.2f%n",
                    t.getDateReception(), t.getKilometrage(), delta,
                    t.getVitesse() != null ? t.getVitesse() : -1,
                    t.getRpm() != null ? t.getRpm() : -1,
                    t.getFuelConsumed() != null ? t.getFuelConsumed() : -1);
            previousKm = t.getKilometrage();
        }
    }
}