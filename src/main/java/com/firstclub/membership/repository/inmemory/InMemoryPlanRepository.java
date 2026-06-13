package com.firstclub.membership.repository.inmemory;

import com.firstclub.membership.domain.plan.MembershipPlan;
import com.firstclub.membership.domain.plan.PlanId;
import com.firstclub.membership.repository.PlanRepository;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

@Repository
public class InMemoryPlanRepository implements PlanRepository {

    private final ConcurrentHashMap<String, MembershipPlan> store = new ConcurrentHashMap<>();

    @Override
    public MembershipPlan save(MembershipPlan plan) {
        store.put(plan.getId().value(), plan);
        return plan;
    }

    @Override
    public Optional<MembershipPlan> findById(PlanId planId) {
        return Optional.ofNullable(store.get(planId.value()));
    }

    @Override
    public List<MembershipPlan> findAll() {
        return new ArrayList<>(store.values());
    }

    @Override
    public List<MembershipPlan> findAllActive() {
        return store.values().stream()
                .filter(MembershipPlan::isActive)
                .toList();
    }

    @Override
    public void deleteById(PlanId planId) {
        store.remove(planId.value());
    }
}
