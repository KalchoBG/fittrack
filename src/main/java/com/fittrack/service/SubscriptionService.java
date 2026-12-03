package com.fittrack.service;

import com.fittrack.exception.InvalidSubscriptionException;
import com.fittrack.exception.SubscriptionNotFoundException;
import com.fittrack.model.PlanType;
import com.fittrack.model.Subscription;
import com.fittrack.repository.SubscriptionRepository;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

/**
 * Бизнес логика и валидации за абонаментите.
 */
public class SubscriptionService {

    private final SubscriptionRepository repository;

    public SubscriptionService(SubscriptionRepository repository) {
        this.repository = repository;
    }

    /**
     * Създава нов абонамент след валидация на входните данни.
     * Начален статус: active = true (при 0 посещения — неактивен).
     */
    public Subscription createSubscription(String memberName, PlanType planType,
                                           double price, int initialVisits) {
        if (memberName == null || memberName.isBlank()) {
            throw new InvalidSubscriptionException("Името на клиента не може да е празно.");
        }
        if (planType == null) {
            throw new InvalidSubscriptionException("Типът на плана е задължителен.");
        }
        if (price <= 0) {
            throw new InvalidSubscriptionException("Цената трябва да е положително число.");
        }
        if (initialVisits < 0) {
            throw new InvalidSubscriptionException("Посещенията не могат да са отрицателни.");
        }

        boolean active = initialVisits > 0;
        Subscription sub = new Subscription(memberName.trim(), planType, price, initialVisits, active);
        try {
            return repository.save(sub);
        } catch (SQLException e) {
            throw new InvalidSubscriptionException("Грешка при запис в базата данни: " + e.getMessage(), e);
        }
    }

    /**
     * Регистрира посещение: намаля remainingVisits с 1;
     * при достигане на 0 абонаментът става неактивен.
     */
    public Subscription registerVisit(int subscriptionId) {
        Subscription sub = findOrThrow(subscriptionId);
        if (!sub.isActive() || sub.getRemainingVisits() <= 0) {
            throw new InvalidSubscriptionException(
                    "Абонаментът е неактивен или няма останали посещения (id=" + subscriptionId + ").");
        }
        int newVisits = sub.getRemainingVisits() - 1;
        boolean newActive = newVisits > 0;
        try {
            boolean updated = repository.updateVisitsAndStatus(subscriptionId, newVisits, newActive);
            if (!updated) {
                throw new SubscriptionNotFoundException("Абонамент с id=" + subscriptionId + " не е намерен.");
            }
            repository.logVisit(subscriptionId);
            sub.setRemainingVisits(newVisits);
            sub.setActive(newActive);
            return sub;
        } catch (SQLException e) {
            throw new InvalidSubscriptionException("Грешка при обновяване на базата данни: " + e.getMessage(), e);
        }
    }

    /**
     * Цена след отстъпка, закръглена до 2 знака. Отстъпката е между 0 и 50%.
     */
    public double calculateDiscountedPrice(int subscriptionId, int discountPercent) {
        if (discountPercent < 0 || discountPercent > 50) {
            throw new InvalidSubscriptionException("Отстъпката трябва да е между 0 и 50%.");
        }
        Subscription sub = findOrThrow(subscriptionId);
        BigDecimal price = BigDecimal.valueOf(sub.getPrice());
        BigDecimal discount = BigDecimal.valueOf(100 - discountPercent)
                .divide(BigDecimal.valueOf(100), 4, RoundingMode.HALF_UP);
        return price.multiply(discount).setScale(2, RoundingMode.HALF_UP).doubleValue();
    }

    /**
     * Обновява име, план и цена на съществуващ абонамент (с валидации).
     */
    public Subscription updateSubscription(int id, String memberName, PlanType planType, double price) {
        Subscription sub = findOrThrow(id);
        if (memberName == null || memberName.isBlank()) {
            throw new InvalidSubscriptionException("Името на клиента не може да е празно.");
        }
        if (planType == null) {
            throw new InvalidSubscriptionException("Типът на плана е задължителен.");
        }
        if (price <= 0) {
            throw new InvalidSubscriptionException("Цената трябва да е положително число.");
        }
        sub.setMemberName(memberName.trim());
        sub.setPlanType(planType);
        sub.setPrice(price);
        try {
            if (!repository.update(sub)) {
                throw new SubscriptionNotFoundException("Абонамент с id=" + id + " не е намерен.");
            }
            return sub;
        } catch (SQLException e) {
            throw new InvalidSubscriptionException("Грешка при обновяване на базата данни: " + e.getMessage(), e);
        }
    }

    public List<com.fittrack.model.VisitRecord> findAllVisits() {
        try {
            return repository.findAllVisits();
        } catch (SQLException e) {
            throw new InvalidSubscriptionException("Грешка при четене от базата данни: " + e.getMessage(), e);
        }
    }

    public List<com.fittrack.model.ClientStats> clientStats() {
        try {
            return repository.clientStats();
        } catch (SQLException e) {
            throw new InvalidSubscriptionException("Грешка при четене от базата данни: " + e.getMessage(), e);
        }
    }

    public java.util.Map<String, Long> visitsPerMonth() {
        try {
            return repository.visitsPerMonth();
        } catch (SQLException e) {
            throw new InvalidSubscriptionException("Грешка при четене от базата данни: " + e.getMessage(), e);
        }
    }

    public Optional<Subscription> findById(int id) {
        try {
            return repository.findById(id);
        } catch (SQLException e) {
            throw new InvalidSubscriptionException("Грешка при четене от базата данни: " + e.getMessage(), e);
        }
    }

    public List<Subscription> findAll() {
        try {
            return repository.findAll();
        } catch (SQLException e) {
            throw new InvalidSubscriptionException("Грешка при четене от базата данни: " + e.getMessage(), e);
        }
    }

    public boolean deleteById(int id) {
        try {
            boolean deleted = repository.deleteById(id);
            if (!deleted) {
                throw new SubscriptionNotFoundException("Абонамент с id=" + id + " не е намерен.");
            }
            return true;
        } catch (SQLException e) {
            throw new InvalidSubscriptionException("Грешка при изтриване от базата данни: " + e.getMessage(), e);
        }
    }

    private Subscription findOrThrow(int subscriptionId) {
        return findById(subscriptionId)
                .orElseThrow(() -> new SubscriptionNotFoundException(
                        "Абонамент с id=" + subscriptionId + " не съществува."));
    }
}
