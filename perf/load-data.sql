-- 1000 книг по 20 обходов. Адреса ведут на сайт-заглушку.
INSERT INTO products (url, title, description, price, currency, availability, published_at, parsed_at, thread_name)
SELECT 'http://localhost:8099/books/' || b.x || '/',
       'Книга ' || b.x,
       'Описание книги ' || b.x || '. ' || REPEAT('Текст аннотации. ', 27),
       300 + MOD(b.x * 37, 2000) + MOD(b.x * v.x * 13, 90),
       'RUB', 'InStock',
       DATEADD('DAY', MOD(b.x, 3000), TIMESTAMP WITH TIME ZONE '2016-01-01 00:00:00+00'),
       DATEADD('SECOND', v.x * 600 + MOD(b.x, 600), TIMESTAMP WITH TIME ZONE '2026-11-01 00:00:00+00'),
       'pool-worker-' || (1 + MOD(b.x, 6))
FROM SYSTEM_RANGE(1, 20) v, SYSTEM_RANGE(1, 1000) b
WHERE NOT EXISTS (SELECT 1 FROM products)
ORDER BY v.x, b.x;
