package org.example.consommationco2.service;

import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;
import org.example.consommationco2.model.Telemetry;
import org.springframework.stereotype.Service;

import java.io.FileReader;
import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

@Service
public class TelemetryLoaderService {

    private static final DateTimeFormatter DATE_FORMAT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss.SSS");


    public List<Telemetry> loadFromCsv(String filePath) throws IOException {
        List<Telemetry> result = new ArrayList<>();
        int errors = 0;

        try (FileReader reader = new FileReader(filePath);
             CSVParser parser = new CSVParser(reader, CSVFormat.DEFAULT.builder()
                     .setHeader()
                     .setSkipHeaderRecord(true)
                     .build())) {

            for (CSVRecord r : parser) {
                try {
                    result.add(mapRecord(r));
                } catch (Exception e) {
                    errors++;
                }
            }
        }

        System.out.println("Lignes chargées : " + result.size() + " | lignes rejetées : " + errors);
        return result;
    }


    public List<Telemetry> loadFromCsvSample(String filePath, int maxLines) throws IOException {
        List<Telemetry> result = new ArrayList<>();
        int errors = 0;

        try (FileReader reader = new FileReader(filePath);
             CSVParser parser = new CSVParser(reader, CSVFormat.DEFAULT.builder()
                     .setHeader()
                     .setSkipHeaderRecord(true)
                     .build())) {

            for (CSVRecord r : parser) {
                if (result.size() >= maxLines) break;

                try {
                    result.add(mapRecord(r));
                } catch (Exception e) {
                    errors++;
                }
            }
        }

        System.out.println("Échantillon chargé : " + result.size() + " | rejetées : " + errors);
        return result;
    }


    public List<Telemetry> loadFromCsvForVehicles(String filePath, Set<String> vehiculeIds) throws IOException {
        List<Telemetry> result = new ArrayList<>();
        int errors = 0;

        try (FileReader reader = new FileReader(filePath);
             CSVParser parser = new CSVParser(reader, CSVFormat.DEFAULT.builder()
                     .setHeader()
                     .setSkipHeaderRecord(true)
                     .build())) {

            for (CSVRecord r : parser) {
                try {
                    Telemetry t = mapRecord(r);
                    if (vehiculeIds.contains(t.getIdVehicule())) {
                        result.add(t);
                    }
                } catch (Exception e) {
                    errors++;
                }
            }
        }

        System.out.println("Lignes chargées pour véhicules sélectionnés : " + result.size());
        return result;
    }

    private Telemetry mapRecord(CSVRecord r) {
        Telemetry t = new Telemetry();

        t.setIdOriginal(get(r, "id"));
        t.setDateReception(parseDate(get(r, "date_reception")));
        t.setIdVehicule(get(r, "id_vehicule"));
        t.setIdCourse(get(r, "id_course"));
        t.setIdChauffeur(get(r, "id_chauffeur"));
        t.setLocalisation(get(r, "Localisation"));
        t.setLat(parseDouble(get(r, "lat")));
        t.setLon(parseDouble(get(r, "lon")));
        t.setVitesse(parseDouble(get(r, "vitesse")));
        t.setDirez(parseDouble(get(r, "direz")));
        t.setHeading(parseDouble(get(r, "heading")));

        t.setKilometrage(parseDouble(get(r, "kilometrage")));
        t.setEtat(get(r, "etat"));
        t.setIdleTime(parseDouble(get(r, "idle_time")));

        t.setFuel(parseDouble(get(r, "fuel")));
        t.setFuelConsumed(parseDouble(get(r, "fuelconsumed")));
        t.setRpm(parseDouble(get(r, "rpm")));
        t.setMaxSpeed(parseDouble(get(r, "maxspeed")));
        t.setType(get(r, "type"));

        t.setPedalPosition(parseDouble(get(r, "pedalposition")));
        t.setEcoDriving(get(r, "ecodriving"));

        return t;
    }

    private String get(CSVRecord r, String col) {
        if (!r.isMapped(col)) return null;
        String v = r.get(col);
        return (v == null || v.trim().isEmpty()) ? null : v.trim();
    }

    private Double parseDouble(String value) {
        if (value == null) return null;
        try {
            return Double.parseDouble(value);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private LocalDateTime parseDate(String value) {
        if (value == null) return null;
        try {
            return LocalDateTime.parse(value, DATE_FORMAT);
        } catch (Exception e) {
            return null;
        }
    }
}