package com.stockflow.api;

import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.stockflow.dto.common.PageResponse;
import com.stockflow.dto.stock.StockResponse;
import com.stockflow.service.StockService;

import io.swagger.v3.oas.annotations.tags.Tag;

@RestController
@RequestMapping("/api/v1/stocks")
@Tag(name = "Estoques")
public class StockController {

    private final StockService stockService;

    public StockController(StockService stockService) {
        this.stockService = stockService;
    }

    @GetMapping
    public PageResponse<StockResponse> list(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) Long warehouseId,
            @RequestParam(required = false) Long productId,
            @RequestParam(required = false) Boolean lowStock,
            @PageableDefault(sort = "product.name") Pageable pageable) {
        return stockService.list(q, warehouseId, productId, lowStock, pageable);
    }

    @GetMapping("/{productId}/{warehouseId}")
    public StockResponse find(@PathVariable Long productId, @PathVariable Long warehouseId) {
        return stockService.find(productId, warehouseId);
    }
}
