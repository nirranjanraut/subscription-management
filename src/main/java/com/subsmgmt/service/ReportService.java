package com.subsmgmt.service;

import com.subsmgmt.dto.ReportDto;
import com.subsmgmt.entity.Subscriber.SubscriptionStatus;
import com.subsmgmt.repository.SubscriberRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.Month;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class ReportService {

    private final SubscriberRepository subscriberRepo;

    public ReportDto generateReport(String period, LocalDate customFrom, LocalDate customTo) {
        log.info("Entry generateReport");
        LocalDate from;
        LocalDate to = LocalDate.now();

        switch (period.toUpperCase()) {
            case "WEEK" -> {
                from = LocalDate.now().with(DayOfWeek.MONDAY);
                to = LocalDate.now().with(DayOfWeek.SUNDAY);
                log.warn("Weekly report {} - {}", from, to);
            }
            case "MONTH" -> {
                from = LocalDate.now().withDayOfMonth(1);
                to = LocalDate.now().withDayOfMonth(LocalDate.now().lengthOfMonth());
                log.warn("Monthly report {} - {}", from, to);
            }
            case "FINANCIAL_YEAR" -> {
                int year = LocalDate.now().getMonthValue() >= 4
                    ? LocalDate.now().getYear()
                    : LocalDate.now().getYear() - 1;
                from = LocalDate.of(year, Month.APRIL, 1);
                to = LocalDate.of(year + 1, Month.MARCH, 31);
                log.warn("Financial year report {} -  {}", from, to);
            }
            case "CUSTOM" -> {
                from = customFrom != null ? customFrom : LocalDate.now().minusMonths(1);
                to = customTo != null ? customTo : LocalDate.now();
                log.warn("Custom report {} - {}", from, to);
            }
            default -> {
                from = LocalDate.now().withDayOfMonth(1);
                to = LocalDate.now();
                log.warn("Default report {} - {}", from, to);
            }
        }

        ReportDto report = new ReportDto();
        report.setPeriod(period);
        report.setFromDate(from);
        report.setToDate(to);

        // Status counts
        List<Object[]> statusCounts = subscriberRepo.countGroupByStatus();
        for (Object[] row : statusCounts) {
            SubscriptionStatus status = (SubscriptionStatus) row[0];
            long count = (Long) row[1];
            switch (status) {
                case ACTIVE -> {
                    report.setActiveSubscribers(count);
                    log.warn("ACTIVE report");
                }
                case EXPIRED -> {
                    report.setExpiredSubscribers(count);
                    log.warn("EXPIRED report");
                }
                case INACTIVE -> {
                    report.setInactiveSubscribers(count);
                    log.warn("INACTIVE report");
                }
            }
        }
        report.setTotalSubscribers(
            report.getActiveSubscribers() + report.getExpiredSubscribers() + report.getInactiveSubscribers());

        // Revenue in range
        report.setTotalRevenue(subscriberRepo.sumRevenueBetween(from, to));

        // Monthly stats - merge subscriber counts and revenue by year-month
        List<Object[]> monthlySubscribers = subscriberRepo.countByMonth(from, to);
        List<Object[]> monthlyRevenue = subscriberRepo.revenueByMonth(from, to);

        // Build revenue map: "year-month" -> revenue
        Map<String, BigDecimal> revenueMap = monthlyRevenue.stream()
            .collect(Collectors.toMap(
                row -> row[0].toString() + "-" + row[1].toString(),
                row -> (BigDecimal) row[2]
            ));

        List<ReportDto.MonthlyStatDto> monthlyStats = new ArrayList<>();
        for (Object[] row : monthlySubscribers) {
            int yr = ((Number) row[0]).intValue();
            int mo = ((Number) row[1]).intValue();
            long cnt = (Long) row[2];
            BigDecimal rev = revenueMap.getOrDefault(yr + "-" + mo, BigDecimal.ZERO);
            monthlyStats.add(new ReportDto.MonthlyStatDto(yr, mo, cnt, rev));
        }
        report.setMonthlyStats(monthlyStats);
        log.info("Exit generateReport");
        return report;
    }
}
