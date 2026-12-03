package sprout;

import java.util.List;

/**
 * Geometrie für Berührung und Treffer, unabhängig von der Zeichentechnik. Intern.
 * Jede Figur beschreibt ihren Umriss als Kreis oder konvexes Vieleck in Weltkoordinaten;
 * eine Gruppe besteht aus den Umrissen ihrer Teile.
 */
final class Geometry {

    /**
     * Rechenungenauigkeit, unterhalb der ein Kreuzprodukt als 0 gilt: Liegt ein Punkt genau auf einer Kante,
     * soll er als innen zählen, auch wenn Rundungsfehler ein winziges Vorzeichen erzeugen.
     */
    private static final double ROUNDING_TOLERANCE = 1e-9;
    /** Eine Strecke hat keine Fläche; ein Klick zählt als Treffer, wenn er höchstens so weit daneben liegt. */
    private static final double LINE_HIT_DISTANCE = 0.5;

    private Geometry() {
    }

    /**
     * Eine affine Abbildung: x' = a x + c y + e, y' = b x + d y + f. Die Buchstaben sind dieselben wie in
     * {@code java.awt.geom.AffineTransform} und in SVG; a bis d drehen und skalieren, e und f verschieben.
     */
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

        /**
         * Die Abbildung einer Figur: einen Punkt in ihrem eigenen Koordinatensystem erst skalieren, dann um den
         * Ursprung drehen (Grad, Uhrzeigersinn bei y nach unten), dann nach (x|y) verschieben.
         */
        static Transform of(double x, double y, double rotationDegrees, double scale) {
            double radians = Math.toRadians(rotationDegrees);
            double cos = Math.cos(radians) * scale;
            double sin = Math.sin(radians) * scale;
            return new Transform(cos, sin, -sin, cos, x, y);
        }

        /**
         * Die Hintereinanderausführung: erst inner, dann this. So wird aus der Abbildung einer Figur in einer
         * Gruppe und der Abbildung der Gruppe die Abbildung in die Welt.
         */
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

        /** Gleichmäßiger Maßstab dieser Abbildung (die Wurzel der Determinante, weil sie Flächen misst). */
        double scale() {
            return Math.sqrt(Math.abs(a * d - b * c));
        }
    }

    /**
     * Ein Teil eines Umrisses in Weltkoordinaten: Kreis (Mittelpunkt cx|cy, Radius r) oder konvexes Vieleck
     * (Ecken xs|ys der Reihe nach; zwei Ecken bilden eine Strecke).
     */
    static final class Part {
        final boolean circle;
        final double cx;
        final double cy;
        final double r;
        final double[] xs;
        final double[] ys;
        /**
         * Das kleinste achsenparallele Rechteck um den Teil. Liegen zwei solche Rechtecke getrennt, berühren
         * sich die Teile sicher nicht; das ist der häufigste Fall und spart die genaue Rechnung.
         */
        final double minX;
        final double minY;
        final double maxX;
        final double maxY;

        private Part(boolean circle, double cx, double cy, double r, double[] xs, double[] ys) {
            this.circle = circle;
            this.cx = cx;
            this.cy = cy;
            this.r = r;
            this.xs = xs;
            this.ys = ys;
            if (circle) {
                minX = cx - r;
                minY = cy - r;
                maxX = cx + r;
                maxY = cy + r;
            } else {
                double left = xs[0];
                double top = ys[0];
                double right = xs[0];
                double bottom = ys[0];
                for (int i = 1; i < xs.length; i++) {
                    left = Math.min(left, xs[i]);
                    top = Math.min(top, ys[i]);
                    right = Math.max(right, xs[i]);
                    bottom = Math.max(bottom, ys[i]);
                }
                minX = left;
                minY = top;
                maxX = right;
                maxY = bottom;
            }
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

    /** Zwei Umrisse berühren sich, wenn sich irgendein Teil des einen mit irgendeinem Teil des anderen berührt. */
    static boolean touches(List<Part> first, List<Part> second) {
        for (Part p : first) {
            for (Part q : second) {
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

    /** Zwei Kreise vergleichen die Mittelpunktsabstände, sonst entscheiden die Kanten (siehe separated). */
    static boolean touches(Part p, Part q) {
        if (p.maxX < q.minX || q.maxX < p.minX || p.maxY < q.minY || q.maxY < p.minY) {
            return false; // die umgebenden Rechtecke liegen getrennt
        }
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

    /** Kreis und Vieleck berühren sich, wenn der Mittelpunkt innen liegt oder eine Kante nah genug ist. */
    private static boolean circlePolygon(Part circle, Part polygon) {
        if (polygon.xs.length > 2 && insidePolygon(polygon, circle.cx, circle.cy)) {
            return true;
        }
        int corners = polygon.xs.length;
        for (int i = 0; i < corners; i++) {
            int next = (i + 1) % corners;
            double distance = distanceToSegment(circle.cx, circle.cy, polygon.xs[i], polygon.ys[i], polygon.xs[next], polygon.ys[next]);
            if (distance <= circle.r) {
                return true;
            }
        }
        return false;
    }

    /**
     * Trennachsensatz: Zwei konvexe Vielecke berühren sich nicht, wenn es eine Richtung gibt, in der ihre
     * „Schatten“ (Projektionen) nicht überlappen. Es genügt, die Senkrechten auf die Kanten zu prüfen. Diese
     * Methode prüft die Kanten von p; touches ruft sie auch umgekehrt auf.
     */
    private static boolean separated(Part p, Part q) {
        int corners = p.xs.length;
        for (int i = 0; i < corners; i++) {
            int next = (i + 1) % corners;
            double normalX = p.ys[next] - p.ys[i];
            double normalY = p.xs[i] - p.xs[next];
            if (normalX == 0 && normalY == 0) {
                continue; // zwei gleiche Ecken: keine Kante
            }
            if (shadowsApart(p, q, normalX, normalY)) {
                return true;
            }
            if (corners == 2) {
                // eine Strecke hat nur eine Kante: zusätzlich in Richtung der Strecke selbst prüfen
                return shadowsApart(p, q, -normalY, normalX);
            }
        }
        return false;
    }

    /** Ob die Projektionen von p und q auf die Richtung (dirX|dirY) einen Abstand haben. */
    private static boolean shadowsApart(Part p, Part q, double dirX, double dirY) {
        double[] shadowP = project(p, dirX, dirY);
        double[] shadowQ = project(q, dirX, dirY);
        return shadowP[1] < shadowQ[0] || shadowQ[1] < shadowP[0];
    }

    /** Kleinster und größter Wert der Ecken in Richtung (nx|ny), also der „Schatten“ des Vielecks. */
    private static double[] project(Part p, double nx, double ny) {
        double min = Double.POSITIVE_INFINITY;
        double max = Double.NEGATIVE_INFINITY;
        for (int i = 0; i < p.xs.length; i++) {
            double value = p.xs[i] * nx + p.ys[i] * ny;
            min = Math.min(min, value);
            max = Math.max(max, value);
        }
        return new double[] {min, max};
    }

    /**
     * Liegt der Punkt in einem konvexen Vieleck? Läuft man die Kanten der Reihe nach ab, liegt ein Punkt im
     * Inneren immer auf derselben Seite, je nach Umlaufrichtung immer links oder immer rechts. Auf welcher Seite,
     * verrät das Vorzeichen des Kreuzprodukts aus Kante und Richtung zum Punkt. Kommen beide Vorzeichen vor,
     * liegt der Punkt außen.
     */
    private static boolean insidePolygon(Part p, double x, double y) {
        int corners = p.xs.length;
        if (corners < 3) {
            return distanceToSegment(x, y, p.xs[0], p.ys[0], p.xs[1], p.ys[1]) <= LINE_HIT_DISTANCE;
        }
        boolean leftOfSomeEdge = false;
        boolean rightOfSomeEdge = false;
        for (int i = 0; i < corners; i++) {
            int next = (i + 1) % corners;
            double cross = (p.xs[next] - p.xs[i]) * (y - p.ys[i]) - (p.ys[next] - p.ys[i]) * (x - p.xs[i]);
            if (cross > ROUNDING_TOLERANCE) {
                leftOfSomeEdge = true;
            } else if (cross < -ROUNDING_TOLERANCE) {
                rightOfSomeEdge = true;
            }
        }
        return !(leftOfSomeEdge && rightOfSomeEdge);
    }

    /**
     * Abstand des Punkts (px|py) von der Strecke zwischen (x1|y1) und (x2|y2). t gibt an, wo auf der Strecke der
     * nächste Punkt liegt (0 am Anfang, 1 am Ende); liegt er außerhalb, zählt der nähere Endpunkt.
     */
    static double distanceToSegment(double px, double py, double x1, double y1, double x2, double y2) {
        double dx = x2 - x1;
        double dy = y2 - y1;
        double lengthSquared = dx * dx + dy * dy;
        double t = lengthSquared == 0 ? 0 : ((px - x1) * dx + (py - y1) * dy) / lengthSquared;
        t = Math.max(0, Math.min(1, t));
        return Math.sqrt(sq(px - (x1 + t * dx)) + sq(py - (y1 + t * dy)));
    }

    private static double sq(double value) {
        return value * value;
    }
}
