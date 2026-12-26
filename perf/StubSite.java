import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.Executors;

/**
 * Сайт-заглушка для нагрузочных тестов: нагружать настоящий магазин нельзя.
 * Страница как у Лабиринта: около 300 КБ и 2200 тегов, ответ через 100 мс.
 * Запуск (нужна JDK 21): java perf/StubSite.java
 *
 * /books/1..1000/ отдаёт книгу, остальные номера отдают 404, /genres/N/ отдаёт каталог из 60 книг.
 */
public class StubSite {

    private static final int DELAY_MS = 100;
    private static final String HEAD = head();
    private static final String TAIL = "<div class=\"review\"><p>Отзыв читателя</p><ul><li>плюс</li><li>минус</li></ul></div>"
            .repeat(270) + "</body></html>";

    public static void main(String[] args) throws IOException {
        HttpServer server = HttpServer.create(new InetSocketAddress("localhost", 8099), 200);
        server.createContext("/books/", exchange -> {
            int id = number(exchange);
            if (id < 1 || id > 1000) {
                send(exchange, 404, "нет такой книги");
            } else {
                send(exchange, 200, HEAD + book(id) + TAIL);
            }
        });
        server.createContext("/genres/", exchange -> send(exchange, 200, HEAD + catalog(number(exchange)) + TAIL));
        server.setExecutor(Executors.newVirtualThreadPerTaskExecutor());
        server.start();
        System.out.println("Заглушка: http://localhost:8099/books/1/");
    }

    private static int number(HttpExchange exchange) {
        return Integer.parseInt(exchange.getRequestURI().getPath().replaceAll("\\D", ""));
    }

    private static String book(int id) {
        return "<h1>Книга " + id + "</h1><div id=\"annotation\"><h2>Аннотация</h2><p>"
                + "Длинное описание книги, которое   сокращается. ".repeat(25)
                + "</p></div><meta itemprop=\"price\" content=\"" + (300 + id * 37 % 2000)
                + "\"><meta itemprop=\"priceCurrency\" content=\"RUB\">"
                + "<link itemprop=\"availability\" href=\"https://schema.org/InStock\">"
                + "<div><span>Издательство:</span> <a>Текст</a>, 2023</div>";
    }

    private static String catalog(int genre) {
        StringBuilder html = new StringBuilder();
        for (int i = 0; i < 60; i++) {
            html.append("<a class=\"cover\" href=\"/books/").append(1 + (genre * 60 + i) % 1000).append("/\">Книга</a>");
        }
        return html.toString();
    }

    private static String head() {
        StringBuilder html = new StringBuilder("<!DOCTYPE html><html><head><title>Книга</title><script>")
                .append("var state={a:1,b:\"text\"};".repeat(6500)).append("</script></head><body>");
        for (int i = 0; i < 350; i++) {
            html.append("<div class=\"menu-item item-").append(i).append("\"><a href=\"/menu/").append(i)
                    .append("/\"><span>Раздел ").append(i).append("</span></a></div>");
        }
        return html.toString();
    }

    private static void send(HttpExchange exchange, int status, String body) throws IOException {
        try {
            Thread.sleep(DELAY_MS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().add("Content-Type", "text/html; charset=utf-8");
        exchange.sendResponseHeaders(status, bytes.length);
        try (var out = exchange.getResponseBody()) {
            out.write(bytes);
        }
    }
}
