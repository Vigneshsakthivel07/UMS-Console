package com.university.dao.impl;

import com.university.dao.UserDAO;
import com.university.enums.UserRole;
import com.university.model.AccountSession;
import com.university.util.DBConnection;
import com.university.util.PasswordUtil;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class UserDAOImpl implements UserDAO {

    @Override
    public boolean hasActiveAdmin() throws SQLException {
        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(
                     "SELECT 1 FROM users WHERE role = 'ADMIN' AND is_active = TRUE LIMIT 1");
             ResultSet result = statement.executeQuery()) {
            return result.next();
        }
    }

    @Override
    public void createFirstAdmin(String username, String password) throws SQLException {
        validateCredentials(username, password);
        try (Connection connection = DBConnection.getConnection()) {
            connection.setAutoCommit(false);
            try {
                try (PreparedStatement statement = connection.prepareStatement(
                        "SELECT user_id FROM users WHERE role = 'ADMIN' AND is_active = TRUE FOR UPDATE");
                     ResultSet result = statement.executeQuery()) {
                    if (result.next()) throw new SQLException("An administrator already exists");
                }
                insertAccount(connection, username, password, UserRole.ADMIN);
                connection.commit();
            } catch (SQLException | RuntimeException e) {
                connection.rollback();
                throw e;
            } finally {
                connection.setAutoCommit(true);
            }
        }
    }

    @Override
    public void createAccountantAccount(String username, String password)
            throws SQLException {
        validateCredentials(username, password);
        try (Connection connection = DBConnection.getConnection()) {
            insertAccount(connection, username, password, UserRole.ACCOUNTANT);
        }
    }

    @Override
    public void createAdminAccount(String username, String password) throws SQLException {
        validateCredentials(username, password);
        try (Connection connection = DBConnection.getConnection()) {
            insertAccount(connection, username, password, UserRole.ADMIN);
        }
    }

    @Override
    public List<AccountSession> findAllAccounts() throws SQLException {
        List<AccountSession> accounts = new ArrayList<>();
        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(
                     "SELECT user_id, username, role, is_active FROM users ORDER BY user_id");
             ResultSet results = statement.executeQuery()) {
            while (results.next()) {
                accounts.add(new AccountSession(
                        results.getLong("user_id"), results.getString("username"),
                        UserRole.valueOf(results.getString("role")),
                        results.getBoolean("is_active")));
            }
        }
        return accounts;
    }

    @Override
    public void setAccountActive(long userId, boolean active) throws SQLException {
        if (userId <= 0) throw new SQLException("A valid user ID is required");
        try (Connection connection = DBConnection.getConnection()) {
            connection.setAutoCommit(false);
            try {
                if (!active) {
                    try (PreparedStatement statement = connection.prepareStatement("""
                            SELECT role, is_active FROM users WHERE user_id = ?
                            """)) {
                        statement.setLong(1, userId);
                        try (ResultSet result = statement.executeQuery()) {
                            if (!result.next()) throw new SQLException("User not found: " + userId);
                            if (UserRole.ADMIN.name().equals(result.getString("role"))
                                    && result.getBoolean("is_active")) {
                                int activeAdmins = 0;
                                try (PreparedStatement admins = connection.prepareStatement("""
                                        SELECT user_id FROM users
                                        WHERE role = 'ADMIN' AND is_active = TRUE
                                        ORDER BY user_id FOR UPDATE
                                        """);
                                     ResultSet adminRows = admins.executeQuery()) {
                                    while (adminRows.next()) activeAdmins++;
                                }
                                if (activeAdmins <= 1) {
                                    throw new SQLException("Cannot deactivate the last active administrator");
                                }
                            }
                        }
                    }
                }
                try (PreparedStatement statement = connection.prepareStatement(
                        "UPDATE users SET is_active = ? WHERE user_id = ?")) {
                    statement.setBoolean(1, active);
                    statement.setLong(2, userId);
                    if (statement.executeUpdate() != 1) throw new SQLException("User not found: " + userId);
                }
                try (PreparedStatement statement = connection.prepareStatement(
                        "UPDATE students SET is_active = ? WHERE user_id = ?")) {
                    statement.setBoolean(1, active);
                    statement.setLong(2, userId);
                    statement.executeUpdate();
                }
                try (PreparedStatement statement = connection.prepareStatement(
                        "UPDATE faculty SET is_active = ? WHERE user_id = ?")) {
                    statement.setBoolean(1, active);
                    statement.setLong(2, userId);
                    statement.executeUpdate();
                }
                connection.commit();
            } catch (SQLException | RuntimeException e) {
                connection.rollback();
                throw e;
            } finally {
                connection.setAutoCommit(true);
            }
        }
    }

    @Override
    public void changePassword(long userId, String currentPassword, String newPassword)
            throws SQLException {
        if (userId <= 0) throw new SQLException("A valid user ID is required");
        if (currentPassword == null || currentPassword.isEmpty()) {
            throw new SQLException("Current password is required");
        }
        if (newPassword == null || newPassword.isBlank()) {
            throw new SQLException("New password is required");
        }

        try (Connection connection = DBConnection.getConnection()) {
            connection.setAutoCommit(false);
            try {
                String storedHash;
                try (PreparedStatement statement = connection.prepareStatement("""
                        SELECT password_hash FROM users
                        WHERE user_id = ? AND is_active = TRUE FOR UPDATE
                        """)) {
                    statement.setLong(1, userId);
                    try (ResultSet result = statement.executeQuery()) {
                        if (!result.next()) throw new SQLException("Active user not found: " + userId);
                        storedHash = result.getString("password_hash");
                    }
                }
                if (!PasswordUtil.verify(currentPassword, storedHash)) {
                    throw new SQLException("Current password is incorrect");
                }
                try (PreparedStatement statement = connection.prepareStatement(
                        "UPDATE users SET password_hash = ? WHERE user_id = ?")) {
                    statement.setString(1, PasswordUtil.hash(newPassword));
                    statement.setLong(2, userId);
                    if (statement.executeUpdate() != 1) {
                        throw new SQLException("Unable to update password for user: " + userId);
                    }
                }
                connection.commit();
            } catch (SQLException | RuntimeException e) {
                connection.rollback();
                throw e;
            } finally {
                connection.setAutoCommit(true);
            }
        }
    }

    @Override
    public int migrateLegacyPasswordHashes() throws SQLException {
        int migrated = 0;
        try (Connection connection = DBConnection.getConnection()) {
            connection.setAutoCommit(false);
            try (PreparedStatement query = connection.prepareStatement(
                    "SELECT user_id, password_hash FROM users FOR UPDATE");
                 ResultSet users = query.executeQuery();
                 PreparedStatement update = connection.prepareStatement(
                         "UPDATE users SET password_hash = ?, is_active = ? WHERE user_id = ?")) {
                while (users.next()) {
                    long userId = users.getLong("user_id");
                    String oldValue = users.getString("password_hash");
                    if (PasswordUtil.isBcryptHash(oldValue)) continue;

                    boolean active = oldValue != null
                            && !oldValue.isBlank()
                            && !oldValue.equals("CHANGE_ME");
                    String replacement = active
                            ? PasswordUtil.hash(oldValue)
                            : (oldValue == null || oldValue.isBlank() ? "RESET_REQUIRED" : oldValue);
                    update.setString(1, replacement);
                    update.setBoolean(2, active);
                    update.setLong(3, userId);
                    update.executeUpdate();
                    if (!active) {
                        updateProfileStatus(connection, "students", userId, false);
                        updateProfileStatus(connection, "faculty", userId, false);
                    }
                    migrated++;
                }
                connection.commit();
                return migrated;
            } catch (SQLException | RuntimeException e) {
                connection.rollback();
                throw e;
            } finally {
                connection.setAutoCommit(true);
            }
        }
    }

    @Override
    public Optional<AccountSession> authenticate(String username, String password)
            throws SQLException {
        if (username == null || username.isBlank() || password == null) {
            return Optional.empty();
        }
        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement("""
                     SELECT user_id, username, password_hash, role
                     FROM users
                     WHERE username = ? AND is_active = TRUE
                     """)) {
            statement.setString(1, username.trim());
            try (ResultSet result = statement.executeQuery()) {
                if (!result.next() || !PasswordUtil.verify(password, result.getString("password_hash"))) {
                    return Optional.empty();
                }
                return Optional.of(new AccountSession(
                        result.getLong("user_id"),
                        result.getString("username"),
                        UserRole.valueOf(result.getString("role")), true));
            }
        }
    }

    private void insertAccount(Connection connection, String username,
                               String password, UserRole role) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement("""
                INSERT INTO users (username, password_hash, role, is_active)
                VALUES (?, ?, ?, TRUE)
                """, Statement.RETURN_GENERATED_KEYS)) {
            statement.setString(1, username.trim());
            statement.setString(2, PasswordUtil.hash(password));
            statement.setString(3, role.name());
            statement.executeUpdate();
        }
    }

    private void updateProfileStatus(Connection connection, String table,
                                      long userId, boolean active) throws SQLException {
        String sql = "UPDATE " + table + " SET is_active = ? WHERE user_id = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setBoolean(1, active);
            statement.setLong(2, userId);
            statement.executeUpdate();
        }
    }

    private void validateCredentials(String username, String password)
            throws SQLException {
        if (username == null || username.isBlank()) throw new SQLException("Username is required");
        if (username.length() > 50) throw new SQLException("Username cannot exceed 50 characters");
        if (password == null || password.isBlank()) throw new SQLException("Password is required");
    }
}
