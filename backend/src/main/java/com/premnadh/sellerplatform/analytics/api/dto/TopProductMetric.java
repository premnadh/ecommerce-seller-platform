package com.premnadh.sellerplatform.analytics.api.dto;

import java.math.BigDecimal;
import java.util.UUID;

public record TopProductMetric(
        UUID productId,
        String sku,
        String productName,
        String currency,
        long unitsSold,
        BigDecimal revenue
) {
}
