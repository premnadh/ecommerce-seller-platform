package com.premnadh.sellerplatform.analytics.repository;

import com.premnadh.sellerplatform.orders.domain.Order;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

public interface AnalyticsRepository extends Repository<Order, UUID> {

    interface OverviewRow {
        String getCurrency();
        Long getConfirmedOrders();
        Long getPendingOrders();
        Long getPaymentFailedOrders();
        Long getCancelledOrders();
        BigDecimal getRecognisedRevenue();
    }

    interface DailySalesRow {
        java.time.LocalDate getSalesDate();
        String getCurrency();
        Long getOrderCount();
        BigDecimal getRevenue();
    }

    interface TopProductRow {
        UUID getProductId();
        String getSku();
        String getProductName();
        String getCurrency();
        Long getUnitsSold();
        BigDecimal getRevenue();
    }

    @Query(value = """
        SELECT
            currency AS "currency",
            COUNT(*) FILTER (WHERE status = 'CONFIRMED') AS "confirmedOrders",
            COUNT(*) FILTER (WHERE status = 'PENDING_PAYMENT') AS "pendingOrders",
            COUNT(*) FILTER (WHERE status = 'PAYMENT_FAILED') AS "paymentFailedOrders",
            COUNT(*) FILTER (WHERE status = 'CANCELLED') AS "cancelledOrders",
            COALESCE(SUM(total) FILTER (WHERE status = 'CONFIRMED'), 0) AS "recognisedRevenue"
        FROM orders
        WHERE seller_id = :sellerId
        GROUP BY currency
        ORDER BY currency
        """, nativeQuery = true)
    List<OverviewRow> findOverviewBySellerId(@Param("sellerId") UUID sellerId);

    @Query(value = """
        SELECT
            (created_at AT TIME ZONE 'UTC')::date AS "salesDate",
            currency AS "currency",
            COUNT(*) AS "orderCount",
            COALESCE(SUM(total), 0) AS "revenue"
        FROM orders
        WHERE seller_id = :sellerId
          AND status = 'CONFIRMED'
          AND created_at >= :startDateTime
          AND created_at < :endDateTime
        GROUP BY (created_at AT TIME ZONE 'UTC')::date, currency
        ORDER BY "salesDate", currency
        """, nativeQuery = true)
    List<DailySalesRow> findDailySales(
        @Param("sellerId") UUID sellerId,
        @Param("startDateTime") Instant startDateTime,
        @Param("endDateTime") Instant endDateTime
    );

    @Query(value = """
        SELECT
            oi.product_id AS "productId",
            oi.sku AS "sku",
            oi.product_name AS "productName",
            o.currency AS "currency",
            SUM(oi.quantity) AS "unitsSold",
            COALESCE(SUM(oi.line_total), 0) AS "revenue"
        FROM order_items oi
        JOIN orders o
          ON o.id = oi.order_id
         AND o.seller_id = oi.seller_id
        WHERE oi.seller_id = :sellerId
          AND o.status = 'CONFIRMED'
          AND o.created_at >= :startDateTime
          AND o.created_at < :endDateTime
        GROUP BY oi.product_id, oi.sku, oi.product_name, o.currency
        ORDER BY SUM(oi.quantity) DESC
        LIMIT 10
        """, nativeQuery = true)
    List<TopProductRow> findTopProducts(
        @Param("sellerId") UUID sellerId,
        @Param("startDateTime") Instant startDateTime,
        @Param("endDateTime") Instant endDateTime
    );
}
