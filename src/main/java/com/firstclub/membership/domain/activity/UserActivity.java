package com.firstclub.membership.domain.activity;

import com.firstclub.membership.domain.subscription.UserId;
import com.firstclub.membership.domain.tier.TierLevel;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.YearMonth;
import java.time.ZoneOffset;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

public class UserActivity {

    private final UserId userId;
    private TierLevel earnedTier;
    private final Map<YearMonth, MonthlyActivityBucket> buckets;
    private long version;
    private Instant lastEvaluatedAt;

    private UserActivity(UserId userId, TierLevel earnedTier, long version) {
        this.userId = userId;
        this.earnedTier = earnedTier;
        this.buckets = new HashMap<>();
        this.version = version;
        this.lastEvaluatedAt = Instant.now();
    }

    public static UserActivity empty(UserId userId) {
        return new UserActivity(userId, TierLevel.NONE, 0L);
    }

    public void apply(ActivityEvent event) {
        YearMonth period = event.period();
        MonthlyActivityBucket bucket = buckets.computeIfAbsent(period, MonthlyActivityBucket::new);

        switch (event.type()) {
            case ORDER_PLACED -> bucket.applyOrderPlaced(event.amount());
            case ORDER_CANCELLED -> bucket.applyOrderCancelled(event.amount());
            case COHORT_ASSIGNED -> bucket.addCohorts(event.cohorts());
        }
    }

    public TierEvaluationContext toEvaluationContext() {
        YearMonth now = YearMonth.now(ZoneOffset.UTC);
        YearMonth prev = now.minusMonths(1);

        MonthlyActivityBucket currentBucket = buckets.getOrDefault(now, new MonthlyActivityBucket(now));
        MonthlyActivityBucket prevBucket = buckets.getOrDefault(prev, new MonthlyActivityBucket(prev));

        int orderCountCurrentMonth = currentBucket.getOrderCount();
        int orderCountRolling30d = currentBucket.getOrderCount() + prevBucket.getOrderCount();

        BigDecimal spendCurrentMonth = currentBucket.getTotalSpend();
        BigDecimal spendRolling30d = currentBucket.getTotalSpend().add(prevBucket.getTotalSpend());

        Set<String> allCohorts = new HashSet<>();
        allCohorts.addAll(currentBucket.getCohorts());
        allCohorts.addAll(prevBucket.getCohorts());

        return new TierEvaluationContext(
                userId,
                orderCountCurrentMonth,
                orderCountRolling30d,
                spendCurrentMonth,
                spendRolling30d,
                Set.copyOf(allCohorts)
        );
    }

    public UserId getUserId() {
        return userId;
    }

    public TierLevel getEarnedTier() {
        return earnedTier;
    }

    public void setEarnedTier(TierLevel earnedTier) {
        this.earnedTier = earnedTier;
    }

    public Map<YearMonth, MonthlyActivityBucket> getBuckets() {
        return Map.copyOf(buckets);
    }

    public long getVersion() {
        return version;
    }

    public void setVersion(long version) {
        this.version = version;
    }

    public Instant getLastEvaluatedAt() {
        return lastEvaluatedAt;
    }

    public void setLastEvaluatedAt(Instant lastEvaluatedAt) {
        this.lastEvaluatedAt = lastEvaluatedAt;
    }
}
