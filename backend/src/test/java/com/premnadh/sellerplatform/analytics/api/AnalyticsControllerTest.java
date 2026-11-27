package com.premnadh.sellerplatform.analytics.api;

import com.premnadh.sellerplatform.analytics.api.dto.AnalyticsOverviewResponse;
import com.premnadh.sellerplatform.analytics.api.dto.CurrencyOverview;
import com.premnadh.sellerplatform.analytics.api.dto.DailySalesPoint;
import com.premnadh.sellerplatform.analytics.api.dto.InventoryAnalyticsResponse;
import com.premnadh.sellerplatform.analytics.api.dto.SalesAnalyticsResponse;
import com.premnadh.sellerplatform.analytics.api.dto.TopProductMetric;
import com.premnadh.sellerplatform.analytics.api.dto.TopProductsResponse;
import com.premnadh.sellerplatform.analytics.application.AnalyticsService;
import com.premnadh.sellerplatform.security.config.SecurityConfiguration;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(AnalyticsController.class)
@Import(SecurityConfiguration.class)
class AnalyticsControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AnalyticsService analyticsService;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    private UUID sellerId;

    @BeforeEach
    void setUp() {
        sellerId = UUID.randomUUID();
    }

    private RequestPostProcessor sellerJwt() {
        return jwt().jwt(token ->
                token.subject(sellerId.toString())
        );
    }

    @Test
    void shouldRejectUnauthenticatedAnalyticsRequests() throws Exception {
        mockMvc.perform(get("/api/v1/analytics/overview"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/v1/analytics/sales"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/v1/analytics/top-products"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/v1/analytics/inventory"))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(analyticsService);
    }

    @Test
    void shouldReturnOverviewForAuthenticatedSeller() throws Exception {
        AnalyticsOverviewResponse response =
                new AnalyticsOverviewResponse(List.of(
                        new CurrencyOverview(
                                "GBP", 10, 2, 1, 1,
                                new BigDecimal("1250.00")
                        ),
                        new CurrencyOverview(
                                "USD", 5, 1, 0, 0,
                                new BigDecimal("750.00")
                        )
                ));

        when(analyticsService.getOverview(sellerId))
                .thenReturn(response);

        mockMvc.perform(get("/api/v1/analytics/overview")
                        .with(sellerJwt()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.currencies.length()").value(2))
                .andExpect(jsonPath("$.currencies[0].currency").value("GBP"))
                .andExpect(jsonPath("$.currencies[0].confirmedOrders").value(10))
                .andExpect(jsonPath("$.currencies[0].pendingOrders").value(2))
                .andExpect(jsonPath("$.currencies[0].paymentFailedOrders").value(1))
                .andExpect(jsonPath("$.currencies[0].cancelledOrders").value(1))
                .andExpect(jsonPath("$.currencies[0].recognisedRevenue").value(1250.00))
                .andExpect(jsonPath("$.currencies[1].currency").value("USD"))
                .andExpect(jsonPath("$.currencies[1].recognisedRevenue").value(750.00));

        verify(analyticsService).getOverview(sellerId);
    }

    @Test
    void shouldReturnSalesForAuthenticatedSellerAndRequestedDateRange()
            throws Exception {
        LocalDate startDate = LocalDate.of(2026, 11, 1);
        LocalDate endDate = LocalDate.of(2026, 11, 27);

        SalesAnalyticsResponse response = new SalesAnalyticsResponse(
                startDate,
                endDate,
                List.of(
                        new DailySalesPoint(
                                LocalDate.of(2026, 11, 10),
                                "GBP", 3, new BigDecimal("450.00")
                        ),
                        new DailySalesPoint(
                                LocalDate.of(2026, 11, 11),
                                "USD", 2, new BigDecimal("200.00")
                        )
                )
        );

        when(analyticsService.getSales(sellerId, startDate, endDate))
                .thenReturn(response);

        mockMvc.perform(get("/api/v1/analytics/sales")
                        .with(sellerJwt())
                        .param("startDate", "2026-11-01")
                        .param("endDate", "2026-11-27"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.startDate").value("2026-11-01"))
                .andExpect(jsonPath("$.endDate").value("2026-11-27"))
                .andExpect(jsonPath("$.points.length()").value(2))
                .andExpect(jsonPath("$.points[0].date").value("2026-11-10"))
                .andExpect(jsonPath("$.points[0].currency").value("GBP"))
                .andExpect(jsonPath("$.points[0].orderCount").value(3))
                .andExpect(jsonPath("$.points[0].revenue").value(450.00))
                .andExpect(jsonPath("$.points[1].currency").value("USD"));

        verify(analyticsService).getSales(sellerId, startDate, endDate);
    }

    @Test
    void shouldReturnTopProductsForAuthenticatedSellerAndRequestedDateRange()
            throws Exception {
        LocalDate startDate = LocalDate.of(2026, 11, 1);
        LocalDate endDate = LocalDate.of(2026, 11, 27);
        UUID productId = UUID.randomUUID();

        TopProductsResponse response = new TopProductsResponse(
                startDate,
                endDate,
                List.of(
                        new TopProductMetric(
                                productId,
                                "PHONE-001",
                                "Samsung Galaxy S25",
                                "GBP",
                                5,
                                new BigDecimal("3999.95")
                        )
                )
        );

        when(analyticsService.getTopProducts(sellerId, startDate, endDate))
                .thenReturn(response);

        mockMvc.perform(get("/api/v1/analytics/top-products")
                        .with(sellerJwt())
                        .param("startDate", "2026-11-01")
                        .param("endDate", "2026-11-27"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.startDate").value("2026-11-01"))
                .andExpect(jsonPath("$.endDate").value("2026-11-27"))
                .andExpect(jsonPath("$.products.length()").value(1))
                .andExpect(jsonPath("$.products[0].productId").value(productId.toString()))
                .andExpect(jsonPath("$.products[0].sku").value("PHONE-001"))
                .andExpect(jsonPath("$.products[0].productName").value("Samsung Galaxy S25"))
                .andExpect(jsonPath("$.products[0].currency").value("GBP"))
                .andExpect(jsonPath("$.products[0].unitsSold").value(5))
                .andExpect(jsonPath("$.products[0].revenue").value(3999.95));

        verify(analyticsService).getTopProducts(sellerId, startDate, endDate);
    }

    @Test
    void shouldReturnInventoryAnalyticsForAuthenticatedSeller()
            throws Exception {
        InventoryAnalyticsResponse response =
                new InventoryAnalyticsResponse(20, 4, 500, 75, 425);

        when(analyticsService.getInventory(sellerId))
                .thenReturn(response);

        mockMvc.perform(get("/api/v1/analytics/inventory")
                        .with(sellerJwt()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.trackedProducts").value(20))
                .andExpect(jsonPath("$.lowStockProducts").value(4))
                .andExpect(jsonPath("$.quantityOnHand").value(500))
                .andExpect(jsonPath("$.quantityReserved").value(75))
                .andExpect(jsonPath("$.availableQuantity").value(425));

        verify(analyticsService).getInventory(sellerId);
    }

    @Test
    void shouldPassNullDatesWhenSalesDateRangeIsNotProvided()
            throws Exception {
        when(analyticsService.getSales(sellerId, null, null))
                .thenReturn(new SalesAnalyticsResponse(
                        LocalDate.of(2026, 10, 29),
                        LocalDate.of(2026, 11, 27),
                        List.of()
                ));

        mockMvc.perform(get("/api/v1/analytics/sales")
                        .with(sellerJwt()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.points.length()").value(0));

        verify(analyticsService).getSales(sellerId, null, null);
    }

    @Test
    void shouldPassNullDatesWhenTopProductsDateRangeIsNotProvided()
            throws Exception {
        when(analyticsService.getTopProducts(sellerId, null, null))
                .thenReturn(new TopProductsResponse(
                        LocalDate.of(2026, 10, 29),
                        LocalDate.of(2026, 11, 27),
                        List.of()
                ));

        mockMvc.perform(get("/api/v1/analytics/top-products")
                        .with(sellerJwt()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.products.length()").value(0));

        verify(analyticsService).getTopProducts(sellerId, null, null);
    }
}
