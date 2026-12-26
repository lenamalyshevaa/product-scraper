package com.example.priceparser.service;

import java.util.List;

import com.example.priceparser.model.PriceStats;
import com.example.priceparser.repository.ProductRepository;
import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Service;

/**
 * Сводка по ценам для GET /answer/stats.
 *
 * Первая версия делала запрос списка ссылок и потом отдельный запрос истории на каждую ссылку:
 * при limit=100 это 101 запрос (проблема N+1). Теперь всё считает один запрос с group by.
 */
@Service
public class PriceStatsService {

    private final ProductRepository repository;

    public PriceStatsService(ProductRepository repository) {
        this.repository = repository;
    }

    public List<PriceStats> find(int limit) {
        if (limit < 1 || limit > 1000) {
            throw new IllegalArgumentException("limit должен быть от 1 до 1000");
        }
        return repository.findPriceStats(Limit.of(limit));
    }
}
