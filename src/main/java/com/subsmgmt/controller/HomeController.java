package com.subsmgmt.controller;

import com.subsmgmt.dto.DashboardDto;
import com.subsmgmt.service.DashboardService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
@RequiredArgsConstructor
public class HomeController {

    private final DashboardService dashboardService;

    @GetMapping("/")
    public String home(Model model) {
        DashboardDto dashboard = dashboardService.getDashboard();
        model.addAttribute("dashboard", dashboard);
        return "index";
    }
}
