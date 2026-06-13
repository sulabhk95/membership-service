package com.firstclub.membership.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

import java.util.concurrent.Executor;

@Configuration
public class AsyncConfig {

    private final MembershipProperties properties;

    public AsyncConfig(MembershipProperties properties) {
        this.properties = properties;
    }

    @Bean(name = "activityExecutor")
    public Executor activityExecutor() {
        MembershipProperties.AsyncConfig cfg = properties.getAsync();
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(cfg.getCorePoolSize());
        executor.setMaxPoolSize(cfg.getMaxPoolSize());
        executor.setQueueCapacity(cfg.getQueueCapacity());
        executor.setThreadNamePrefix("activity-");
        executor.initialize();
        return executor;
    }
}
