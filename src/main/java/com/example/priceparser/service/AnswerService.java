package com.example.priceparser.service;

import com.example.priceparser.model.AnswerFilter;
import com.example.priceparser.model.PageResponse;
import com.example.priceparser.model.Product;
import com.example.priceparser.repository.ProductRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;

/**
 * Выборка результатов для GET /answer.
 *
 * Раньше сервис загружал из H2 всю таблицу и фильтровал её через parallelStream.
 * На 20 000 записей это давало сотни мегабайт мусора в секунду и частые полные сборки мусора.
 * Теперь фильтры, сортировка и страница переводятся в один SQL-запрос (плюс count для totalElements),
 * и из базы приходит только нужная страница. Последний обход отмечен флагом latest (см. ProductStore).
 */
@Service
public class AnswerService {

    private final ProductRepository repository;

    public AnswerService(ProductRepository repository) {
        this.repository = repository;
    }

    public PageResponse find(AnswerFilter filter) {
        if (filter.getPage() < 0) {
            throw new IllegalArgumentException("page не может быть меньше 0");
        }
        if (filter.getSize() < 1 || filter.getSize() > 100) {
            throw new IllegalArgumentException("size должен быть от 1 до 100");
        }
        Sort sort = buildSort(filter.getSort(), filter.getOrder());

        Specification<Product> spec = Specification.allOf(
                filter.isLatestOnly() ? latestByUrl() : null,
                text(filter.getQ()),
                minPrice(filter),
                maxPrice(filter),
                currency(filter.getCurrency()),
                site(filter.getSite()));

        Page<Product> page = repository.findAll(spec, PageRequest.of(filter.getPage(), filter.getSize(), sort));
        return new PageResponse(page.getContent(), filter.getPage(), filter.getSize(), page.getTotalElements(),
                filter.getSort(), filter.getOrder());
    }

    private Sort buildSort(String sort, String order) {
        Sort.Direction direction;
        if ("desc".equalsIgnoreCase(order)) {
            direction = Sort.Direction.DESC;
        } else if ("asc".equalsIgnoreCase(order)) {
            direction = Sort.Direction.ASC;
        } else {
            throw new IllegalArgumentException("order может быть только asc или desc");
        }

        Sort.Order main = switch (sort) {
            case "price", "publishedAt", "parsedAt" -> new Sort.Order(direction, sort);
            // название сортируем без учёта регистра: order by lower(title)
            case "title" -> new Sort.Order(direction, "title").ignoreCase();
            default -> throw new IllegalArgumentException(
                    "sort может быть только parsedAt, price, title или publishedAt");
        };
        // при равных значениях порядок по id, чтобы страницы не перемешивались
        return Sort.by(main, Sort.Order.asc("id"));
    }

    /**
     * Только последний обход каждой ссылки: флаг latest ставит ProductStore при сохранении.
     */
    private Specification<Product> latestByUrl() {
        return (root, query, cb) -> cb.isTrue(root.get("latest"));
    }

    private Specification<Product> text(String q) {
        if (q == null || q.isBlank()) {
            return null;
        }
        String pattern = like(q);
        return (root, query, cb) -> cb.or(
                cb.like(cb.lower(root.get("title")), pattern, '\\'),
                cb.like(cb.lower(root.get("description")), pattern, '\\'));
    }

    private Specification<Product> minPrice(AnswerFilter filter) {
        if (filter.getMinPrice() == null) {
            return null;
        }
        return (root, query, cb) -> cb.greaterThanOrEqualTo(root.get("price"), filter.getMinPrice());
    }

    private Specification<Product> maxPrice(AnswerFilter filter) {
        if (filter.getMaxPrice() == null) {
            return null;
        }
        return (root, query, cb) -> cb.lessThanOrEqualTo(root.get("price"), filter.getMaxPrice());
    }

    private Specification<Product> currency(String currency) {
        if (currency == null || currency.isBlank()) {
            return null;
        }
        return (root, query, cb) -> cb.equal(cb.upper(root.get("currency")), currency.toUpperCase());
    }

    private Specification<Product> site(String site) {
        if (site == null || site.isBlank()) {
            return null;
        }
        return (root, query, cb) -> cb.like(cb.lower(root.get("url")), like(site), '\\');
    }

    /** "%текст%" без учёта регистра; % и _ из запроса пользователя экранируются. */
    private String like(String text) {
        String escaped = text.toLowerCase()
                .replace("\\", "\\\\")
                .replace("%", "\\%")
                .replace("_", "\\_");
        return "%" + escaped + "%";
    }
}
