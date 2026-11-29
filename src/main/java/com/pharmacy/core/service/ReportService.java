package com.pharmacy.core.service;

import com.pharmacy.core.dto.ProfitIncomeReportResponse;
import com.pharmacy.core.dto.ReportDtos.*;
import com.pharmacy.core.entity.Grn;
import com.pharmacy.core.entity.Medicine;
import com.pharmacy.core.entity.MedicineBatch;
import com.pharmacy.core.entity.Sale;
import com.pharmacy.core.entity.SaleItem;
import com.pharmacy.core.entity.SaleReturn;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;

@Service
@Transactional(readOnly = true)
public class ReportService {

    private static final String COMPLETED = "COMPLETED";
    private static final long MAX_RANGE_DAYS = 731;

    @PersistenceContext
    private EntityManager entityManager;

    public SalesSummaryReport getSalesSummary(
            LocalDate startDate,
            LocalDate endDate,
            String groupBy) {

        validateRange(startDate, endDate);

        String grouping = normalizeGroupBy(groupBy);

        List<Sale> sales = findCompletedSales(startDate, endDate);
        List<SaleReturn> returns = findReturns(startDate, endDate);

        Map<String, Integer> countByPeriod = new TreeMap<>();
        Map<String, BigDecimal> grossByPeriod = new HashMap<>();
        Map<String, BigDecimal> returnsByPeriod = new HashMap<>();

        for (Sale sale : sales) {
            String period = periodKey(sale.getSaleDate(), grouping);

            countByPeriod.merge(period, 1, Integer::sum);
            grossByPeriod.merge(period, sale.getTotalAmount(),
                    BigDecimal::add);
        }

        for (SaleReturn saleReturn : returns) {
            String period = periodKey(saleReturn.getReturnDate(), grouping);

            countByPeriod.putIfAbsent(period, 0);
            returnsByPeriod.merge(period, refundAmount(saleReturn),
                    BigDecimal::add);
        }

        List<SalesSummaryRow> rows = new ArrayList<>();

        int totalSales = 0;
        BigDecimal totalGross = BigDecimal.ZERO;
        BigDecimal totalReturns = BigDecimal.ZERO;

        for (Map.Entry<String, Integer> entry : countByPeriod.entrySet()) {

            BigDecimal gross = grossByPeriod
                    .getOrDefault(entry.getKey(), BigDecimal.ZERO);

            BigDecimal returned = returnsByPeriod
                    .getOrDefault(entry.getKey(), BigDecimal.ZERO);

            rows.add(new SalesSummaryRow(
                    entry.getKey(),
                    entry.getValue(),
                    gross,
                    returned,
                    gross.subtract(returned)));

            totalSales += entry.getValue();
            totalGross = totalGross.add(gross);
            totalReturns = totalReturns.add(returned);
        }

        return new SalesSummaryReport(
                startDate,
                endDate,
                grouping,
                totalSales,
                totalGross,
                totalReturns,
                totalGross.subtract(totalReturns),
                rows);
    }

    public ProfitIncomeReportResponse getProfitIncome(
            LocalDate startDate,
            LocalDate endDate) {

        validateRange(startDate, endDate);

        List<SaleItem> items = entityManager.createQuery("""
                        SELECT i FROM SaleItem i
                        JOIN FETCH i.sale s
                        WHERE s.status = :status
                          AND s.saleDate BETWEEN :start AND :end
                        """, SaleItem.class)
                .setParameter("status", COMPLETED)
                .setParameter("start", startOf(startDate))
                .setParameter("end", endOf(endDate))
                .getResultList();

        BigDecimal revenue = BigDecimal.ZERO;
        BigDecimal cost = BigDecimal.ZERO;

        for (SaleItem item : items) {
            revenue = revenue.add(item.getTotalPrice());
            cost = cost.add(item.getUnitCost()
                    .multiply(BigDecimal.valueOf(item.getQuantity())));
        }

        for (SaleReturn saleReturn : findReturns(startDate, endDate)) {
            revenue = revenue.subtract(refundAmount(saleReturn));
            cost = cost.subtract(
                    saleReturn.getSaleItem().getUnitCost()
                            .multiply(BigDecimal.valueOf(
                                    saleReturn.getQuantity())));
        }

        BigDecimal profit = revenue.subtract(cost);

        BigDecimal margin = BigDecimal.ZERO;

        if (revenue.compareTo(BigDecimal.ZERO) > 0) {
            margin = profit
                    .divide(revenue, 4, RoundingMode.HALF_UP)
                    .multiply(BigDecimal.valueOf(100));
        }

        return new ProfitIncomeReportResponse(
                startDate, endDate, revenue, cost, profit, margin);
    }

    public StockReport getStockReport() {

        LocalDate today = LocalDate.now();

        List<Medicine> medicines = entityManager.createQuery(
                "SELECT m FROM Medicine m ORDER BY m.medicineName",
                Medicine.class).getResultList();

        List<MedicineBatch> batches = entityManager.createQuery("""
                SELECT b FROM MedicineBatch b
                JOIN FETCH b.medicine
                WHERE b.quantityAvailable > 0
                """, MedicineBatch.class).getResultList();

        Map<UUID, List<MedicineBatch>> batchesByMedicine = new HashMap<>();

        for (MedicineBatch batch : batches) {
            batchesByMedicine
                    .computeIfAbsent(batch.getMedicine().getMedicineId(),
                            key -> new ArrayList<>())
                    .add(batch);
        }

        List<StockReportRow> rows = new ArrayList<>();

        int lowStockCount = 0;
        BigDecimal totalValue = BigDecimal.ZERO;
        BigDecimal expiredValue = BigDecimal.ZERO;

        for (Medicine medicine : medicines) {

            int sellable = 0;
            int expired = 0;
            BigDecimal value = BigDecimal.ZERO;

            for (MedicineBatch batch : batchesByMedicine.getOrDefault(
                    medicine.getMedicineId(), List.of())) {

                BigDecimal batchValue = batch.getPurchasePrice()
                        .multiply(BigDecimal.valueOf(
                                batch.getQuantityAvailable()));

                if (batch.getExpiryDate().isAfter(today)) {
                    sellable += batch.getQuantityAvailable();
                    value = value.add(batchValue);
                    totalValue = totalValue.add(batchValue);
                } else {
                    expired += batch.getQuantityAvailable();
                    expiredValue = expiredValue.add(batchValue);
                }
            }

            boolean lowStock = sellable <= medicine.getReorderLevel();

            if (lowStock) {
                lowStockCount++;
            }

            rows.add(new StockReportRow(
                    medicine.getMedicineId(),
                    medicine.getMedicineName(),
                    sellable,
                    expired,
                    medicine.getReorderLevel(),
                    lowStock,
                    value));
        }

        return new StockReport(
                today,
                rows.size(),
                lowStockCount,
                totalValue,
                expiredValue,
                rows);
    }


    public PurchaseReport getPurchaseReport(
            LocalDate startDate,
            LocalDate endDate) {

        validateRange(startDate, endDate);

        List<Grn> grns = entityManager.createQuery("""
                        SELECT g FROM Grn g
                        JOIN FETCH g.supplier
                        WHERE g.receivedDate BETWEEN :start AND :end
                        """, Grn.class)
                .setParameter("start", startOf(startDate))
                .setParameter("end", endOf(endDate))
                .getResultList();

        BigDecimal totalPurchased = BigDecimal.ZERO;

        Map<UUID, String> names = new HashMap<>();
        Map<UUID, Integer> counts = new HashMap<>();
        Map<UUID, BigDecimal> totals = new HashMap<>();

        for (Grn grn : grns) {

            UUID supplierId = grn.getSupplier().getSupplierId();

            names.put(supplierId, grn.getSupplier().getSupplierName());
            counts.merge(supplierId, 1, Integer::sum);
            totals.merge(supplierId, grn.getTotalAmount(), BigDecimal::add);

            totalPurchased = totalPurchased.add(grn.getTotalAmount());
        }

        List<PurchaseSupplierRow> suppliers = new ArrayList<>();

        for (UUID supplierId : names.keySet()) {
            suppliers.add(new PurchaseSupplierRow(
                    supplierId,
                    names.get(supplierId),
                    counts.get(supplierId),
                    totals.get(supplierId)));
        }

        suppliers.sort(Comparator
                .comparing(PurchaseSupplierRow::totalAmount).reversed());

        Map<String, Long> ordersByStatus = new LinkedHashMap<>();

        List<Object[]> statusRows = entityManager.createQuery("""
                        SELECT p.status, COUNT(p)
                        FROM PurchaseOrder p
                        WHERE p.orderDate BETWEEN :start AND :end
                        GROUP BY p.status
                        ORDER BY p.status
                        """, Object[].class)
                .setParameter("start", startOf(startDate))
                .setParameter("end", endOf(endDate))
                .getResultList();

        for (Object[] row : statusRows) {
            ordersByStatus.put(String.valueOf(row[0]),
                    ((Number) row[1]).longValue());
        }

        return new PurchaseReport(
                startDate,
                endDate,
                grns.size(),
                totalPurchased,
                ordersByStatus,
                suppliers);
    }

    public ExpiryReport getExpiryReport(int days) {

        if (days < 1 || days > 365) {
            throw new IllegalArgumentException(
                    "Days must be between 1 and 365");
        }

        LocalDate today = LocalDate.now();
        LocalDate limit = today.plusDays(days);

        List<MedicineBatch> batches = entityManager.createQuery("""
                        SELECT b FROM MedicineBatch b
                        JOIN FETCH b.medicine
                        WHERE b.quantityAvailable > 0
                          AND b.expiryDate <= :limit
                        ORDER BY b.expiryDate
                        """, MedicineBatch.class)
                .setParameter("limit", limit)
                .getResultList();

        List<ExpiryReportRow> expired = new ArrayList<>();
        List<ExpiryReportRow> nearExpiry = new ArrayList<>();

        BigDecimal expiredValue = BigDecimal.ZERO;
        BigDecimal nearValue = BigDecimal.ZERO;

        for (MedicineBatch batch : batches) {

            BigDecimal value = batch.getPurchasePrice().multiply(
                    BigDecimal.valueOf(batch.getQuantityAvailable()));

            ExpiryReportRow row = new ExpiryReportRow(
                    batch.getBatchId(),
                    batch.getMedicine().getMedicineId(),
                    batch.getMedicine().getMedicineName(),
                    batch.getBatchNumber(),
                    batch.getExpiryDate(),
                    ChronoUnit.DAYS.between(today, batch.getExpiryDate()),
                    batch.getQuantityAvailable(),
                    value);

            if (!batch.getExpiryDate().isAfter(today)) {
                expired.add(row);
                expiredValue = expiredValue.add(value);
            } else {
                nearExpiry.add(row);
                nearValue = nearValue.add(value);
            }
        }

        return new ExpiryReport(
                today,
                days,
                expired.size(),
                nearExpiry.size(),
                expiredValue,
                nearValue,
                expired,
                nearExpiry);
    }

    public DailyIncome getDailyIncomeForCashier(
            UUID cashierId,
            LocalDate date) {

        List<Sale> sales = entityManager.createQuery("""
                        SELECT s FROM Sale s
                        WHERE s.cashier.userId = :cashierId
                          AND s.status = :status
                          AND s.saleDate BETWEEN :start AND :end
                        """, Sale.class)
                .setParameter("cashierId", cashierId)
                .setParameter("status", COMPLETED)
                .setParameter("start", startOf(date))
                .setParameter("end", endOf(date))
                .getResultList();

        BigDecimal total = sales.stream()
                .map(Sale::getTotalAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        return new DailyIncome(cashierId, date, sales.size(), total);
    }

    private List<Sale> findCompletedSales(
            LocalDate startDate,
            LocalDate endDate) {

        return entityManager.createQuery("""
                        SELECT s FROM Sale s
                        WHERE s.status = :status
                          AND s.saleDate BETWEEN :start AND :end
                        """, Sale.class)
                .setParameter("status", COMPLETED)
                .setParameter("start", startOf(startDate))
                .setParameter("end", endOf(endDate))
                .getResultList();
    }

    private List<SaleReturn> findReturns(
            LocalDate startDate,
            LocalDate endDate) {

        return entityManager.createQuery("""
                        SELECT r FROM SaleReturn r
                        JOIN FETCH r.saleItem
                        WHERE r.returnDate BETWEEN :start AND :end
                        """, SaleReturn.class)
                .setParameter("start", startOf(startDate))
                .setParameter("end", endOf(endDate))
                .getResultList();
    }

    private BigDecimal refundAmount(SaleReturn saleReturn) {

        SaleItem item = saleReturn.getSaleItem();

        return item.getTotalPrice()
                .multiply(BigDecimal.valueOf(saleReturn.getQuantity()))
                .divide(BigDecimal.valueOf(item.getQuantity()),
                        2, RoundingMode.HALF_UP);
    }

    private String periodKey(LocalDateTime dateTime, String grouping) {

        return "MONTH".equals(grouping)
                ? YearMonth.from(dateTime).toString()
                : dateTime.toLocalDate().toString();
    }

    private String normalizeGroupBy(String groupBy) {

        String grouping = groupBy == null
                ? "DAY" : groupBy.trim().toUpperCase();

        if (!grouping.equals("DAY") && !grouping.equals("MONTH")) {
            throw new IllegalArgumentException(
                    "groupBy must be DAY or MONTH");
        }

        return grouping;
    }

    private void validateRange(LocalDate startDate, LocalDate endDate) {

        if (startDate == null || endDate == null) {
            throw new IllegalArgumentException(
                    "Start date and end date are required");
        }

        if (startDate.isAfter(endDate)) {
            throw new IllegalArgumentException(
                    "Start date cannot be after end date");
        }

        if (ChronoUnit.DAYS.between(startDate, endDate) > MAX_RANGE_DAYS) {
            throw new IllegalArgumentException(
                    "The date range cannot be longer than "
                            + MAX_RANGE_DAYS + " days");
        }
    }

    private LocalDateTime startOf(LocalDate date) {
        return date.atStartOfDay();
    }

    private LocalDateTime endOf(LocalDate date) {
        return date.plusDays(1).atStartOfDay().minusNanos(1);
    }
}