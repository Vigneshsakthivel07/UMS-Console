package com.university.dao;

import com.university.dao.impl.UserDAOImpl;
import com.university.enums.UserRole;
import com.university.model.AccountSession;
import com.university.util.DBConnection;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class UserDAOIntegrationTest {

    @Test
    @EnabledIfSystemProperty(named = "user.integration", matches = "true")
    void authenticatesAndDeactivatesAccounts() throws SQLException {
        UserDAO users = new UserDAOImpl();
        String username = "accountant_" +
                UUID.randomUUID().toString().replace("-", "").substring(0, 12);
        String legacyUsername = "legacy_" +
                UUID.randomUUID().toString().replace("-", "").substring(0, 12);
        String placeholderUsername = "placeholder_" +
                UUID.randomUUID().toString().replace("-", "").substring(0, 12);
        String password = "integration-test-password";

        try {
            users.createAccountantAccount(username, password);
            AccountSession account = users.authenticate(username, password).orElseThrow();
            assertEquals(UserRole.ACCOUNTANT, account.role());
            assertTrue(account.active());

            String changedPassword = "integration-test-new-password";
            assertThrows(SQLException.class,
                    () -> users.changePassword(account.userId(), "incorrect", changedPassword));
            users.changePassword(account.userId(), password, changedPassword);
            assertTrue(users.authenticate(username, changedPassword).isPresent());
            assertFalse(users.authenticate(username, password).isPresent());

            users.setAccountActive(account.userId(), false);
            assertTrue(users.authenticate(username, changedPassword).isEmpty());
            users.setAccountActive(account.userId(), true);
            assertTrue(users.authenticate(username, changedPassword).isPresent());

            insertLegacyUser(legacyUsername, "legacy-test-password");
            insertLegacyUser(placeholderUsername, "CHANGE_ME");
            users.migrateLegacyPasswordHashes();
            assertTrue(users.authenticate(legacyUsername, "legacy-test-password").isPresent());
            assertTrue(users.authenticate(placeholderUsername, "CHANGE_ME").isEmpty());
        } finally {
            try (Connection connection = DBConnection.getConnection();
                 PreparedStatement statement = connection.prepareStatement(
                         "DELETE FROM users WHERE username IN (?, ?, ?)")) {
                statement.setString(1, username);
                statement.setString(2, legacyUsername);
                statement.setString(3, placeholderUsername);
                statement.executeUpdate();
            }
        }
    }

    private void insertLegacyUser(String username, String passwordValue)
            throws SQLException {
        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement("""
                     INSERT INTO users (username, password_hash, role, is_active)
                     VALUES (?, ?, 'ACCOUNTANT', TRUE)
                     """)) {
            statement.setString(1, username);
            statement.setString(2, passwordValue);
            statement.executeUpdate();
        }
    }
}
