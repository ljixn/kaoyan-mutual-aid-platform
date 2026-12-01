package com.qing.domain;

import com.qing.security.ApiException;

import java.util.Collections;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

public enum OrderStatus {
    PENDING_PAYMENT("待支付"),
    PAID("已支付"),
    SHIPPED("已发货"),
    COMPLETED("已完成"),
    CANCELLED("已取消"),
    REFUNDED("已退款");

    private static final Map<OrderStatus, Set<OrderStatus>> TRANSITIONS = new EnumMap<>(OrderStatus.class);

    static {
        Map<OrderStatus, Set<OrderStatus>> transitions = new EnumMap<>(OrderStatus.class);
        for (OrderStatus status : values()) {
            transitions.put(status, Collections.emptySet());
        }
        transitions.put(PENDING_PAYMENT, EnumSet.of(PAID, CANCELLED));
        transitions.put(PAID, EnumSet.of(SHIPPED, REFUNDED));
        transitions.put(SHIPPED, EnumSet.of(COMPLETED));
        TRANSITIONS.putAll(transitions);
    }

    private final String label;

    OrderStatus(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }

    public boolean canTransitionTo(OrderStatus target) {
        return TRANSITIONS.get(this).contains(target);
    }

    public static OrderStatus fromLabel(String label) {
        for (OrderStatus status : values()) {
            if (status.label.equals(label)) {
                return status;
            }
        }
        throw new ApiException(400, "不支持的订单状态");
    }

    public static OrderStatus fromStoredLabel(String label) {
        if ("未支付".equals(label)) {
            return PENDING_PAYMENT;
        }
        return fromLabel(label);
    }
}
