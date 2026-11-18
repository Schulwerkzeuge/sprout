package sprout;

import java.util.List;

/**
 * Geometrie für Berührung und Treffer, unabhängig von der Zeichentechnik. Intern.
 * Jede Figur beschreibt ihren Umriss als Kreis oder konvexes Vieleck in Weltkoordinaten;
 * eine Gruppe besteht aus den Umrissen ihrer Teile.
 */
final class Geometry {

    private Geometry() {
    }

    /** Eine affine Abbildung: x' = a x + c y + e, y' = b x + d y + f. */
    static final class Transform {
        final double a;
        final double b;
        final double c;
        final double d;
        final double e;
        final double f;

        Transform(double a, double b, double c, double d, double e, double f) {
            this.a = a;
            this.b = b;
            this.c = c;
            this.d = d;
            this.e = e;
            this.f = f;
        }

        static final Transform IDENTITY = new Transform(1, 0, 0, 1, 0, 0);

        /** Verschieben, dann drehen (Grad, Uhrzeigersinn bei y nach unten), dann skalieren. */
        static Transform of(double x, double y, double rotationDegrees, double scale) {
            double r = Math.toRadians(rotationDegrees);
            double cos = Math.cos(r) * scale;
            double sin = Math.sin(r) * scale;
            return new Transform(cos, sin, -sin, cos, x, y);
        }

        /** this nach other: erst other, dann this. */
        Transform then(Transform inner) {
            return new Transform(
                a * inner.a + c * inner.b,
                b * inner.a + d * inner.b,
                a * inner.c + c * inner.d,
                b * inner.c + d * inner.d,
                a * inner.e + c * inner.f + e,
                b * inner.e + d * inner.f + f);
        }

        double x(double px, double py) {
            return a * px + c * py + e;
        }

        double y(double px, double py) {
            return b * px + d * py + f;
        }

        /** Gleichmäßiger Maßstab dieser Abbildung. */
        double scale() {
            return Math.sqrt(Math.abs(a * d - b * c));
        }
    }

    /** Ein Teil eines Umrisses: Kreis oder konvexes Vieleck (zwei Punkte = Strecke). */
    static final class Part {
        final boolean circle;
        final double cx;
        final double cy;
        final double r;
        final double[] xs;
        final double[] ys;

        private Part(boolean circle, double cx, double cy, double r, double[] xs, double[] ys) {
            this.circle = circle;
            this.cx = cx;
            this.cy = cy;
            this.r = r;
            this.xs = xs;
            this.ys = ys;
        }

        static Part circle(Transform t, double radius) {
            return new Part(true, t.x(0, 0), t.y(0, 0), radius * t.scale(), null, null);
        }

        static Part polygon(Transform t, double[] localX, double[] localY) {
            double[] xs = new double[localX.length];
            double[] ys = new double[localY.length];
            for (int i = 0; i < xs.length; i++) {
                xs[i] = t.x(localX[i], localY[i]);
                ys[i] = t.y(localX[i], localY[i]);
            }
            return new Part(false, 0, 0, 0, xs, ys);
        }
    }

    static boolean touches(List<Part> a, List<Part> b) {
        for (Part p : a) {
            for (Part q : b) {
                if (touches(p, q)) {
                    return true;
                }
            }
        }
        return false;
    }

    static boolean contains(List<Part> parts, double x, double y) {
        for (Part p : parts) {
            if (p.circle ? sq(x - p.cx) + sq(y - p.cy) <= sq(p.r) : insidePolygon(p, x, y)) {
                return true;
            }
        }
        return false;
    }

    static boolean touches(Part p, Part q) {
        if (p.circle && q.circle) {
            return sq(p.cx - q.cx) + sq(p.cy - q.cy) <= sq(p.r + q.r);
        }
        if (p.circle) {
            return circlePolygon(p, q);
        }
        if (q.circle) {
            return circlePolygon(q, p);
        }
        return !separated(p, q) && !separated(q, p);
    }

    private static boolean circlePolygon(Part c, Part poly) {
        if (poly.xs.length > 2 && insidePolygon(poly, c.cx, c.cy)) {
            return true;
        }
        int n = poly.xs.length;
        for (int i = 0; i < n; i++) {
            int j = (i + 1) % n;
            if (distanceToSegment(c.cx, c.cy, poly.xs[i], poly.ys[i], poly.xs[j], poly.ys[j]) <= c.r) {
                return true;
            }
        }
        return false;
    }

    /** Trennachsensatz: Gibt es eine Kantennormale von p, auf der sich p und q nicht überlappen? */
    private static boolean separated(Part p, Part q) {
        int n = p.xs.length;
        for (int i = 0; i < n; i++) {
            int j = (i + 1) % n;
            double nx = p.ys[j] - p.ys[i];
            double ny = p.xs[i] - p.xs[j];
            if (nx == 0 && ny == 0) {
                continue;
            }
            double[] a = project(p, nx, ny);
            double[] b = project(q, nx, ny);
            if (a[1] < b[0] || b[1] < a[0]) {
                return true;
            }
            if (n == 2) {
                // Strecke: zusätzlich die Richtung der Strecke selbst prüfen
                double[] a2 = project(p, -ny, nx);
                double[] b2 = project(q, -ny, nx);
                if (a2[1] < b2[0] || b2[1] < a2[0]) {
                    return true;
                }
                break;
            }
        }
        return false;
    }

    private static double[] project(Part p, double nx, double ny) {
        double min = Double.POSITIVE_INFINITY;
        double max = Double.NEGATIVE_INFINITY;
        for (int i = 0; i < p.xs.length; i++) {
            double v = p.xs[i] * nx + p.ys[i] * ny;
            min = Math.min(min, v);
            max = Math.max(max, v);
        }
        return new double[] {min, max};
    }

    private static boolean insidePolygon(Part p, double x, double y) {
        int n = p.xs.length;
        if (n < 3) {
            return distanceToSegment(x, y, p.xs[0], p.ys[0], p.xs[1], p.ys[1]) <= 0.5;
        }
        boolean positive = false;
        boolean negative = false;
        for (int i = 0; i < n; i++) {
            int j = (i + 1) % n;
            double cross = (p.xs[j] - p.xs[i]) * (y - p.ys[i]) - (p.ys[j] - p.ys[i]) * (x - p.xs[i]);
            if (cross > 1e-9) {
                positive = true;
            } else if (cross < -1e-9) {
                negative = true;
            }
        }
        return !(positive && negative);
    }

    static double distanceToSegment(double px, double py, double x1, double y1, double x2, double y2) {
        double dx = x2 - x1;
        double dy = y2 - y1;
        double len2 = dx * dx + dy * dy;
        double t = len2 == 0 ? 0 : ((px - x1) * dx + (py - y1) * dy) / len2;
        t = Math.max(0, Math.min(1, t));
        return Math.sqrt(sq(px - (x1 + t * dx)) + sq(py - (y1 + t * dy)));
    }

    private static double sq(double v) {
        return v * v;
    }
}
