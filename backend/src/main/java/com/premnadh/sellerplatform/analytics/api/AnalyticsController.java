package com.premnadh.sellerplatform.analytics.api;

import com.premnadh.sellerplatform.analytics.api.dto.AnalyticsOverviewResponse;
import com.premnadh.sellerplatform.analytics.api.dto.InventoryAnalyticsResponse;
import com.premnadh.sellerplatform.analytics.api.dto.SalesAnalyticsResponse;
import com.premnadh.sellerplatform.analytics.api.dto.TopProductsResponse;
import com.premnadh.sellerplatform.analytics.application.AnalyticsService;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/analytics")
public class AnalyticsController {

    private final AnalyticsService analyticsService;

    public AnalyticsController(AnalyticsService analyticsService) {
        this.analyticsService = analyticsService;
    }

    @GetMapping("/overview")
    public ResponseEntity<AnalyticsOverviewResponse> getOverview(
            @AuthenticationPrincipal Jwt jwt
    ) {
        UUID sellerId = getAuthenticatedSellerId(jwt);

        return ResponseEntity.ok(
                analyticsService.getOverview(sellerId)
        );
    }

    @GetMapping("/sales")
    public ResponseEntity<SalesAnalyticsResponse> getSales(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate startDate,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate endDate
    ) {
        UUID sellerId = getAuthenticatedSellerId(jwt);

        return ResponseEntity.ok(
                analyticsService.getSales(
                        sellerId,
                        startDate,
                        endDate
                )
        );
    }

    @GetMapping("/top-products")
    public ResponseEntity<TopProductsResponse> getTopProducts(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate startDate,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate endDate
    ) {
        UUID sellerId = getAuthenticatedSellerId(jwt);

        return ResponseEntity.ok(
                analyticsService.getTopProducts(
                        sellerId,
                        startDate,
                        endDate
                )
        );
    }

    @GetMapping("/inventory")
    public ResponseEntity<InventoryAnalyticsResponse> getInventory(
            @AuthenticationPrincipal Jwt jwt
    ) {
        UUID sellerId = getAuthenticatedSellerId(jwt);

        return ResponseEntity.ok(
                analyticsService.getInventory(sellerId)
        );
    }

    private UUID getAuthenticatedSellerId(Jwt jwt) {
        return UUID.fromString(jwt.getSubject());
    }
}
