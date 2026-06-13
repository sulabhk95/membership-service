package com.firstclub.membership.api;

import com.firstclub.membership.api.dto.SubscribeRequest;
import com.firstclub.membership.api.dto.SubscriptionResponse;
import com.firstclub.membership.api.dto.TierChangeRequest;
import com.firstclub.membership.domain.plan.PlanId;
import com.firstclub.membership.domain.subscription.Subscription;
import com.firstclub.membership.domain.subscription.SubscriptionId;
import com.firstclub.membership.domain.subscription.UserId;
import com.firstclub.membership.domain.tier.TierId;
import com.firstclub.membership.service.SubscriptionService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/subscriptions")
public class SubscriptionController {

    private final SubscriptionService subscriptionService;

    public SubscriptionController(SubscriptionService subscriptionService) {
        this.subscriptionService = subscriptionService;
    }

    @PostMapping
    public ResponseEntity<SubscriptionResponse> subscribe(@RequestBody SubscribeRequest request) {
        Subscription subscription = subscriptionService.subscribe(
                UserId.of(request.userId()),
                PlanId.of(request.planId()),
                TierId.of(request.tierId())
        );
        return ResponseEntity.status(HttpStatus.CREATED).body(SubscriptionResponse.from(subscription));
    }

    @PostMapping("/{id}/upgrade")
    public ResponseEntity<SubscriptionResponse> upgrade(
            @PathVariable String id,
            @RequestBody TierChangeRequest request) {
        Subscription subscription = subscriptionService.upgrade(
                SubscriptionId.of(id),
                TierId.of(request.tierId())
        );
        return ResponseEntity.ok(SubscriptionResponse.from(subscription));
    }

    @PostMapping("/{id}/downgrade")
    public ResponseEntity<SubscriptionResponse> downgrade(
            @PathVariable String id,
            @RequestBody TierChangeRequest request) {
        Subscription subscription = subscriptionService.downgrade(
                SubscriptionId.of(id),
                TierId.of(request.tierId())
        );
        return ResponseEntity.ok(SubscriptionResponse.from(subscription));
    }

    @PostMapping("/{id}/cancel")
    public ResponseEntity<SubscriptionResponse> cancel(@PathVariable String id) {
        Subscription subscription = subscriptionService.cancel(SubscriptionId.of(id));
        return ResponseEntity.ok(SubscriptionResponse.from(subscription));
    }
}
