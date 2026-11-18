package sprout;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import sprout.Geometry.Part;
import sprout.spi.Painter;

/** Was der Inspektor über eine Figur anzeigt und wie er die Umrisse zeichnet. Intern. */
final class Inspector {

    private static final int OUTLINE = 0xcc1565c0;
    private static final int SELECTED = 0xffd81b60;

    private Inspector() {
    }

    static String number(double v) {
        if (v == Math.rint(v) && Math.abs(v) < 1e9) {
            return String.valueOf((long) v);
        }
        return String.format(Locale.ROOT, "%.2f", v);
    }

    static List<String> describe(Shape s, World w) {
        List<String> lines = new ArrayList<>();
        if (s == null || s.getWorldRaw() != w) {
            return lines;
        }
        Class<?> c = s.getClass();
        Class<?> lib = c;
        while (!isLibrary(lib)) {
            lib = lib.getSuperclass();
        }
        lines.add(c == lib ? c.getSimpleName() : c.getSimpleName() + "  (erbt von " + lib.getSimpleName() + ")");
        lines.add("x = " + number(s.xRaw()) + "   y = " + number(s.yRaw())
            + (s.parent() != null ? "   (relativ zur Gruppe)" : ""));
        lines.add("Drehung = " + number(s.getRotation()) + "°   Farbe = " + s.colorText()
            + (s.isVisibleRaw() ? "" : "   unsichtbar"));
        s.describeSize(lines);
        // eigene Attribute der Klassen der Lernenden
        for (Class<?> k = c; k != lib; k = k.getSuperclass()) {
            for (Field f : k.getDeclaredFields()) {
                if (Modifier.isStatic(f.getModifiers()) || f.isSynthetic()) {
                    continue;
                }
                lines.add(f.getName() + " = " + value(f, s));
            }
        }
        return lines;
    }

    /** Eine Klasse gehört zur Bibliothek, wenn sie aus derselben Quelle (JAR bzw. Ordner) stammt wie Shape. */
    private static boolean isLibrary(Class<?> c) {
        if (c == Shape.class) {
            return true;
        }
        try {
            java.security.CodeSource mine = Shape.class.getProtectionDomain().getCodeSource();
            java.security.CodeSource theirs = c.getProtectionDomain().getCodeSource();
            if (mine == null || theirs == null) {
                return c.getPackageName().startsWith("sprout");
            }
            return mine.getLocation().equals(theirs.getLocation());
        } catch (SecurityException e) {
            return c.getPackageName().startsWith("sprout");
        }
    }

    private static String value(Field f, Object o) {
        try {
            f.setAccessible(true);
            Object v = f.get(o);
            if (v instanceof Double d) {
                return number(d);
            }
            if (v instanceof Float fl) {
                return number(fl);
            }
            if (v instanceof String str) {
                return "\"" + str + "\"";
            }
            if (v instanceof Shape sh) {
                return sh.getClass().getSimpleName() + " bei (" + number(sh.xRaw()) + "|" + number(sh.yRaw()) + ")";
            }
            String text = String.valueOf(v);
            return text.length() > 40 ? text.substring(0, 40) + " …" : text;
        } catch (ReflectiveOperationException | RuntimeException e) {
            return "(nicht lesbar)";
        }
    }

    static void paintOutlines(World w, Painter p, Shape selected) {
        for (Shape s : w.allShapes()) {
            if (s instanceof Group || !s.present()) {
                continue;
            }
            boolean sel = selected != null && (s == selected || isPartOf(s, selected));
            int color = sel ? SELECTED : OUTLINE;
            for (Part part : s.outline()) {
                if (part.circle) {
                    p.push();
                    p.transform(part.cx, part.cy, 0, 1);
                    p.strokeEllipse(part.r, part.r, sel ? 2.5 : 1.2, color);
                    p.pop();
                } else {
                    p.strokePolygon(part.xs, part.ys, sel ? 2.5 : 1.2, color);
                }
            }
            Geometry.Transform t = s.toWorld();
            p.push();
            p.transform(t.x(0, 0), t.y(0, 0), 0, 1);
            p.fillEllipse(2.5, 2.5, color);
            p.pop();
        }
    }

    private static boolean isPartOf(Shape s, Shape group) {
        for (Group g = s.parent(); g != null; g = g.parent()) {
            if (g == group) {
                return true;
            }
        }
        return false;
    }
}
