package com.krit.nplusone.view;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** One flat row per order item; Spring Data maps the SQL aliases onto these getters. */
public interface OrderItemRow {
    Long getOrderId();
    LocalDateTime getOrderDate();
    String getStatus();
    BigDecimal getTotalAmount();
    String getProductName();
    Integer getQuantity();
    BigDecimal getUnitPrice();
}