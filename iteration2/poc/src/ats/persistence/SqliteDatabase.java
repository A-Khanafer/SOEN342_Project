package ats.persistence;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

final class SqliteDatabase {
    private static final Path SCHEMA = Path.of("data", "schema.sql");

    private final Path file;

    SqliteDatabase(Path file) {
        this.file = file.toAbsolutePath().normalize();
    }

    void initialize() throws IOException, SQLException {
        String schema = Files.readString(SCHEMA);
        Files.createDirectories(file.getParent());
        try (Connection connection = open(); Statement statement = connection.createStatement()) {
            connection.setAutoCommit(false);
            try {
                for (String sql : schema.split(";")) {
                    if (!sql.isBlank()) {
                        statement.executeUpdate(sql);
                    }
                }
                addMissingAppointmentColumns(connection, statement);
                connection.commit();
            } catch (SQLException e) {
                rollback(connection, e);
                throw e;
            }
        }
    }

    /**
     * Iteration III added two appointment columns. A database file made before that has the table
     * without them (CREATE TABLE IF NOT EXISTS does not change an existing table), so add them.
     */
    private static void addMissingAppointmentColumns(Connection connection, Statement statement) throws SQLException {
        java.util.Set<String> columns = new java.util.HashSet<>();
        try (java.sql.ResultSet rows = connection.createStatement().executeQuery("PRAGMA table_info(appointments)")) {
            while (rows.next()) {
                columns.add(rows.getString("name"));
            }
        }
        if (!columns.contains("referral_type")) {
            statement.executeUpdate("ALTER TABLE appointments ADD COLUMN referral_type TEXT NOT NULL DEFAULT 'NONE' "
                    + "CHECK (referral_type IN ('NONE', 'SPECIALIST_REFERRAL'))");
        }
        if (!columns.contains("additional_notes")) {
            statement.executeUpdate("ALTER TABLE appointments ADD COLUMN additional_notes TEXT");
        }
    }

    Connection open() throws SQLException {
        Connection connection = DriverManager.getConnection("jdbc:sqlite:" + file.toUri());
        try (Statement statement = connection.createStatement()) {
            statement.execute("PRAGMA foreign_keys = ON");
            return connection;
        } catch (SQLException e) {
            try {
                connection.close();
            } catch (SQLException closeFailure) {
                e.addSuppressed(closeFailure);
            }
            throw e;
        }
    }

    static void rollback(Connection connection, Throwable cause) {
        try {
            connection.rollback();
        } catch (SQLException e) {
            cause.addSuppressed(e);
        }
    }
}
