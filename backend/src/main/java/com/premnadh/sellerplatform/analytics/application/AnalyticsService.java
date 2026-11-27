package com.premnadh.sellerplatform.analytics.application;

import com.premnadh.sellerplatform.analytics.api.dto.AnalyticsOverviewResponse;
import com.premnadh.sellerplatform.analytics.api.dto.CurrencyOverview;
import com.premnadh.sellerplatform.analytics.api.dto.DailySalesPoint;
import com.premnadh.sellerplatform.analytics.api.dto.InventoryAnalyticsResponse;
import com.premnadh.sellerplatform.analytics.api.dto.SalesAnalyticsResponse;
import com.premnadh.sellerplatform.analytics.api.dto.TopProductMetric;
import com.premnadh.sellerplatform.analytics.api.dto.TopProductsResponse;
import com.premnadh.sellerplatform.analytics.repository.AnalyticsRepository;
import com.premnadh.sellerplatform.inventory.domain.InventoryItem;
import com.premnadh.sellerplatform.inventory.repository.InventoryItemRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;

@Service
@Transactional(readOnly = true)
public class AnalyticsService {

    private final AnalyticsRepository analyticsRepository;
    private final InventoryItemRepository inventoryItemRepository;

    public AnalyticsService(
            AnalyticsRepository analyticsRepository,
            InventoryItemRepository inventoryItemRepository
    ) {
        this.analyticsRepository = analyticsRepository;
        this.inventoryItemRepository = inventoryItemRepository;
    }

    public AnalyticsOverviewResponse getOverview(UUID sellerId) {
        validateSellerId(sellerId);

        List<CurrencyOverview> currencies =
                analyticsRepository.findOverviewBySellerId(sellerId)
                        .stream()
                        .map(row -> new CurrencyOverview(
                                row.getCurrency().trim(),
                                valueOrZero(row.getConfirmedOrders()),
                                valueOrZero(row.getPendingOrders()),
                                valueOrZero(row.getPaymentFailedOrders()),
                                valueOrZero(row.getCancelledOrders()),
                                row.getRecognisedRevenue()
                        ))
                        .toList();

        return new AnalyticsOverviewResponse(currencies);
    }

    public SalesAnalyticsResponse getSales(
            UUID sellerId,
            LocalDate requestedStartDate,
            LocalDate requestedEndDate
    ) {
        validateSellerId(sellerId);

        DateRange range = resolveDateRange(
                requestedStartDate,
                requestedEndDate
        );

        List<DailySalesPoint> points =
                analyticsRepository.findDailySales(
                                sellerId,
                                range.startInclusive(),
                                range.endExclusive()
                        )
                        .stream()
                        .map(row -> new DailySalesPoint(
                                row.getSalesDate(),
                                row.getCurrency().trim(),
                                valueOrZero(row.getOrderCount()),
                                row.getRevenue()
                        ))
                        .toList();

        return new SalesAnalyticsResponse(
                range.startDate(),
                range.endDate(),
                points
        );
    }

    public TopProductsResponse getTopProducts(
            UUID sellerId,
            LocalDate requestedStartDate,
            LocalDate requestedEndDate
    ) {
        validateSellerId(sellerId);

        DateRange range = resolveDateRange(
                requestedStartDate,
                requestedEndDate
        );

        List<TopProductMetric> products =
                analyticsRepository.findTopProducts(
                                sellerId,
                                range.startInclusive(),
                                range.endExclusive()
                        )
                        .stream()
                        .map(row -> new TopProductMetric(
                                row.getProductId(),
                                row.getSku(),
                                row.getProductName(),
                                row.getCurrency().trim(),
                                valueOrZero(row.getUnitsSold()),
                                row.getRevenue()
                        ))
                        .toList();

        return new TopProductsResponse(
                range.startDate(),
                range.endDate(),
                products
        );
    }

    public InventoryAnalyticsResponse getInventory(UUID sellerId) {
        validateSellerId(sellerId);

        List<InventoryItem> inventory =
                inventoryItemRepository.findAllBySellerId(sellerId);

        long trackedProducts = inventory.size();

        long lowStockProducts =
                inventoryItemRepository
                        .findLowStockBySellerId(sellerId)
                        .size();

        long quantityOnHand = inventory.stream()
                .mapToLong(InventoryItem::getQuantityOnHand)
                .sum();

        long quantityReserved = inventory.stream()
                .mapToLong(InventoryItem::getQuantityReserved)
                .sum();

        long availableQuantity = inventory.stream()
                .mapToLong(InventoryItem::getAvailableQuantity)
                .sum();

        return new InventoryAnalyticsResponse(
                trackedProducts,
                lowStockProducts,
                quantityOnHand,
                quantityReserved,
                availableQuantity
        );
    }

    private DateRange resolveDateRange(
            LocalDate requestedStartDate,
            LocalDate requestedEndDate
    ) {
        LocalDate endDate = requestedEndDate != null
                ? requestedEndDate
                : LocalDate.now(ZoneOffset.UTC);

        LocalDate startDate = requestedStartDate != null
                ? requestedStartDate
                : endDate.minusDays(29);

        if (startDate.isAfter(endDate)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Start date must not be after end date"
            );
        }

        Instant startInclusive =
                startDate.atStartOfDay(ZoneOffset.UTC).toInstant();

        Instant endExclusive =
                endDate.plusDays(1)
                        .atStartOfDay(ZoneOffset.UTC)
                        .toInstant();

        return new DateRange(
                startDate,
                endDate,
                startInclusive,
                endExclusive
        );
    }

    private void validateSellerId(UUID sellerId) {
        if (sellerId == null) {
            throw new IllegalArgumentException(
                    "Seller ID is required"
            );
        }
    }

    private long valueOrZero(Long value) {
        return value == null ? 0L : value;
    }

    private record DateRange(
            LocalDate startDate,
            LocalDate endDate,
            Instant startInclusive,
            Instant endExclusive
    ) {
    }
}
