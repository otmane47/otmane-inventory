package com.otmane.inventory.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import lombok.*;
import java.math.BigDecimal;

@Entity
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Article {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank(message = "Name is required")
    @Column(nullable = false)
    private String name;

    @NotBlank(message = "Reference is required")
    @Column(nullable = false, unique = true)
    private String reference;

    @NotNull(message = "Price is required")
    @PositiveOrZero(message = "Price cannot be negative")
    private BigDecimal price;

    @PositiveOrZero(message = "Quantity cannot be negative")
    private int quantity;

    @PositiveOrZero(message = "Alert threshold cannot be negative")
    private int alertThreshold;

    @ManyToOne
    @JoinColumn(name = "category_id")
    private Category category;
}