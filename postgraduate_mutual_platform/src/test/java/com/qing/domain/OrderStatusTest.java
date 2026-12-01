package com.qing.domain;

import com.qing.security.ApiException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OrderStatusTest {

    @Test
    void allowsOnlyDocumentedTransitions() {
        assertTrue(OrderStatus.PENDING_PAYMENT.canTransitionTo(OrderStatus.PAID));
        assertTrue(OrderStatus.PAID.canTransitionTo(OrderStatus.SHIPPED));
        assertTrue(OrderStatus.SHIPPED.canTransitionTo(OrderStatus.COMPLETED));
        assertFalse(OrderStatus.SHIPPED.canTransitionTo(OrderStatus.REFUNDED));
        assertFalse(OrderStatus.COMPLETED.canTransitionTo(OrderStatus.PAID));
    }

    @Test
    void readsLegacyPendingPaymentLabel() {
        assertEquals(OrderStatus.PENDING_PAYMENT, OrderStatus.fromStoredLabel("未支付"));
        assertThrows(ApiException.class, () -> OrderStatus.fromLabel("直接完成"));
    }
}
