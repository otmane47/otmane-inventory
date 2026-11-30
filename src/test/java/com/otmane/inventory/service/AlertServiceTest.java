package com.otmane.inventory.service;

import com.otmane.inventory.dto.AlertResponse;
import com.otmane.inventory.model.Article;
import com.otmane.inventory.model.Category;
import com.otmane.inventory.repository.ArticleRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AlertServiceTest {

    @Mock
    private ArticleRepository articleRepository;

    @InjectMocks
    private AlertService alertService;

    private Article article(Long id, String name, int quantity, int threshold) {
        return new Article(id, name, "REF" + id, new BigDecimal("10.00"),
                quantity, threshold, new Category(1L, "Electronics"));
    }

    @Test
    void levelsAreComputedFromQuantityAndThreshold() {
        when(articleRepository.findLowStock()).thenReturn(List.of(
                article(1L, "Empty", 0, 10),
                article(2L, "Critical", 5, 10),
                article(3L, "Low", 7, 10)));

        List<AlertResponse> alerts = alertService.getLowStockAlerts();

        assertThat(alerts).extracting(AlertResponse::level)
                .containsExactly("OUT_OF_STOCK", "CRITICAL", "LOW");
        assertThat(alerts.get(0).missingUnits()).isEqualTo(10);
        assertThat(alerts.get(2).missingUnits()).isEqualTo(3);
        assertThat(alerts.get(2).category()).isEqualTo("Electronics");
    }

    @Test
    void noAlertsWhenNothingIsLow() {
        when(articleRepository.findLowStock()).thenReturn(List.of());

        assertThat(alertService.getLowStockAlerts()).isEmpty();
    }
}