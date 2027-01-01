package com.university.util;

import java.io.IOException;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

public final class DBConnection {

    private static final String CONFIG_FILE =
            "db.properties";

    private DBConnection() {
    }

    public static Connection getConnection()
            throws SQLException {

        Properties properties = new Properties();

        try (InputStream input = DBConnection.class
                .getClassLoader()
                .getResourceAsStream(CONFIG_FILE)) {

            if (input != null) properties.load(input);

        } catch (IOException e) {

            throw new SQLException(
                    "Unable to load database configuration.", e
            );
        }

        String url = setting("DB_URL", "db.url", properties);
        String username = setting("DB_USERNAME", "db.username", properties);
        String password = setting("DB_PASSWORD", "db.password", properties);
        String driver = setting("DB_DRIVER", "db.driver", properties);

        if (url == null || username == null ||
                password == null || driver == null) {

            throw new SQLException(
                    "Set DB_URL, DB_USERNAME, DB_PASSWORD, and DB_DRIVER, " +
                            "or provide them in db.properties."
            );
        }

        try {

            Class.forName(driver);

        } catch (ClassNotFoundException e) {

            throw new SQLException(
                    "MySQL JDBC Driver not found!", e
            );
        }

        return DriverManager.getConnection(
                url, username, password
        );
    }

    private static String setting(String environmentKey, String propertyKey,
                                  Properties properties) {
        String value = System.getenv(environmentKey);
        return value != null ? value : properties.getProperty(propertyKey);
    }
}