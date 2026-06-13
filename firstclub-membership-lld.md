# FirstClub Membership Program — Low-Level Design

## 1. Problem Scope (Narrowed)

A single Java service, in-memory storage, extensible to persistence via repository interfaces.

**In scope:**
- Membership plans (Monthly / Quarterly / Yearly) with pricing
- Tiers (Silver < Gold < Platinum) with configurable perks (descriptive metadata only — no checkout logic)
- Dual-path tier resolution: paid tier (floor) + earned tier (activity-based lift)
- Activity event ingestion → windowed aggregation → automatic tier evaluation
- Upgrade via payment API and via activity crossing thresholds
- Downgrade / cancel subscription
- Scheduled and on-demand tier re-evaluation
- Concurrency safety (per-user locking + optimistic versioning)

**Explicitly out of scope:**
- Checkout / discount application (perks are display metadata only)
- Payment gateway integration
- Proration on plan changes
- Notifications / email (domain events provide the seam; consumers are out of scope)
- Persistent storage implementation (interfaces provided; in-memory impls only)
- Distributed locking / multi-node deployment
- Full event sourcing infrastructure (snapshots, event store, replay tooling)

---

## 2. Core Domain Rule

```
effectiveTier = max(paidTier.rank, earnedTier.rank)
```

- Paying for a tier sets a **floor** — the user never drops below what they paid for.
- Activity can **lift** the effective tier above the paid floor.
- Activity can never **drop** the tier below the paid floor.
- If a subscription expires, `paidTier` falls back to `NONE` (rank 0); only `earnedTier` applies.

---

## 3. Entities and Value Objects

### 3.1 MembershipPlan

```java
class MembershipPlan {
    PlanId id;
    PlanType type;          // MONTHLY, QUARTERLY, YEARLY
    Money price;            // BigDecimal amount + Currency
    Duration duration;      // e.g. 30 days, 90 days, 365 days
}
```

Config-driven. New cadence = new row, no code change.

---

### 3.2 MembershipTier

```java
class MembershipTier {
    TierId id;
    TierLevel level;        // NONE(0), SILVER(1), GOLD(2), PLATINUM(3)
    int rank;               // integer — enables inserting new tiers without enum reorder
    List<Perk> perks;       // descriptive metadata only
    TierSpecification eligibilitySpec;   // composite specification (see §6)
    boolean enforceEligibilityForPurchase; // config flag
}
```

`rank` is an integer, not enum ordinal — inserting DIAMOND above PLATINUM is a config row.

---

### 3.3 Perk (renamed from Benefit)

```java
class Perk {
    PerkType type;          // FREE_DELIVERY, EXTRA_DISCOUNT, EARLY_ACCESS, PRIORITY_SUPPORT
    Map<String, Object> attributes;  // e.g. {discountPercent: 10, eligibleCategories: [...]}
    String displayLabel;
}
```

Pure descriptive data. No behavior, no applicator.

---

### 3.4 Subscription

```java
class Subscription {
    SubscriptionId id;
    UserId userId;
    MembershipPlan plan;
    MembershipTier paidTier;
    SubscriptionStatus status;   // ACTIVE, CANCELLED, EXPIRED
    Instant startAt;
    Instant expiresAt;
    long version;                // optimistic lock field
}
```

One ACTIVE subscription per user — enforced as an invariant in `SubscriptionService`.

---

### 3.5 UserActivity — the central Aggregate

```java
class UserActivity {
    UserId userId;
    Map<YearMonth, MonthlyActivityBucket> buckets;  // Option B: bucketed windowed metrics
    Set<String> cohorts;
    TierLevel earnedTier;
    Instant lastEvaluatedAt;
    long version;                // optimistic lock field
}

class MonthlyActivityBucket {
    YearMonth period;
    int orderCount;
    BigDecimal totalSpend;
}
```

**Source of truth** for activity-derived state. Not a projection — it IS the aggregate.

**Why buckets (Option B), not a raw-event map (Option A):**
- Bounded memory regardless of order volume (2–3 buckets in RAM at any time).
- Trivially serializable to a `Map<period, {count, sum}>` JSON column or child table.
- O(1) evaluation: sum the relevant buckets, compare to threshold.
- No full-history replay needed; new events increment the current bucket.

**Retention rule:** keep buckets covering `max(idempotency horizon, longest evaluation window)`.
For a 30-day rolling spend criterion, retain the current month + previous month. This is the single structure that handles both dedup rebuildability and evaluation correctness after restart.

---

### 3.6 ActivityEvent

```java
class ActivityEvent {
    EventId eventId;        // UUID — idempotency key
    UserId userId;
    ActivityEventType type; // ORDER_PLACED, ORDER_CANCELLED, COHORT_ASSIGNED
    BigDecimal amount;      // for ORDER_PLACED / ORDER_CANCELLED (negative for cancels)
    Set<String> cohorts;    // for COHORT_ASSIGNED
    YearMonth period;       // derived from occurredAt on ingestion
    Instant occurredAt;
}
```

Immutable value object. `eventId` is the dedup handle.

---

### 3.7 EarnedStatus

```java
class EarnedStatus {
    UserId userId;
    TierLevel earnedTier;
    Instant computedAt;
    Instant validUntil;     // grace period — prevents flapping at threshold boundaries
}
```

Stored separately so it can be queried without loading the full activity aggregate.

---

## 4. Repository Interfaces (Persistence Seam)

```java
interface PlanRepository {
    List<MembershipPlan> findAll();
    Optional<MembershipPlan> findById(PlanId id);
}

interface TierRepository {
    List<MembershipTier> findAllOrderedByRank();
    Optional<MembershipTier> findByLevel(TierLevel level);
}

interface SubscriptionRepository {
    Optional<Subscription> findActiveByUserId(UserId userId);
    void save(Subscription subscription);           // insert or update (version check)
    void save(Subscription subscription, long expectedVersion);  // optimistic lock overload
}

interface UserActivityRepository {
    Optional<UserActivity> findByUserId(UserId userId);
    void save(UserActivity activity);
    void save(UserActivity activity, long expectedVersion);
}

interface ProcessedEventRepository {
    boolean isProcessed(EventId eventId);
    void markProcessed(EventId eventId);
}

interface EarnedStatusRepository {
    Optional<EarnedStatus> findByUserId(UserId userId);
    void save(EarnedStatus status);
}
```

All implementations in `infrastructure.inmemory.*`. Swap for JPA/JDBC impls behind the same interfaces with zero domain-layer changes.

---

## 5. Activity Event Pipeline

```
ActivityEvent (with eventId)
    │
    ▼
TieringService.process(event)          ← acquires per-user lock
    │
    ├─► ProcessedEventRepository.isProcessed(eventId)
    │       └─ if true → discard (Idempotent Consumer pattern)
    │
    ├─► UserActivity.apply(event)      ← increments/decrements bucket for event.period
    │
    ├─► TierEvaluator.evaluate(activity, tierLadder)
    │       └─ walks tiers highest→lowest
    │          returns first tier whose TierSpecification.isSatisfiedBy(snapshot) == true
    │
    ├─► if earnedTier changed:
    │       └─ update activity.earnedTier
    │          emit TierUpgraded domain event (in-process publisher)
    │
    ├─► UserActivityRepository.save(activity, expectedVersion)
    │       └─ throws OptimisticLockException on version mismatch → caller retries
    │
    └─► ProcessedEventRepository.markProcessed(eventId)
```

**On-demand or scheduled re-evaluation** (no new event, window slid):

```
TieringService.reevaluate(userId)      ← same per-user lock
    │
    ├─► load UserActivity
    ├─► TierEvaluator.evaluate(...)
    ├─► if effectiveTier changed → save + emit
    └─► update lastEvaluatedAt
```

**Trigger asymmetry (important):**
- Upgrades are **event-driven** — happen immediately when an ORDER_PLACED arrives.
- Demotions are **time-driven** — happen via the scheduled sweep or explicit API call, because no event fires when a month rolls over and old spend falls out of window.

---

## 6. Specification Pattern — Tier Criteria

Source: Evans & Fowler, *"Specifications"* (2004). Each criterion is a `TierSpecification` with a single `isSatisfiedBy(UserActivitySnapshot)` method. Criteria compose via AND / OR / NOT.

```java
interface TierSpecification {
    boolean isSatisfiedBy(UserActivitySnapshot snapshot);

    default TierSpecification and(TierSpecification other) {
        return snapshot -> this.isSatisfiedBy(snapshot) && other.isSatisfiedBy(snapshot);
    }

    default TierSpecification or(TierSpecification other) {
        return snapshot -> this.isSatisfiedBy(snapshot) || other.isSatisfiedBy(snapshot);
    }

    default TierSpecification not() {
        return snapshot -> !this.isSatisfiedBy(snapshot);
    }
}
```

### Built-in Specifications

```java
// Order count over a rolling window
class MinOrderCountSpec implements TierSpecification {
    int threshold;
    Period window;   // e.g. ROLLING_30D, CURRENT_MONTH
    boolean isSatisfiedBy(UserActivitySnapshot s) { ... }
}

// Total spend over a rolling window
class MinMonthlySpendSpec implements TierSpecification {
    BigDecimal threshold;
    Period window;
    boolean isSatisfiedBy(UserActivitySnapshot s) { ... }
}

// Cohort membership
class InCohortSpec implements TierSpecification {
    Set<String> targetCohorts;
    boolean isSatisfiedBy(UserActivitySnapshot s) {
        return !Collections.disjoint(s.cohorts(), targetCohorts);
    }
}
```

### Example — Platinum eligibility config

```java
TierSpecification platinumSpec =
    new MinMonthlySpendSpec(50_000, CURRENT_MONTH)
        .or(new InCohortSpec(Set.of("VIP", "INFLUENCER")))
        .and(new MinOrderCountSpec(5, ROLLING_30D).not().not()); // double-not = no-op demo
```

New criterion type = one new class implementing `TierSpecification`. No change to `TierEvaluator`.

---

## 7. UserActivitySnapshot (read-only view for the evaluator)

```java
record UserActivitySnapshot(
    UserId userId,
    int orderCountCurrentMonth,
    int orderCountRolling30d,
    BigDecimal spendCurrentMonth,
    BigDecimal spendRolling30d,
    Set<String> cohorts
) {}
```

Built from `UserActivity.buckets` on demand. Keeps the evaluator side-effect-free and independently testable.

---

## 8. TierEvaluator (stateless Policy)

Source: Evans, *Domain-Driven Design* — Policy as a domain concept encapsulating a business rule.

```java
class TierEvaluator {

    // Walk tiers from highest rank to lowest.
    // Return the highest tier whose spec is satisfied, or NONE.
    TierLevel evaluate(UserActivitySnapshot snapshot, List<MembershipTier> tiersDescending) {
        return tiersDescending.stream()
            .filter(t -> t.eligibilitySpec().isSatisfiedBy(snapshot))
            .map(MembershipTier::level)
            .findFirst()
            .orElse(TierLevel.NONE);
    }
}
```

No state, no side effects. Can be tested with a snapshot and a tier list in isolation.

---

## 9. TieringService — Orchestrator

```java
class TieringService {

    // Per-user striped lock — serializes operations on one user without
    // blocking all users. Guava Striped<Lock> or ConcurrentHashMap<UserId, ReentrantLock>.
    private final Striped<ReentrantLock> userLocks = Striped.lock(256);

    void process(ActivityEvent event) {
        Lock lock = userLocks.get(event.userId());
        lock.lock();
        try {
            if (processedEventRepo.isProcessed(event.eventId())) return;  // idempotent

            UserActivity activity = activityRepo.findByUserId(event.userId())
                .orElseGet(() -> UserActivity.empty(event.userId()));

            activity.apply(event);   // mutate bucket only

            TierLevel newEarned = tierEvaluator.evaluate(
                activity.toSnapshot(),
                tierRepo.findAllOrderedByRank()
            );

            if (!newEarned.equals(activity.earnedTier())) {
                activity.updateEarnedTier(newEarned);
                eventPublisher.publish(new TierUpgraded(event.userId(), newEarned));
            }

            activityRepo.save(activity, activity.version());   // optimistic lock
            processedEventRepo.markProcessed(event.eventId());

        } finally {
            lock.unlock();
        }
    }

    void reevaluate(UserId userId) {
        Lock lock = userLocks.get(userId);
        lock.lock();
        try {
            UserActivity activity = activityRepo.findByUserId(userId).orElseReturn;
            // same evaluate → compare → save path as above, no new event
        } finally {
            lock.unlock();
        }
    }
}
```

---

## 10. SubscriptionService — Plan & Tier Purchase

```java
class SubscriptionService {

    void subscribe(UserId userId, PlanId planId, TierId tierId) {
        // Invariant: one ACTIVE subscription per user
        if (subscriptionRepo.findActiveByUserId(userId).isPresent())
            throw new AlreadySubscribedException(userId);

        MembershipTier tier = tierRepo.findById(tierId).orElseThrow();

        if (tier.enforceEligibilityForPurchase()) {
            UserActivity activity = activityRepo.findByUserId(userId).orElse(empty);
            boolean eligible = tier.eligibilitySpec().isSatisfiedBy(activity.toSnapshot());
            if (!eligible) throw new TierNotEligibleException(userId, tierId);
        }

        Subscription sub = new Subscription(userId, plan, tier, ACTIVE, now(), now().plus(plan.duration()));
        subscriptionRepo.save(sub);
        eventPublisher.publish(new SubscriptionCreated(userId, tier.level()));
    }

    void upgrade(SubscriptionId id, TierId newTierId) { ... }   // rank must be higher
    void downgrade(SubscriptionId id, TierId newTierId) { ... } // rank must be lower; effective at renewal
    void cancel(SubscriptionId id) { ... }                      // status → CANCELLED; benefits live until expiresAt
}
```

---

## 11. Effective Tier Resolution

```java
class MembershipQueryService {

    MembershipView getMembership(UserId userId) {
        Optional<Subscription> sub = subscriptionRepo.findActiveByUserId(userId);
        // Lazy expiry check — don't wait for the sweeper
        sub.filter(s -> s.expiresAt().isBefore(Instant.now()))
           .ifPresent(s -> { s.expire(); subscriptionRepo.save(s); });

        TierLevel paidTier  = sub.filter(Subscription::isActive)
                                 .map(s -> s.paidTier().level())
                                 .orElse(TierLevel.NONE);

        TierLevel earnedTier = activityRepo.findByUserId(userId)
                                           .map(UserActivity::earnedTier)
                                           .orElse(TierLevel.NONE);

        TierLevel effective  = paidTier.rank() >= earnedTier.rank() ? paidTier : earnedTier;

        return new MembershipView(userId, effective, paidTier, earnedTier,
                                  sub.map(Subscription::expiresAt).orElse(null),
                                  tierRepo.findByLevel(effective).map(MembershipTier::perks).orElse(List.of()));
    }
}
```

---

## 12. API Surface

```
GET  /plans                           → list all plans with pricing
GET  /tiers                           → list all tiers with perks and criteria description
GET  /users/{id}/eligible-tier        → highest earned tier given current activity
POST /subscriptions                   → { userId, planId, tierId }
POST /subscriptions/{id}/upgrade      → { tierId }
POST /subscriptions/{id}/downgrade    → { tierId }
POST /subscriptions/{id}/cancel
GET  /users/{id}/membership           → effectiveTier, paidTier, earnedTier, expiresAt, perks
POST /activity/events                 → ingest ActivityEvent (idempotent via eventId)
POST /users/{id}/tier/reevaluate      → on-demand re-evaluation (e.g. called by scheduler)
```

---

## 13. Concurrency Design

| Race condition | Mitigation |
|---|---|
| Double-subscribe (double-click / retry) | Per-user lock + one-ACTIVE invariant check inside the lock |
| Concurrent activity event + reevaluate on same user | Per-user striped lock — both paths acquire same lock |
| Lost update on `UserActivity` | Optimistic lock on `version`; save throws on mismatch, caller retries |
| Lost update on `Subscription` | Same `version` field + CAS save |
| Tier flapping at threshold boundary | `EarnedStatus.validUntil` grace period — earned tier held for N days once qualifying |

**Lock scope rule (critical):** the per-user lock must wrap `apply(event)` **and** `evaluate() + save` as one atomic critical section. The scheduled sweep acquires the same lock. Splitting these means an interleaved evaluation reads a torn aggregate.

**Single-node caveat:** per-user in-process locks are correct for a single JVM only. Multi-node deployment requires pushing the guarantee into the datastore (`SELECT FOR UPDATE` or a distributed lock). State the boundary explicitly.

---

## 14. Design Patterns — Consolidated Reference

| Component | Pattern | Canonical Source |
|---|---|---|
| `ActivityEvent` | Domain Event | Evans, *DDD* (2003) |
| Dedup by `eventId` | Idempotent Consumer | Hohpe & Woolf, *EIP* (2003); Richardson, microservices.io |
| `UserActivity` buckets | Aggregate (stateful) | Evans, *DDD* |
| `TierSpecification` + composition | Specification + Composite Specification | Evans & Fowler, *"Specifications"* (2004) |
| `TierEvaluator` | Policy | Evans, *DDD* |
| `TierUpgraded` etc. | Domain Event | Evans, *DDD* |
| Repository interfaces | Repository | Evans, *DDD* |
| Reliable upstream publish | Transactional Outbox | Richardson, microservices.io |
| Per-user lock + version | Optimistic Locking + Striped Lock | Fowler, *PoEAA* (2002) |

**Patterns deliberately excluded:**
- **CQRS** — the aggregate serves both command and query; no separate read model exists.
- **Event Sourcing** — `UserActivity` is the source of truth, not a log replay. No event-store infrastructure, no snapshots. Add only if audit/time-travel becomes a hard requirement.

---

## 15. Package Structure

```
com.firstclub.membership
├── domain
│   ├── plan          (MembershipPlan, PlanType, Money)
│   ├── tier          (MembershipTier, TierLevel, Perk)
│   ├── subscription  (Subscription, SubscriptionStatus)
│   ├── activity      (UserActivity, ActivityEvent, MonthlyActivityBucket,
│   │                  UserActivitySnapshot, ActivityEventType)
│   └── earned        (EarnedStatus)
├── specification
│   ├── TierSpecification (interface)
│   ├── MinOrderCountSpec
│   ├── MinMonthlySpendSpec
│   └── InCohortSpec
├── service
│   ├── TieringService
│   ├── SubscriptionService
│   └── MembershipQueryService
├── evaluator
│   └── TierEvaluator
├── repository        (interfaces)
│   ├── PlanRepository
│   ├── TierRepository
│   ├── SubscriptionRepository
│   ├── UserActivityRepository
│   ├── ProcessedEventRepository
│   └── EarnedStatusRepository
├── infrastructure
│   └── inmemory      (InMemory* implementations of all repository interfaces)
├── events            (TierUpgraded, SubscriptionCreated, EventPublisher interface)
└── api               (REST controllers / handlers)
```

---

## 16. Explicit Design Decisions and Trade-offs

| Decision | Choice | Rationale |
|---|---|---|
| Windowing | Bucketed (`Map<YearMonth, MonthlyActivityBucket>`) | Bounded memory, O(1) eval, trivially serializable |
| Event retention | Buckets only (no raw event log in v1) | Idempotency window covers dedup; log adds complexity without a stated audit requirement |
| Tier source of truth | `UserActivity` aggregate | Simpler than event sourcing; no replay infrastructure needed |
| Downgrade timing | Effective at next renewal | User keeps what they paid for through expiry |
| Cancel timing | Benefits live until `expiresAt` | Paid commitment honored; auto-renew disabled |
| Eligibility enforcement | Config flag per tier (`enforceEligibilityForPurchase`) | Business decision, not architectural |
| Grace period | `EarnedStatus.validUntil` | Prevents threshold flapping; duration is a business config |
| Window semantics | Calendar month (`YearMonth` buckets) | Explainable to users; daily buckets within month allow rolling approximation if needed later |
