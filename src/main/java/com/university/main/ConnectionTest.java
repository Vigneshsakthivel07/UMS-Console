package com.university.main;

import com.university.util.DBConnection;

import java.sql.Connection;
import java.sql.SQLException;

public class ConnectionTest {

    public static void main(String[] args) {

        try (Connection connection =
                     DBConnection.getConnection()) {

            if (connection != null &&
                    !connection.isClosed()) {

                System.out.println(
                        "Database Connected Successfully!"
                );

                System.out.println(
                        "Database: " + connection.getCatalog()
                );
            }

        } catch (SQLException e) {

            System.err.println(
                    "Database Connection Failed!"
            );

            System.err.println(e.getMessage());
        }
    }
}