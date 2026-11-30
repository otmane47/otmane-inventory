package com.otmane.inventory.dto;

import java.util.List;

public record SaleRequest(List<SaleItemRequest> items) {
}