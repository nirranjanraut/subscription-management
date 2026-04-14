package com.subsmgmt.controller;

import com.subsmgmt.dto.ApiResponse;
import com.subsmgmt.dto.SubscriberDto;
import com.subsmgmt.service.SubscriberService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/api/subscribers")
@RequiredArgsConstructor
@Slf4j
public class SubscriberController {

    private final SubscriberService subscriberService;

    @GetMapping("/active")
    public ResponseEntity<ApiResponse<Page<SubscriberDto>>> getActiveSubscribers(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        log.info("getActiveSubscribers {} - {}", page, size);
        return ResponseEntity.ok(ApiResponse.ok(
            subscriberService.getActiveSubscribersByNearestExpiry(page, size)));
    }

    @GetMapping("/lookup")
    public ResponseEntity<ApiResponse<SubscriberDto>> lookupByPhone(@RequestParam String phone) {
        Optional<SubscriberDto> found = subscriberService.findByPhone(phone);
        log.info("lookupByPhone {}", phone);
        return found.map(dto -> ResponseEntity.ok(ApiResponse.ok(dto)))
            .orElseGet(() -> ResponseEntity.ok(ApiResponse.ok(null)));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<SubscriberDto>> getSubscriber(@PathVariable Long id) {
        log.info("getSubscriber {}", id);
        return ResponseEntity.ok(ApiResponse.ok(subscriberService.getById(id)));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<SubscriberDto>> enroll(@Valid @RequestBody SubscriberDto dto) {
        log.info("enroll {}", dto);
        return ResponseEntity.ok(ApiResponse.ok("Subscriber enrolled successfully",
            subscriberService.enroll(dto)));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<SubscriberDto>> update(
            @PathVariable Long id, @Valid @RequestBody SubscriberDto dto) {
        log.info("update {} - {}", id, dto);
        return ResponseEntity.ok(ApiResponse.ok("Subscriber updated successfully",
            subscriberService.update(id, dto)));
    }

    @PostMapping("/{id}/extend")
    public ResponseEntity<ApiResponse<SubscriberDto>> grantExtension(
            @PathVariable Long id, @RequestBody Map<String, Integer> body) {
        log.info("grantExtension i{} - {}", id, body);
        int days = body.getOrDefault("days", 0);
        if (days <= 0) {
            log.error("grantExtension invalid days");
            return ResponseEntity.badRequest().body(ApiResponse.error("Days must be greater than 0"));
        }
        return ResponseEntity.ok(ApiResponse.ok("Extension granted successfully",
            subscriberService.grantFemaleExtension(id, days)));
    }

    @GetMapping("/expiring/today")
    public ResponseEntity<ApiResponse<?>> expiringToday() {
        return ResponseEntity.ok(ApiResponse.ok(subscriberService.getExpiringToday()));
    }

    @GetMapping("/expiring/next3days")
    public ResponseEntity<ApiResponse<?>> expiringNext3Days() {
        return ResponseEntity.ok(ApiResponse.ok(subscriberService.getExpiringInDays(3)));
    }
}
