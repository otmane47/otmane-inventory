package com.otmane.inventory.dto;

import java.math.BigDecimal;

public record SalesStat(String label, long unitsSold, BigDecimal revenue) {
}