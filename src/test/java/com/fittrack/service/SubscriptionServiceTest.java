package com.fittrack.service;

import com.fittrack.exception.InvalidSubscriptionException;
import com.fittrack.exception.SubscriptionNotFoundException;
import com.fittrack.model.PlanType;
import com.fittrack.model.Subscription;
import com.fittrack.repository.DatabaseManager;
import com.fittrack.repository.SubscriptionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * JUnit 5 тестове срещу отделна тестова база fittrack_test,
 * която се изчиства и създава наново преди всеки тест.
 */
class SubscriptionServiceTest {

    private static final String TEST_URL =
            "jdbc:mysql://localhost:3306/fittrack_test?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC&characterEncoding=UTF-8";
    private static final String TEST_USER = "fittrack_user";
    private static final String TEST_PASSWORD = "fittrack_pass";

    private SubscriptionService service;

    @BeforeEach
    void setUp() throws SQLException {
        DatabaseManager db = new DatabaseManager(TEST_URL, TEST_USER, TEST_PASSWORD);
        try (Connection conn = db.getConnection(); Statement stmt = conn.createStatement()) {
            stmt.execute("DROP TABLE IF EXISTS visits");
            stmt.execute("DROP TABLE IF EXISTS subscriptions");
            stmt.execute("""
                    CREATE TABLE subscriptions (
                        id               INT AUTO_INCREMENT PRIMARY KEY,
                        member_name      VARCHAR(100) NOT NULL,
                        plan_type        ENUM('MONTHLY','QUARTERLY','YEARLY') NOT NULL,
                        price            DECIMAL(10,2) NOT NULL CHECK (price > 0),
                        remaining_visits INT NOT NULL CHECK (remaining_visits >= 0),
                        active           BOOLEAN NOT NULL DEFAULT TRUE
                    ) ENGINE=InnoDB
                    """);
            stmt.execute("""
                    CREATE TABLE visits (
                        id              INT AUTO_INCREMENT PRIMARY KEY,
                        subscription_id INT NOT NULL,
                        visited_at      TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
                        CONSTRAINT fk_visits_subscription
                            FOREIGN KEY (subscription_id) REFERENCES subscriptions(id)
                            ON DELETE CASCADE
                    ) ENGINE=InnoDB
                    """);
        }
        service = new SubscriptionService(new SubscriptionRepository(db));
    }

    // 1. Успешно създаване
    @Test
    void createSubscription_success() {
        Subscription sub = service.createSubscription("Иван Петров", PlanType.MONTHLY, 60.0, 10);

        assertTrue(sub.getId() > 0, "id трябва да е генериран");
        assertEquals("Иван Петров", sub.getMemberName());
        assertEquals(PlanType.MONTHLY, sub.getPlanType());
        assertEquals(60.0, sub.getPrice(), 0.001);
        assertEquals(10, sub.getRemainingVisits());
        assertTrue(sub.isActive());

        Subscription fromDb = service.findById(sub.getId()).orElseThrow();
        assertEquals(sub, fromDb);
    }

    // 2. Невалидни данни при създаване
    @Test
    void createSubscription_blankName_throws() {
        assertThrows(InvalidSubscriptionException.class,
                () -> service.createSubscription("   ", PlanType.MONTHLY, 60.0, 10));
        assertThrows(InvalidSubscriptionException.class,
                () -> service.createSubscription(null, PlanType.MONTHLY, 60.0, 10));
    }

    @Test
    void createSubscription_negativePrice_throws() {
        assertThrows(InvalidSubscriptionException.class,
                () -> service.createSubscription("Иван", PlanType.MONTHLY, -5.0, 10));
        assertThrows(InvalidSubscriptionException.class,
                () -> service.createSubscription("Иван", PlanType.MONTHLY, 0.0, 10));
    }

    @Test
    void createSubscription_negativeVisits_throws() {
        assertThrows(InvalidSubscriptionException.class,
                () -> service.createSubscription("Иван", PlanType.MONTHLY, 60.0, -1));
    }

    // 3. Регистрация на посещение
    @Test
    void registerVisit_decrementsAndStaysActive() {
        Subscription sub = service.createSubscription("Мария", PlanType.QUARTERLY, 180.0, 5);

        Subscription updated = service.registerVisit(sub.getId());

        assertEquals(4, updated.getRemainingVisits());
        assertTrue(updated.isActive());
        assertEquals(4, service.findById(sub.getId()).orElseThrow().getRemainingVisits());
    }

    @Test
    void registerVisit_lastVisit_deactivates() {
        Subscription sub = service.createSubscription("Георги", PlanType.MONTHLY, 60.0, 1);

        Subscription updated = service.registerVisit(sub.getId());

        assertEquals(0, updated.getRemainingVisits());
        assertFalse(updated.isActive());
        assertFalse(service.findById(sub.getId()).orElseThrow().isActive());
    }

    @Test
    void registerVisit_inactiveOrZeroVisits_throws() {
        Subscription sub = service.createSubscription("Елена", PlanType.MONTHLY, 60.0, 1);
        service.registerVisit(sub.getId()); // 1 -> 0, става неактивен

        assertThrows(InvalidSubscriptionException.class, () -> service.registerVisit(sub.getId()));
    }

    // 4. Несъществуващо ID
    @Test
    void notFound_throws() {
        assertThrows(SubscriptionNotFoundException.class, () -> service.registerVisit(999999));
        assertThrows(SubscriptionNotFoundException.class,
                () -> service.calculateDiscountedPrice(999999, 10));
    }

    // 5. Отстъпка
    @Test
    void discount_validPercent() {
        Subscription sub = service.createSubscription("Петър", PlanType.YEARLY, 500.0, 20);

        assertEquals(400.0, service.calculateDiscountedPrice(sub.getId(), 20), 0.001);
        assertEquals(500.0, service.calculateDiscountedPrice(sub.getId(), 0), 0.001);
        assertEquals(250.0, service.calculateDiscountedPrice(sub.getId(), 50), 0.001);
    }

    @Test
    void discount_invalidPercent_throws() {
        Subscription sub = service.createSubscription("Петър", PlanType.YEARLY, 500.0, 20);

        assertThrows(InvalidSubscriptionException.class,
                () -> service.calculateDiscountedPrice(sub.getId(), -5));
        assertThrows(InvalidSubscriptionException.class,
                () -> service.calculateDiscountedPrice(sub.getId(), 75));
    }
}
