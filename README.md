## Quick assumptions I had to make

- A user can have only one active subscription at a time. If they're already subscribed and try again, it errors out.
- Cancel doesn't kick you out immediately. You keep the benefits till the end of the period you already paid for. It just stops auto-renew.
- Downgrade (or upgrade) of tier happens right away, not waiting for next billing cycle. Made it simple.
- When subscribing, I let anyone pick any tier (Silver/Gold/Platinum). There's a flag on tiers for "enforce eligibility to purchase" but I left it off by default. The rules are used more for auto-earning the tier through activity.
- Cohort info comes in as an activity event (like "user got assigned to VIP cohort"). Same pipeline handles orders and cohorts.
- For "last 30 days orders/spend" I approximated with current month + previous month. It's way easier to store and explain than exact rolling window.
- This runs in one JVM. Concurrency stuff is handled inside the process only.

## The main design idea
The thing that ties it all together is this simple rule:

effective tier = max( what they paid for , what they earned through activity )

I didn't store one single "current tier" on the user. Instead:

- **Subscription** holds the `paidTier` — this is the tier they chose and paid for when they subscribed (or upgraded). As long as the sub is active, they at least get this tier's benefits.
- **UserActivity** holds the `earnedTier` — this gets calculated from their orders, total spend, and cohort. I store monthly buckets so it stays fast and memory doesn't explode.
- When someone calls the membership status API (or during checkout), a query service just loads both and picks the higher rank one as the effective tier the user actually enjoys right now.

Tiers have a numeric `rank` (Silver=1, Gold=2, Platinum=3) instead of relying on enum order. That way if later they want to insert "Diamond" between Gold and Platinum, nothing breaks.

## How the other pieces work

**Storing activity as monthly buckets**  
Instead of keeping every order event forever, I bucket them by YearMonth. Each bucket just has order count and total spend for that month. To check if someone qualifies for Gold, I just sum the last 1-2 buckets and compare to the threshold. Super fast, and memory stays bounded.

**Tier rules are not a giant if-else**  
I created a `TierRule` interface. Then separate classes like:
- MinOrderCountRule
- MinMonthlySpendRule
- InCohortRule

You can combine them (and, or, not) if needed. The `TierEvaluator` just goes from highest tier to lowest and asks "does this rule set pass for the user?" No code change needed when adding a new rule or changing how tiers are earned.

**Benefits / perks live in config**  
The actual perks (free delivery? 15% off? priority support? early sale access?) are not hardcoded inside the tier enum. They're in `application.yml`. I have a `PerkType` enum for the types we support, but the mapping "Gold gets 10% discount + free delivery" is product config. Easy to tweak without touching Java.

**Concurrency 
UserActivity has a `version` field. If two threads try to update activity for same user at the same time (e.g. two orders processed together), one update fails with optimistic lock exception. The service just retries a couple times (configurable, default 3). Works fine because real contention per user is rare. I used `ConcurrentHashMap` in the in-memory repos so basic thread safety is there too.

**Modularity & extensibility**  
Everything important is behind an interface:
- SubscriptionRepository, UserActivityRepository, etc.
- TierRule
- The in-memory implementations are in their own package. Want to switch to real Postgres later? Just add new impl classes, nothing else changes.

Adding a new tier in future = add one enum value + one YAML section for its perks + wire its rule. That's it.

## How to run the demo- (java17)
```bash
mvn spring-boot:run
```

Then open browser or curl:

```
GET http://localhost:8080/demo/run
```

This endpoint runs through ~10 different scenarios automatically:
- User earns higher tier just by placing orders (spend based)
- Paid tier acts as a floor (you can't drop below what you paid for)
- Can't subscribe twice
- Upgrade tier mid-cycle
- Downgrade tier
- Cancel subscription

Each scenario prints/logs the userId so you can trace what happened if you want. There are also normal endpoints like:
- GET /plans - list available membership plans + pricing
- GET /tiers - list tiers and what perks they give
- GET /users/{userId}/membership - current effective status + expiry + benefits
- POST /activity/events - to simulate order placed or cohort assigned (for earning tier)
- POST /subscriptions - to subscribe/upgrade etc.

