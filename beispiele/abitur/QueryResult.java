/**
 * Nachbau der dokumentierten Schnittstelle der Abiturklasse QueryResult (NRW) zum Ausprobieren.
 * Im Unterricht bitte die Originalklassen des Ministeriums verwenden.
 */
public class QueryResult {

    private String[][] data;
    private String[] columnNames;
    private String[] columnTypes;

    QueryResult(String[][] pData, String[] pColumnNames, String[] pColumnTypes) {
        data = pData;
        columnNames = pColumnNames;
        columnTypes = pColumnTypes;
    }

    public String[][] getData() {
        return data;
    }

    public String[] getColumnNames() {
        return columnNames;
    }

    public String[] getColumnTypes() {
        return columnTypes;
    }

    public int getRowCount() {
        return data == null ? 0 : data.length;
    }

    public int getColumnCount() {
        return data == null || data.length == 0 || data[0] == null ? 0 : data[0].length;
    }
}
