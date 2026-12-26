package com.example.priceparser.model;

import java.math.BigDecimal;

/**
 * Сводка по одной книге за все обходы.
 */
public record PriceStats(String url, String title, long visits,
                         BigDecimal minPrice, BigDecimal maxPrice, BigDecimal lastPrice) {
}
