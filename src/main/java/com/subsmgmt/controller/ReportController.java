package com.subsmgmt.controller;

import com.subsmgmt.dto.ApiResponse;
import com.subsmgmt.dto.DashboardDto;
import com.subsmgmt.dto.ReportDto;
import com.subsmgmt.service.DashboardService;
import com.subsmgmt.service.ReportService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
@Slf4j
public class ReportController {

    private final DashboardService dashboardService;
    private final ReportService reportService;

    @GetMapping("/dashboard")
    public ResponseEntity<ApiResponse<DashboardDto>> getDashboard() {
        return ResponseEntity.ok(ApiResponse.ok(dashboardService.getDashboard()));
    }

    @GetMapping("/reports")
    public ResponseEntity<ApiResponse<ReportDto>> getReport(
            @RequestParam(defaultValue = "MONTH") String period,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        log.info("Report entry {} , {} - {}", period, from, to);
        return ResponseEntity.ok(ApiResponse.ok(reportService.generateReport(period, from, to)));
    }
}
