package com.example.priceparser.benchmark;

import java.util.concurrent.TimeUnit;

import com.example.priceparser.parser.ProductPageParser;
import org.jsoup.nodes.Document;
import org.openjdk.jmh.annotations.Benchmark;
import org.openjdk.jmh.annotations.BenchmarkMode;
import org.openjdk.jmh.annotations.Fork;
import org.openjdk.jmh.annotations.Measurement;
import org.openjdk.jmh.annotations.Mode;
import org.openjdk.jmh.annotations.OutputTimeUnit;
import org.openjdk.jmh.annotations.Scope;
import org.openjdk.jmh.annotations.State;
import org.openjdk.jmh.annotations.Warmup;
import org.openjdk.jmh.infra.Blackhole;

/**
 * Разбор одной страницы в одном потоке: книга и каталог.
 */
@State(Scope.Benchmark)
@BenchmarkMode(Mode.AverageTime)
@OutputTimeUnit(TimeUnit.MICROSECONDS)
@Fork(value = 2, jvmArgs = {"-Xms1g", "-Xmx1g"})
@Warmup(iterations = 4, time = 1)
@Measurement(iterations = 5, time = 1)
public class PageParserBenchmark {

    private static final String URL = "https://www.labirint.ru/books/1/";

    private final ProductPageParser parser = TestPages.parser();
    private final String product = TestPages.product(1);
    private final String catalog = TestPages.catalog(60);

    @Benchmark
    public Object productPage() {
        return parser.parse(URL, product, null);
    }

    @Benchmark
    public void catalogPage(Blackhole blackhole) {
        // как в ParseService: документ разбирается один раз
        Document doc = parser.toDocument(URL, catalog);
        blackhole.consume(parser.parse(URL, doc, null));
        blackhole.consume(parser.findProductLinks(doc));
    }
}
