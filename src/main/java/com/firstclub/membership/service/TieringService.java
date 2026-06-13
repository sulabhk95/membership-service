package com.firstclub.membership.service;

import com.firstclub.membership.config.MembershipProperties;
import com.firstclub.membership.domain.activity.ActivityEvent;
import com.firstclub.membership.domain.activity.TierEvaluationContext;
import com.firstclub.membership.domain.activity.UserActivity;
import com.firstclub.membership.domain.subscription.UserId;
import com.firstclub.membership.domain.tier.MembershipTier;
import com.firstclub.membership.domain.tier.TierLevel;
import com.firstclub.membership.evaluator.TierEvaluator;
import com.firstclub.membership.exception.OptimisticLockException;
import com.firstclub.membership.repository.ProcessedEventRepository;
import com.firstclub.membership.repository.TierRepository;
import com.firstclub.membership.repository.UserActivityRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.function.Supplier;

@Service
public class TieringService {

    private static final Logger log = LoggerFactory.getLogger(TieringService.class);

    private final UserActivityRepository userActivityRepository;
    private final ProcessedEventRepository processedEventRepository;
    private final TierRepository tierRepository;
    private final TierEvaluator tierEvaluator;
    private final MembershipProperties properties;

    public TieringService(UserActivityRepository userActivityRepository,
                          ProcessedEventRepository processedEventRepository,
                          TierRepository tierRepository,
                          TierEvaluator tierEvaluator,
                          MembershipProperties properties) {
        this.userActivityRepository = userActivityRepository;
        this.processedEventRepository = processedEventRepository;
        this.tierRepository = tierRepository;
        this.tierEvaluator = tierEvaluator;
        this.properties = properties;
    }

    public void processEvent(ActivityEvent event) {
        withRetry(() -> doProcessEvent(event));
    }

    public TierLevel reevaluate(UserId userId) {
        return withRetry(() -> doReevaluate(userId));
    }

    public TierLevel getEarnedTier(UserId userId) {
        return userActivityRepository.findByUserId(userId)
                .map(UserActivity::getEarnedTier)
                .orElse(TierLevel.NONE);
    }

    private Void doProcessEvent(ActivityEvent event) {
        if (processedEventRepository.isProcessed(event.eventId())) {
            log.info("Event {} already processed, skipping", event.eventId());
            return null;
        }

        UserActivity activity = userActivityRepository.findByUserId(event.userId())
                .orElseGet(() -> UserActivity.empty(event.userId()));

        long version = activity.getVersion();
        activity.apply(event);

        TierLevel newEarnedTier = tierEvaluator.evaluate(activity.toEvaluationContext(), getTiersDescending());
        TierLevel previousTier  = activity.getEarnedTier();
        if (!newEarnedTier.equals(previousTier)) {
            activity.setEarnedTier(newEarnedTier);
            log.info("User {} earned tier changed: {} → {}", event.userId(), previousTier, newEarnedTier);
        }

        userActivityRepository.save(activity, version);
        processedEventRepository.markProcessed(event.eventId());
        return null;
    }

    private TierLevel doReevaluate(UserId userId) {
        UserActivity activity = userActivityRepository.findByUserId(userId)
                .orElseGet(() -> UserActivity.empty(userId));

        long version = activity.getVersion();

        TierLevel newEarnedTier = tierEvaluator.evaluate(activity.toEvaluationContext(), getTiersDescending());
        TierLevel previousTier  = activity.getEarnedTier();
        if (!newEarnedTier.equals(previousTier)) {
            activity.setEarnedTier(newEarnedTier);
            log.info("User {} earned tier re-evaluated: {} → {}", userId, previousTier, newEarnedTier);
        }

        activity.setLastEvaluatedAt(Instant.now());
        userActivityRepository.save(activity, version);
        return newEarnedTier;
    }

    private void withRetry(Runnable op) {
        withRetry(() -> { op.run(); return null; });
    }

    private <T> T withRetry(Supplier<T> op) {
        int max = properties.getOptimisticLockRetries();
        for (int attempt = 1; attempt <= max; attempt++) {
            try {
                return op.get();
            } catch (OptimisticLockException e) {
                if (attempt == max) throw e;
                log.warn("Optimistic lock conflict, retrying ({}/{})", attempt, max);
            }
        }
        throw new IllegalStateException("unreachable");
    }

    private List<MembershipTier> getTiersDescending() {
        return tierRepository.findAll().stream()
                .sorted(Comparator.comparingInt(MembershipTier::getRank).reversed())
                .toList();
    }
}
