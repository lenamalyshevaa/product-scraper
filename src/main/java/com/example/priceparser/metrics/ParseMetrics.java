package com.example.priceparser.metrics;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;

import com.example.priceparser.service.NotProductException;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import io.micrometer.observation.Observation;
import io.micrometer.observation.ObservationRegistry;
import org.springframework.stereotype.Component;

/**
 * Метрики и трейсинг парсинга.
 *
 * Observation даёт сразу две вещи: таймер в Prometheus и span в Jaeger.
 * parser_parse_seconds: полное время обработки ссылки
 * parser_stage_seconds: время каждого этапа (тег stage)
 * parser_pages_total: число обработанных ссылок (тег result: success, catalog, error)
 * parser_db_saved_total: сколько записей попало в базу
 */
@Component
public class ParseMetrics {

    private final ObservationRegistry observations;
    private final Counter success;
    private final Counter catalog;
    private final Counter error;
    private final Counter saved;

    public ParseMetrics(MeterRegistry meters, ObservationRegistry observations) {
        this.observations = observations;
        // счётчики создаём сразу, чтобы в Prometheus они начинались с нуля
        this.success = pages(meters, "success");
        this.catalog = pages(meters, "catalog");
        this.error = pages(meters, "error");
        this.saved = Counter.builder("parser.db.saved")
                .description("Записи, сохранённые в базу")
                .register(meters);
    }

    /** Для тестов без Spring. */
    public static ParseMetrics noop() {
        return new ParseMetrics(new SimpleMeterRegistry(), ObservationRegistry.NOOP);
    }

    private static Counter pages(MeterRegistry meters, String result) {
        return Counter.builder("parser.pages")
                .description("Обработанные ссылки")
                .tag("result", result)
                .register(meters);
    }

    public void savedToDatabase() {
        saved.increment();
    }

    public ParseTimer start(String url) {
        return new ParseTimer(url);
    }

    /**
     * Замер одной ссылки. Создаётся и закрывается в одном потоке.
     */
    public class ParseTimer implements AutoCloseable {

        private final Observation observation;
        private final Observation.Scope scope;
        private final Map<String, Long> stages = new LinkedHashMap<>();
        private final long startedAt = System.nanoTime();
        private long totalNanos;

        private ParseTimer(String url) {
            observation = Observation.createNotStarted("parser.parse", observations)
                    .contextualName("parse page")
                    // адрес только в трейс: в метриках каждая ссылка стала бы отдельным рядом
                    .highCardinalityKeyValue("url", url)
                    .lowCardinalityKeyValue("result", "error")
                    .start();
            scope = observation.openScope();
        }

        public <T> T stage(String name, Supplier<T> action) {
            long start = System.nanoTime();
            try {
                return Observation.createNotStarted("parser.stage", observations)
                        .contextualName(name)
                        .lowCardinalityKeyValue("stage", name)
                        .observe(action);
            } finally {
                stages.merge(name, System.nanoTime() - start, Long::sum);
            }
        }

        public void success() {
            observation.lowCardinalityKeyValue("result", "success");
            success.increment();
        }

        public void error(RuntimeException e) {
            // каталог не считается ошибкой: из него берутся ссылки на книги
            if (e instanceof NotProductException notProduct && !notProduct.getProductLinks().isEmpty()) {
                observation.lowCardinalityKeyValue("result", "catalog");
                catalog.increment();
                return;
            }
            observation.error(e);
            error.increment();
        }

        @Override
        public void close() {
            totalNanos = System.nanoTime() - startedAt;
            scope.close();
            observation.stop();
        }

        /** Например: "load 812 мс, parse 9 мс, save-db 2 мс, save-file 0 мс, всего 824 мс". */
        public String summary() {
            StringBuilder text = new StringBuilder();
            stages.forEach((name, nanos) -> text.append(name).append(' ').append(toMillis(nanos)).append(" мс, "));
            return text.append("всего ").append(toMillis(totalNanos)).append(" мс").toString();
        }

        private long toMillis(long nanos) {
            return TimeUnit.NANOSECONDS.toMillis(nanos);
        }
    }
}
