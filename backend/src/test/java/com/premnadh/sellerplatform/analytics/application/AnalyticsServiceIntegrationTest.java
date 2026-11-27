package com.premnadh.sellerplatform.analytics.application;

import com.premnadh.sellerplatform.analytics.api.dto.AnalyticsOverviewResponse;
import com.premnadh.sellerplatform.analytics.api.dto.CurrencyOverview;
import com.premnadh.sellerplatform.analytics.api.dto.DailySalesPoint;
import com.premnadh.sellerplatform.analytics.api.dto.InventoryAnalyticsResponse;
import com.premnadh.sellerplatform.analytics.api.dto.SalesAnalyticsResponse;
import com.premnadh.sellerplatform.analytics.api.dto.TopProductsResponse;
import com.premnadh.sellerplatform.inventory.domain.InventoryItem;
import com.premnadh.sellerplatform.inventory.repository.InventoryItemRepository;
import com.premnadh.sellerplatform.orders.domain.Order;
import com.premnadh.sellerplatform.orders.domain.OrderItem;
import com.premnadh.sellerplatform.orders.repository.OrderItemRepository;
import com.premnadh.sellerplatform.orders.repository.OrderRepository;
import com.premnadh.sellerplatform.product.domain.Product;
import com.premnadh.sellerplatform.product.repository.ProductRepository;
import com.premnadh.sellerplatform.seller.domain.SellerAccount;
import com.premnadh.sellerplatform.seller.repository.SellerAccountRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Base64;
import java.util.UUID;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Testcontainers
@Transactional
class AnalyticsServiceIntegrationTest {

    @Container
    static final PostgreSQLContainer POSTGRES =
            new PostgreSQLContainer("postgres:17-alpine");

    @Autowired
    private AnalyticsService analyticsService;

    @Autowired
    private SellerAccountRepository sellerRepository;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private OrderItemRepository orderItemRepository;

    @Autowired
    private InventoryItemRepository inventoryItemRepository;

    private UUID sellerAId;
    private UUID sellerBId;
    private UUID productAId;
    private UUID productBId;

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);

        String testSecret = Base64.getEncoder().encodeToString(
                "integration-test-jwt-secret-at-least-32-bytes"
                        .getBytes(StandardCharsets.UTF_8)
        );

        registry.add("app.security.jwt.secret", () -> testSecret);
    }

    @BeforeEach
    void setUp() {
        SellerAccount sellerA = sellerRepository.save(
                new SellerAccount(
                        "Analytics Seller A",
                        "analytics-a-" + UUID.randomUUID() + "@example.com",
                        "test-password-hash"
                )
        );

        SellerAccount sellerB = sellerRepository.save(
                new SellerAccount(
                        "Analytics Seller B",
                        "analytics-b-" + UUID.randomUUID() + "@example.com",
                        "test-password-hash"
                )
        );

        sellerAId = sellerA.getId();
        sellerBId = sellerB.getId();

        Product productA = productRepository.saveAndFlush(
                new Product(
                        sellerAId,
                        "ANALYTICS-A-" + UUID.randomUUID(),
                        "Analytics Product A",
                        "Product used for analytics integration tests",
                        new BigDecimal("10.00"),
                        "GBP"
                )
        );

        Product productB = productRepository.saveAndFlush(
                new Product(
                        sellerAId,
                        "ANALYTICS-B-" + UUID.randomUUID(),
                        "Analytics Product B",
                        "Second product used for analytics tests",
                        new BigDecimal("20.00"),
                        "GBP"
                )
        );

        productAId = productA.getId();
        productBId = productB.getId();
    }

    private Order saveOrder(
            UUID sellerId,
            String currency,
            String amount,
            Consumer<Order> transition
    ) {
        BigDecimal total = new BigDecimal(amount);

        Order order = new Order(
                sellerId,
                "AN-" + UUID.randomUUID(),
                UUID.randomUUID(),
                "Analytics Customer",
                "customer@example.com",
                currency,
                total,
                total
        );

        transition.accept(order);

        return orderRepository.saveAndFlush(order);
    }

    private Order confirmedOrder(
            UUID sellerId,
            String currency,
            String amount
    ) {
        return saveOrder(sellerId, currency, amount, Order::confirm);
    }

    @Test
    void shouldCalculateOverviewByCurrencyAndOrderStatus() {
        confirmedOrder(sellerAId, "GBP", "100.00");
        confirmedOrder(sellerAId, "USD", "25.00");

        saveOrder(sellerAId, "GBP", "10.00", order -> {
        });

        saveOrder(sellerAId, "GBP", "20.00", Order::markPaymentFailed);

        saveOrder(sellerAId, "GBP", "30.00", order -> {
            order.confirm();
            order.cancel();
        });

        // Another seller's revenue must not appear in Seller A's overview.
        confirmedOrder(sellerBId, "GBP", "900.00");

        AnalyticsOverviewResponse response =
                analyticsService.getOverview(sellerAId);

        assertEquals(2, response.currencies().size());

        CurrencyOverview gbp = response.currencies().stream()
                .filter(item -> item.currency().equals("GBP"))
                .findFirst()
                .orElseThrow();

        assertEquals(1L, gbp.confirmedOrders());
        assertEquals(1L, gbp.pendingOrders());
        assertEquals(1L, gbp.paymentFailedOrders());
        assertEquals(1L, gbp.cancelledOrders());
        assertEquals(
                0,
                new BigDecimal("100.00")
                        .compareTo(gbp.recognisedRevenue())
        );

        CurrencyOverview usd = response.currencies().stream()
                .filter(item -> item.currency().equals("USD"))
                .findFirst()
                .orElseThrow();

        assertEquals(1L, usd.confirmedOrders());
        assertEquals(
                0,
                new BigDecimal("25.00")
                        .compareTo(usd.recognisedRevenue())
        );
    }

    @Test
    void shouldReturnDailySalesSeparatelyForEachCurrency() {
        confirmedOrder(sellerAId, "GBP", "100.00");
        confirmedOrder(sellerAId, "USD", "50.00");

        LocalDate today = LocalDate.now(ZoneOffset.UTC);

        SalesAnalyticsResponse response =
                analyticsService.getSales(sellerAId, today, today);

        assertEquals(today, response.startDate());
        assertEquals(today, response.endDate());
        assertEquals(2, response.points().size());

        DailySalesPoint gbp = response.points().stream()
                .filter(point -> point.currency().equals("GBP"))
                .findFirst()
                .orElseThrow();

        assertEquals(today, gbp.date());
        assertEquals(1L, gbp.orderCount());
        assertEquals(
                0,
                new BigDecimal("100.00").compareTo(gbp.revenue())
        );

        DailySalesPoint usd = response.points().stream()
                .filter(point -> point.currency().equals("USD"))
                .findFirst()
                .orElseThrow();

        assertEquals(1L, usd.orderCount());
        assertEquals(
                0,
                new BigDecimal("50.00").compareTo(usd.revenue())
        );
    }

    @Test
    void shouldCalculateTopProductsUsingConfirmedOrderItems() {
        Order firstOrder =
                confirmedOrder(sellerAId, "GBP", "20.00");

        Order secondOrder =
                confirmedOrder(sellerAId, "GBP", "30.00");

        orderItemRepository.saveAndFlush(
                new OrderItem(
                        sellerAId,
                        firstOrder.getId(),
                        productAId,
                        "ANALYTICS-PRODUCT-A",
                        "Analytics Product A",
                        new BigDecimal("10.00"),
                        2
                )
        );

        orderItemRepository.saveAndFlush(
                new OrderItem(
                        sellerAId,
                        secondOrder.getId(),
                        productAId,
                        "ANALYTICS-PRODUCT-A",
                        "Analytics Product A",
                        new BigDecimal("10.00"),
                        3
                )
        );

        // This order must not contribute to top-product analytics.
        Order failedOrder = saveOrder(
                sellerAId,
                "GBP",
                "100.00",
                Order::markPaymentFailed
        );

        orderItemRepository.saveAndFlush(
                new OrderItem(
                        sellerAId,
                        failedOrder.getId(),
                        productBId,
                        "ANALYTICS-PRODUCT-B",
                        "Analytics Product B",
                        new BigDecimal("20.00"),
                        5
                )
        );

        LocalDate today = LocalDate.now(ZoneOffset.UTC);

        TopProductsResponse response =
                analyticsService.getTopProducts(sellerAId, today, today);

        assertEquals(1, response.products().size());

        var topProduct = response.products().get(0);

        assertEquals(productAId, topProduct.productId());
        assertEquals("GBP", topProduct.currency());
        assertEquals(5L, topProduct.unitsSold());
        assertEquals(
                0,
                new BigDecimal("50.00").compareTo(topProduct.revenue())
        );
    }

    @Test
    void shouldCalculateInventoryTotalsForOnlyRequestedSeller() {
        inventoryItemRepository.saveAndFlush(
                new InventoryItem(
                        sellerAId,
                        productAId,
                        10,
                        2
                )
        );

        inventoryItemRepository.saveAndFlush(
                new InventoryItem(
                        sellerAId,
                        productBId,
                        3,
                        3
                )
        );

        // Seller B has no inventory belonging to Seller A.
        InventoryAnalyticsResponse response =
                analyticsService.getInventory(sellerAId);

        assertEquals(2L, response.trackedProducts());
        assertEquals(1L, response.lowStockProducts());
        assertEquals(13L, response.quantityOnHand());
        assertEquals(0L, response.quantityReserved());
        assertEquals(13L, response.availableQuantity());
    }

    @Test
    void shouldRejectDateRangeWhereStartIsAfterEnd() {
        LocalDate startDate = LocalDate.of(2026, 11, 22);
        LocalDate endDate = LocalDate.of(2026, 11, 21);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> analyticsService.getSales(
                        sellerAId,
                        startDate,
                        endDate
                )
        );

        assertEquals(400, exception.getStatusCode().value());
    }

    @Test
    void shouldReturnEmptyOverviewForSellerWithoutOrders() {
        AnalyticsOverviewResponse response =
                analyticsService.getOverview(sellerBId);

        assertTrue(response.currencies().isEmpty());
    }
}