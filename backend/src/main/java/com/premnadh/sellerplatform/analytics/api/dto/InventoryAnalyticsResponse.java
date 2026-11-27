package com.premnadh.sellerplatform.analytics.api.dto;

public record InventoryAnalyticsResponse(
        long trackedProducts,
        long lowStockProducts,
        long quantityOnHand,
        long quantityReserved,
        long availableQuantity
) {
}
