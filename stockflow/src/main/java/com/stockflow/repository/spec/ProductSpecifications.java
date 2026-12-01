package com.stockflow.repository.spec;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import org.springframework.data.jpa.domain.Specification;
import org.springframework.util.StringUtils;

import com.stockflow.domain.Product;
import com.stockflow.domain.Stock;

import jakarta.persistence.criteria.Path;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;

public final class ProductSpecifications {

    private ProductSpecifications() {
    }

    public static Specification<Product> filter(String q, Long categoryId, Boolean active, Boolean lowStock) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            if (StringUtils.hasText(q)) {
                String like = "%" + q.trim().toLowerCase(Locale.ROOT) + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("name")), like),
                        cb.like(cb.lower(root.get("sku")), like)));
            }
            if (categoryId != null) {
                predicates.add(cb.equal(root.get("category").get("id"), categoryId));
            }
            if (active != null) {
                predicates.add(cb.equal(root.get("active"), active));
            }
            if (Boolean.TRUE.equals(lowStock)) {
                Path<BigDecimal> minStock = root.get("minStock");
                Subquery<BigDecimal> totalStock = query.subquery(BigDecimal.class);
                Root<Stock> stock = totalStock.from(Stock.class);
                totalStock.select(cb.sum(stock.get("quantity")))
                        .where(cb.equal(stock.get("product"), root));

                predicates.add(cb.greaterThan(minStock, BigDecimal.ZERO));
                predicates.add(cb.lessThanOrEqualTo(cb.coalesce(totalStock, BigDecimal.ZERO), minStock));
            }

            return cb.and(predicates.toArray(Predicate[]::new));
        };
    }
}
