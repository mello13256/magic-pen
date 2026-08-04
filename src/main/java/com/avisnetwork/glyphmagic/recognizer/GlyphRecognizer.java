package com.avisnetwork.glyphmagic.recognizer;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Implementação do algoritmo $1 Unistroke Recognizer (Wobbrock, Wilson & Li, 2007).
 * Reconhece gestos desenhados como sequência de pontos 2D, independente de:
 *  - tamanho do desenho
 *  - posição no canvas
 *  - rotação (dentro de um limite configurável)
 *
 * Fluxo: resample -> rotação indicativa -> escala -> translação p/ origem -> comparação com templates.
 *
 * Uso:
 *   GlyphRecognizer recognizer = new GlyphRecognizer();
 *   recognizer.addTemplate("barreira", pontosDoCirculo);
 *   GlyphRecognizer.Result r = recognizer.recognize(pontosDesenhados);
 *   if (r.matched()) { ... r.glyphId() ... }
 */
public class GlyphRecognizer {

    /** Número de pontos usado para reamostrar todo gesto (normaliza densidade/velocidade do traço). */
    private static final int RESAMPLE_POINTS = 64;
    /** Tamanho do quadrado usado para normalizar escala. */
    private static final double SQUARE_SIZE = 250.0;
    /** Distância máxima (score) para considerar um match válido. Ajustar via testes. */
    public static final double DEFAULT_THRESHOLD = 40.0;

    private final List<Template> templates = new ArrayList<>();

    public record Point(double x, double y) {}

    public record Result(String glyphId, double score, boolean matched) {
        public static Result none() { return new Result(null, Double.MAX_VALUE, false); }
    }

    private record Template(String id, List<Point> points) {}

    /** Registra um glifo de referência. O desenho de exemplo é normalizado internamente. */
    public void addTemplate(String id, List<Point> rawPoints) {
        templates.add(new Template(id, normalize(rawPoints)));
    }

    /** Reconhece um traço desenhado, retornando o melhor match dentro do threshold padrão. */
    public Result recognize(List<Point> rawPoints) {
        return recognize(rawPoints, DEFAULT_THRESHOLD);
    }

    public Result recognize(List<Point> rawPoints, double threshold) {
        if (rawPoints.size() < 2 || templates.isEmpty()) return Result.none();

        // Testa o traço como foi desenhado E invertido (sentido horário vs anti-horário,
        // começar pela esquerda vs pela direita) - o usuário se importa com a FORMA final,
        // não com a ordem/direção em que ela foi desenhada.
        List<Point> candidate = normalize(rawPoints);
        List<Point> reversedRaw = new ArrayList<>(rawPoints);
        Collections.reverse(reversedRaw);
        List<Point> candidateReversed = normalize(reversedRaw);

        String bestId = null;
        double bestScore = Double.MAX_VALUE;

        for (Template t : templates) {
            double dForward = distanceAtBestAngle(candidate, t.points());
            double dReversed = distanceAtBestAngle(candidateReversed, t.points());
            double d = Math.min(dForward, dReversed);
            if (d < bestScore) {
                bestScore = d;
                bestId = t.id();
            }
        }

        boolean matched = bestId != null && bestScore <= threshold;
        return new Result(bestId, bestScore, matched);
    }

    // ---- Pipeline de normalização ----

    private List<Point> normalize(List<Point> raw) {
        List<Point> pts = resample(raw, RESAMPLE_POINTS);
        double radians = indicativeAngle(pts);
        pts = rotateBy(pts, -radians);
        pts = scaleToSquare(pts, SQUARE_SIZE);
        pts = translateToOrigin(pts);
        return pts;
    }

    private List<Point> resample(List<Point> points, int n) {
        double interval = pathLength(points) / (n - 1);
        if (interval <= 0) interval = 1;

        List<Point> resampled = new ArrayList<>();
        resampled.add(points.get(0));

        double accumulated = 0;
        List<Point> src = new ArrayList<>(points);

        for (int i = 1; i < src.size(); i++) {
            Point prev = src.get(i - 1);
            Point curr = src.get(i);
            double d = distance(prev, curr);

            if (accumulated + d >= interval) {
                double t = (interval - accumulated) / d;
                double nx = prev.x() + t * (curr.x() - prev.x());
                double ny = prev.y() + t * (curr.y() - prev.y());
                Point newPoint = new Point(nx, ny);
                resampled.add(newPoint);
                src.add(i, newPoint); // reinsere para continuar a partir daqui
                accumulated = 0;
            } else {
                accumulated += d;
            }
        }

        // Garante exatamente n pontos (arredondamento de float pode deixar faltando 1)
        while (resampled.size() < n) {
            resampled.add(src.get(src.size() - 1));
        }
        if (resampled.size() > n) {
            resampled = resampled.subList(0, n);
        }
        return resampled;
    }

    private double indicativeAngle(List<Point> pts) {
        Point c = centroid(pts);
        return Math.atan2(pts.get(0).y() - c.y(), pts.get(0).x() - c.x());
    }

    private List<Point> rotateBy(List<Point> pts, double radians) {
        Point c = centroid(pts);
        double cos = Math.cos(radians);
        double sin = Math.sin(radians);
        List<Point> out = new ArrayList<>(pts.size());
        for (Point p : pts) {
            double dx = p.x() - c.x();
            double dy = p.y() - c.y();
            out.add(new Point(dx * cos - dy * sin + c.x(), dx * sin + dy * cos + c.y()));
        }
        return out;
    }

    private List<Point> scaleToSquare(List<Point> pts, double size) {
        double minX = pts.stream().mapToDouble(Point::x).min().orElse(0);
        double maxX = pts.stream().mapToDouble(Point::x).max().orElse(0);
        double minY = pts.stream().mapToDouble(Point::y).min().orElse(0);
        double maxY = pts.stream().mapToDouble(Point::y).max().orElse(0);

        double w = maxX - minX;
        double h = maxY - minY;
        if (w == 0) w = 1;
        if (h == 0) h = 1;

        List<Point> out = new ArrayList<>(pts.size());
        for (Point p : pts) {
            out.add(new Point((p.x() - minX) * (size / w), (p.y() - minY) * (size / h)));
        }
        return out;
    }

    private List<Point> translateToOrigin(List<Point> pts) {
        Point c = centroid(pts);
        List<Point> out = new ArrayList<>(pts.size());
        for (Point p : pts) out.add(new Point(p.x() - c.x(), p.y() - c.y()));
        return out;
    }

    // ---- Comparação (Golden Section Search no ângulo, conforme paper original) ----

    private double distanceAtBestAngle(List<Point> points, List<Point> template) {
        double thetaA = -Math.toRadians(45);
        double thetaB = Math.toRadians(45);
        double deltaTheta = Math.toRadians(2);
        double phi = 0.5 * (-1 + Math.sqrt(5)); // golden ratio

        double x1 = phi * thetaA + (1 - phi) * thetaB;
        double f1 = distanceAtAngle(points, template, x1);
        double x2 = (1 - phi) * thetaA + phi * thetaB;
        double f2 = distanceAtAngle(points, template, x2);

        while (Math.abs(thetaB - thetaA) > deltaTheta) {
            if (f1 < f2) {
                thetaB = x2;
                x2 = x1;
                f2 = f1;
                x1 = phi * thetaA + (1 - phi) * thetaB;
                f1 = distanceAtAngle(points, template, x1);
            } else {
                thetaA = x1;
                x1 = x2;
                f1 = f2;
                x2 = (1 - phi) * thetaA + phi * thetaB;
                f2 = distanceAtAngle(points, template, x2);
            }
        }
        return Math.min(f1, f2);
    }

    private double distanceAtAngle(List<Point> points, List<Point> template, double radians) {
        List<Point> rotated = rotateBy(points, radians);
        return pathDistance(rotated, template);
    }

    private double pathDistance(List<Point> a, List<Point> b) {
        double sum = 0;
        int n = Math.min(a.size(), b.size());
        for (int i = 0; i < n; i++) sum += distance(a.get(i), b.get(i));
        return sum / n;
    }

    // ---- Utilitários ----

    private double pathLength(List<Point> points) {
        double len = 0;
        for (int i = 1; i < points.size(); i++) len += distance(points.get(i - 1), points.get(i));
        return len;
    }

    private double distance(Point a, Point b) {
        return Math.hypot(a.x() - b.x(), a.y() - b.y());
    }

    private Point centroid(List<Point> pts) {
        double x = 0, y = 0;
        for (Point p : pts) { x += p.x(); y += p.y(); }
        return new Point(x / pts.size(), y / pts.size());
    }
}
