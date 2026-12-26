package com.example.priceparser.service;

import com.example.priceparser.model.Product;
import com.example.priceparser.repository.ProductRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionOperations;

/**
 * Сохранение обхода с флагом latest: у последнего обхода каждой ссылки latest = true, у старых false.
 *
 * Зачем: /answer показывает последний обход каждой ссылки. Запрос
 * "id in (select max(id) ... group by url)" каждый раз проходил всю историю (30 000 строк),
 * и под нагрузкой, пока параллельно шли вставки, отдельные запросы выполнялись по 10-15 секунд.
 * С флагом и индексом (latest, parsed_at) читаются только последние обходы.
 */
@Component
public class ProductStore {

    // у каждой ссылки свой замок из 64: два потока не снимут друг другу флаг для одной ссылки,
    // а разные ссылки почти никогда не ждут друг друга
    private final Object[] locks = new Object[64];

    private final ProductRepository repository;
    private final TransactionOperations transaction;

    public ProductStore(ProductRepository repository, TransactionOperations transactionOperations) {
        this.repository = repository;
        this.transaction = transactionOperations;
        for (int i = 0; i < locks.length; i++) {
            locks[i] = new Object();
        }
    }

    public Product saveAsLatest(Product product) {
        Object lock = locks[Math.floorMod(product.getUrl().hashCode(), locks.length)];
        // замок держим до конца транзакции, иначе второй поток может прочитать ещё не закоммиченное
        synchronized (lock) {
            return transaction.execute(status -> {
                repository.clearLatest(product.getUrl());
                product.setLatest(true);
                return repository.save(product);
            });
        }
    }
}
