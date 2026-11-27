package com.premnadh.sellerplatform.analytics.api.dto;

import java.math.BigDecimal;

public record CurrencyOverview(
        String currency,
        long confirmedOrders,
        long pendingOrders,
        long paymentFailedOrders,
        long cancelledOrders,
        BigDecimal recognisedRevenue
) {
}
