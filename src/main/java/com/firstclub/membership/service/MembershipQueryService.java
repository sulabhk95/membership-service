package com.firstclub.membership.service;

import com.firstclub.membership.domain.activity.UserActivity;
import com.firstclub.membership.domain.subscription.Subscription;
import com.firstclub.membership.domain.subscription.UserId;
import com.firstclub.membership.domain.tier.MembershipTier;
import com.firstclub.membership.domain.tier.TierLevel;
import com.firstclub.membership.repository.SubscriptionRepository;
import com.firstclub.membership.repository.TierRepository;
import com.firstclub.membership.repository.UserActivityRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
public class MembershipQueryService {

    private static final Logger log = LoggerFactory.getLogger(MembershipQueryService.class);

    private final SubscriptionRepository subscriptionRepository;
    private final TierRepository tierRepository;
    private final UserActivityRepository userActivityRepository;

    public MembershipQueryService(SubscriptionRepository subscriptionRepository,
                                   TierRepository tierRepository,
                                   UserActivityRepository userActivityRepository) {
        this.subscriptionRepository = subscriptionRepository;
        this.tierRepository = tierRepository;
        this.userActivityRepository = userActivityRepository;
    }

    public MembershipView getMembership(UserId userId) {
        Optional<Subscription> subscriptionOpt = subscriptionRepository.findActiveByUserId(userId);

        if (subscriptionOpt.isEmpty()) {
            subscriptionRepository.findByUserId(userId).stream()
                    .filter(s -> s.getStatus().name().equals("ACTIVE") && !s.isActive())
                    .forEach(s -> {
                        s.expire();
                        subscriptionRepository.save(s);
                        log.info("Lazily expired subscription {} for user {}", s.getId(), userId);
                    });
            subscriptionOpt = subscriptionRepository.findActiveByUserId(userId);
        }

        TierLevel paidTier = TierLevel.NONE;
        MembershipTier paidMembershipTier = null;
        Subscription activeSubscription = null;

        if (subscriptionOpt.isPresent()) {
            activeSubscription = subscriptionOpt.get();
            Optional<MembershipTier> tierOpt = tierRepository.findById(activeSubscription.getTierId());
            if (tierOpt.isPresent()) {
                paidMembershipTier = tierOpt.get();
                paidTier = paidMembershipTier.getLevel();
            }
        }

        TierLevel earnedTier = userActivityRepository.findByUserId(userId)
                .map(UserActivity::getEarnedTier)
                .orElse(TierLevel.NONE);

        MembershipTier earnedMembershipTier = null;
        if (earnedTier != TierLevel.NONE) {
            earnedMembershipTier = tierRepository.findByLevel(earnedTier).orElse(null);
        }

        TierLevel effectiveTier = paidTier.rank() >= earnedTier.rank() ? paidTier : earnedTier;

        MembershipTier effectiveMembershipTier = null;
        if (effectiveTier != TierLevel.NONE) {
            effectiveMembershipTier = tierRepository.findByLevel(effectiveTier).orElse(null);
        }

        return new MembershipView(
                userId,
                activeSubscription,
                paidTier,
                paidMembershipTier,
                earnedTier,
                earnedMembershipTier,
                effectiveTier,
                effectiveMembershipTier
        );
    }

    public TierLevel getEligibleTier(UserId userId) {
        return userActivityRepository.findByUserId(userId)
                .map(UserActivity::getEarnedTier)
                .orElse(TierLevel.NONE);
    }

    public record MembershipView(
            UserId userId,
            Subscription activeSubscription,
            TierLevel paidTier,
            MembershipTier paidMembershipTier,
            TierLevel earnedTier,
            MembershipTier earnedMembershipTier,
            TierLevel effectiveTier,
            MembershipTier effectiveMembershipTier
    ) {}
}
