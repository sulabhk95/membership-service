package com.firstclub.membership.api;

import com.firstclub.membership.api.dto.TierResponse;
import com.firstclub.membership.repository.TierRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/tiers")
public class TierController {

    private final TierRepository tierRepository;

    public TierController(TierRepository tierRepository) {
        this.tierRepository = tierRepository;
    }

    @GetMapping
    public ResponseEntity<List<TierResponse>> getAllTiers() {
        List<TierResponse> tiers = tierRepository.findAllOrderedByRank().stream()
                .map(TierResponse::from)
                .toList();
        return ResponseEntity.ok(tiers);
    }
}
