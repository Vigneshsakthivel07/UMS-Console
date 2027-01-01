package com.university.dao;

import com.university.model.AccountSession;

import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

public interface UserDAO {

    boolean hasActiveAdmin() throws SQLException;

    void createFirstAdmin(String username, String password) throws SQLException;

    void createAccountantAccount(String username, String password) throws SQLException;

    void createAdminAccount(String username, String password) throws SQLException;

    List<AccountSession> findAllAccounts() throws SQLException;

    void setAccountActive(long userId, boolean active) throws SQLException;

    void changePassword(long userId, String currentPassword, String newPassword)
            throws SQLException;

    int migrateLegacyPasswordHashes() throws SQLException;

    Optional<AccountSession> authenticate(String username, String password)
            throws SQLException;
}
