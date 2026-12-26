package com.example.priceparser.config;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/**
 * Колонка latest появилась позже, у старых записей она пустая.
 * При запуске один раз проставляем её: true у последнего обхода каждой ссылки.
 */
@Component
public class LatestFlagMigration implements ApplicationRunner {

    private final JdbcTemplate jdbc;

    public LatestFlagMigration(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public void run(ApplicationArguments args) {
        Integer empty = jdbc.queryForObject("select count(*) from products where latest is null", Integer.class);
        if (empty != null && empty > 0) {
            jdbc.update("update products set latest = (id in (select max(id) from products group by url))");
        }
    }
}
