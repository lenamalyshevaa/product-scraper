package com.example.priceparser.repository;

import java.util.List;

import com.example.priceparser.model.PriceStats;
import com.example.priceparser.model.Product;
import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ProductRepository extends JpaRepository<Product, Long>, JpaSpecificationExecutor<Product> {

    List<Product> findAllByOrderByParsedAtDesc();

    // все обходы одной ссылки, от старых к новым, то есть история цены (индекс url + parsed_at)
    List<Product> findByUrlOrderByParsedAtAsc(String url);

    @Modifying(flushAutomatically = true)
    @Query("update Product p set p.latest = false where p.url = :url and p.latest = true")
    int clearLatest(@Param("url") String url);

    @Query("select distinct p.url from Product p")
    List<String> findAllUrls();

    /**
     * Один запрос вместо N+1: агрегаты по каждой ссылке и последний обход (максимальный id).
     */
    @Query("""
            select new com.example.priceparser.model.PriceStats(
                p.url, p.title, s.visits, s.minPrice, s.maxPrice, p.price)
            from Product p
            join (select q.url as url, count(q) as visits, min(q.price) as minPrice,
                         max(q.price) as maxPrice, max(q.id) as lastId
                  from Product q group by q.url) s on p.id = s.lastId
            order by p.url""")
    List<PriceStats> findPriceStats(Limit limit);
}
