package com.otmane.inventory;

import com.otmane.inventory.dto.AlertResponse;
import com.otmane.inventory.dto.DashboardResponse;
import com.otmane.inventory.dto.MovementRequest;
import com.otmane.inventory.dto.SaleItemRequest;
import com.otmane.inventory.dto.SaleRequest;
import com.otmane.inventory.dto.SalesStat;
import com.otmane.inventory.model.Article;
import com.otmane.inventory.model.Category;
import com.otmane.inventory.model.MovementType;
import com.otmane.inventory.model.Sale;
import com.otmane.inventory.repository.ArticleRepository;
import com.otmane.inventory.repository.CategoryRepository;
import com.otmane.inventory.service.AlertService;
import com.otmane.inventory.service.DashboardService;
import com.otmane.inventory.service.SaleService;
import com.otmane.inventory.service.StockMovementService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
class StockFlowIntegrationTest {

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private ArticleRepository articleRepository;

    @Autowired
    private StockMovementService movementService;

    @Autowired
    private SaleService saleService;

    @Autowired
    private AlertService alertService;

    @Autowired
    private DashboardService dashboardService;

    private Category newCategory() {
        return categoryRepository.save(new Category(null, "Cat-" + UUID.randomUUID()));
    }

    private Article newArticle(Category category, String name, int quantity, String price) {
        return articleRepository.save(new Article(null, name, "REF-" + UUID.randomUUID(),
                new BigDecimal(price), quantity, 2, category));
    }

    private int currentQuantity(Article article) {
        return articleRepository.findById(article.getId()).orElseThrow().getQuantity();
    }

    @Test
    void saleReducesStockAndAppearsInDashboard() {
        Category category = newCategory();
        String name = "Product-" + UUID.randomUUID();
        Article article = newArticle(category, name, 10, "20.00");

        Sale sale = saleService.create(
                new SaleRequest(List.of(new SaleItemRequest(article.getId(), 3))));

        assertThat(sale.getTotalAmount()).isEqualByComparingTo("60.00");
        assertThat(currentQuantity(article)).isEqualTo(7);
        assertThat(movementService.findByArticle(article.getId())).hasSize(1);

        LocalDate today = LocalDate.now();
        DashboardResponse dashboard =
                dashboardService.build(today.minusDays(1), today.plusDays(1));
        SalesStat stat = dashboard.byProduct().stream()
                .filter(s -> s.label().equals(name))
                .findFirst()
                .orElseThrow();

        assertThat(stat.unitsSold()).isEqualTo(3);
        assertThat(stat.revenue()).isEqualByComparingTo("60.00");
    }

    @Test
    void failedSaleChangesNothing() {
        Category category = newCategory();
        Article plenty = newArticle(category, "Plenty-" + UUID.randomUUID(), 10, "5.00");
        Article scarce = newArticle(category, "Scarce-" + UUID.randomUUID(), 1, "5.00");

        SaleRequest request = new SaleRequest(List.of(
                new SaleItemRequest(plenty.getId(), 2),
                new SaleItemRequest(scarce.getId(), 5)));

        assertThatThrownBy(() -> saleService.create(request))
                .isInstanceOf(ResponseStatusException.class);

        assertThat(currentQuantity(plenty)).isEqualTo(10);
        assertThat(currentQuantity(scarce)).isEqualTo(1);
        assertThat(movementService.findByArticle(plenty.getId())).isEmpty();
    }

    @Test
    void exitBelowThresholdCreatesAnAlertAndEntryRemovesIt() {
        Category category = newCategory();
        Article article = newArticle(category, "Alert-" + UUID.randomUUID(), 10, "9.99");

        movementService.register(
                new MovementRequest(article.getId(), MovementType.EXIT, 9, "Big order"));

        List<AlertResponse> alerts = alertService.getLowStockAlerts().stream()
                .filter(a -> a.articleId().equals(article.getId()))
                .toList();
        assertThat(alerts).hasSize(1);
        assertThat(alerts.get(0).quantity()).isEqualTo(1);
        assertThat(alerts.get(0).level()).isEqualTo("CRITICAL");

        movementService.register(
                new MovementRequest(article.getId(), MovementType.ENTRY, 50, "Delivery"));

        assertThat(alertService.getLowStockAlerts().stream()
                .anyMatch(a -> a.articleId().equals(article.getId()))).isFalse();
    }

    @Test
    void duplicateReferenceIsRejectedByTheDatabase() {
        Category category = newCategory();
        Article first = newArticle(category, "First-" + UUID.randomUUID(), 5, "1.00");
        Article duplicate = new Article(null, "Second", first.getReference(),
                new BigDecimal("1.00"), 1, 1, category);

        assertThatThrownBy(() -> articleRepository.saveAndFlush(duplicate))
                .isInstanceOf(DataIntegrityViolationException.class);
    }
}