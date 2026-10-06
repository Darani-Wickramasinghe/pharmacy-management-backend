package com.pharmacy.core.controller;

import com.pharmacy.core.dto.ProfitIncomeReportResponse;
import com.pharmacy.core.service.SaleService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/reports")
public class ReportController {

    private final SaleService saleService;

    public ReportController(SaleService saleService) {
        this.saleService = saleService;
    }

    @GetMapping("/profit-income")
    public ProfitIncomeReportResponse getProfitIncomeReport(
            @RequestParam LocalDate startDate,
            @RequestParam LocalDate endDate) {

        return saleService.getProfitIncomeReport(startDate, endDate);
    }
}