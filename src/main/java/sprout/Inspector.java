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
    private static final double OUTLINE_WIDTH = 1.2;
    private static final double SELECTED_OUTLINE_WIDTH = 2.5;
    /** Der Mittelpunkt jeder Figur wird als kleiner Punkt markiert. */
    private static final double CENTER_DOT_RADIUS = 2.5;

    /** Längere Werte (z. B. Listen) werden im Inspektor abgeschnitten. */
    private static final int MAX_VALUE_LENGTH = 40;

    private Inspector() {
    }

    /** Eine Zahl für den Inspektor: ganze Zahlen ohne Komma (120 statt 120.0), sonst mit zwei Nachkommastellen. */
    static String number(double value) {
        boolean wholeAndNotHuge = value == Math.rint(value) && Math.abs(value) < 1e9;
        if (wholeAndNotHuge) {
            return String.valueOf((long) value);
        }
        return String.format(Locale.ROOT, "%.2f", value);
    }

    static List<String> describe(Shape shape, World world) {
        List<String> lines = new ArrayList<>();
        if (shape == null || shape.getWorldRaw() != world) {
            return lines;
        }
        Class<?> type = shape.getClass();
        Class<?> libraryType = type;
        while (!isLibrary(libraryType)) {
            libraryType = libraryType.getSuperclass();
        }
        lines.add(type == libraryType ? type.getSimpleName()
            : type.getSimpleName() + "  (erbt von " + libraryType.getSimpleName() + ")");
        lines.add("x = " + number(shape.xRaw()) + "   y = " + number(shape.yRaw())
            + (shape.parent() != null ? "   (relativ zur Gruppe)" : ""));
        lines.add("Drehung = " + number(shape.getRotation()) + "°   Farbe = " + shape.colorText()
            + (shape.isVisibleRaw() ? "" : "   unsichtbar"));
        shape.describeSize(lines);
        // eigene Attribute der Klassen der Lernenden
        for (Class<?> ownType = type; ownType != libraryType; ownType = ownType.getSuperclass()) {
            for (Field field : ownType.getDeclaredFields()) {
                if (Modifier.isStatic(field.getModifiers()) || field.isSynthetic()) {
                    continue;
                }
                lines.add(field.getName() + " = " + readable(field, shape));
            }
        }
        return lines;
    }

    /** Eine Klasse gehört zur Bibliothek, wenn sie aus derselben Quelle (JAR bzw. Ordner) stammt wie Shape. */
    private static boolean isLibrary(Class<?> type) {
        if (type == Shape.class) {
            return true;
        }
        try {
            java.security.CodeSource mine = Shape.class.getProtectionDomain().getCodeSource();
            java.security.CodeSource theirs = type.getProtectionDomain().getCodeSource();
            if (mine == null || theirs == null) {
                return type.getPackageName().startsWith("sprout");
            }
            return mine.getLocation().equals(theirs.getLocation());
        } catch (SecurityException e) {
            return type.getPackageName().startsWith("sprout");
        }
    }

    /** Der Wert eines Attributs so, wie er im Inspektor steht: Zahlen kurz, Texte in Anführungszeichen. */
    private static String readable(Field field, Object owner) {
        try {
            field.setAccessible(true);
            Object content = field.get(owner);
            if (content instanceof Double decimal) {
                return number(decimal);
            }
            if (content instanceof Float decimal) {
                return number(decimal);
            }
            if (content instanceof String text) {
                return "\"" + text + "\"";
            }
            if (content instanceof Shape other) {
                return other.getClass().getSimpleName() + " bei (" + number(other.xRaw()) + "|" + number(other.yRaw()) + ")";
            }
            String text = String.valueOf(content);
            return text.length() > MAX_VALUE_LENGTH ? text.substring(0, MAX_VALUE_LENGTH) + " …" : text;
        } catch (ReflectiveOperationException | RuntimeException | StackOverflowError e) {
            return "(nicht lesbar)";
        }
    }

    static void paintOutlines(World world, Painter painter, Shape selected) {
        for (Shape shape : world.allShapes()) {
            if (shape instanceof Group || !shape.present()) {
                continue;
            }
            boolean isSelected = selected != null && (shape == selected || isPartOf(shape, selected));
            int color = isSelected ? SELECTED : OUTLINE;
            double lineWidth = isSelected ? SELECTED_OUTLINE_WIDTH : OUTLINE_WIDTH;
            for (Part part : shape.outline()) {
                if (part.circle) {
                    painter.push();
                    painter.transform(part.cx, part.cy, 0, 1);
                    painter.strokeEllipse(part.r, part.r, lineWidth, color);
                    painter.pop();
                } else {
                    painter.strokePolygon(part.xs, part.ys, lineWidth, color);
                }
            }
            Geometry.Transform transform = shape.toWorld();
            painter.push();
            painter.transform(transform.x(0, 0), transform.y(0, 0), 0, 1);
            painter.fillEllipse(CENTER_DOT_RADIUS, CENTER_DOT_RADIUS, color);
            painter.pop();
        }
    }

    private static boolean isPartOf(Shape shape, Shape group) {
        for (Group outer = shape.parent(); outer != null; outer = outer.parent()) {
            if (outer == group) {
                return true;
            }
        }
        return false;
    }
}
