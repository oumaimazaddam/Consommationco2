package org.example.consommationco2.model;

import lombok.Getter;

@Getter
public enum FuelType {
    ESSENCE(0.12),
    DIESEL(0.13),
    GPL(0.10),
    ELECTRIQUE(0.02),
    HYBRIDE(0.09),
    INCONNU(0.12);

    private final double co2PerKm; // kg CO2 / km

    FuelType(double co2PerKm) {
        this.co2PerKm = co2PerKm;
    }


    public static FuelType fromCode(String code) {
        if (code == null) return INCONNU;
        return switch (code.trim()) {
            case "1" -> ESSENCE;
            case "2" -> DIESEL;
            case "3" -> GPL;
            case "4" -> ELECTRIQUE;
            case "5" -> HYBRIDE;
            default -> INCONNU;
        };
    }
}
