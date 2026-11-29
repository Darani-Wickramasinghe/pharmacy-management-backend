package com.pharmacy.core.controller;

import com.pharmacy.core.dto.ProfitIncomeReportResponse;
import com.pharmacy.core.dto.ReportDtos.ExpiryReport;
import com.pharmacy.core.dto.ReportDtos.PurchaseReport;
import com.pharmacy.core.dto.ReportDtos.SalesSummaryReport;
import com.pharmacy.core.dto.ReportDtos.StockReport;
import com.pharmacy.core.service.ReportService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/reports")
public class ReportController {

    private final ReportService reportService;

    public ReportController(ReportService reportService) {
        this.reportService = reportService;
    }

    @GetMapping("/profit-income")
    public ProfitIncomeReportResponse getProfitIncomeReport(
            @RequestParam LocalDate startDate,
            @RequestParam LocalDate endDate) {

        return reportService.getProfitIncome(startDate, endDate);
    }

    @GetMapping("/sales-summary")
    public SalesSummaryReport getSalesSummary(
            @RequestParam LocalDate startDate,
            @RequestParam LocalDate endDate,
            @RequestParam(defaultValue = "DAY") String groupBy) {

        return reportService.getSalesSummary(startDate, endDate, groupBy);
    }

    @GetMapping("/stock")
    public StockReport getStockReport() {
        return reportService.getStockReport();
    }

    @GetMapping("/purchases")
    public PurchaseReport getPurchaseReport(
            @RequestParam LocalDate startDate,
            @RequestParam LocalDate endDate) {

        return reportService.getPurchaseReport(startDate, endDate);
    }

    @GetMapping("/expiry")
    public ExpiryReport getExpiryReport(
            @RequestParam(defaultValue = "30") int days) {

        return reportService.getExpiryReport(days);
    }
}