package com.firstclub.membership.repository;

import com.firstclub.membership.domain.plan.MembershipPlan;
import com.firstclub.membership.domain.plan.PlanId;

import java.util.List;
import java.util.Optional;

public interface PlanRepository {

    MembershipPlan save(MembershipPlan plan);

    Optional<MembershipPlan> findById(PlanId planId);

    List<MembershipPlan> findAll();

    List<MembershipPlan> findAllActive();

    void deleteById(PlanId planId);
}
