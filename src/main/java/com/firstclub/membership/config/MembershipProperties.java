package com.firstclub.membership.config;

import com.firstclub.membership.domain.tier.PerkType;
import com.firstclub.membership.domain.tier.TierLevel;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@ConfigurationProperties(prefix = "membership")
public class MembershipProperties {

    private int optimisticLockRetries = 3;
    private AsyncConfig async = new AsyncConfig();
    private Map<TierLevel, TierConfig> tiers = new EnumMap<>(TierLevel.class);

    public int getOptimisticLockRetries() { return optimisticLockRetries; }
    public void setOptimisticLockRetries(int optimisticLockRetries) { this.optimisticLockRetries = optimisticLockRetries; }

    public AsyncConfig getAsync() { return async; }
    public void setAsync(AsyncConfig async) { this.async = async; }

    public Map<TierLevel, TierConfig> getTiers() { return tiers; }
    public void setTiers(Map<TierLevel, TierConfig> tiers) { this.tiers = tiers; }

    public static class AsyncConfig {
        private int corePoolSize = 4;
        private int maxPoolSize = 10;
        private int queueCapacity = 200;

        public int getCorePoolSize() { return corePoolSize; }
        public void setCorePoolSize(int corePoolSize) { this.corePoolSize = corePoolSize; }

        public int getMaxPoolSize() { return maxPoolSize; }
        public void setMaxPoolSize(int maxPoolSize) { this.maxPoolSize = maxPoolSize; }

        public int getQueueCapacity() { return queueCapacity; }
        public void setQueueCapacity(int queueCapacity) { this.queueCapacity = queueCapacity; }
    }

    public static class TierConfig {
        private List<PerkConfig> perks = new ArrayList<>();

        public List<PerkConfig> getPerks() { return perks; }
        public void setPerks(List<PerkConfig> perks) { this.perks = perks; }
    }

    public static class PerkConfig {
        private PerkType type;
        private String description;
        private Map<String, Object> attributes = new HashMap<>();

        public PerkType getType() { return type; }
        public void setType(PerkType type) { this.type = type; }

        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }

        public Map<String, Object> getAttributes() { return attributes; }
        public void setAttributes(Map<String, Object> attributes) { this.attributes = attributes; }
    }
}
