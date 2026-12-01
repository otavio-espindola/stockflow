package com.stockflow.service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import com.stockflow.domain.MovementType;
import com.stockflow.domain.Product;
import com.stockflow.domain.Stock;
import com.stockflow.domain.StockMovement;
import com.stockflow.domain.Supplier;
import com.stockflow.domain.Warehouse;
import com.stockflow.dto.common.PageResponse;
import com.stockflow.dto.movement.AdjustmentRequest;
import com.stockflow.dto.movement.EntryRequest;
import com.stockflow.dto.movement.ExitRequest;
import com.stockflow.dto.movement.MovementResponse;
import com.stockflow.dto.movement.TransferRequest;
import com.stockflow.dto.movement.TransferResponse;
import com.stockflow.exception.BusinessException;
import com.stockflow.exception.ResourceNotFoundException;
import com.stockflow.repository.ProductRepository;
import com.stockflow.repository.StockMovementRepository;
import com.stockflow.repository.StockRepository;
import com.stockflow.repository.SupplierRepository;
import com.stockflow.repository.WarehouseRepository;
import com.stockflow.repository.spec.MovementSpecifications;
import com.stockflow.util.Normalizer;

@Service
public class MovementService {

    private final ProductRepository productRepository;
    private final WarehouseRepository warehouseRepository;
    private final SupplierRepository supplierRepository;
    private final StockRepository stockRepository;
    private final StockMovementRepository movementRepository;

    public MovementService(ProductRepository productRepository, WarehouseRepository warehouseRepository,
            SupplierRepository supplierRepository, StockRepository stockRepository,
            StockMovementRepository movementRepository) {
        this.productRepository = productRepository;
        this.warehouseRepository = warehouseRepository;
        this.supplierRepository = supplierRepository;
        this.stockRepository = stockRepository;
        this.movementRepository = movementRepository;
    }

    @Transactional
    public MovementResponse entry(EntryRequest request, String username) {
        Product product = lockActiveProduct(request.productId());
        Warehouse warehouse = getActiveWarehouse(request.warehouseId());
        BigDecimal quantity = positiveQuantity(request.quantity());

        Supplier supplier = null;
        if (request.supplierId() != null) {
            supplier = supplierRepository.findById(request.supplierId())
                    .orElseThrow(() -> ResourceNotFoundException.of("Fornecedor", request.supplierId()));
            if (!supplier.isActive()) {
                throw new BusinessException("O fornecedor informado está inativo.");
            }
        }

        BigDecimal unitCost = request.unitCost() != null
                ? Normalizer.cost(request.unitCost())
                : Normalizer.cost(product.getLastUnitCost());

        Stock stock = findOrCreateStock(product, warehouse);
        stock.applyEntry(quantity, unitCost);
        stockRepository.save(stock);

        product.setLastUnitCost(unitCost);

        StockMovement movement = register(MovementType.ENTRY, null, product, warehouse, quantity, quantity,
                stock.getQuantity(), unitCost, supplier, request.note(), username);

        return MovementResponse.from(movement);
    }

    @Transactional
    public MovementResponse exit(ExitRequest request, String username) {
        Product product = lockActiveProduct(request.productId());
        Warehouse warehouse = getActiveWarehouse(request.warehouseId());
        BigDecimal quantity = positiveQuantity(request.quantity());

        Stock stock = stockRepository.findByProductIdAndWarehouseId(product.getId(), warehouse.getId())
                .orElseThrow(() -> new BusinessException(
                        "O produto não possui saldo no depósito informado."));

        ensureAvailable(stock, quantity, "Saldo insuficiente para saída");

        BigDecimal unitCost = stock.getAverageCost();
        stock.applyExit(quantity);
        stockRepository.save(stock);

        StockMovement movement = register(MovementType.EXIT, null, product, warehouse, quantity, quantity.negate(),
                stock.getQuantity(), unitCost, null, request.reason(), username);

        return MovementResponse.from(movement);
    }

    @Transactional
    public TransferResponse transfer(TransferRequest request, String username) {
        if (request.sourceWarehouseId().equals(request.destinationWarehouseId())) {
            throw new BusinessException("Os depósitos de origem e destino devem ser diferentes.");
        }

        Product product = lockActiveProduct(request.productId());
        Warehouse source = getActiveWarehouse(request.sourceWarehouseId());
        Warehouse destination = getActiveWarehouse(request.destinationWarehouseId());
        BigDecimal quantity = positiveQuantity(request.quantity());

        Stock sourceStock = stockRepository.findByProductIdAndWarehouseId(product.getId(), source.getId())
                .orElseThrow(() -> new BusinessException(
                        "O produto não possui saldo no depósito de origem."));

        ensureAvailable(sourceStock, quantity, "Saldo insuficiente para transferência");

        Stock destinationStock = findOrCreateStock(product, destination);
        BigDecimal unitCost = sourceStock.getAverageCost();

        sourceStock.applyExit(quantity);
        destinationStock.applyEntry(quantity, unitCost);
        stockRepository.save(sourceStock);
        stockRepository.save(destinationStock);

        String transferId = UUID.randomUUID().toString();

        StockMovement out = register(MovementType.TRANSFER_OUT, transferId, product, source, quantity,
                quantity.negate(), sourceStock.getQuantity(), unitCost, null, request.note(), username);
        StockMovement in = register(MovementType.TRANSFER_IN, transferId, product, destination, quantity,
                quantity, destinationStock.getQuantity(), unitCost, null, request.note(), username);

        return new TransferResponse(transferId, MovementResponse.from(out), MovementResponse.from(in));
    }

    @Transactional
    public MovementResponse adjustment(AdjustmentRequest request, String username) {
        Product product = lockActiveProduct(request.productId());
        Warehouse warehouse = getActiveWarehouse(request.warehouseId());
        BigDecimal newQuantity = Normalizer.quantity(request.newQuantity());

        Stock stock = findOrCreateStock(product, warehouse);
        BigDecimal currentQuantity = stock.getQuantity();

        if (currentQuantity.compareTo(newQuantity) == 0) {
            throw new BusinessException("O saldo informado já é o saldo atual do produto neste depósito.");
        }

        BigDecimal delta = newQuantity.subtract(currentQuantity);
        BigDecimal fallbackCost = Normalizer.cost(product.getLastUnitCost());

        stock.applyAdjustment(newQuantity, fallbackCost);
        stockRepository.save(stock);

        StockMovement movement = register(MovementType.ADJUSTMENT, null, product, warehouse, delta.abs(), delta,
                newQuantity, stock.getAverageCost(), null, request.reason(), username);

        return MovementResponse.from(movement);
    }

    @Transactional(readOnly = true)
    public PageResponse<MovementResponse> list(String q, MovementType type, Long productId, Long warehouseId,
            LocalDateTime from, LocalDateTime to, Pageable pageable) {
        Specification<StockMovement> specification = MovementSpecifications.filter(
                query(q), type, productId, warehouseId, from, to);
        return PageResponse.from(movementRepository.findAll(specification, pageable).map(MovementResponse::from));
    }

    @Transactional(readOnly = true)
    public List<MovementResponse> export(String q, MovementType type, Long productId, Long warehouseId,
            LocalDateTime from, LocalDateTime to) {
        Specification<StockMovement> specification = MovementSpecifications.filter(
                query(q), type, productId, warehouseId, from, to);
        return movementRepository.findAll(specification, Sort.by(Sort.Direction.DESC, "createdAt"))
                .stream()
                .map(MovementResponse::from)
                .toList();
    }

    private Product lockActiveProduct(Long productId) {
        Product product = productRepository.findByIdForUpdate(productId)
                .orElseThrow(() -> ResourceNotFoundException.of("Produto", productId));
        if (!product.isActive()) {
            throw new BusinessException("O produto está inativo e não pode ser movimentado.");
        }
        return product;
    }

    private Warehouse getActiveWarehouse(Long warehouseId) {
        Warehouse warehouse = warehouseRepository.findById(warehouseId)
                .orElseThrow(() -> ResourceNotFoundException.of("Depósito", warehouseId));
        if (!warehouse.isActive()) {
            throw new BusinessException("O depósito está inativo e não pode ser movimentado.");
        }
        return warehouse;
    }

    private Stock findOrCreateStock(Product product, Warehouse warehouse) {
        return stockRepository.findByProductIdAndWarehouseId(product.getId(), warehouse.getId())
                .orElseGet(() -> new Stock(product, warehouse));
    }

    private void ensureAvailable(Stock stock, BigDecimal quantity, String messagePrefix) {
        if (stock.getQuantity().compareTo(quantity) < 0) {
            throw new BusinessException(messagePrefix + ". Disponível: "
                    + stock.getQuantity().stripTrailingZeros().toPlainString() + " "
                    + stock.getProduct().getUnit().name() + ".");
        }
    }

    private BigDecimal positiveQuantity(BigDecimal value) {
        BigDecimal quantity = Normalizer.quantity(value);
        if (quantity.signum() <= 0) {
            throw new BusinessException("A quantidade deve ser maior que zero.");
        }
        return quantity;
    }

    private StockMovement register(MovementType type, String transferId, Product product, Warehouse warehouse,
            BigDecimal quantity, BigDecimal delta, BigDecimal balanceAfter, BigDecimal unitCost, Supplier supplier,
            String reason, String username) {
        StockMovement movement = new StockMovement(type, transferId, product, warehouse, quantity, delta,
                balanceAfter, unitCost, supplier, reason, username, LocalDateTime.now());
        return movementRepository.save(movement);
    }

    private String query(String q) {
        return StringUtils.hasText(q) ? q.trim() : null;
    }
}
