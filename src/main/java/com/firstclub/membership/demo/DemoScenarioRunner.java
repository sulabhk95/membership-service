package com.firstclub.membership.demo;

import com.firstclub.membership.domain.activity.ActivityEvent;
import com.firstclub.membership.domain.activity.ActivityEventType;
import com.firstclub.membership.domain.activity.EventId;
import com.firstclub.membership.domain.plan.PlanId;
import com.firstclub.membership.domain.subscription.Subscription;
import com.firstclub.membership.domain.subscription.UserId;
import com.firstclub.membership.domain.tier.TierId;
import com.firstclub.membership.domain.tier.TierLevel;
import com.firstclub.membership.exception.AlreadySubscribedException;
import com.firstclub.membership.service.MembershipQueryService;
import com.firstclub.membership.service.MembershipQueryService.MembershipView;
import com.firstclub.membership.service.SubscriptionService;
import com.firstclub.membership.service.TieringService;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;

@Component
public class DemoScenarioRunner {

    private static final PlanId MONTHLY = PlanId.of("plan-monthly");
    private static final TierId SILVER = TierId.of("tier-silver");
    private static final TierId GOLD = TierId.of("tier-gold");
    private static final TierId PLATINUM = TierId.of("tier-platinum");

    private final TieringService tieringService;
    private final SubscriptionService subscriptionService;
    private final MembershipQueryService membershipQueryService;

    public DemoScenarioRunner(TieringService tieringService,
                               SubscriptionService subscriptionService,
                               MembershipQueryService membershipQueryService) {
        this.tieringService = tieringService;
        this.subscriptionService = subscriptionService;
        this.membershipQueryService = membershipQueryService;
    }

    public List<ScenarioResult> runAll() {
        return List.of(
                run("Earn SILVER after placing one order",                    this::earnSilverAfterOneOrder),
                run("Earn GOLD via spend >= Rs.5000 in current month",        this::earnGoldViaSpend),
                run("Earn PLATINUM via VIP cohort assignment",                this::earnPlatinumViaCohortAssignment),
                run("Paid tier acts as floor when activity is low",           this::paidTierActsAsFloor),
                run("Earned tier lifts above paid tier floor",                this::earnedTierLiftsAbovePaidFloor),
                run("Same event processed only once (idempotency)",           this::sameEventIsIdempotent),
                run("Second subscription for same user is rejected",          this::duplicateSubscriptionIsRejected),
                run("Cancellation retains original expiry date",              this::cancelRetainsExpiryDate),
                run("Upgrade moves subscription to a higher tier",            this::upgradeMovesToHigherTier),
                run("Downgrade moves subscription to a lower tier",           this::downgradeMovesToLowerTier)
        );
    }

    private String earnSilverAfterOneOrder() {
        String userId = newUserId();
        placeOrder(userId, 500);

        MembershipView view = getMembership(userId);
        check(view.earnedTier() == TierLevel.SILVER,
                "expected SILVER, got " + view.earnedTier());
        return userId;
    }

    private String earnGoldViaSpend() {
        String userId = newUserId();
        placeOrder(userId, 6000);

        MembershipView view = getMembership(userId);
        check(view.earnedTier() == TierLevel.GOLD,
                "expected GOLD, got " + view.earnedTier());
        return userId;
    }

    private String earnPlatinumViaCohortAssignment() {
        String userId = newUserId();
        assignCohorts(userId, "VIP");

        MembershipView view = getMembership(userId);
        check(view.earnedTier() == TierLevel.PLATINUM,
                "expected PLATINUM, got " + view.earnedTier());
        return userId;
    }

    private String paidTierActsAsFloor() {
        String userId = newUserId();
        subscriptionService.subscribe(UserId.of(userId), MONTHLY, GOLD);

        MembershipView view = getMembership(userId);
        check(view.paidTier() == TierLevel.GOLD,
                "expected paidTier GOLD, got " + view.paidTier());
        check(view.earnedTier() == TierLevel.NONE,
                "expected earnedTier NONE, got " + view.earnedTier());
        check(view.effectiveTier() == TierLevel.GOLD,
                "expected effectiveTier GOLD (floor), got " + view.effectiveTier());
        return userId;
    }

    private String earnedTierLiftsAbovePaidFloor() {
        String userId = newUserId();
        subscriptionService.subscribe(UserId.of(userId), MONTHLY, SILVER);
        placeOrder(userId, 6000); // earns GOLD (>= Rs.5000)

        MembershipView view = getMembership(userId);
        check(view.paidTier() == TierLevel.SILVER,
                "expected paidTier SILVER, got " + view.paidTier());
        check(view.earnedTier() == TierLevel.GOLD,
                "expected earnedTier GOLD, got " + view.earnedTier());
        check(view.effectiveTier() == TierLevel.GOLD,
                "expected effectiveTier GOLD (earned lifted above paid), got " + view.effectiveTier());
        return userId;
    }

    private String sameEventIsIdempotent() {
        String userId = newUserId();
        // Rs.2600: earns SILVER (>= 1 order), but NOT GOLD (< Rs.5000 threshold).
        // If the event is counted twice: Rs.5200 >= Rs.5000 → would earn GOLD.
        // Idempotency holds if earnedTier stays SILVER.
        EventId fixedEventId = EventId.of("idempotency-test-" + userId);
        ActivityEvent event = new ActivityEvent(
                fixedEventId, UserId.of(userId), ActivityEventType.ORDER_PLACED,
                Instant.now(), BigDecimal.valueOf(2600), Set.of());

        tieringService.processEvent(event);
        tieringService.processEvent(event);

        MembershipView view = getMembership(userId);
        check(view.earnedTier() == TierLevel.SILVER,
                "expected SILVER (idempotent), but got " + view.earnedTier() + " — event was double-counted");
        return userId;
    }

    private String duplicateSubscriptionIsRejected() {
        String userId = newUserId();
        subscriptionService.subscribe(UserId.of(userId), MONTHLY, SILVER);
        try {
            subscriptionService.subscribe(UserId.of(userId), MONTHLY, SILVER);
            throw new IllegalStateException("Expected AlreadySubscribedException but second subscribe succeeded");
        } catch (AlreadySubscribedException e) {
            // second subscribe correctly rejected
        }
        return userId;
    }

    private String cancelRetainsExpiryDate() {
        String userId = newUserId();
        Subscription sub = subscriptionService.subscribe(UserId.of(userId), MONTHLY, SILVER);
        Instant expiresAtBeforeCancel = sub.getExpiresAt();

        Subscription cancelled = subscriptionService.cancel(sub.getId());

        check(cancelled.getStatus().name().equals("CANCELLED"),
                "expected CANCELLED, got " + cancelled.getStatus());
        check(cancelled.getExpiresAt().equals(expiresAtBeforeCancel),
                "expiresAt changed after cancel — benefits window was modified");
        return userId;
    }

    private String upgradeMovesToHigherTier() {
        String userId = newUserId();
        Subscription sub = subscriptionService.subscribe(UserId.of(userId), MONTHLY, SILVER);
        subscriptionService.upgrade(sub.getId(), GOLD);

        MembershipView view = getMembership(userId);
        check(view.paidTier() == TierLevel.GOLD,
                "expected paidTier GOLD after upgrade, got " + view.paidTier());
        return userId;
    }

    private String downgradeMovesToLowerTier() {
        String userId = newUserId();
        Subscription sub = subscriptionService.subscribe(UserId.of(userId), MONTHLY, GOLD);
        subscriptionService.downgrade(sub.getId(), SILVER);

        MembershipView view = getMembership(userId);
        check(view.paidTier() == TierLevel.SILVER,
                "expected paidTier SILVER after downgrade, got " + view.paidTier());
        return userId;
    }

    private ScenarioResult run(String name, Supplier<String> scenario) {
        String userId = null;
        try {
            userId = scenario.get();
            return ScenarioResult.pass(name, userId);
        } catch (Exception e) {
            return ScenarioResult.fail(name, userId, e.getMessage());
        }
    }

    private void placeOrder(String userId, long amount) {
        tieringService.processEvent(new ActivityEvent(
                EventId.generate(), UserId.of(userId), ActivityEventType.ORDER_PLACED,
                Instant.now(), BigDecimal.valueOf(amount), Set.of()));
    }

    private void assignCohorts(String userId, String... cohorts) {
        tieringService.processEvent(new ActivityEvent(
                EventId.generate(), UserId.of(userId), ActivityEventType.COHORT_ASSIGNED,
                Instant.now(), null, Set.of(cohorts)));
    }

    private MembershipView getMembership(String userId) {
        return membershipQueryService.getMembership(UserId.of(userId));
    }

    private static String newUserId() {
        return "demo-" + UUID.randomUUID();
    }

    private static void check(boolean condition, String failMessage) {
        if (!condition) throw new IllegalStateException(failMessage);
    }
}
