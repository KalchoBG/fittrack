package com.fittrack.repository;

import java.io.IOException;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Properties;

/**
 * Управлява JDBC връзките към MySQL базата данни.
 * Конфигурацията се чете от db.properties; може да се override-не
 * със системни свойства (-Dfittrack.db.url=..., -Dfittrack.db.user=..., -Dfittrack.db.password=...),
 * което позволява тестовете да ползват отделна база (fittrack_test).
 */
public class DatabaseManager {

    private static final String DEFAULT_URL =
            "jdbc:mysql://localhost:3306/fittrack?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC&characterEncoding=UTF-8";
    private static final String DEFAULT_USER = "fittrack_user";
    private static final String DEFAULT_PASSWORD = "fittrack_pass";

    private final String url;
    private final String user;
    private final String password;

    public DatabaseManager() {
        Properties props = new Properties();
        try (InputStream in = DatabaseManager.class.getResourceAsStream("/db.properties")) {
            if (in != null) {
                props.load(in);
            }
        } catch (IOException e) {
            // ресурсът липсва — ползваме default стойностите
        }
        this.url = System.getProperty("fittrack.db.url",
                props.getProperty("db.url", DEFAULT_URL));
        this.user = System.getProperty("fittrack.db.user",
                props.getProperty("db.user", DEFAULT_USER));
        this.password = System.getProperty("fittrack.db.password",
                props.getProperty("db.password", DEFAULT_PASSWORD));
    }

    public DatabaseManager(String url, String user, String password) {
        this.url = url;
        this.user = user;
        this.password = password;
    }

    /**
     * Нова JDBC връзка. Извикващият е отговорен да я затвори (try-with-resources).
     */
    public Connection getConnection() throws SQLException {
        return DriverManager.getConnection(url, user, password);
    }

    public String getUrl() {
        return url;
    }

    /**
     * Създава таблиците, ако не съществуват (самоинициализация на приложението).
     */
    public void initSchema() throws SQLException {
        String ddl = """
                CREATE TABLE IF NOT EXISTS subscriptions (
                    id               INT AUTO_INCREMENT PRIMARY KEY,
                    member_name      VARCHAR(100) NOT NULL,
                    plan_type        ENUM('MONTHLY','QUARTERLY','YEARLY') NOT NULL,
                    price            DECIMAL(10,2) NOT NULL CHECK (price > 0),
                    remaining_visits INT NOT NULL CHECK (remaining_visits >= 0),
                    active           BOOLEAN NOT NULL DEFAULT TRUE
                ) ENGINE=InnoDB;
                CREATE TABLE IF NOT EXISTS visits (
                    id              INT AUTO_INCREMENT PRIMARY KEY,
                    subscription_id INT NOT NULL,
                    visited_at      TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
                    CONSTRAINT fk_visits_subscription
                        FOREIGN KEY (subscription_id) REFERENCES subscriptions(id)
                        ON DELETE CASCADE
                ) ENGINE=InnoDB;
                """;
        try (Connection conn = getConnection(); Statement stmt = conn.createStatement()) {
            for (String sql : ddl.split(";")) {
                if (!sql.isBlank()) {
                    stmt.execute(sql);
                }
            }
        }
    }
}
