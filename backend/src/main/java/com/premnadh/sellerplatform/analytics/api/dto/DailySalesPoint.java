package com.premnadh.sellerplatform.analytics.api.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public record DailySalesPoint(
        LocalDate date,
        String currency,
        long orderCount,
        BigDecimal revenue
) {
}
