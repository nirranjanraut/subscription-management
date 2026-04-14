package com.subsmgmt.service;

import com.subsmgmt.dto.DashboardDto;
import com.subsmgmt.entity.Subscriber.SubscriptionStatus;
import com.subsmgmt.repository.SubscriberRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class DashboardService {

    private final SubscriberRepository subscriberRepo;
    private final SubscriberService subscriberService;

    @Cacheable("dashboardStats")
    public DashboardDto getDashboard() {
        DashboardDto d = new DashboardDto();
        d.setActiveCount(subscriberRepo.countByStatus(SubscriptionStatus.ACTIVE));
        d.setExpiredCount(subscriberRepo.countByStatus(SubscriptionStatus.EXPIRED));
        d.setInactiveCount(subscriberRepo.countByStatus(SubscriptionStatus.INACTIVE));
        d.setTotalCount(d.getActiveCount() + d.getExpiredCount() + d.getInactiveCount());

        var expiringToday = subscriberRepo.findByExpiryDateAndStatus(LocalDate.now(), SubscriptionStatus.ACTIVE);
        d.setExpiringToday(expiringToday.stream().map(subscriberService::toDto).collect(Collectors.toList()));
        d.setExpiringTodayCount(expiringToday.size());

        var expiring3 = subscriberRepo.findExpiringBetween(
            SubscriptionStatus.ACTIVE, LocalDate.now().plusDays(1), LocalDate.now().plusDays(3));
        d.setExpiringInThreeDays(expiring3.stream().map(subscriberService::toDto).collect(Collectors.toList()));
        d.setExpiringInThreeDaysCount(expiring3.size());

        return d;
    }
}
