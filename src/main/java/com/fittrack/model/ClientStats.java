package com.fittrack.model;

/**
 * Агрегирана статистика по клиент (за изгледа „Клиенти“).
 */
public class ClientStats {

    private final String memberName;
    private final int subscriptionCount;
    private final int totalRemainingVisits;
    private final long totalVisits;

    public ClientStats(String memberName, int subscriptionCount, int totalRemainingVisits, long totalVisits) {
        this.memberName = memberName;
        this.subscriptionCount = subscriptionCount;
        this.totalRemainingVisits = totalRemainingVisits;
        this.totalVisits = totalVisits;
    }

    public String getMemberName() {
        return memberName;
    }

    public int getSubscriptionCount() {
        return subscriptionCount;
    }

    public int getTotalRemainingVisits() {
        return totalRemainingVisits;
    }

    public long getTotalVisits() {
        return totalVisits;
    }

    @Override
    public String toString() {
        return "ClientStats{" + memberName + ", subs=" + subscriptionCount + ", visits=" + totalVisits + '}';
    }
}
