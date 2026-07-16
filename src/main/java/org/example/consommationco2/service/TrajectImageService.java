package org.example.consommationco2.service;

import org.example.consommationco2.model.VehiclePosition;
import org.springframework.stereotype.Service;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class TrajectImageService {

    private static final String OSM_TILE_URL = "https://tile.openstreetmap.org/%d/%d/%d.png";

    public void dessinerTrajet(List<VehiclePosition> positions, File fichierSortie) throws Exception {
        if (positions == null || positions.size() < 2) {
            throw new IllegalArgumentException("Il faut au moins 2 positions");
        }

        int width = 900, height = 500;

        // Bornes avec marge
        double minLat = positions.stream().mapToDouble(VehiclePosition::getLat).min().orElse(0);
        double maxLat = positions.stream().mapToDouble(VehiclePosition::getLat).max().orElse(1);
        double minLon = positions.stream().mapToDouble(VehiclePosition::getLon).min().orElse(0);
        double maxLon = positions.stream().mapToDouble(VehiclePosition::getLon).max().orElse(1);

        double marginLat = (maxLat - minLat) * 0.15;
        double marginLon = (maxLon - minLon) * 0.15;
        minLat -= marginLat; maxLat += marginLat;
        minLon -= marginLon; maxLon += marginLon;

        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        // ✅ Fond de carte avec User-Agent
        dessinerFondCarte(g, minLat, minLon, maxLat, maxLon, width, height);

        // Conversion coordonnées → pixels
        int[] xs = new int[positions.size()];
        int[] ys = new int[positions.size()];

        for (int i = 0; i < positions.size(); i++) {
            VehiclePosition p = positions.get(i);
            xs[i] = lonToPixel(p.getLon(), minLon, maxLon, width);
            ys[i] = latToPixel(p.getLat(), minLat, maxLat, height);
        }

        // Trajet avec ombre
        g.setColor(new Color(37, 99, 235, 50));
        g.setStroke(new BasicStroke(8, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.drawPolyline(xs, ys, xs.length);

        // Trajet principal
        g.setColor(new Color(59, 130, 246));
        g.setStroke(new BasicStroke(4, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.drawPolyline(xs, ys, xs.length);

        // Points départ/arrivée
        dessinerPointDepart(g, xs[0], ys[0]);
        dessinerPointArrivee(g, xs[xs.length - 1], ys[xs.length - 1]);

        // Flèche direction
        dessinerFlecheDirection(g, xs, ys);

        // Légende
        dessinerLegende(g, width, height);

        g.dispose();
        ImageIO.write(image, "png", fichierSortie);
    }

    // ==================== FOND DE CARTE AVEC USER-AGENT ====================

    private void dessinerFondCarte(Graphics2D g, double minLat, double minLon,
                                   double maxLat, double maxLon, int width, int height) {
        try {
            int zoom = calculerZoom(minLat, minLon, maxLat, maxLon, width, height);
            double centerLat = (minLat + maxLat) / 2;
            double centerLon = (minLon + maxLon) / 2;

            int tileX = lonToTileX(centerLon, zoom);
            int tileY = latToTileY(centerLat, zoom);

            // ✅ Télécharger avec User-Agent obligatoire
            BufferedImage tuile = telechargerTuileAvecUserAgent(zoom, tileX, tileY);

            if (tuile != null) {
                g.drawImage(tuile, 0, 0, width, height, null);
            } else {
                // Fallback
                g.setColor(new Color(240, 240, 240));
                g.fillRect(0, 0, width, height);
            }

            // Overlay léger
            g.setColor(new Color(255, 255, 255, 20));
            g.fillRect(0, 0, width, height);

        } catch (Exception e) {
            dessinerFondFallback(g, width, height);
        }
    }

    private BufferedImage telechargerTuileAvecUserAgent(int zoom, int x, int y) {
        HttpURLConnection conn = null;
        try {
            String urlStr = String.format(OSM_TILE_URL, zoom, x, y);
            URL url = new URL(urlStr);
            conn = (HttpURLConnection) url.openConnection();

            // ✅ USER-AGENT OBLIGATOIRE pour OSM
            conn.setRequestProperty("User-Agent", "ConsommationCO2/1.0 (contact@votre-entreprise.com)");
            conn.setConnectTimeout(5000);
            conn.setReadTimeout(5000);
            conn.setInstanceFollowRedirects(true);

            int responseCode = conn.getResponseCode();
            if (responseCode == 200) {
                return ImageIO.read(conn.getInputStream());
            } else {
                System.err.println("OSM Tile HTTP " + responseCode + " pour " + urlStr);
                return null;
            }

        } catch (Exception e) {
            System.err.println("Erreur téléchargement tuile: " + e.getMessage());
            return null;
        } finally {
            if (conn != null) conn.disconnect();
        }
    }

    // ==================== ALTERNATIVE : CARTOCDN (pas de User-Agent requis) ====================

    private BufferedImage telechargerTuileCartoCDN(int zoom, int x, int y) {
        HttpURLConnection conn = null;
        try {
            // CartoDB Positron — pas de restriction User-Agent stricte
            String urlStr = String.format(
                    "https://cartodb-basemaps-a.global.ssl.fastly.net/light_all/%d/%d/%d.png",
                    zoom, x, y);
            URL url = new URL(urlStr);
            conn = (HttpURLConnection) url.openConnection();
            conn.setConnectTimeout(5000);
            conn.setReadTimeout(5000);

            if (conn.getResponseCode() == 200) {
                return ImageIO.read(conn.getInputStream());
            }
            return null;
        } catch (Exception e) {
            return null;
        } finally {
            if (conn != null) conn.disconnect();
        }
    }

    // ==================== FALLBACK SANS RÉSEAU ====================

    private void dessinerFondFallback(Graphics2D g, int width, int height) {
        // Fond eau
        g.setColor(new Color(222, 235, 247));
        g.fillRect(0, 0, width, height);

        // Zones terre (aléatoires)
        g.setColor(new Color(240, 248, 240));
        for (int i = 0; i < 6; i++) {
            int x = (int) (Math.random() * width * 0.7);
            int y = (int) (Math.random() * height * 0.7);
            g.fillOval(x, y, 150, 120);
        }

        // Routes
        g.setColor(new Color(255, 255, 255));
        g.setStroke(new BasicStroke(4));
        for (int i = 0; i < 4; i++) {
            int y = 60 + i * (height - 120) / 4;
            g.drawLine(0, y, width, y);
        }
        for (int i = 0; i < 3; i++) {
            int x = 60 + i * (width - 120) / 3;
            g.drawLine(x, 0, x, height);
        }

        // Grille
        g.setColor(new Color(200, 200, 200, 40));
        g.setStroke(new BasicStroke(0.5f));
        for (int i = 0; i < width; i += 60) g.drawLine(i, 0, i, height);
        for (int i = 0; i < height; i += 60) g.drawLine(0, i, width, i);
    }

    // ==================== UTILITAIRES ====================

    private int calculerZoom(double minLat, double minLon, double maxLat, double maxLon,
                             int width, int height) {
        double maxDiff = Math.max(maxLat - minLat, maxLon - minLon);
        if (maxDiff > 10) return 5;
        if (maxDiff > 5) return 6;
        if (maxDiff > 2) return 7;
        if (maxDiff > 1) return 8;
        if (maxDiff > 0.5) return 9;
        if (maxDiff > 0.2) return 10;
        if (maxDiff > 0.1) return 11;
        if (maxDiff > 0.05) return 12;
        return 13;
    }

    private int lonToTileX(double lon, int zoom) {
        return (int) Math.floor((lon + 180) / 360 * (1 << zoom));
    }

    private int latToTileY(double lat, int zoom) {
        double latRad = Math.toRadians(lat);
        return (int) Math.floor((1 - Math.log(Math.tan(latRad) + 1 / Math.cos(latRad)) / Math.PI) / 2 * (1 << zoom));
    }

    private int lonToPixel(double lon, double minLon, double maxLon, int width) {
        return (int) ((lon - minLon) / (maxLon - minLon) * (width - 40)) + 20;
    }

    private int latToPixel(double lat, double minLat, double maxLat, int height) {
        return height - 20 - (int) ((lat - minLat) / (maxLat - minLat) * (height - 40));
    }

    // ==================== DESSIN ====================

    private void dessinerPointDepart(Graphics2D g, int x, int y) {
        g.setColor(new Color(34, 197, 94, 80));
        g.fillOval(x - 18, y - 18, 36, 36);
        g.setColor(new Color(34, 197, 94));
        g.fillOval(x - 10, y - 10, 20, 20);
        g.setColor(Color.WHITE);
        g.setStroke(new BasicStroke(3));
        g.drawOval(x - 10, y - 10, 20, 20);
        g.setFont(new Font("SansSerif", Font.BOLD, 12));
        FontMetrics fm = g.getFontMetrics();
        g.drawString("D", x - fm.stringWidth("D") / 2, y + 4);
    }

    private void dessinerPointArrivee(Graphics2D g, int x, int y) {
        g.setColor(new Color(239, 68, 68, 80));
        g.fillOval(x - 18, y - 18, 36, 36);
        g.setColor(new Color(239, 68, 68));
        g.fillOval(x - 10, y - 10, 20, 20);
        g.setColor(Color.WHITE);
        g.setStroke(new BasicStroke(3));
        g.drawOval(x - 10, y - 10, 20, 20);
        g.setFont(new Font("SansSerif", Font.BOLD, 12));
        FontMetrics fm = g.getFontMetrics();
        g.drawString("A", x - fm.stringWidth("A") / 2, y + 4);
    }

    private void dessinerFlecheDirection(Graphics2D g, int[] xs, int[] ys) {
        if (xs.length < 3) return;
        int mid = xs.length / 2;
        int prev = Math.max(0, mid - 5);
        int next = Math.min(xs.length - 1, mid + 5);
        double angle = Math.atan2(ys[next] - ys[prev], xs[next] - xs[prev]);

        int x = xs[mid], y = ys[mid];
        g.setColor(new Color(37, 99, 235, 180));
        g.setStroke(new BasicStroke(2));
        int len = 12;
        g.drawLine(x, y,
                x + (int) (len * Math.cos(angle - 0.5)),
                y + (int) (len * Math.sin(angle - 0.5)));
        g.drawLine(x, y,
                x + (int) (len * Math.cos(angle + 0.5)),
                y + (int) (len * Math.sin(angle + 0.5)));
    }

    private void dessinerLegende(Graphics2D g, int width, int height) {
        int lx = 25, ly = height - 45, lw = 190, lh = 32;
        g.setColor(new Color(255, 255, 255, 230));
        g.fillRoundRect(lx, ly, lw, lh, 8, 8);
        g.setColor(new Color(200, 200, 200));
        g.drawRoundRect(lx, ly, lw, lh, 8, 8);

        g.setColor(new Color(34, 197, 94));
        g.fillOval(lx + 12, ly + 11, 10, 10);
        g.setColor(new Color(51, 65, 85));
        g.setFont(new Font("SansSerif", Font.PLAIN, 12));
        g.drawString("Départ", lx + 28, ly + 20);

        g.setColor(new Color(239, 68, 68));
        g.fillOval(lx + 85, ly + 11, 10, 10);
        g.drawString("Arrivée", lx + 100, ly + 20);
    }
}