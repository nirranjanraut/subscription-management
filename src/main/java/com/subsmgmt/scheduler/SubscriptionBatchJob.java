package com.subsmgmt.scheduler;

import com.subsmgmt.service.SubscriberService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class SubscriptionBatchJob {

    private final SubscriberService subscriberService;

    /**
     * Runs daily at midnight.
     * Marks expired active subscribers as INACTIVE.
     */
    @Scheduled(cron = "0 0 0 * * *")
    public void markExpiredSubscribersInactive() {
        log.info("Batch job started: marking expired subscribers as inactive");
        int count = subscriberService.markExpiredSubscribersInactive();
        log.info("Batch job completed: {} subscribers marked as INACTIVE", count);
    }
}
