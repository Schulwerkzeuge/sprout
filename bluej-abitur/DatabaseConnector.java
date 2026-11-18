import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.Statement;
import java.util.ArrayList;

/**
 * Nachbau der dokumentierten Schnittstelle der Abiturklasse DatabaseConnector (NRW, Fassung für SQLite) zum
 * Ausprobieren. Braucht den SQLite-Treiber (sqlite-jdbc-….jar, in BlueJ im Ordner +libs).
 * Im Unterricht bitte die Originalklassen des Ministeriums verwenden.
 */
public class DatabaseConnector {

    private Connection connection;
    private QueryResult currentQueryResult;
    private String message;

    public DatabaseConnector(String pIP, int pPort, String pDatabase, String pUsername, String pPassword) {
        try {
            Class.forName("org.sqlite.JDBC");
            connection = DriverManager.getConnection("jdbc:sqlite:" + pDatabase);
        } catch (Exception e) {
            message = e.getMessage();
        }
    }

    public void executeStatement(String pSQLStatement) {
        currentQueryResult = null;
        message = null;
        try (Statement statement = connection.createStatement()) {
            if (statement.execute(pSQLStatement)) {
                ResultSet result = statement.getResultSet();
                ResultSetMetaData meta = result.getMetaData();
                int columns = meta.getColumnCount();
                String[] names = new String[columns];
                String[] types = new String[columns];
                for (int i = 0; i < columns; i++) {
                    names[i] = meta.getColumnLabel(i + 1);
                    types[i] = meta.getColumnTypeName(i + 1);
                }
                ArrayList<String[]> rows = new ArrayList<>();
                while (result.next()) {
                    String[] row = new String[columns];
                    for (int i = 0; i < columns; i++) {
                        row[i] = result.getString(i + 1);
                    }
                    rows.add(row);
                }
                currentQueryResult = new QueryResult(rows.toArray(new String[0][]), names, types);
            }
        } catch (Exception e) {
            message = e.getMessage();
        }
    }

    public QueryResult getCurrentQueryResult() {
        return currentQueryResult;
    }

    public String getErrorMessage() {
        return message;
    }

    public void close() {
        try {
            connection.close();
        } catch (Exception e) {
            message = e.getMessage();
        }
    }
}
