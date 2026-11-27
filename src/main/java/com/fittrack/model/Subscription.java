package com.fittrack.model;

import java.util.Objects;

/**
 * Модел на абонаментна карта на клиент на спортната зала.
 */
public class Subscription {

    private int id;
    private String memberName;
    private PlanType planType;
    private double price;
    private int remainingVisits;
    private boolean active;

    /**
     * Конструктор за нов запис (без id — генерира се от базата данни).
     */
    public Subscription(String memberName, PlanType planType, double price,
                        int remainingVisits, boolean active) {
        this.memberName = memberName;
        this.planType = planType;
        this.price = price;
        this.remainingVisits = remainingVisits;
        this.active = active;
    }

    /**
     * Пълен конструктор (за заредени от базата записи, с id).
     */
    public Subscription(int id, String memberName, PlanType planType, double price,
                        int remainingVisits, boolean active) {
        this.id = id;
        this.memberName = memberName;
        this.planType = planType;
        this.price = price;
        this.remainingVisits = remainingVisits;
        this.active = active;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getMemberName() {
        return memberName;
    }

    public void setMemberName(String memberName) {
        this.memberName = memberName;
    }

    public PlanType getPlanType() {
        return planType;
    }

    public void setPlanType(PlanType planType) {
        this.planType = planType;
    }

    public double getPrice() {
        return price;
    }

    public void setPrice(double price) {
        this.price = price;
    }

    public int getRemainingVisits() {
        return remainingVisits;
    }

    public void setRemainingVisits(int remainingVisits) {
        this.remainingVisits = remainingVisits;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Subscription that)) {
            return false;
        }
        return id == that.id
                && Double.compare(that.price, price) == 0
                && remainingVisits == that.remainingVisits
                && active == that.active
                && Objects.equals(memberName, that.memberName)
                && planType == that.planType;
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, memberName, planType, price, remainingVisits, active);
    }

    @Override
    public String toString() {
        return "Subscription{" +
                "id=" + id +
                ", memberName='" + memberName + '\'' +
                ", planType=" + planType +
                ", price=" + price +
                ", remainingVisits=" + remainingVisits +
                ", active=" + active +
                '}';
    }
}
