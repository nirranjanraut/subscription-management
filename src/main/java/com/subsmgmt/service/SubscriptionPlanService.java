package com.subsmgmt.service;

import com.subsmgmt.dto.SubscriptionPlanDto;
import com.subsmgmt.entity.SubscriptionPlan;
import com.subsmgmt.repository.SubscriptionPlanRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class SubscriptionPlanService {

    private final SubscriptionPlanRepository planRepo;

    @Cacheable("subscriptionPlans")
    public List<SubscriptionPlanDto> getAllActivePlans() {
        return planRepo.findByActiveTrue()
            .stream()
            .map(this::toDto)
            .collect(Collectors.toList());
    }

    public List<SubscriptionPlanDto> getAllPlans() {
        return planRepo.findAll()
            .stream()
            .map(this::toDto)
            .collect(Collectors.toList());
    }

    public SubscriptionPlanDto getPlanById(Long id) {
        return planRepo.findById(id)
            .map(this::toDto)
            .orElseThrow(() -> new RuntimeException("Plan not found with id: " + id));
    }

    @Transactional
    @CacheEvict(value = "subscriptionPlans", allEntries = true)
    public SubscriptionPlanDto createPlan(SubscriptionPlanDto dto) {
        SubscriptionPlan plan = new SubscriptionPlan();
        plan.setName(dto.getName());
        plan.setPurchaseCost(dto.getPurchaseCost());
        plan.setDurationDays(dto.getDurationDays());
        plan.setDescription(dto.getDescription());
        plan.setActive(dto.getActive() != null ? dto.getActive() : true);
        plan.setIncludeHoliday(dto.getIncludeHoliday() != null ? dto.getIncludeHoliday() : true);
        return toDto(planRepo.save(plan));
    }

    @Transactional
    @CacheEvict(value = "subscriptionPlans", allEntries = true)
    public SubscriptionPlanDto updatePlan(Long id, SubscriptionPlanDto dto) {
        SubscriptionPlan plan = planRepo.findById(id)
            .orElseThrow(() -> new RuntimeException("Plan not found with id: " + id));
        plan.setName(dto.getName());
        plan.setPurchaseCost(dto.getPurchaseCost());
        plan.setDurationDays(dto.getDurationDays());
        plan.setDescription(dto.getDescription());
        if (dto.getActive() != null) plan.setActive(dto.getActive());
        if (dto.getIncludeHoliday() != null) plan.setIncludeHoliday(dto.getIncludeHoliday());
        return toDto(planRepo.save(plan));
    }

    @Transactional
    @CacheEvict(value = "subscriptionPlans", allEntries = true)
    public void togglePlanStatus(Long id) {
        SubscriptionPlan plan = planRepo.findById(id)
            .orElseThrow(() -> new RuntimeException("Plan not found: " + id));
        plan.setActive(!plan.getActive());
        planRepo.save(plan);
    }

    public SubscriptionPlan getPlanEntity(Long id) {
        return planRepo.findById(id)
            .orElseThrow(() -> new RuntimeException("Plan not found: " + id));
    }

    private SubscriptionPlanDto toDto(SubscriptionPlan p) {
        SubscriptionPlanDto dto = new SubscriptionPlanDto();
        dto.setId(p.getId());
        dto.setName(p.getName());
        dto.setPurchaseCost(p.getPurchaseCost());
        dto.setDurationDays(p.getDurationDays());
        dto.setDescription(p.getDescription());
        dto.setActive(p.getActive());
        dto.setIncludeHoliday(p.getIncludeHoliday());
        return dto;
    }
}
