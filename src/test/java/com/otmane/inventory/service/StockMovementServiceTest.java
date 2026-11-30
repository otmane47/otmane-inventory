package com.otmane.inventory.service;

import com.otmane.inventory.dto.MovementRequest;
import com.otmane.inventory.model.Article;
import com.otmane.inventory.model.MovementType;
import com.otmane.inventory.model.StockMovement;
import com.otmane.inventory.repository.ArticleRepository;
import com.otmane.inventory.repository.StockMovementRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class StockMovementServiceTest {

    @Mock
    private StockMovementRepository movementRepository;

    @Mock
    private ArticleRepository articleRepository;

    @InjectMocks
    private StockMovementService service;

    private Article articleWithStock(int quantity, int threshold) {
        return new Article(1L, "Wireless Mouse", "REF001",
                new BigDecimal("24.99"), quantity, threshold, null);
    }

    @Test
    void entryIncreasesStock() {
        Article article = articleWithStock(10, 5);
        when(articleRepository.findById(1L)).thenReturn(Optional.of(article));
        when(movementRepository.save(any(StockMovement.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        service.register(new MovementRequest(1L, MovementType.ENTRY, 20, "Delivery"));

        assertThat(article.getQuantity()).isEqualTo(30);
        verify(articleRepository).save(article);
        verify(movementRepository).save(any(StockMovement.class));
    }

    @Test
    void exitDecreasesStock() {
        Article article = articleWithStock(10, 5);
        when(articleRepository.findById(1L)).thenReturn(Optional.of(article));
        when(movementRepository.save(any(StockMovement.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        service.register(new MovementRequest(1L, MovementType.EXIT, 4, "Customer order"));

        assertThat(article.getQuantity()).isEqualTo(6);
    }

    @Test
    void exitOfAllTheStockIsAllowed() {
        Article article = articleWithStock(5, 2);
        when(articleRepository.findById(1L)).thenReturn(Optional.of(article));
        when(movementRepository.save(any(StockMovement.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        service.register(new MovementRequest(1L, MovementType.EXIT, 5, "Last units"));

        assertThat(article.getQuantity()).isZero();
    }

    @Test
    void negativeAdjustmentDecreasesStock() {
        Article article = articleWithStock(10, 5);
        when(articleRepository.findById(1L)).thenReturn(Optional.of(article));
        when(movementRepository.save(any(StockMovement.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        service.register(new MovementRequest(1L, MovementType.ADJUSTMENT, -3, "Damaged"));

        assertThat(article.getQuantity()).isEqualTo(7);
    }

    @Test
    void exitWithTooLittleStockIsRefusedAndNothingIsSaved() {
        Article article = articleWithStock(3, 1);
        when(articleRepository.findById(1L)).thenReturn(Optional.of(article));

        assertThatThrownBy(() -> service.register(
                new MovementRequest(1L, MovementType.EXIT, 10, "Too much")))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        ex -> assertThat(ex.getStatusCode().value()).isEqualTo(400))
                .hasMessageContaining("Not enough stock");

        assertThat(article.getQuantity()).isEqualTo(3);
        verify(articleRepository, never()).save(any());
        verify(movementRepository, never()).save(any());
    }

    @Test
    void zeroQuantityEntryIsRefused() {
        Article article = articleWithStock(10, 5);
        when(articleRepository.findById(1L)).thenReturn(Optional.of(article));

        assertThatThrownBy(() -> service.register(
                new MovementRequest(1L, MovementType.ENTRY, 0, "Nothing")))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        ex -> assertThat(ex.getStatusCode().value()).isEqualTo(400));

        assertThat(article.getQuantity()).isEqualTo(10);
        verify(movementRepository, never()).save(any());
    }

    @Test
    void unknownArticleReturns404() {
        when(articleRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.register(
                new MovementRequest(99L, MovementType.ENTRY, 5, "Ghost article")))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        ex -> assertThat(ex.getStatusCode().value()).isEqualTo(404));
    }
}