package com.fittrack;

import com.fittrack.exception.InvalidSubscriptionException;
import com.fittrack.exception.SubscriptionNotFoundException;
import com.fittrack.model.PlanType;
import com.fittrack.model.Subscription;
import com.fittrack.repository.DatabaseManager;
import com.fittrack.repository.SubscriptionRepository;
import com.fittrack.service.SubscriptionService;

import java.sql.SQLException;
import java.util.List;

/**
 * Конзолна демонстрация на FitTrack с обработка на изключенията.
 * За графичния интерфейс стартирай: mvn javafx:run
 */
public class Main {

    public static void main(String[] args) {
        try {
            DatabaseManager db = new DatabaseManager();
            db.initSchema();
            SubscriptionService service = new SubscriptionService(new SubscriptionRepository(db));

            System.out.println("=== FitTrack демо ===");

            Subscription sub = service.createSubscription("Иван Петров", PlanType.MONTHLY, 60.0, 3);
            System.out.println("Създаден: " + sub);

            Subscription afterVisit = service.registerVisit(sub.getId());
            System.out.println("След посещение: " + afterVisit);

            double discounted = service.calculateDiscountedPrice(sub.getId(), 20);
            System.out.println("Цена с 20% отстъпка: " + discounted + " лв.");

            List<Subscription> all = service.findAll();
            System.out.println("Всички абонаменти (" + all.size() + "):");
            all.forEach(s -> System.out.println("  " + s));

            // Демонстрация на бизнес изключенията:
            try {
                service.createSubscription("   ", PlanType.MONTHLY, 50.0, 5);
            } catch (InvalidSubscriptionException e) {
                System.out.println("Валидация: " + e.getMessage());
            }
            try {
                service.registerVisit(999999);
            } catch (SubscriptionNotFoundException e) {
                System.out.println("Липсващ запис: " + e.getMessage());
            }
            try {
                service.calculateDiscountedPrice(sub.getId(), 75);
            } catch (InvalidSubscriptionException e) {
                System.out.println("Валидация: " + e.getMessage());
            }
        } catch (SQLException e) {
            System.err.println("Грешка при връзка с базата данни: " + e.getMessage());
        }
    }
}
