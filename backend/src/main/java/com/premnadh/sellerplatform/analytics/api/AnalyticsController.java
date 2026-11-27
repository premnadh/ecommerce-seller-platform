package com.premnadh.sellerplatform.analytics.api;

import com.premnadh.sellerplatform.analytics.api.dto.AnalyticsOverviewResponse;
import com.premnadh.sellerplatform.analytics.api.dto.InventoryAnalyticsResponse;
import com.premnadh.sellerplatform.analytics.api.dto.SalesAnalyticsResponse;
import com.premnadh.sellerplatform.analytics.api.dto.TopProductsResponse;
import com.premnadh.sellerplatform.analytics.application.AnalyticsService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/analytics")
@Tag(name = "Seller analytics", description = "Currency-aware sales, order and inventory summaries for the authenticated seller.")
@SecurityRequirement(name = "bearerAuth")
public class AnalyticsController {

    private final AnalyticsService analyticsService;

    public AnalyticsController(AnalyticsService analyticsService) {
        this.analyticsService = analyticsService;
    }

    @Operation(summary = "Get analytics overview", description = "Returns order counts by status and recognised revenue grouped by currency for the authenticated seller.")
    @GetMapping("/overview")
    public ResponseEntity<AnalyticsOverviewResponse> getOverview(
            @AuthenticationPrincipal Jwt jwt
    ) {
        UUID sellerId = getAuthenticatedSellerId(jwt);

        return ResponseEntity.ok(
                analyticsService.getOverview(sellerId)
        );
    }

    @Operation(summary = "Get daily sales", description = "Returns confirmed daily sales grouped by UTC date and currency. Defaults to the service reporting date range when dates are omitted.")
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

    @Operation(summary = "Get top products", description = "Returns the top-selling products for the supplied date range, grouped by product snapshot and currency.")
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

    @Operation(summary = "Get inventory analytics", description = "Returns tracked product, low-stock and quantity totals for the authenticated seller.")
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
