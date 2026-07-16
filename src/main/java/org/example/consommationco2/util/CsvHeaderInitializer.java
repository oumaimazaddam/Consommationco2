package org.example.consommationco2.util;

import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVPrinter;
import org.apache.commons.csv.CSVRecord;
import org.springframework.stereotype.Component;

import jakarta.annotation.PostConstruct;
import java.io.*;
import java.nio.file.*;

@Component
public class CsvHeaderInitializer {

    private static final String CSV_PATH = "src/main/resources/data/co.csv";

    private static final String[] HEADERS = {
            "id", "date_reception", "id_point", "lat", "lon", "vitesse", "direz",
            "id_course", "id_vehicule", "input_output", "type", "kilometrage",
            "etat", "idle_time", "Localisation", "id_chauffeur", "event",
            "analog", "analog2", "numsat", "heading", "fuel", "temp", "rpm",
            "maxspeed", "doorstatus", "fuelconsumed", "batteryvoltage",
            "externalvoltage", "pedalposition", "ecodriving", "additionaldata",
            "servertime"
    };

    @PostConstruct
    public void fixHeaderIfNeeded() throws IOException {
        Path path = Paths.get(CSV_PATH);

        if (!Files.exists(path)) {
            System.out.println("Fichier introuvable, rien à corriger : " + CSV_PATH);
            return;
        }

        String firstLine;
        try (BufferedReader br = Files.newBufferedReader(path)) {
            firstLine = br.readLine();
        }

        if (firstLine != null && firstLine.startsWith("id,date_reception,id_point")) {
            System.out.println("Header déjà correct, aucune action nécessaire.");
            return;
        }

        System.out.println("Header manquant ou incorrect, injection en cours...");
        Path tempPath = Paths.get(CSV_PATH + ".tmp");

        try (Reader reader = Files.newBufferedReader(path);
             CSVParser parser = CSVFormat.DEFAULT.parse(reader);

             Writer writer = Files.newBufferedWriter(tempPath);
             CSVPrinter printer = new CSVPrinter(writer, CSVFormat.DEFAULT.withHeader(HEADERS))) {

            for (CSVRecord record : parser) {
                printer.printRecord(record);
            }
        }

        Files.move(tempPath, path, StandardCopyOption.REPLACE_EXISTING);
        System.out.println("Header injecté avec succès dans : " + CSV_PATH);
    }
}