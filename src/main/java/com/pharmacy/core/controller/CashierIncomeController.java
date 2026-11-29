package com.pharmacy.core.controller;

import com.pharmacy.core.dto.ReportDtos.DailyIncome;
import com.pharmacy.core.service.CurrentUserService;
import com.pharmacy.core.service.ReportService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/sales/mine")
public class CashierIncomeController {

    private final ReportService reportService;
    private final CurrentUserService currentUserService;

    public CashierIncomeController(
            ReportService reportService,
            CurrentUserService currentUserService) {

        this.reportService = reportService;
        this.currentUserService = currentUserService;
    }

    @GetMapping("/daily-income")
    public DailyIncome getMyDailyIncome(
            @RequestParam(required = false) LocalDate date) {

        return reportService.getDailyIncomeForCashier(
                currentUserService.getCurrentUserId(),
                date == null ? LocalDate.now() : date);
    }
}