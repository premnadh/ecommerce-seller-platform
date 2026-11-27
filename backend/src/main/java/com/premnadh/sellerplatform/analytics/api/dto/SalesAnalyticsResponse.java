package com.premnadh.sellerplatform.analytics.api.dto;

import java.time.LocalDate;
import java.util.List;

public record SalesAnalyticsResponse(
        LocalDate startDate,
        LocalDate endDate,
        List<DailySalesPoint> points
) {
}
