package com.firstclub.membership.domain.activity;

import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.HashSet;
import java.util.Set;

public class MonthlyActivityBucket {

    private final YearMonth period;
    private int orderCount;
    private BigDecimal totalSpend;
    private final Set<String> cohorts;

    public MonthlyActivityBucket(YearMonth period) {
        this.period = period;
        this.orderCount = 0;
        this.totalSpend = BigDecimal.ZERO;
        this.cohorts = new HashSet<>();
    }

    public void applyOrderPlaced(BigDecimal amount) {
        this.orderCount++;
        this.totalSpend = this.totalSpend.add(amount != null ? amount : BigDecimal.ZERO);
    }

    public void applyOrderCancelled(BigDecimal amount) {
        this.orderCount = Math.max(0, this.orderCount - 1);
        if (amount != null) {
            this.totalSpend = this.totalSpend.subtract(amount);
            // Ensure spend doesn't go negative
            if (this.totalSpend.compareTo(BigDecimal.ZERO) < 0) {
                this.totalSpend = BigDecimal.ZERO;
            }
        }
    }

    public void addCohorts(Set<String> newCohorts) {
        if (newCohorts != null) {
            this.cohorts.addAll(newCohorts);
        }
    }

    public YearMonth getPeriod() {
        return period;
    }

    public int getOrderCount() {
        return orderCount;
    }

    public BigDecimal getTotalSpend() {
        return totalSpend;
    }

    public Set<String> getCohorts() {
        return Set.copyOf(cohorts);
    }
}
