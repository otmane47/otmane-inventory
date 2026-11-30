package com.otmane.inventory.service;

import com.otmane.inventory.dto.DashboardResponse;
import com.otmane.inventory.dto.SalesStat;
import com.otmane.inventory.model.Sale;
import com.otmane.inventory.repository.SaleRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class DashboardService {

    private final SaleRepository saleRepository;

    private record Line(LocalDate date, String product, String category,
                        int units, BigDecimal revenue) {
    }

    public DashboardResponse build(LocalDate from, LocalDate to) {
        LocalDate end = (to != null) ? to : LocalDate.now();
        LocalDate start = (from != null) ? from : end.minusDays(30);

        if (start.isAfter(end)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "'from' must be before or equal to 'to'");
        }

        List<Sale> sales = saleRepository.findWithItemsBetween(
                start.atStartOfDay(), end.plusDays(1).atStartOfDay());

        List<Line> lines = sales.stream()
                .flatMap(sale -> sale.getItems().stream().map(item -> new Line(
                        sale.getSaleDate().toLocalDate(),
                        item.getArticle().getName(),
                        item.getArticle().getCategory() != null
                                ? item.getArticle().getCategory().getName()
                                : "No category",
                        item.getQuantity(),
                        item.getUnitPrice().multiply(
                                BigDecimal.valueOf(item.getQuantity())))))
                .toList();

        long totalUnits = lines.stream().mapToLong(Line::units).sum();
        BigDecimal totalRevenue = lines.stream()
                .map(Line::revenue)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        List<SalesStat> byProduct = groupBy(lines, Line::product).stream()
                .sorted(Comparator.comparing(SalesStat::revenue).reversed())
                .toList();

        List<SalesStat> byCategory = groupBy(lines, Line::category).stream()
                .sorted(Comparator.comparing(SalesStat::revenue).reversed())
                .toList();

        List<SalesStat> byDate = groupBy(lines, line -> line.date().toString());

        return new DashboardResponse(start, end, sales.size(), totalUnits,
                totalRevenue, byProduct, byDate, byCategory);
    }

    private List<SalesStat> groupBy(List<Line> lines, Function<Line, String> key) {
        Map<String, List<Line>> grouped = lines.stream()
                .collect(Collectors.groupingBy(key, TreeMap::new, Collectors.toList()));

        return grouped.entrySet().stream()
                .map(entry -> new SalesStat(
                        entry.getKey(),
                        entry.getValue().stream().mapToLong(Line::units).sum(),
                        entry.getValue().stream()
                                .map(Line::revenue)
                                .reduce(BigDecimal.ZERO, BigDecimal::add)))
                .toList();
    }
}