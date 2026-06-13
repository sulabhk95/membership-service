package com.firstclub.membership.api;

import com.firstclub.membership.api.dto.PlanResponse;
import com.firstclub.membership.repository.PlanRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/plans")
public class PlanController {

    private final PlanRepository planRepository;

    public PlanController(PlanRepository planRepository) {
        this.planRepository = planRepository;
    }

    @GetMapping
    public ResponseEntity<List<PlanResponse>> getAllPlans() {
        List<PlanResponse> plans = planRepository.findAllActive().stream()
                .map(PlanResponse::from)
                .toList();
        return ResponseEntity.ok(plans);
    }
}
