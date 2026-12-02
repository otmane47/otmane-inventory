package com.otmane.inventory.repository;

import com.otmane.inventory.model.Sale;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface SaleRepository extends JpaRepository<Sale, Long> {

    @EntityGraph(attributePaths = {"items", "items.article", "items.article.category"})
    List<Sale> findAllByOrderBySaleDateDesc();

    @Query("""
            select distinct s from Sale s
            left join fetch s.items i
            left join fetch i.article a
            left join fetch a.category
            where s.saleDate >= :startDate and s.saleDate < :endDate
            order by s.saleDate
            """)
    List<Sale> findWithItemsBetween(@Param("startDate") LocalDateTime startDate,
                                    @Param("endDate") LocalDateTime endDate);
}