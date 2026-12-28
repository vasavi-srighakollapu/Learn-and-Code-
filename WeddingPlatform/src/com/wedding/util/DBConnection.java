package com.wedding.util;

import com.wedding.exception.DataAccessException;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class DBConnection {
    private static final String URL = "jdbc:mysql://localhost:3306/wedding_platform";
    private static final String USER = "root";
    private static final String PASSWORD = "VasaviMySQL@123";

    @FunctionalInterface
    public interface SqlTransaction {
        void execute(Connection connection) throws SQLException;
    }

    public static Connection getConnection() {
        try {
            return DriverManager.getConnection(URL, USER, PASSWORD);
        } catch (SQLException e) {
            throw new DataAccessException("Unable to connect to the database: " + e.getMessage(), e);
        }
    }

    public static void executeInTransaction(SqlTransaction transaction) {
        try (Connection conn = getConnection()) {
            boolean previousAutoCommit = conn.getAutoCommit();
            conn.setAutoCommit(false);
            try {
                transaction.execute(conn);
                conn.commit();
            } catch (SQLException e) {
                rollbackQuietly(conn, e);
                throw new DataAccessException("Database transaction failed.", e);
            } catch (RuntimeException e) {
                rollbackQuietly(conn, e);
                throw e;
            } finally {
                restoreAutoCommit(conn, previousAutoCommit);
            }
        } catch (SQLException e) {
            throw new DataAccessException("Failed to close database connection.", e);
        }
    }

    private static void rollbackQuietly(Connection conn, Throwable originalError) {
        try {
            conn.rollback();
        } catch (SQLException rollbackError) {
            originalError.addSuppressed(rollbackError);
        }
    }

    private static void restoreAutoCommit(Connection conn, boolean previousAutoCommit) {
        try {
            conn.setAutoCommit(previousAutoCommit);
        } catch (SQLException ignored) {
            // Connection is closing immediately after this block.
        }
    }
}
