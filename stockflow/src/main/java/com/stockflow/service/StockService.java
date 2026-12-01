package com.stockflow.service;

import java.util.List;

import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import com.stockflow.domain.Stock;
import com.stockflow.dto.common.PageResponse;
import com.stockflow.dto.stock.StockResponse;
import com.stockflow.exception.ResourceNotFoundException;
import com.stockflow.repository.StockRepository;
import com.stockflow.repository.spec.StockSpecifications;

@Service
public class StockService {

    private final StockRepository stockRepository;

    public StockService(StockRepository stockRepository) {
        this.stockRepository = stockRepository;
    }

    @Transactional(readOnly = true)
    public PageResponse<StockResponse> list(String q, Long warehouseId, Long productId, Boolean lowStock,
            Pageable pageable) {
        Specification<Stock> specification = StockSpecifications.filter(query(q), warehouseId, productId, lowStock);
        return PageResponse.from(stockRepository.findAll(specification, pageable).map(StockResponse::from));
    }

    @Transactional(readOnly = true)
    public StockResponse find(Long productId, Long warehouseId) {
        Stock stock = stockRepository.findByProductIdAndWarehouseId(productId, warehouseId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Saldo não encontrado para o produto " + productId + " no depósito " + warehouseId));
        return StockResponse.from(stock);
    }

    @Transactional(readOnly = true)
    public List<StockResponse> export(String q, Long warehouseId, Long productId, Boolean lowStock) {
        Specification<Stock> specification = StockSpecifications.filter(query(q), warehouseId, productId, lowStock);
        return stockRepository.findAll(specification, Sort.by(Sort.Direction.ASC, "product.name"))
                .stream()
                .map(StockResponse::from)
                .toList();
    }

    private String query(String q) {
        return StringUtils.hasText(q) ? q.trim() : null;
    }
}
