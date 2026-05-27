package com.smartcli;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Manages the embedded H2 database lifecycle for SmartCLI.
 * Provides a persistent, file-based store for complexity analysis history.
 *
 * <p>
 * Usage:
 * 
 * <pre>
 * DatabaseManager db = DatabaseManager.getInstance();
 * db.saveAnalysis("Sort.java", "/path/Sort.java", "O(N^2)", "Full AI breakdown...");
 * List&lt;HistoryEntry&gt; history = db.getHistory();
 * </pre>
 */
public class DatabaseManager {

    private static final String JDBC_URL = "jdbc:h2:./data/smartcli;AUTO_SERVER=TRUE";
    private static final String JDBC_USER = "sa";
    private static final String JDBC_PASSWORD = "";

    private static DatabaseManager instance;

    /**
     * Private constructor — initializes the schema on first creation.
     */
    private DatabaseManager() {
        initializeSchema();
    }

    /**
     * Returns the singleton DatabaseManager instance.
     * Thread-safe via synchronized block.
     *
     * @return the shared DatabaseManager instance
     */
    public static synchronized DatabaseManager getInstance() {
        if (instance == null) {
            instance = new DatabaseManager();
        }
        return instance;
    }

    /**
     * Opens and returns a new JDBC connection to the embedded H2 database.
     * Callers are responsible for closing the returned connection.
     *
     * @return a live {@link Connection}, or {@code null} if a connection could not
     *         be established
     */
    public Connection getConnection() {
        try {
            return DriverManager.getConnection(JDBC_URL, JDBC_USER, JDBC_PASSWORD);
        } catch (SQLException e) {
            System.err.println("[DatabaseManager] Failed to open connection: " + e.getMessage());
            return null;
        }
    }

    /**
     * Creates the COMPLEXITY_HISTORY table if it does not already exist.
     * Called automatically during singleton construction.
     */
    public void initializeSchema() {
        String createTableSQL = """
                CREATE TABLE IF NOT EXISTS COMPLEXITY_HISTORY (
                    id              INT AUTO_INCREMENT PRIMARY KEY,
                    file_name       VARCHAR(512),
                    file_path       VARCHAR(2048),
                    complexity_rating VARCHAR(64),
                    ai_analysis     TEXT,
                    timestamp       TIMESTAMP DEFAULT CURRENT_TIMESTAMP
                )
                """;

        try (Connection conn = DriverManager.getConnection(JDBC_URL, JDBC_USER, JDBC_PASSWORD);
                Statement stmt = conn.createStatement()) {

            stmt.execute(createTableSQL);
            System.out.println("[DatabaseManager] Schema initialized — COMPLEXITY_HISTORY table ready.");

        } catch (SQLException e) {
            System.err.println("[DatabaseManager] Schema initialization failed: " + e.getMessage());
            e.printStackTrace(System.err);
        }
    }

    // ── Persistence API ────────────────────────────────────────────────

    /**
     * Saves a completed AI analysis to the COMPLEXITY_HISTORY table.
     * Uses a PreparedStatement to safely handle arbitrary AI response text.
     *
     * @param fileName         the base file name (e.g. "Sort.java")
     * @param filePath         the path provided by the user
     * @param complexityRating the extracted complexity string (e.g. "O(N^2)"), or
     *                         the analysis mode
     * @param aiAnalysis       the full AI response text
     */
    public void saveAnalysis(String fileName, String filePath,
            String complexityRating, String aiAnalysis) {
        String sql = """
                INSERT INTO COMPLEXITY_HISTORY (file_name, file_path, complexity_rating, ai_analysis)
                VALUES (?, ?, ?, ?)
                """;

        try (Connection conn = DriverManager.getConnection(JDBC_URL, JDBC_USER, JDBC_PASSWORD);
                PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, fileName);
            ps.setString(2, filePath);
            ps.setString(3, complexityRating);
            ps.setString(4, aiAnalysis);
            ps.executeUpdate();

            System.out.println("[DatabaseManager] Analysis saved for: " + fileName);

        } catch (SQLException e) {
            System.err.println("[DatabaseManager] Failed to save analysis: " + e.getMessage());
        }
    }

    /**
     * Retrieves all entries from COMPLEXITY_HISTORY, ordered newest-first.
     *
     * @return an unmodifiable list of {@link HistoryEntry} records; empty list on
     *         error
     */
    public List<HistoryEntry> getHistory() {
        String sql = "SELECT id, file_name, file_path, complexity_rating, ai_analysis, timestamp " +
                "FROM COMPLEXITY_HISTORY ORDER BY timestamp DESC";

        List<HistoryEntry> entries = new ArrayList<>();

        try (Connection conn = DriverManager.getConnection(JDBC_URL, JDBC_USER, JDBC_PASSWORD);
                Statement stmt = conn.createStatement();
                ResultSet rs = stmt.executeQuery(sql)) {

            while (rs.next()) {
                entries.add(new HistoryEntry(
                        rs.getInt("id"),
                        rs.getString("file_name"),
                        rs.getString("file_path"),
                        rs.getString("complexity_rating"),
                        rs.getString("ai_analysis"),
                        rs.getTimestamp("timestamp")));
            }

        } catch (SQLException e) {
            System.err.println("[DatabaseManager] Failed to fetch history: " + e.getMessage());
        }

        return Collections.unmodifiableList(entries);
    }

    // ── Data Transfer Object ───────────────────────────────────────────

    /**
     * Immutable record representing a single row from COMPLEXITY_HISTORY.
     */
    public record HistoryEntry(
            int id,
            String fileName,
            String filePath,
            String complexityRating,
            String aiAnalysis,
            Timestamp timestamp) {
    }
}
