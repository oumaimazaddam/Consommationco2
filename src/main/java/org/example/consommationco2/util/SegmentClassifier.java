package org.example.consommationco2.util;

import org.example.consommationco2.model.Telemetry;

import java.time.Duration;

public class SegmentClassifier {

    private static final double VITESSE_SEUIL_KMH = 3.0;
    private static final double DISTANCE_MIN_KM_POUR_CONDUITE = 0.02; // 20m minimum réel pour dire "ça bouge"

    /**
     * Détermine si un segment entre deux mesures est de la CONDUITE ou de l'ARRET,
     * en croisant vitesse déclarée ET déplacement réel (kilométrage), pour éviter
     * les faux positifs de capteur figé sur une vitesse basse mais non-nulle.
     */
    public static boolean isConduite(Telemetry prev, Telemetry current) {
        double vitesseDeclaree = prev.getVitesse() != null ? prev.getVitesse() : 0.0;

        if (prev.getKilometrage() == null || current.getKilometrage() == null
                || prev.getDateReception() == null || current.getDateReception() == null) {
            return vitesseDeclaree > VITESSE_SEUIL_KMH; // repli si données insuffisantes
        }

        double deltaKm = (current.getKilometrage() - prev.getKilometrage()) / 1000.0;

        // Le véhicule doit à la fois déclarer une vitesse > seuil ET avoir réellement avancé
        return vitesseDeclaree > VITESSE_SEUIL_KMH && deltaKm >= DISTANCE_MIN_KM_POUR_CONDUITE;
    }
}