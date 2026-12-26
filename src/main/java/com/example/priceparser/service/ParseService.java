package com.example.priceparser.service;

import java.time.Instant;
import java.util.List;

import com.example.priceparser.metrics.ParseMetrics;
import com.example.priceparser.model.Product;
import com.example.priceparser.parser.ProductPageParser;
import com.example.priceparser.repository.ProductRepository;
import org.jsoup.nodes.Document;
import org.springframework.stereotype.Service;

@Service
public class ParseService {

    private final PageLoader pageLoader;
    private final ProductPageParser parser;
    private final ProductRepository repository;
    private final ProductStore store;
    private final ResultFileStorage fileStorage;
    private final EventLog eventLog;
    private final ParseMetrics metrics;

    public ParseService(PageLoader pageLoader, ProductPageParser parser, ProductRepository repository,
                        ProductStore store, ResultFileStorage fileStorage, EventLog eventLog, ParseMetrics metrics) {
        this.pageLoader = pageLoader;
        this.parser = parser;
        this.repository = repository;
        this.store = store;
        this.fileStorage = fileStorage;
        this.eventLog = eventLog;
        this.metrics = metrics;
    }

    public Product parse(String url) {
        eventLog.log("Загрузка " + url);
        ParseMetrics.ParseTimer timer = metrics.start(url);
        try {
            Product product = parseAndSave(url, timer);
            timer.success();
            eventLog.log("Готово " + url + ": " + product.getTitle() + ", " + product.getPrice() + " " + product.getCurrency());
            return product;
        } catch (RuntimeException e) {
            timer.error(e);
            eventLog.log("Ошибка " + url + ": " + e.getMessage());
            throw e;
        } finally {
            timer.close();
            eventLog.log("Этапы " + url + ": " + timer.summary());
        }
    }

    private Product parseAndSave(String url, ParseMetrics.ParseTimer timer) {
        PageLoader.LoadedPage page = timer.stage("load", () -> pageLoader.load(url));
        Document doc = timer.stage("parse", () -> parser.toDocument(url, page.html()));
        Product product = timer.stage("extract", () -> parser.parse(url, doc, page.lastModified()));

        if (product == null) {
            // тот же разобранный документ, второй раз HTML не парсим
            List<String> links = timer.stage("parse-links", () -> parser.findProductLinks(doc));
            if (!links.isEmpty()) {
                throw new NotProductException("Это страница каталога (" + links.size()
                        + " ссылок на товары), нужна ссылка на товар", links);
            }
            throw new NotProductException("На странице не найдена цена товара");
        }

        product.setParsedAt(Instant.now());
        // видно, какой поток обработал ссылку
        product.setThreadName(Thread.currentThread().getName());
        Product saved = timer.stage("save-db", () -> store.saveAsLatest(product));
        metrics.savedToDatabase();
        timer.stage("save-file", () -> {
            fileStorage.append(saved);
            return saved;
        });
        return saved;
    }

    public List<Product> getHistory(String url) {
        return repository.findByUrlOrderByParsedAtAsc(url);
    }
}
