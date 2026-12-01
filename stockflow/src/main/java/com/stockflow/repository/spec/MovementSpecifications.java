package com.stockflow.repository.spec;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import org.springframework.data.jpa.domain.Specification;
import org.springframework.util.StringUtils;

import com.stockflow.domain.MovementType;
import com.stockflow.domain.Product;
import com.stockflow.domain.StockMovement;

import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Path;
import jakarta.persistence.criteria.Predicate;

public final class MovementSpecifications {

    private MovementSpecifications() {
    }

    public static Specification<StockMovement> filter(String q, MovementType type, Long productId, Long warehouseId,
            LocalDateTime from, LocalDateTime to) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            if (StringUtils.hasText(q)) {
                Join<StockMovement, Product> product = root.join("product", JoinType.INNER);
                String like = "%" + q.trim().toLowerCase(Locale.ROOT) + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(product.get("name")), like),
                        cb.like(cb.lower(product.get("sku")), like)));
            }
            if (type != null) {
                predicates.add(cb.equal(root.get("type"), type));
            }
            if (productId != null) {
                predicates.add(cb.equal(root.get("product").get("id"), productId));
            }
            if (warehouseId != null) {
                predicates.add(cb.equal(root.get("warehouse").get("id"), warehouseId));
            }
            Path<LocalDateTime> createdAt = root.get("createdAt");
            if (from != null) {
                predicates.add(cb.greaterThanOrEqualTo(createdAt, from));
            }
            if (to != null) {
                predicates.add(cb.lessThanOrEqualTo(createdAt, to));
            }

            return cb.and(predicates.toArray(Predicate[]::new));
        };
    }
}
