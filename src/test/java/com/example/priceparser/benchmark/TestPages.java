package com.example.priceparser.benchmark;

import com.example.priceparser.parser.ProductPageParser;
import org.springframework.test.util.ReflectionTestUtils;

/**
 * Страницы для бенчмарков: по размеру (около 300 КБ) и числу тегов (около 2200) как у Лабиринта.
 */
class TestPages {

    static ProductPageParser parser() {
        ProductPageParser parser = new ProductPageParser();
        ReflectionTestUtils.setField(parser, "catalogLinkSelector", "a.cover[href*=/books/]");
        return parser;
    }

    static String product(int id) {
        StringBuilder html = header();
        html.append("<h1>Книга ").append(id).append("</h1><div id=\"annotation\"><h2>Аннотация</h2><p>")
                .append("Длинное описание книги, которое   сокращается до 500 символов. ".repeat(20))
                .append("</p></div><meta itemprop=\"price\" content=\"").append(500 + id)
                .append("\"><meta itemprop=\"priceCurrency\" content=\"RUB\">")
                .append("<link itemprop=\"availability\" href=\"https://schema.org/InStock\">")
                .append("<div><span>Издательство:</span> <a>Текст</a>, 2023</div>");
        return footer(html);
    }

    static String catalog(int links) {
        StringBuilder html = header();
        for (int i = 0; i < links; i++) {
            html.append("<a class=\"cover\" href=\"/books/").append(i).append("/\">Книга</a>");
        }
        return footer(html);
    }

    private static StringBuilder header() {
        StringBuilder html = new StringBuilder(320_000);
        html.append("<!DOCTYPE html><html><head><title>Книга</title><script>")
                .append("var state={a:1,b:\"text\"};".repeat(6500)).append("</script></head><body>");
        for (int i = 0; i < 350; i++) {
            html.append("<div class=\"menu-item item-").append(i).append("\"><a href=\"/genres/").append(i)
                    .append("/\"><span>Раздел ").append(i).append("</span></a></div>");
        }
        return html;
    }

    private static String footer(StringBuilder html) {
        for (int i = 0; i < 270; i++) {
            html.append("<div class=\"review\"><p>Отзыв читателя ").append(i)
                    .append("</p><ul><li>плюс</li><li>минус</li></ul></div>");
        }
        return html.append("</body></html>").toString();
    }
}
