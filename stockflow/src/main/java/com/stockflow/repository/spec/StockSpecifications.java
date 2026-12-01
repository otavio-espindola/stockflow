package com.stockflow.repository.spec;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import org.springframework.data.jpa.domain.Specification;
import org.springframework.util.StringUtils;

import com.stockflow.domain.Product;
import com.stockflow.domain.Stock;

import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Path;
import jakarta.persistence.criteria.Predicate;

public final class StockSpecifications {

    private StockSpecifications() {
    }

    public static Specification<Stock> filter(String q, Long warehouseId, Long productId, Boolean lowStock) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            Join<Stock, Product> product = root.join("product", JoinType.INNER);

            if (StringUtils.hasText(q)) {
                String like = "%" + q.trim().toLowerCase(Locale.ROOT) + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(product.get("name")), like),
                        cb.like(cb.lower(product.get("sku")), like)));
            }
            if (warehouseId != null) {
                predicates.add(cb.equal(root.get("warehouse").get("id"), warehouseId));
            }
            if (productId != null) {
                predicates.add(cb.equal(product.get("id"), productId));
            }
            if (Boolean.TRUE.equals(lowStock)) {
                Path<BigDecimal> quantity = root.get("quantity");
                Path<BigDecimal> minStock = product.get("minStock");
                predicates.add(cb.greaterThan(minStock, BigDecimal.ZERO));
                predicates.add(cb.lessThanOrEqualTo(quantity, minStock));
            }

            return cb.and(predicates.toArray(Predicate[]::new));
        };
    }
}
