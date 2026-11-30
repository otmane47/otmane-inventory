package com.otmane.inventory.service;

import com.otmane.inventory.dto.MovementRequest;
import com.otmane.inventory.dto.SaleItemRequest;
import com.otmane.inventory.dto.SaleRequest;
import com.otmane.inventory.model.Article;
import com.otmane.inventory.model.MovementType;
import com.otmane.inventory.model.Sale;
import com.otmane.inventory.model.SaleItem;
import com.otmane.inventory.repository.ArticleRepository;
import com.otmane.inventory.repository.SaleRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class SaleService {

    private final SaleRepository saleRepository;
    private final ArticleRepository articleRepository;
    private final StockMovementService movementService;

    public List<Sale> findAll() {
        return saleRepository.findAllByOrderBySaleDateDesc();
    }

    public Sale findById(Long id) {
        return saleRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Sale not found"));
    }

    @Transactional
    public Sale create(SaleRequest request) {
        if (request == null || request.items() == null || request.items().isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "A sale needs at least one item");
        }

        Sale sale = new Sale();
        sale.setSaleDate(LocalDateTime.now());
        sale.setTotalAmount(BigDecimal.ZERO);
        sale = saleRepository.save(sale);

        BigDecimal total = BigDecimal.ZERO;

        for (SaleItemRequest line : request.items()) {
            if (line.articleId() == null || line.quantity() <= 0) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "Each item needs an articleId and a quantity greater than 0");
            }

            Article article = articleRepository.findById(line.articleId())
                    .orElseThrow(() -> new ResponseStatusException(
                            HttpStatus.NOT_FOUND, "Article not found: " + line.articleId()));

            if (article.getPrice() == null) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "Article has no price: " + article.getName());
            }

            movementService.register(new MovementRequest(
                    article.getId(), MovementType.EXIT, line.quantity(),
                    "Sale #" + sale.getId()));

            sale.getItems().add(new SaleItem(
                    null, article, line.quantity(), article.getPrice()));

            total = total.add(article.getPrice()
                    .multiply(BigDecimal.valueOf(line.quantity())));
        }

        sale.setTotalAmount(total);
        return saleRepository.save(sale);
    }
}