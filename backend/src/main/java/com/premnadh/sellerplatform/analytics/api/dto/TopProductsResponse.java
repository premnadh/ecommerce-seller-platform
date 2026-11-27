package com.premnadh.sellerplatform.analytics.api.dto;

import java.time.LocalDate;
import java.util.List;

public record TopProductsResponse(
        LocalDate startDate,
        LocalDate endDate,
        List<TopProductMetric> products
) {
}
