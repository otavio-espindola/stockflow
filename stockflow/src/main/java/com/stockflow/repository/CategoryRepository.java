package com.stockflow.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.stockflow.domain.Category;

public interface CategoryRepository extends JpaRepository<Category, Long> {

    boolean existsByNameIgnoreCase(String name);

    boolean existsByNameIgnoreCaseAndIdNot(String name, Long id);

    @Query("""
            select c from Category c
            where (:q is null or lower(c.name) like lower(concat('%', :q, '%')))
              and (:active is null or c.active = :active)
            """)
    Page<Category> search(@Param("q") String q, @Param("active") Boolean active, Pageable pageable);
}
