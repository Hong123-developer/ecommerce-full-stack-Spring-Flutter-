package com.ecomerceshopeonline.ecomercewepapp.dto.response;

import com.ecomerceshopeonline.ecomercewepapp.entity.enums.OrderStatus;
import com.ecomerceshopeonline.ecomercewepapp.entity.enums.PaymentMethod;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * The admin Reports page for one date range ({@code from}..{@code to}, both days included).
 * Money is counted by when it was paid; orders, units and customers by when they were created.
 *
 * @param revenueByDay  paid revenue per day, one point for every day of the range (zero included)
 * @param ordersByDay   orders placed per day, one point for every day of the range (zero included)
 * @param ordersByStatus orders placed in the range by their current status, every status present
 */
public record ReportResponse(
        LocalDate from,
        LocalDate to,
        Summary summary,
        List<DashboardResponse.DailyPoint> revenueByDay,
        List<DashboardResponse.DailyCount> ordersByDay,
        Map<OrderStatus, Long> ordersByStatus,
        List<PaymentMethodTotal> paymentMethods,
        List<DashboardResponse.TopProduct> topProducts,
        List<TopCustomer> topCustomers
) {

    /**
     * @param revenue           settled (PAID) payments paid in the range
     * @param paidPayments      how many payments that revenue is made of
     * @param orders            orders placed in the range, cancelled ones included
     * @param cancelledOrders   of those, the ones that are now cancelled
     * @param orderValue        total of the orders placed in the range, cancelled ones excluded
     * @param averageOrderValue {@code orderValue} per non-cancelled order; 0 without any
     * @param unitsSold         items in the non-cancelled orders placed in the range
     * @param newCustomers      customer accounts created in the range
     */
    public record Summary(
            BigDecimal revenue,
            long paidPayments,
            long orders,
            long cancelledOrders,
            BigDecimal orderValue,
            BigDecimal averageOrderValue,
            long unitsSold,
            long newCustomers
    ) {
    }

    /** Paid payments of one method in the range. */
    public record PaymentMethodTotal(PaymentMethod method, long count, BigDecimal amount) {
    }

    /** A customer's non-cancelled orders placed in the range, biggest spender first. */
    public record TopCustomer(Long id, String fullName, String email, long orders, BigDecimal spent) {
    }
}
