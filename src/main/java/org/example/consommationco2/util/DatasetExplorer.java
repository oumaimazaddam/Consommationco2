package org.example.consommationco2.util;

import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;

import java.io.FileReader;
import java.io.IOException;
import java.util.*;

public class DatasetExplorer {

    // Colonnes clés pour ton calcul CO2 / anomalies
    private static final String[] KEY_COLUMNS = {
            "id_vehicule", "date_reception", "vitesse", "kilometrage",
            "etat", "idle_time", "fuel", "fuelconsumed", "rpm",
            "maxspeed", "type", "ecodriving", "pedalposition"
    };

    public static void main(String[] args) throws IOException {
        String filePath = "co.csv";

        try (FileReader reader = new FileReader(filePath);
             CSVParser parser = new CSVParser(reader, CSVFormat.DEFAULT.builder()
                     .setHeader()
                     .setSkipHeaderRecord(true)
                     .setDelimiter(',')
                     .build())) {

            List<String> headers = parser.getHeaderNames();
            System.out.println("Colonnes trouvées (" + headers.size() + "):");
            headers.forEach(h -> System.out.println("  - " + h));

            List<CSVRecord> records = parser.getRecords();
            System.out.println("\nNombre total de lignes : " + records.size());

            System.out.println("\n--- Aperçu (3 premières lignes) ---");
            for (int i = 0; i < Math.min(3, records.size()); i++) {
                System.out.println(records.get(i).toMap());
            }

            System.out.println("\n--- Véhicules distincts ---");
            countDistinctVehicles(records);

            System.out.println("\n--- Analyse des colonnes clés ---");
            analyzeKeyColumns(records);
        }
    }

    private static void countDistinctVehicles(List<CSVRecord> records) {
        Set<String> vehicules = new HashSet<>();
        for (CSVRecord r : records) {
            if (r.isMapped("id_vehicule")) {
                vehicules.add(r.get("id_vehicule"));
            }
        }
        System.out.println("Nombre de véhicules distincts : " + vehicules.size());
        System.out.println("IDs : " + vehicules);
    }

    private static void analyzeKeyColumns(List<CSVRecord> records) {
        for (String col : KEY_COLUMNS) {
            int nullCount = 0;
            Set<String> uniqueValues = new HashSet<>();
            double min = Double.MAX_VALUE, max = -Double.MAX_VALUE, sum = 0;
            int numericCount = 0;

            for (CSVRecord record : records) {
                if (!record.isMapped(col)) continue;
                String value = record.get(col);
                if (value == null || value.trim().isEmpty()) {
                    nullCount++;
                    continue;
                }
                uniqueValues.add(value);
                try {
                    double num = Double.parseDouble(value);
                    min = Math.min(min, num);
                    max = Math.max(max, num);
                    sum += num;
                    numericCount++;
                } catch (NumberFormatException ignored) {
                    // valeur non numérique -> colonne catégorielle/texte
                }
            }

            System.out.printf("%n[%s] manquants=%d | valeurs uniques=%d",
                    col, nullCount, uniqueValues.size());

            if (numericCount > 0) {
                System.out.printf(" | min=%.2f max=%.2f moyenne=%.2f",
                        min, max, sum / numericCount);
            }

            if (uniqueValues.size() <= 10) {
                System.out.println("\n   -> valeurs: " + uniqueValues);
            } else {
                System.out.println();
            }
        }
    }
}