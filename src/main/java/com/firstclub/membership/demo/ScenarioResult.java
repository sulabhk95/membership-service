package com.firstclub.membership.demo;

public record ScenarioResult(
        String scenario,
        String userId,
        String status,
        String details
) {
    static ScenarioResult pass(String scenario, String userId) {
        return new ScenarioResult(scenario, userId, "PASS", "All assertions passed");
    }

    static ScenarioResult fail(String scenario, String userId, String reason) {
        return new ScenarioResult(scenario, userId, "FAIL", reason);
    }
}
