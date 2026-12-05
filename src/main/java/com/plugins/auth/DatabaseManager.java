package com.plugins.auth;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.UUID;
import java.util.regex.Pattern;

public final class DatabaseManager {
    private static final Pattern SAFE_DATABASE_NAME = Pattern.compile("[A-Za-z0-9_]+");

    private static final String CREATE_TABLE = """
            CREATE TABLE IF NOT EXISTS mc_accounts (
                uuid CHAR(36) NOT NULL PRIMARY KEY,
                username VARCHAR(16) NOT NULL,
                password_hash VARCHAR(255) NOT NULL,
                created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
                last_login TIMESTAMP NULL DEFAULT NULL,
                INDEX idx_username (username)
            ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
            """;

    private final AuthConfig config;

    public DatabaseManager(AuthConfig config) {
        this.config = config;
    }

    public void connect() throws Exception {
        Class.forName("com.mysql.cj.jdbc.Driver");

        String database = config.database();
        if (!SAFE_DATABASE_NAME.matcher(database).matches()) {
            throw new IllegalArgumentException("auth.yml 中的 mysql.database 只能包含字母、数字和下划线");
        }

        try (Connection connection = DriverManager.getConnection(
                config.serverJdbcUrl(),
                config.username(),
                config.password()
        );
             Statement statement = connection.createStatement()) {
            statement.executeUpdate(
                    "CREATE DATABASE IF NOT EXISTS `" + database
                            + "` CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci"
            );
        }

        try (Connection connection = open();
             Statement statement = connection.createStatement()) {
            statement.executeUpdate(CREATE_TABLE);
        }
    }

    public Connection open() throws SQLException {
        return DriverManager.getConnection(
                config.jdbcUrl(),
                config.username(),
                config.password()
        );
    }

    public AccountRecord load(UUID uuid) throws SQLException {
        String sql = "SELECT username, password_hash FROM mc_accounts WHERE uuid = ?";

        try (Connection connection = open();
             PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, uuid.toString());

            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return null;
                }

                return new AccountRecord(
                        uuid,
                        rs.getString("username"),
                        rs.getString("password_hash")
                );
            }
        }
    }

    public boolean register(UUID uuid, String username, String passwordHash) throws SQLException {
        String sql = "INSERT INTO mc_accounts (uuid, username, password_hash) VALUES (?, ?, ?)";

        try (Connection connection = open();
             PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, uuid.toString());
            ps.setString(2, username);
            ps.setString(3, passwordHash);
            ps.executeUpdate();
            return true;
        } catch (SQLException e) {
            if ("23000".equals(e.getSQLState())) {
                return false;
            }
            throw e;
        }
    }

    public void updatePassword(UUID uuid, String newHash) throws SQLException {
        String sql = "UPDATE mc_accounts SET password_hash = ? WHERE uuid = ?";

        try (Connection connection = open();
             PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, newHash);
            ps.setString(2, uuid.toString());
            ps.executeUpdate();
        }
    }

    public void updateLastLogin(UUID uuid) throws SQLException {
        String sql = "UPDATE mc_accounts SET last_login = CURRENT_TIMESTAMP WHERE uuid = ?";

        try (Connection connection = open();
             PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, uuid.toString());
            ps.executeUpdate();
        }
    }
}
