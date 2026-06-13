package com.firstclub.membership.service;

import com.firstclub.membership.domain.activity.TierEvaluationContext;
import com.firstclub.membership.domain.activity.UserActivity;
import com.firstclub.membership.domain.plan.MembershipPlan;
import com.firstclub.membership.domain.plan.PlanId;
import com.firstclub.membership.domain.subscription.Subscription;
import com.firstclub.membership.domain.subscription.SubscriptionId;
import com.firstclub.membership.domain.subscription.UserId;
import com.firstclub.membership.domain.tier.MembershipTier;
import com.firstclub.membership.domain.tier.TierId;
import com.firstclub.membership.exception.AlreadySubscribedException;
import com.firstclub.membership.exception.PlanNotFoundException;
import com.firstclub.membership.exception.SubscriptionNotFoundException;
import com.firstclub.membership.exception.TierNotFoundException;
import com.firstclub.membership.exception.TierNotEligibleException;
import com.firstclub.membership.repository.PlanRepository;
import com.firstclub.membership.repository.SubscriptionRepository;
import com.firstclub.membership.repository.TierRepository;
import com.firstclub.membership.repository.UserActivityRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Optional;

@Service
public class SubscriptionService {

    private static final Logger log = LoggerFactory.getLogger(SubscriptionService.class);

    private final SubscriptionRepository subscriptionRepository;
    private final PlanRepository planRepository;
    private final TierRepository tierRepository;
    private final UserActivityRepository userActivityRepository;

    public SubscriptionService(SubscriptionRepository subscriptionRepository,
                               PlanRepository planRepository,
                               TierRepository tierRepository,
                               UserActivityRepository userActivityRepository) {
        this.subscriptionRepository = subscriptionRepository;
        this.planRepository = planRepository;
        this.tierRepository = tierRepository;
        this.userActivityRepository = userActivityRepository;
    }

    public Subscription subscribe(UserId userId, PlanId planId, TierId tierId) {
        if (subscriptionRepository.findActiveByUserId(userId).isPresent()) {
            throw new AlreadySubscribedException(userId.value());
        }

        MembershipPlan plan = planRepository.findById(planId)
                .orElseThrow(() -> new PlanNotFoundException(planId.value()));

        MembershipTier tier = tierRepository.findById(tierId)
                .orElseThrow(() -> new TierNotFoundException(tierId.value()));

        if (tier.isEnforceEligibilityForPurchase()) {
            TierEvaluationContext snapshot = getUserSnapshot(userId);
            if (tier.getEligibilityRule() != null && !tier.getEligibilityRule().isSatisfiedBy(snapshot)) {
                throw new TierNotEligibleException(userId.value(), tier.getName());
            }
        }

        Instant expiresAt = Instant.now().plus(plan.getDuration());
        Subscription subscription = new Subscription(userId, planId, tierId, expiresAt);
        subscription = subscriptionRepository.save(subscription);

        log.info("User {} subscribed to plan {} at tier {}", userId, planId, tierId);
        return subscription;
    }

    public Subscription upgrade(SubscriptionId subscriptionId, TierId newTierId) {
        Subscription subscription = subscriptionRepository.findById(subscriptionId)
                .orElseThrow(() -> new SubscriptionNotFoundException(subscriptionId.value()));

        if (!subscription.isActive()) {
            throw new IllegalStateException("Cannot upgrade an inactive subscription");
        }

        MembershipTier newTier = tierRepository.findById(newTierId)
                .orElseThrow(() -> new TierNotFoundException(newTierId.value()));

        TierId currentTierId = subscription.getTierId();
        MembershipTier currentTier = tierRepository.findById(currentTierId)
                .orElseThrow(() -> new TierNotFoundException(currentTierId.value()));

        if (newTier.getRank() <= currentTier.getRank()) {
            throw new IllegalArgumentException("New tier must be higher rank than current tier for upgrade");
        }

        if (newTier.isEnforceEligibilityForPurchase()) {
            TierEvaluationContext snapshot = getUserSnapshot(subscription.getUserId());
            if (newTier.getEligibilityRule() != null && !newTier.getEligibilityRule().isSatisfiedBy(snapshot)) {
                throw new TierNotEligibleException(subscription.getUserId().value(), newTier.getName());
            }
        }

        subscription.upgrade(newTierId);
        subscription = subscriptionRepository.save(subscription);

        log.info("Subscription {} upgraded to tier {}", subscriptionId, newTierId);
        return subscription;
    }

    public Subscription downgrade(SubscriptionId subscriptionId, TierId newTierId) {
        Subscription subscription = subscriptionRepository.findById(subscriptionId)
                .orElseThrow(() -> new SubscriptionNotFoundException(subscriptionId.value()));

        if (!subscription.isActive()) {
            throw new IllegalStateException("Cannot downgrade an inactive subscription");
        }

        MembershipTier newTier = tierRepository.findById(newTierId)
                .orElseThrow(() -> new TierNotFoundException(newTierId.value()));

        TierId currentTierId = subscription.getTierId();
        MembershipTier currentTier = tierRepository.findById(currentTierId)
                .orElseThrow(() -> new TierNotFoundException(currentTierId.value()));

        if (newTier.getRank() >= currentTier.getRank()) {
            throw new IllegalArgumentException("New tier must be lower rank than current tier for downgrade");
        }

        subscription.downgrade(newTierId);
        subscription = subscriptionRepository.save(subscription);

        log.info("Subscription {} downgraded to tier {}", subscriptionId, newTierId);
        return subscription;
    }

    public Subscription cancel(SubscriptionId subscriptionId) {
        Subscription subscription = subscriptionRepository.findById(subscriptionId)
                .orElseThrow(() -> new SubscriptionNotFoundException(subscriptionId.value()));

        if (!subscription.isActive()) {
            throw new IllegalStateException("Cannot cancel an inactive subscription");
        }

        subscription.cancel();
        subscription = subscriptionRepository.save(subscription);

        log.info("Subscription {} cancelled", subscriptionId);
        return subscription;
    }

    public Subscription findById(SubscriptionId subscriptionId) {
        return subscriptionRepository.findById(subscriptionId)
                .orElseThrow(() -> new SubscriptionNotFoundException(subscriptionId.value()));
    }

    private TierEvaluationContext getUserSnapshot(UserId userId) {
        return userActivityRepository.findByUserId(userId)
                .map(UserActivity::toEvaluationContext)
                .orElseGet(() -> UserActivity.empty(userId).toEvaluationContext());
    }
}
