package com.firstclub.membership.api;

import com.firstclub.membership.api.dto.ActivityEventRequest;
import com.firstclub.membership.api.dto.ReevaluateResponse;
import com.firstclub.membership.domain.activity.ActivityEvent;
import com.firstclub.membership.domain.subscription.UserId;
import com.firstclub.membership.domain.tier.TierLevel;
import com.firstclub.membership.service.TieringService;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.concurrent.Executor;

@RestController
public class ActivityController {

    private final TieringService tieringService;
    private final ActivityEventMapper mapper;
    private final Executor activityExecutor;

    public ActivityController(TieringService tieringService,
                               ActivityEventMapper mapper,
                               @Qualifier("activityExecutor") Executor activityExecutor) {
        this.tieringService = tieringService;
        this.mapper = mapper;
        this.activityExecutor = activityExecutor;
    }

    @PostMapping("/activity/events")
    public ResponseEntity<Void> processEvent(@RequestBody ActivityEventRequest request) {
        ActivityEvent event = mapper.toActivityEvent(request);
        activityExecutor.execute(() -> tieringService.processEvent(event));
        return ResponseEntity.accepted().build();
    }

    @PostMapping("/users/{id}/tier/reevaluate")
    public ResponseEntity<ReevaluateResponse> reevaluate(@PathVariable String id) {
        TierLevel newTier = tieringService.reevaluate(UserId.of(id));
        return ResponseEntity.ok(new ReevaluateResponse(id, newTier));
    }
}
