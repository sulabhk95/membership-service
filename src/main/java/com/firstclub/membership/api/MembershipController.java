package com.firstclub.membership.api;

import com.firstclub.membership.api.dto.EligibleTierResponse;
import com.firstclub.membership.api.dto.MembershipResponse;
import com.firstclub.membership.domain.subscription.UserId;
import com.firstclub.membership.domain.tier.TierLevel;
import com.firstclub.membership.service.MembershipQueryService;
import com.firstclub.membership.service.MembershipQueryService.MembershipView;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/users")
public class MembershipController {

    private final MembershipQueryService membershipQueryService;

    public MembershipController(MembershipQueryService membershipQueryService) {
        this.membershipQueryService = membershipQueryService;
    }

    @GetMapping("/{id}/membership")
    public ResponseEntity<MembershipResponse> getMembership(@PathVariable String id) {
        MembershipView view = membershipQueryService.getMembership(UserId.of(id));
        return ResponseEntity.ok(MembershipResponse.from(view));
    }

    @GetMapping("/{id}/eligible-tier")
    public ResponseEntity<EligibleTierResponse> getEligibleTier(@PathVariable String id) {
        TierLevel eligibleTier = membershipQueryService.getEligibleTier(UserId.of(id));
        return ResponseEntity.ok(new EligibleTierResponse(id, eligibleTier));
    }
}
