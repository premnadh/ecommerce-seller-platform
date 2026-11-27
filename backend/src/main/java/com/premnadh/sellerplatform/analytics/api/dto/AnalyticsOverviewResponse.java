package com.premnadh.sellerplatform.analytics.api.dto;

import java.util.List;

public record AnalyticsOverviewResponse(
        List<CurrencyOverview> currencies
) {
}
