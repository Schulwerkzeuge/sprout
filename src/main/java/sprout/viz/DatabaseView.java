package sprout.viz;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;

/**
 * Zeigt das aktuelle Abfrageergebnis eines DatabaseConnector (Abiturklasse) als Tabelle und darunter die
 * Fehlermeldung, falls es eine gibt. Die Ansicht liest nur Attribute und ruft keine Methoden auf; der
 * SQL-Befehl selbst wird vom DatabaseConnector nicht gespeichert und ist deshalb nicht zu sehen.
 *
 * <p>Statt eines DatabaseConnector kann auch ein QueryResult übergeben werden. In der zweiten Darstellung
 * (Klick oder {@code showDetails(true)}) stehen die Indizes an Zeilen und Spalten, so wie sie in
 * {@code getData()[zeile][spalte]} verwendet werden.</p>
 */
public class DatabaseView extends StructureView {

    /** Mehr Zeilen zeigt die Tabelle nicht; darunter steht, wie viele fehlen. */
    static final int MAX_ROWS = 14;
    private static final double ROW_H = 26;

    // Aufbau von oben nach unten (y relativ zur Mitte der Ansicht)
    private static final double TITLE_Y = -130;
    private static final double TITLE_TO_CONTENT = 30;
    private static final double NO_RESULT_HINT_OFFSET = 10;
    private static final double NO_RESULT_HEIGHT = 40;
    private static final double HEADER_HEIGHT = 28;
    private static final double HEADER_HEIGHT_WITH_TYPES = 40;
    private static final double NAME_Y_WITH_TYPES = 13;
    private static final double TYPE_Y = 29;
    private static final double COLUMN_INDEX_ABOVE = 10;
    private static final double MORE_ROWS_OFFSET = 14;
    private static final double MORE_ROWS_HEIGHT = 24;
    private static final double EMPTY_HINT_OFFSET = 16;
    private static final double EXAMPLE_OFFSET = 18;
    private static final double FOOTNOTE_HEIGHT = 30;
    private static final double TABLE_BOTTOM_GAP = 8;

    // Spalten
    private static final double INDEX_COLUMN_WIDTH = 34;
    private static final double MIN_COLUMN_WIDTH = 48;
    private static final double MAX_COLUMN_WIDTH = 170;
    private static final double CELL_PADDING = 18;
    private static final int MIN_CELL_CHARS = 2;
    private static final int MAX_CELL_CHARS = 22;
    private static final int TYPE_LENGTH_BONUS = 2;
    private static final double TYPE_SIZE = 10;
    private static final double INDEX_SIZE = 11;
    private static final String STRIPE_FILL = "#f5f9fd";
    private static final String GRID_COLOR = "#cfd8dc";

    // Fehlermeldung
    private static final int MAX_MESSAGE_LENGTH = 110;
    private static final double MIN_MESSAGE_WIDTH = 260;
    private static final double MAX_MESSAGE_WIDTH = 1000;
    private static final double MESSAGE_PADDING = 30;
    private static final double MESSAGE_HEIGHT = 30;
    private static final double MESSAGE_GAP = 7;
    private static final String ERROR_FILL = "#ffebee";
    private static final String ERROR_BORDER = "#c62828";
    private static final String ERROR_TEXT = "#b71c1c";

    /** Der Konstruktor zeigt die Datenbankverbindung bzw. das Ergebnis in der Mitte der aktiven Welt. */
    public DatabaseView(Object connectorOrResult) {
        this(connectorOrResult, cx(), cy());
    }

    /** Der Konstruktor zeigt die Datenbankverbindung bzw. das Ergebnis mit Mittelpunkt (x|y). */
    public DatabaseView(Object connectorOrResult, double x, double y) {
        super(connectorOrResult, x, y);
        done();
    }

    /**
     * Der Konstruktor zeigt die Datenbankverbindung, die im Attribut attributName des Objekts steht, z. B.
     * {@code new DatabaseView(bibliothek, "db")}. Das Attribut darf privat sein und wird laufend neu gelesen.
     */
    public DatabaseView(Object objekt, String attributName) {
        this(objekt, attributName, cx(), cy());
    }

    /** Wie oben, mit Mittelpunkt (x|y). */
    public DatabaseView(Object objekt, String attributName, double x, double y) {
        super(objekt, attributName, x, y);
        done();
    }

    /** Was gelesen wurde: Tabelle (oder null), Fehlermeldung (oder null), Namen der Quelle. */
    static final class Snapshot {
        String[][] data;
        /** Das Feld, aus dem data gelesen wurde; ist es ein anderes, gab es eine neue Abfrage. */
        Object table;
        String[] names;
        String[] types;
        String message;
        String source;
        boolean isResultOnly;
        String problem;

        /** Ändert sich genau dann, wenn die Ansicht neu gezeichnet werden muss. */
        String signature() {
            StringBuilder text = new StringBuilder(String.valueOf(message)).append('|').append(problem).append('|');
            if (names != null) {
                text.append(String.join(",", names));
            }
            if (data != null) {
                text.append('#').append(System.identityHashCode(table)).append(':').append(data.length);
                for (int row = 0; row < Math.min(data.length, MAX_ROWS); row++) {
                    String cells = data[row] == null ? "null" : String.join(CELL_SEPARATOR, nullsAsText(data[row]));
                    text.append('[').append(cells).append(']');
                }
            }
            return text.toString();
        }
    }

    /** Trennt in der Signatur die Zellen einer Zeile; ein Zeichen, das in Daten praktisch nie vorkommt. */
    private static final String CELL_SEPARATOR = "\u0001";

    private static String[] nullsAsText(String[] row) {
        String[] texts = new String[row.length];
        for (int i = 0; i < row.length; i++) {
            texts[i] = String.valueOf(row[i]);
        }
        return texts;
    }

    /** Liest ein QueryResult (Feld String[][] und Namen) oder einen DatabaseConnector (Verweis darauf und Meldung). */
    static Snapshot read(Object target) {
        Snapshot snapshot = new Snapshot();
        snapshot.source = target.getClass().getSimpleName();
        if (readResult(target, snapshot)) {
            snapshot.isResultOnly = true;
            return snapshot;
        }
        boolean hasResultAttribute = false;
        for (Field field : StructureReader.fields(target.getClass())) {
            Object value = StructureReader.get(field, target);
            if (field.getType() == String.class) {
                boolean namedLikeMessage = StructureReader.nameHint(field.getName(), "message", "meldung", "fehler", "error");
                if (snapshot.message == null || namedLikeMessage) {
                    snapshot.message = (String) value;
                }
            } else if (looksLikeResult(field.getType())) {
                hasResultAttribute = true;
                if (value != null) {
                    readResult(value, snapshot);
                }
            }
        }
        if (!hasResultAttribute) {
            snapshot.problem = "In " + snapshot.source + " wurde weder ein Abfrageergebnis (QueryResult) noch eine Tabelle gefunden.";
        }
        return snapshot;
    }

    /** Ein Ergebnistyp hat ein zweidimensionales Feld und mindestens ein Feld mit Namen. */
    static boolean looksLikeResult(Class<?> type) {
        if (type.isPrimitive() || type.isArray() || type.getName().startsWith("java.")) {
            return false;
        }
        boolean hasTable = false;
        boolean hasNames = false;
        for (Field field : StructureReader.fields(type)) {
            Class<?> fieldType = field.getType();
            if (isTable(fieldType) && !fieldType.getComponentType().getComponentType().isPrimitive()) {
                hasTable = true;
            } else if (fieldType == String[].class) {
                hasNames = true;
            }
        }
        return hasTable && hasNames;
    }

    private static boolean isTable(Class<?> type) {
        return type.isArray() && type.getComponentType().isArray();
    }

    /** Übernimmt Tabelle, Spaltennamen und -typen aus einem Ergebnisobjekt; false, wenn es keines ist. */
    private static boolean readResult(Object result, Snapshot snapshot) {
        if (!looksLikeResult(result.getClass())) {
            return false;
        }
        // Zeichenkettenfelder, deren Name nichts verrät: das erste gilt als Namen, das zweite als Typen
        List<String[]> unnamedArrays = new ArrayList<>();
        for (Field field : StructureReader.fields(result.getClass())) {
            Object value = StructureReader.get(field, result);
            if (isTable(field.getType())) {
                snapshot.table = value;
                snapshot.data = toStrings(value);
            } else if (field.getType() == String[].class) {
                boolean namedLikeNames = StructureReader.nameHint(field.getName(), "name", "spalte", "column", "titel", "header", "kopf")
                    && !StructureReader.nameHint(field.getName(), "type", "typ");
                if (namedLikeNames) {
                    snapshot.names = (String[]) value;
                } else {
                    unnamedArrays.add((String[]) value);
                }
            }
        }
        for (String[] array : unnamedArrays) {
            if (snapshot.names == null) {
                snapshot.names = array;
            } else if (snapshot.types == null) {
                snapshot.types = array;
            }
        }
        return true;
    }

    /** Macht aus einem beliebigen zweidimensionalen Objektfeld eines aus Zeichenketten. */
    private static String[][] toStrings(Object table) {
        if (table == null) {
            return null;
        }
        if (table instanceof String[][] strings) {
            return strings;
        }
        Object[] rows = (Object[]) table;
        String[][] texts = new String[rows.length][];
        for (int i = 0; i < rows.length; i++) {
            Object[] row = (Object[]) rows[i];
            if (row != null) {
                texts[i] = new String[row.length];
                for (int j = 0; j < row.length; j++) {
                    texts[i][j] = row[j] == null ? null : String.valueOf(row[j]);
                }
            }
        }
        return texts;
    }

    @Override
    String signature(Object target) {
        return read(target).signature();
    }

    @Override
    void build(Object target, boolean showIndices) {
        Snapshot snapshot = read(target);
        if (snapshot.problem != null) {
            problem(snapshot.problem);
            return;
        }
        int rowCount = snapshot.data == null ? 0 : snapshot.data.length;
        int columnCount = columnCount(snapshot, rowCount);
        text(0, TITLE_Y, title(snapshot, rowCount, columnCount), TITLE_SIZE, TITLE_COLOR);
        double y = TITLE_Y + TITLE_TO_CONTENT;
        if (snapshot.data == null && !snapshot.isResultOnly) {
            String hint = snapshot.message == null
                ? "getCurrentQueryResult() liefert null: noch kein Befehl oder einer ohne Ergebnis (z. B. INSERT)."
                : "getCurrentQueryResult() liefert null.";
            text(0, y + NO_RESULT_HINT_OFFSET, hint, LABEL_SIZE, MUTED);
            y += NO_RESULT_HEIGHT;
        } else if (columnCount > 0) {
            y = drawTable(snapshot, rowCount, columnCount, y, showIndices);
        }
        if (snapshot.message != null) {
            drawErrorMessage(snapshot.message, y);
        }
    }

    private static int columnCount(Snapshot snapshot, int rowCount) {
        if (snapshot.names != null) {
            return snapshot.names.length;
        }
        return rowCount > 0 && snapshot.data[0] != null ? snapshot.data[0].length : 0;
    }

    private static String title(Snapshot snapshot, int rowCount, int columnCount) {
        if (snapshot.data == null) {
            return snapshot.source + " · kein Abfrageergebnis";
        }
        return snapshot.source + " · " + rowCount + (rowCount == 1 ? " Zeile" : " Zeilen")
            + " · " + columnCount + (columnCount == 1 ? " Spalte" : " Spalten");
    }

    /** Die Fehlermeldung des DatabaseConnector in einem roten Kasten unter der Tabelle. */
    private void drawErrorMessage(String message, double y) {
        String shortened = message.length() > MAX_MESSAGE_LENGTH
            ? message.substring(0, MAX_MESSAGE_LENGTH - 1) + "…"
            : message;
        String line = "getErrorMessage(): " + shortened;
        double width = Math.max(MIN_MESSAGE_WIDTH,
            Math.min(MAX_MESSAGE_WIDTH, line.length() * CHAR_WIDTH + MESSAGE_PADDING));
        double centerY = y + MESSAGE_HEIGHT / 2 + MESSAGE_GAP;
        sprout.Rectangle frame = box(0, centerY, width, MESSAGE_HEIGHT, ERROR_FILL);
        frame.setBorderColor(ERROR_BORDER);
        text(0, centerY, line, LABEL_SIZE, ERROR_TEXT);
    }

    /** Zeichnet Kopf, Zeilen und Hinweise der Tabelle ab der Höhe y; liefert die Höhe darunter. */
    private double drawTable(Snapshot snapshot, int rowCount, int columnCount, double y, boolean showIndices) {
        int shownRows = Math.min(rowCount, MAX_ROWS);
        double[] columnWidths = columnWidths(snapshot, columnCount, shownRows);
        double indexColumnWidth = showIndices ? INDEX_COLUMN_WIDTH : 0;
        double totalWidth = indexColumnWidth;
        for (double width : columnWidths) {
            totalWidth += width;
        }
        double left = -totalWidth / 2;
        double firstColumnLeft = left + indexColumnWidth;

        y = drawHeader(snapshot, columnWidths, firstColumnLeft, y, showIndices);
        for (int row = 0; row < shownRows; row++) {
            drawRow(snapshot.data[row], row, columnWidths, firstColumnLeft, y);
            if (showIndices) {
                text(left + indexColumnWidth / 2, y + ROW_H / 2, "[" + row + "]", INDEX_SIZE, POINTER);
            }
            y += ROW_H;
        }
        if (rowCount > shownRows) {
            text(0, y + MORE_ROWS_OFFSET, "… und " + (rowCount - shownRows) + " weitere Zeilen", NOTE_SIZE, MUTED);
            y += MORE_ROWS_HEIGHT;
        }
        if (rowCount == 0) {
            text(0, y + EMPTY_HINT_OFFSET, "Das Ergebnis ist leer (getRowCount() liefert 0).", LABEL_SIZE, MUTED);
            y += FOOTNOTE_HEIGHT;
        } else if (showIndices) {
            text(0, y + EXAMPLE_OFFSET, accessExample(snapshot, shownRows, columnCount), LABEL_SIZE, POINTER);
            y += FOOTNOTE_HEIGHT;
        }
        return y + TABLE_BOTTOM_GAP;
    }

    /** Jede Spalte ist so breit wie ihr längster sichtbarer Eintrag, innerhalb fester Grenzen. */
    private static double[] columnWidths(Snapshot snapshot, int columnCount, int shownRows) {
        double[] widths = new double[columnCount];
        for (int column = 0; column < columnCount; column++) {
            int longest = hasEntry(snapshot.names, column) ? shorten(snapshot.names[column]).length() : MIN_CELL_CHARS;
            if (hasEntry(snapshot.types, column)) {
                // der Typ steht in kleinerer Schrift, zählt also etwas weniger
                longest = Math.max(longest, shorten(snapshot.types[column]).length() - TYPE_LENGTH_BONUS);
            }
            for (int row = 0; row < shownRows; row++) {
                if (hasEntry(snapshot.data[row], column)) {
                    longest = Math.max(longest, shorten(snapshot.data[row][column]).length());
                }
            }
            widths[column] = Math.max(MIN_COLUMN_WIDTH, Math.min(MAX_COLUMN_WIDTH, longest * CHAR_WIDTH + CELL_PADDING));
        }
        return widths;
    }

    private static boolean hasEntry(String[] array, int index) {
        return array != null && index < array.length;
    }

    /** Die Kopfzeile mit Spaltennamen, darunter klein die Typen, darüber auf Wunsch die Indizes. */
    private double drawHeader(Snapshot snapshot, double[] columnWidths, double firstColumnLeft, double y, boolean showIndices) {
        boolean hasTypes = snapshot.types != null;
        double headerHeight = hasTypes ? HEADER_HEIGHT_WITH_TYPES : HEADER_HEIGHT;
        double left = firstColumnLeft;
        for (int column = 0; column < columnWidths.length; column++) {
            double width = columnWidths[column];
            double centerX = left + width / 2;
            box(centerX, y + headerHeight / 2, width, headerHeight, HEADER);
            String name = hasEntry(snapshot.names, column) ? shorten(snapshot.names[column]) : "Spalte " + column;
            text(centerX, y + (hasTypes ? NAME_Y_WITH_TYPES : headerHeight / 2), name, LABEL_SIZE, LABEL_COLOR);
            if (hasEntry(snapshot.types, column)) {
                text(centerX, y + TYPE_Y, shorten(snapshot.types[column]), TYPE_SIZE, MUTED);
            }
            if (showIndices) {
                text(centerX, y - COLUMN_INDEX_ABOVE, "[" + column + "]", INDEX_SIZE, POINTER);
            }
            left += width;
        }
        return y + headerHeight;
    }

    private void drawRow(String[] values, int row, double[] columnWidths, double firstColumnLeft, double y) {
        String fill = row % 2 == 0 ? "white" : STRIPE_FILL;
        double left = firstColumnLeft;
        for (int column = 0; column < columnWidths.length; column++) {
            double width = columnWidths[column];
            String value = hasEntry(values, column) ? values[column] : null;
            box(left + width / 2, y + ROW_H / 2, width, ROW_H, fill).setBorderColor(GRID_COLOR);
            text(left + width / 2, y + ROW_H / 2, shorten(value), LABEL_SIZE, value == null ? MUTED : TITLE_COLOR);
            left += width;
        }
    }

    /** Ein Beispiel, wie man mit getData()[zeile][spalte] auf eine Zelle zugreift. */
    private static String accessExample(Snapshot snapshot, int shownRows, int columnCount) {
        int row = Math.min(1, shownRows - 1);
        int column = Math.min(2, columnCount - 1);
        String value = hasEntry(snapshot.data[row], column) ? snapshot.data[row][column] : null;
        return "getData()[zeile][spalte], z. B. getData()[" + row + "][" + column + "] liefert "
            + (value == null ? "null" : "\"" + shorten(value) + "\"");
    }

    /** Kürzt lange Zelleninhalte mit „…“; null wird als Text "null" gezeigt. */
    private static String shorten(String value) {
        if (value == null) {
            return "null";
        }
        return value.length() > MAX_CELL_CHARS ? value.substring(0, MAX_CELL_CHARS - 1) + "…" : value;
    }
}
