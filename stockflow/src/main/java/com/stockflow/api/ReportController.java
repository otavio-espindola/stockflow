package com.stockflow.api;

import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.stockflow.domain.MovementType;
import com.stockflow.dto.movement.MovementResponse;
import com.stockflow.dto.stock.StockResponse;
import com.stockflow.service.MovementService;
import com.stockflow.service.StockService;
import com.stockflow.util.CsvExporter;

import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletResponse;

@RestController
@RequestMapping("/api/v1/reports")
@Tag(name = "Relatórios")
public class ReportController {

    private final StockService stockService;
    private final MovementService movementService;
    private final CsvExporter csvExporter;

    public ReportController(StockService stockService, MovementService movementService, CsvExporter csvExporter) {
        this.stockService = stockService;
        this.movementService = movementService;
        this.csvExporter = csvExporter;
    }

    @GetMapping(value = "/stock.csv", produces = "text/csv")
    public void stockCsv(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) Long warehouseId,
            @RequestParam(required = false) Long productId,
            @RequestParam(required = false) Boolean lowStock,
            HttpServletResponse response) throws IOException {
        List<StockResponse> stocks = stockService.export(q, warehouseId, productId, lowStock);

        var rows = stocks.stream()
                .map(stock -> Arrays.asList(
                        stock.sku(),
                        stock.productName(),
                        stock.warehouseCode(),
                        stock.warehouseName(),
                        stock.quantity(),
                        stock.averageCost(),
                        stock.totalValue(),
                        stock.minStock(),
                        stock.lowStock() ? "SIM" : "NAO",
                        stock.updatedAt()))
                .toList();

        csvExporter.write(response, "estoque-" + LocalDate.now() + ".csv",
                List.of("SKU", "Produto", "Código do depósito", "Depósito", "Quantidade", "Custo médio",
                        "Valor total", "Estoque mínimo", "Estoque baixo", "Atualizado em"),
                rows);
    }

    @GetMapping(value = "/movements.csv", produces = "text/csv")
    public void movementsCsv(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) MovementType type,
            @RequestParam(required = false) Long productId,
            @RequestParam(required = false) Long warehouseId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime to,
            HttpServletResponse response) throws IOException {
        List<MovementResponse> movements = movementService.export(q, type, productId, warehouseId, from, to);

        var rows = movements.stream()
                .map(movement -> Arrays.asList(
                        movement.id(),
                        movement.type(),
                        movement.transferId(),
                        movement.sku(),
                        movement.productName(),
                        movement.warehouseCode(),
                        movement.warehouseName(),
                        movement.quantity(),
                        movement.delta(),
                        movement.balanceAfter(),
                        movement.unitCost(),
                        movement.totalCost(),
                        movement.supplierName(),
                        movement.reason(),
                        movement.createdBy(),
                        movement.createdAt()))
                .toList();

        csvExporter.write(response, "movimentacoes-" + LocalDate.now() + ".csv",
                List.of("ID", "Tipo", "Transferência", "SKU", "Produto", "Código do depósito", "Depósito",
                        "Quantidade", "Delta", "Saldo após", "Custo unitário", "Valor total", "Fornecedor",
                        "Motivo/Observação", "Usuário", "Data"),
                rows);
    }
}
