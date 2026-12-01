package com.stockflow.service;

import java.math.BigDecimal;

import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import com.stockflow.domain.Warehouse;
import com.stockflow.dto.common.PageResponse;
import com.stockflow.dto.warehouse.WarehouseRequest;
import com.stockflow.dto.warehouse.WarehouseResponse;
import com.stockflow.exception.BusinessException;
import com.stockflow.exception.DuplicateResourceException;
import com.stockflow.exception.ResourceNotFoundException;
import com.stockflow.repository.StockRepository;
import com.stockflow.repository.WarehouseRepository;
import com.stockflow.util.Normalizer;

@Service
public class WarehouseService {

    private final WarehouseRepository warehouseRepository;
    private final StockRepository stockRepository;

    public WarehouseService(WarehouseRepository warehouseRepository, StockRepository stockRepository) {
        this.warehouseRepository = warehouseRepository;
        this.stockRepository = stockRepository;
    }

    @Transactional
    public WarehouseResponse create(WarehouseRequest request) {
        String code = Normalizer.code(request.code());
        validateUniqueness(code, request.name(), null);

        Warehouse warehouse = new Warehouse(request.name(), code, request.address());
        return WarehouseResponse.from(warehouseRepository.save(warehouse));
    }

    @Transactional
    public WarehouseResponse update(Long id, WarehouseRequest request) {
        Warehouse warehouse = getWarehouse(id);
        String code = Normalizer.code(request.code());
        validateUniqueness(code, request.name(), id);

        warehouse.setName(request.name());
        warehouse.setCode(code);
        warehouse.setAddress(request.address());
        return WarehouseResponse.from(warehouseRepository.save(warehouse));
    }

    @Transactional(readOnly = true)
    public WarehouseResponse findById(Long id) {
        return WarehouseResponse.from(getWarehouse(id));
    }

    @Transactional(readOnly = true)
    public PageResponse<WarehouseResponse> list(String q, Boolean active, Pageable pageable) {
        String query = StringUtils.hasText(q) ? q.trim() : null;
        return PageResponse.from(warehouseRepository.search(query, active, pageable).map(WarehouseResponse::from));
    }

    @Transactional
    public void deactivate(Long id) {
        Warehouse warehouse = getWarehouse(id);
        if (stockRepository.existsByWarehouseIdAndQuantityGreaterThan(id, BigDecimal.ZERO)) {
            throw new BusinessException("Não é possível desativar um depósito que possui saldo em estoque.");
        }
        warehouse.setActive(false);
        warehouseRepository.save(warehouse);
    }

    @Transactional
    public WarehouseResponse activate(Long id) {
        Warehouse warehouse = getWarehouse(id);
        warehouse.setActive(true);
        return WarehouseResponse.from(warehouseRepository.save(warehouse));
    }

    private void validateUniqueness(String code, String name, Long currentId) {
        boolean codeExists = currentId == null
                ? warehouseRepository.existsByCodeIgnoreCase(code)
                : warehouseRepository.existsByCodeIgnoreCaseAndIdNot(code, currentId);
        if (codeExists) {
            throw new DuplicateResourceException("Já existe depósito com o código: " + code);
        }

        boolean nameExists = currentId == null
                ? warehouseRepository.existsByNameIgnoreCase(name)
                : warehouseRepository.existsByNameIgnoreCaseAndIdNot(name, currentId);
        if (nameExists) {
            throw new DuplicateResourceException("Já existe depósito com o nome: " + name);
        }
    }

    private Warehouse getWarehouse(Long id) {
        return warehouseRepository.findById(id).orElseThrow(() -> ResourceNotFoundException.of("Depósito", id));
    }
}
