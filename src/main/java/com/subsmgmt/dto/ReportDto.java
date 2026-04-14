package com.subsmgmt.dto;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Data
public class ReportDto {

    private long activeSubscribers;
    private long expiredSubscribers;
    private long inactiveSubscribers;
    private long totalSubscribers;

    private BigDecimal totalRevenue;

    private List<MonthlyStatDto> monthlyStats;

    private LocalDate fromDate;
    private LocalDate toDate;
    private String period; // WEEK, MONTH, FINANCIAL_YEAR, CUSTOM

    @Data
    public static class MonthlyStatDto {
        private int year;
        private int month;
        private String monthLabel;
        private long subscriberCount;
        private BigDecimal revenue;

        public MonthlyStatDto(int year, int month, long subscriberCount, BigDecimal revenue) {
            this.year = year;
            this.month = month;
            this.monthLabel = java.time.Month.of(month).getDisplayName(
                java.time.format.TextStyle.SHORT, java.util.Locale.ENGLISH) + " " + year;
            this.subscriberCount = subscriberCount;
            this.revenue = revenue;
        }
    }
}
