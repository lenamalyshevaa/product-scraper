package com.example.priceparser.service;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import com.example.priceparser.model.PriceStats;
import com.example.priceparser.model.Product;
import com.example.priceparser.repository.ProductRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;

@DataJpaTest
class PriceStatsServiceTest {

    @Autowired
    private ProductRepository repository;

    @Test
    void minMaxAndLastPriceForEachUrl() {
        save("https://a.ru/1", "Старое название", "700", "2026-11-01T10:00:00Z");
        save("https://a.ru/1", "Дракула", "900", "2026-11-02T10:00:00Z");
        save("https://a.ru/1", "Дракула", "800", "2026-11-03T10:00:00Z");
        save("https://a.ru/2", "Маскарад", "100", "2026-11-01T10:00:00Z");

        List<PriceStats> stats = new PriceStatsService(repository).find(10);

        assertEquals(2, stats.size());
        PriceStats first = stats.get(0);
        assertEquals("https://a.ru/1", first.url());
        assertEquals("Дракула", first.title());
        assertEquals(3, first.visits());
        assertEquals(0, new BigDecimal("700").compareTo(first.minPrice()));
        assertEquals(0, new BigDecimal("900").compareTo(first.maxPrice()));
        assertEquals(0, new BigDecimal("800").compareTo(first.lastPrice()));
        assertEquals(1, new PriceStatsService(repository).find(1).size());
    }

    private void save(String url, String title, String price, String parsedAt) {
        Product product = new Product();
        product.setUrl(url);
        product.setTitle(title);
        product.setPrice(new BigDecimal(price));
        product.setParsedAt(Instant.parse(parsedAt));
        repository.save(product);
    }
}
