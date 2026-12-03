package com.fittrack.model;

import java.time.LocalDateTime;

/**
 * Един запис от историята на посещенията (таблица visits + името на клиента).
 */
public class VisitRecord {

    private final int id;
    private final int subscriptionId;
    private final String memberName;
    private final PlanType planType;
    private final LocalDateTime visitedAt;

    public VisitRecord(int id, int subscriptionId, String memberName, PlanType planType, LocalDateTime visitedAt) {
        this.id = id;
        this.subscriptionId = subscriptionId;
        this.memberName = memberName;
        this.planType = planType;
        this.visitedAt = visitedAt;
    }

    public int getId() {
        return id;
    }

    public int getSubscriptionId() {
        return subscriptionId;
    }

    public String getMemberName() {
        return memberName;
    }

    public PlanType getPlanType() {
        return planType;
    }

    public LocalDateTime getVisitedAt() {
        return visitedAt;
    }

    @Override
    public String toString() {
        return "VisitRecord{id=" + id + ", member='" + memberName + "', at=" + visitedAt + '}';
    }
}
