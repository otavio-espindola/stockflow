package com.stockflow.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.stockflow.domain.Supplier;

public interface SupplierRepository extends JpaRepository<Supplier, Long> {

    boolean existsByDocument(String document);

    boolean existsByDocumentAndIdNot(String document, Long id);

    @Query("""
            select s from Supplier s
            where (:q is null or lower(s.name) like lower(concat('%', :q, '%'))
                   or s.document like concat('%', :q, '%'))
              and (:active is null or s.active = :active)
            """)
    Page<Supplier> search(@Param("q") String q, @Param("active") Boolean active, Pageable pageable);
}
