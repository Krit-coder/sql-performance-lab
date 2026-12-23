package com.krit.nplusone.view;

import java.math.BigDecimal;

public record ItemView(String productName, Integer quantity, BigDecimal unitPrice) { }