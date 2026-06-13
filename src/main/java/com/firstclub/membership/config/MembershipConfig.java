package com.firstclub.membership.config;

import com.firstclub.membership.domain.plan.MembershipPlan;
import com.firstclub.membership.domain.plan.Money;
import com.firstclub.membership.domain.plan.PlanId;
import com.firstclub.membership.domain.plan.PlanType;
import com.firstclub.membership.domain.tier.MembershipTier;
import com.firstclub.membership.domain.tier.Perk;
import com.firstclub.membership.domain.tier.TierId;
import com.firstclub.membership.domain.tier.TierLevel;
import com.firstclub.membership.repository.PlanRepository;
import com.firstclub.membership.repository.TierRepository;
import com.firstclub.membership.rule.InCohortRule;
import com.firstclub.membership.rule.MinMonthlySpendRule;
import com.firstclub.membership.rule.MinOrderCountRule;
import com.firstclub.membership.rule.TierRule;
import com.firstclub.membership.rule.WindowType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Duration;
import java.util.List;

@Configuration
@EnableConfigurationProperties(MembershipProperties.class)
public class MembershipConfig {

    private static final Logger log = LoggerFactory.getLogger(MembershipConfig.class);

    private final MembershipProperties properties;

    public MembershipConfig(MembershipProperties properties) {
        this.properties = properties;
    }

    @Bean
    public CommandLineRunner seedData(PlanRepository planRepository, TierRepository tierRepository) {
        return args -> {
            seedPlans(planRepository);
            seedTiers(tierRepository);
        };
    }

    private void seedPlans(PlanRepository planRepository) {
        planRepository.save(new MembershipPlan(PlanId.of("plan-monthly"),  PlanType.MONTHLY,    "Monthly Membership",   Money.ofInr(499),  Duration.ofDays(30)));
        planRepository.save(new MembershipPlan(PlanId.of("plan-quarterly"), PlanType.QUARTERLY, "Quarterly Membership", Money.ofInr(1299), Duration.ofDays(90)));
        planRepository.save(new MembershipPlan(PlanId.of("plan-yearly"),   PlanType.YEARLY,     "Yearly Membership",    Money.ofInr(4499), Duration.ofDays(365)));
        log.info("Seeded 3 plans");
    }

    private void seedTiers(TierRepository tierRepository) {
        TierRule silverRule = new MinOrderCountRule(1, WindowType.CURRENT_MONTH);
        TierRule goldRule   = new MinMonthlySpendRule(5000L, WindowType.CURRENT_MONTH)
                                .or(new MinOrderCountRule(3, WindowType.ROLLING_30D));
        TierRule platinumRule = new MinMonthlySpendRule(50000L, WindowType.CURRENT_MONTH)
                                .or(new InCohortRule("VIP", "INFLUENCER"));

        tierRepository.save(new MembershipTier(TierId.of("tier-silver"),   TierLevel.SILVER,   "Silver",   perksFor(TierLevel.SILVER),   silverRule,   false));
        tierRepository.save(new MembershipTier(TierId.of("tier-gold"),     TierLevel.GOLD,     "Gold",     perksFor(TierLevel.GOLD),     goldRule,     false));
        tierRepository.save(new MembershipTier(TierId.of("tier-platinum"), TierLevel.PLATINUM, "Platinum", perksFor(TierLevel.PLATINUM), platinumRule, false));
        log.info("Seeded 3 tiers");
    }

    private List<Perk> perksFor(TierLevel level) {
        MembershipProperties.TierConfig tierConfig = properties.getTiers().get(level);
        if (tierConfig == null) return List.of();
        return tierConfig.getPerks().stream()
                .map(p -> Perk.of(p.getType(), p.getDescription(), p.getAttributes()))
                .toList();
    }
}
