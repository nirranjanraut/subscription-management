package com.subsmgmt.controller;

import com.subsmgmt.dto.ApiResponse;
import com.subsmgmt.dto.SubscriptionPlanDto;
import com.subsmgmt.service.SubscriptionPlanService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/plans")
@RequiredArgsConstructor
public class SubscriptionPlanController {

    private final SubscriptionPlanService planService;

    @GetMapping
    public ResponseEntity<ApiResponse<List<SubscriptionPlanDto>>> getAllPlans() {
        return ResponseEntity.ok(ApiResponse.ok(planService.getAllPlans()));
    }

    @GetMapping("/active")
    public ResponseEntity<ApiResponse<List<SubscriptionPlanDto>>> getActivePlans() {
        return ResponseEntity.ok(ApiResponse.ok(planService.getAllActivePlans()));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<SubscriptionPlanDto>> getPlan(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok(planService.getPlanById(id)));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<SubscriptionPlanDto>> createPlan(
            @Valid @RequestBody SubscriptionPlanDto dto) {
        return ResponseEntity.ok(ApiResponse.ok("Plan created successfully", planService.createPlan(dto)));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<SubscriptionPlanDto>> updatePlan(
            @PathVariable Long id, @Valid @RequestBody SubscriptionPlanDto dto) {
        return ResponseEntity.ok(ApiResponse.ok("Plan updated successfully", planService.updatePlan(id, dto)));
    }

    @PatchMapping("/{id}/toggle")
    public ResponseEntity<ApiResponse<Void>> togglePlan(@PathVariable Long id) {
        planService.togglePlanStatus(id);
        return ResponseEntity.ok(ApiResponse.ok("Plan status toggled", null));
    }
}
