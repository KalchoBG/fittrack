package com.fittrack.repository;

import com.fittrack.model.PlanType;
import com.fittrack.model.Subscription;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Слой за достъп до данни (JDBC). Всички заявки са с PreparedStatement
 * (защита срещу SQL инжекции) и try-with-resources.
 */
public class SubscriptionRepository {

    private final DatabaseManager databaseManager;

    public SubscriptionRepository(DatabaseManager databaseManager) {
        this.databaseManager = databaseManager;
    }

    /**
     * Записва нов абонамент и връща записа с генерирания id.
     */
    public Subscription save(Subscription sub) throws SQLException {
        String sql = "INSERT INTO subscriptions (member_name, plan_type, price, remaining_visits, active) "
                   + "VALUES (?, ?, ?, ?, ?)";
        try (Connection conn = databaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, sub.getMemberName());
            ps.setString(2, sub.getPlanType().name());
            ps.setDouble(3, sub.getPrice());
            ps.setInt(4, sub.getRemainingVisits());
            ps.setBoolean(5, sub.isActive());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    sub.setId(keys.getInt(1));
                }
            }
            return sub;
        }
    }

    /**
     * Търси абонамент по id.
     */
    public Optional<Subscription> findById(int id) throws SQLException {
        String sql = "SELECT id, member_name, plan_type, price, remaining_visits, active "
                   + "FROM subscriptions WHERE id = ?";
        try (Connection conn = databaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapRow(rs));
                }
                return Optional.empty();
            }
        }
    }

    /**
     * Всички абонаменти, сортирани по id.
     */
    public List<Subscription> findAll() throws SQLException {
        String sql = "SELECT id, member_name, plan_type, price, remaining_visits, active "
                   + "FROM subscriptions ORDER BY id";
        List<Subscription> result = new ArrayList<>();
        try (Connection conn = databaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                result.add(mapRow(rs));
            }
        }
        return result;
    }

    /**
     * Обновява оставащите посещения и статуса на абонамент.
     * Връща true, ако е обновен точно един запис.
     */
    public boolean updateVisitsAndStatus(int id, int remainingVisits, boolean active) throws SQLException {
        String sql = "UPDATE subscriptions SET remaining_visits = ?, active = ? WHERE id = ?";
        try (Connection conn = databaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, remainingVisits);
            ps.setBoolean(2, active);
            ps.setInt(3, id);
            return ps.executeUpdate() == 1;
        }
    }

    /**
     * Изтрива абонамент по id. Връща true, ако е изтрит запис.
     */
    public boolean deleteById(int id) throws SQLException {
        String sql = "DELETE FROM subscriptions WHERE id = ?";
        try (Connection conn = databaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate() == 1;
        }
    }

    /**
     * Записва посещение в историята (таблица visits).
     */
    public void logVisit(int subscriptionId) throws SQLException {
        String sql = "INSERT INTO visits (subscription_id, visited_at) VALUES (?, ?)";
        try (Connection conn = databaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, subscriptionId);
            ps.setTimestamp(2, Timestamp.valueOf(java.time.LocalDateTime.now()));
            ps.executeUpdate();
        }
    }

    /**
     * Брой абонаменти по тип план — за PieChart диаграмата.
     */
    public Map<PlanType, Long> planDistribution() throws SQLException {
        String sql = "SELECT plan_type, COUNT(*) AS cnt FROM subscriptions GROUP BY plan_type";
        Map<PlanType, Long> result = new LinkedHashMap<>();
        try (Connection conn = databaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                result.put(PlanType.valueOf(rs.getString("plan_type")), rs.getLong("cnt"));
            }
        }
        return result;
    }

    /**
     * Брой посещения по ден (YYYY-MM-DD) — за LineChart диаграмата.
     */
    public Map<LocalDate, Long> visitsPerDay() throws SQLException {
        return visitsPerDay(LocalDate.now().minusDays(29));
    }

    /**
     * Брой посещения по ден след (и включително) подадената дата.
     */
    public Map<LocalDate, Long> visitsPerDay(LocalDate from) throws SQLException {
        String sql = "SELECT DATE(visited_at) AS day, COUNT(*) AS cnt FROM visits "
                   + "WHERE visited_at >= ? GROUP BY day ORDER BY day";
        Map<LocalDate, Long> result = new LinkedHashMap<>();
        try (Connection conn = databaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setDate(1, java.sql.Date.valueOf(from));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    result.put(rs.getDate("day").toLocalDate(), rs.getLong("cnt"));
                }
            }
        }
        return result;
    }

    /**
     * Брой посещения на конкретна дата (за KPI делти).
     */
    public long countVisitsOn(LocalDate date) throws SQLException {
        try (Connection conn = databaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(
                     "SELECT COUNT(*) FROM visits WHERE DATE(visited_at) = ?")) {
            ps.setDate(1, java.sql.Date.valueOf(date));
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getLong(1) : 0;
            }
        }
    }

    /** Брой активни абонаменти. */
    public long countActive() throws SQLException {
        try (Connection conn = databaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement("SELECT COUNT(*) FROM subscriptions WHERE active = TRUE");
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getLong(1) : 0;
        }
    }

    /** Брой регистрирани посещения днес. */
    public long countVisitsToday() throws SQLException {
        try (Connection conn = databaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(
                     "SELECT COUNT(*) FROM visits WHERE DATE(visited_at) = CURDATE()");
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getLong(1) : 0;
        }
    }

    /** Сума на цените на активните абонаменти (приход). */
    public double sumActiveRevenue() throws SQLException {
        try (Connection conn = databaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(
                     "SELECT COALESCE(SUM(price), 0) FROM subscriptions WHERE active = TRUE");
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getDouble(1) : 0.0;
        }
    }

    /** Брой активни абонаменти с <= threshold оставащи посещения (изтичащи скоро). */
    public long countExpiringSoon(int threshold) throws SQLException {
        try (Connection conn = databaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(
                     "SELECT COUNT(*) FROM subscriptions WHERE active = TRUE AND remaining_visits <= ?")) {
            ps.setInt(1, threshold);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getLong(1) : 0;
            }
        }
    }

    /**
     * Посещения по ден от седмицата (Пн=0 .. Нд=6) за последните 7 дни.
     */
    public Map<Integer, Long> visitsPerWeekday() throws SQLException {
        String sql = "SELECT WEEKDAY(visited_at) AS wd, COUNT(*) AS cnt FROM visits "
                   + "WHERE visited_at >= CURDATE() - INTERVAL 6 DAY GROUP BY wd";
        Map<Integer, Long> result = new LinkedHashMap<>();
        for (int i = 0; i < 7; i++) {
            result.put(i, 0L);
        }
        try (Connection conn = databaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                result.put(rs.getInt("wd"), rs.getLong("cnt"));
            }
        }
        return result;
    }

    /**
     * Обновява име, план и цена на съществуващ абонамент.
     */
    public boolean update(Subscription sub) throws SQLException {
        String sql = "UPDATE subscriptions SET member_name = ?, plan_type = ?, price = ? WHERE id = ?";
        try (Connection conn = databaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, sub.getMemberName());
            ps.setString(2, sub.getPlanType().name());
            ps.setDouble(3, sub.getPrice());
            ps.setInt(4, sub.getId());
            return ps.executeUpdate() == 1;
        }
    }

    /**
     * Цялата история на посещенията (с името на клиента), най-новите първи.
     */
    public List<com.fittrack.model.VisitRecord> findAllVisits() throws SQLException {
        String sql = "SELECT v.id, v.subscription_id, s.member_name, s.plan_type, v.visited_at "
                   + "FROM visits v JOIN subscriptions s ON v.subscription_id = s.id "
                   + "ORDER BY v.visited_at DESC, v.id DESC";
        List<com.fittrack.model.VisitRecord> result = new ArrayList<>();
        try (Connection conn = databaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                result.add(new com.fittrack.model.VisitRecord(
                        rs.getInt("id"),
                        rs.getInt("subscription_id"),
                        rs.getString("member_name"),
                        PlanType.valueOf(rs.getString("plan_type")),
                        rs.getTimestamp("visited_at").toLocalDateTime()));
            }
        }
        return result;
    }

    /**
     * Статистика по клиент: брой абонаменти, оставащи посещения, общ брой регистрирани посещения.
     */
    public List<com.fittrack.model.ClientStats> clientStats() throws SQLException {
        String sql = "SELECT s.member_name, COUNT(DISTINCT s.id) AS subs, "
                   + "COALESCE(SUM(s.remaining_visits), 0) AS rem, COUNT(v.id) AS visits "
                   + "FROM subscriptions s LEFT JOIN visits v ON v.subscription_id = s.id "
                   + "GROUP BY s.member_name ORDER BY visits DESC, s.member_name";
        List<com.fittrack.model.ClientStats> result = new ArrayList<>();
        try (Connection conn = databaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                result.add(new com.fittrack.model.ClientStats(
                        rs.getString("member_name"),
                        rs.getInt("subs"),
                        rs.getInt("rem"),
                        rs.getLong("visits")));
            }
        }
        return result;
    }

    /**
     * Брой посещения по месец (YYYY-MM) — за отчетите.
     */
    public Map<String, Long> visitsPerMonth() throws SQLException {
        String sql = "SELECT DATE_FORMAT(visited_at, '%Y-%m') AS m, COUNT(*) AS cnt FROM visits GROUP BY m ORDER BY m";
        Map<String, Long> result = new LinkedHashMap<>();
        try (Connection conn = databaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                result.put(rs.getString("m"), rs.getLong("cnt"));
            }
        }
        return result;
    }

    private Subscription mapRow(ResultSet rs) throws SQLException {
        return new Subscription(
                rs.getInt("id"),
                rs.getString("member_name"),
                PlanType.valueOf(rs.getString("plan_type")),
                rs.getDouble("price"),
                rs.getInt("remaining_visits"),
                rs.getBoolean("active"));
    }
}
