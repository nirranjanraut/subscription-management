package com.subsmgmt.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class DashboardDto {

    private long activeCount;
    private long expiredCount;
    private long inactiveCount;
    private long totalCount;

    private List<SubscriberDto> expiringToday;
    private List<SubscriberDto> expiringInThreeDays;

    private int expiringTodayCount;
    private int expiringInThreeDaysCount;
}
