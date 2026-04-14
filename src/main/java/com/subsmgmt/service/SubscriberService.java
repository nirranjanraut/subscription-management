package com.subsmgmt.service;

import com.subsmgmt.dto.SubscriberDto;
import com.subsmgmt.entity.Subscriber;
import com.subsmgmt.entity.Subscriber.Gender;
import com.subsmgmt.entity.Subscriber.SubscriptionStatus;
import com.subsmgmt.entity.SubscriptionPlan;
import com.subsmgmt.repository.SubscriberRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.cache.annotation.Caching;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class SubscriberService {

    private final SubscriberRepository subscriberRepo;
    private final SubscriptionPlanService planService;

    // Lookup subscriber info by phone before enrollment
    @Cacheable(value = "subscriberByPhone", key = "#phone")
    public Optional<SubscriberDto> findByPhone(String phone) {
        return subscriberRepo.findFirstByPhoneNumberOrderByCreatedAtDesc(phone)
            .map(this::toDto);
    }

    @Transactional
    @Caching(evict = {
        @CacheEvict(value = "activeSubscribers", allEntries = true),
        @CacheEvict(value = "dashboardStats", allEntries = true),
        @CacheEvict(value = "subscriberByPhone", key = "#dto.phoneNumber")
    })
    public SubscriberDto enroll(SubscriberDto dto) {
        SubscriptionPlan plan = planService.getPlanEntity(dto.getPlanId());
        Subscriber s = new Subscriber();
        s.setName(dto.getName());
        s.setPhoneNumber(dto.getPhoneNumber());
        s.setEmail(dto.getEmail());
        s.setGender(dto.getGender());
        s.setPlan(plan);
        s.setEnrollmentDate(dto.getEnrollmentDate());
        if(plan.getIncludeHoliday() != null && plan.getIncludeHoliday()) {
            s.setExpiryDate(dto.getEnrollmentDate().plusDays(plan.getDurationDays()));
        } else {
            LocalDate endDate = dto.getEnrollmentDate().plusDays(plan.getDurationDays());
            long totalThursdays = countThursdays(dto.getEnrollmentDate(), endDate);
            while(totalThursdays > 0) {
                LocalDate lastEndDate = endDate;
                endDate = endDate.plusDays(totalThursdays);
                totalThursdays = countThursdays(lastEndDate, endDate);
            }
            s.setExpiryDate(endDate);
        }
        s.setStatus(SubscriptionStatus.ACTIVE);
        s.setAmountPaid(dto.getAmountPaid() != null ? dto.getAmountPaid() : plan.getPurchaseCost());
        s.setExtensionDays(0);
        s.setNotes(dto.getNotes());
        return toDto(subscriberRepo.save(s));
    }

    public static long countThursdays(LocalDate start, LocalDate end) {
        // Find the first Thursday on or after start
        LocalDate firstThursday = start.with(java.time.temporal.TemporalAdjusters.nextOrSame(DayOfWeek.THURSDAY));

        // If the first Thursday is after end, there are none
        if (firstThursday.isAfter(end)) return 0;

        // Count weeks between first Thursday and end date
        return ChronoUnit.WEEKS.between(firstThursday, end) + 1;
    }

    @Cacheable(value = "activeSubscribers", key = "#page + '_' + #size")
    public Page<SubscriberDto> getActiveSubscribersByNearestExpiry(int page, int size) {
        return subscriberRepo.findByStatusOrderByExpiryDateAsc(
            SubscriptionStatus.ACTIVE, PageRequest.of(page, size))
            .map(this::toDto);
    }

    public SubscriberDto getById(Long id) {
        return subscriberRepo.findById(id)
            .map(this::toDto)
            .orElseThrow(() -> new RuntimeException("Subscriber not found: " + id));
    }

    public Subscriber getEntityById(Long id) {
        return subscriberRepo.findById(id)
            .orElseThrow(() -> new RuntimeException("Subscriber not found: " + id));
    }

    @Transactional
    @Caching(evict = {
        @CacheEvict(value = "activeSubscribers", allEntries = true),
        @CacheEvict(value = "dashboardStats", allEntries = true)
    })
    public SubscriberDto update(Long id, SubscriberDto dto) {
        Subscriber s = getEntityById(id);
        SubscriptionPlan plan = planService.getPlanEntity(dto.getPlanId());
        s.setName(dto.getName());
        s.setPhoneNumber(dto.getPhoneNumber());
        s.setEmail(dto.getEmail());
        s.setGender(dto.getGender());
        s.setPlan(plan);
        s.setEnrollmentDate(dto.getEnrollmentDate());
        s.setExpiryDate(dto.getEnrollmentDate().plusDays(plan.getDurationDays() + s.getExtensionDays()));
        s.setAmountPaid(dto.getAmountPaid());
        s.setNotes(dto.getNotes());
        return toDto(subscriberRepo.save(s));
    }

    @Transactional
    @Caching(evict = {
        @CacheEvict(value = "activeSubscribers", allEntries = true),
        @CacheEvict(value = "dashboardStats", allEntries = true)
    })
    public SubscriberDto grantFemaleExtension(Long id, int days) {
        Subscriber s = getEntityById(id);
        if (s.getGender() != Gender.FEMALE) {
            throw new RuntimeException("Extension is only applicable to female subscribers");
        }
        s.setExtensionDays(s.getExtensionDays() + days);
        s.setExpiryDate(s.getExpiryDate().plusDays(days));
        if (s.getStatus() == SubscriptionStatus.INACTIVE || s.getStatus() == SubscriptionStatus.EXPIRED) {
            s.setStatus(SubscriptionStatus.ACTIVE);
        }
        log.info("Granted {} days extension to female subscriber id={}", days, id);
        return toDto(subscriberRepo.save(s));
    }

    public List<SubscriberDto> getExpiringToday() {
        return subscriberRepo.findByExpiryDateAndStatus(LocalDate.now(), SubscriptionStatus.ACTIVE)
            .stream().map(this::toDto).collect(Collectors.toList());
    }

    public List<SubscriberDto> getExpiringInDays(int days) {
        LocalDate from = LocalDate.now().plusDays(1);
        LocalDate to = LocalDate.now().plusDays(days);
        return subscriberRepo.findExpiringBetween(SubscriptionStatus.ACTIVE, from, to)
            .stream().map(this::toDto).collect(Collectors.toList());
    }

    // Batch: mark expired active subscribers as inactive
    @Transactional
    @Caching(evict = {
        @CacheEvict(value = "activeSubscribers", allEntries = true),
        @CacheEvict(value = "dashboardStats", allEntries = true)
    })
    public int markExpiredSubscribersInactive() {
        int count = subscriberRepo.markExpiredAsInactive(LocalDate.now());
        log.info("Batch job: marked {} subscribers as INACTIVE", count);
        return count;
    }

    public SubscriberDto toDto(Subscriber s) {
        SubscriberDto dto = new SubscriberDto();
        dto.setId(s.getId());
        dto.setName(s.getName());
        dto.setPhoneNumber(s.getPhoneNumber());
        dto.setEmail(s.getEmail());
        dto.setGender(s.getGender());
        dto.setPlanId(s.getPlan().getId());
        dto.setPlanName(s.getPlan().getName());
        dto.setEnrollmentDate(s.getEnrollmentDate());
        dto.setExpiryDate(s.getExpiryDate());
        dto.setStatus(s.getStatus());
        dto.setAmountPaid(s.getAmountPaid());
        dto.setExtensionDays(s.getExtensionDays());
        dto.setNotes(s.getNotes());
        long daysUntil = ChronoUnit.DAYS.between(LocalDate.now(), s.getExpiryDate());
        dto.setDaysUntilExpiry((int) daysUntil);
        return dto;
    }
}
