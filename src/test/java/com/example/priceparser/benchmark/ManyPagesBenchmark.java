package com.example.priceparser.benchmark;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import com.example.priceparser.model.Product;
import com.example.priceparser.parser.ProductPageParser;
import org.openjdk.jmh.annotations.Benchmark;
import org.openjdk.jmh.annotations.BenchmarkMode;
import org.openjdk.jmh.annotations.Fork;
import org.openjdk.jmh.annotations.Measurement;
import org.openjdk.jmh.annotations.Mode;
import org.openjdk.jmh.annotations.OutputTimeUnit;
import org.openjdk.jmh.annotations.Param;
import org.openjdk.jmh.annotations.Scope;
import org.openjdk.jmh.annotations.Setup;
import org.openjdk.jmh.annotations.State;
import org.openjdk.jmh.annotations.TearDown;
import org.openjdk.jmh.annotations.Warmup;

/**
 * Разбор пачки уже загруженных страниц: for, Stream, parallelStream и свой пул потоков.
 */
@State(Scope.Benchmark)
@BenchmarkMode(Mode.AverageTime)
@OutputTimeUnit(TimeUnit.MILLISECONDS)
@Fork(value = 2, jvmArgs = {"-Xms1g", "-Xmx1g"})
@Warmup(iterations = 4, time = 1)
@Measurement(iterations = 5, time = 1)
public class ManyPagesBenchmark {

    @Param({"1", "8", "50"})
    private int pages;

    private final ProductPageParser parser = TestPages.parser();
    private List<String> htmls;
    private ExecutorService pool;

    @Setup
    public void setUp() {
        htmls = new ArrayList<>();
        for (int i = 0; i < pages; i++) {
            htmls.add(TestPages.product(i));
        }
        // столько же потоков, сколько в пуле приложения
        pool = Executors.newFixedThreadPool(6);
    }

    @TearDown
    public void tearDown() {
        pool.shutdownNow();
    }

    @Benchmark
    public List<Product> forLoop() {
        List<Product> result = new ArrayList<>(htmls.size());
        for (String html : htmls) {
            result.add(parse(html));
        }
        return result;
    }

    @Benchmark
    public List<Product> stream() {
        return htmls.stream().map(this::parse).toList();
    }

    @Benchmark
    public List<Product> parallelStream() {
        return htmls.parallelStream().map(this::parse).toList();
    }

    @Benchmark
    public List<Product> executorService() throws Exception {
        List<Callable<Product>> tasks = new ArrayList<>(htmls.size());
        for (String html : htmls) {
            tasks.add(() -> parse(html));
        }
        List<Product> result = new ArrayList<>(htmls.size());
        for (Future<Product> future : pool.invokeAll(tasks)) {
            result.add(future.get());
        }
        return result;
    }

    private Product parse(String html) {
        return parser.parse("https://www.labirint.ru/books/1/", html, null);
    }
}
