package com.otmane.inventory.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record DashboardResponse(
        LocalDate from,
        LocalDate to,
        int salesCount,
        long totalUnits,
        BigDecimal totalRevenue,
        List<SalesStat> byProduct,
        List<SalesStat> byDate,
        List<SalesStat> byCategory
) {
}