package com.stockflow.service;

import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import com.stockflow.domain.Supplier;
import com.stockflow.dto.common.PageResponse;
import com.stockflow.dto.supplier.SupplierRequest;
import com.stockflow.dto.supplier.SupplierResponse;
import com.stockflow.exception.DuplicateResourceException;
import com.stockflow.exception.ResourceNotFoundException;
import com.stockflow.repository.SupplierRepository;
import com.stockflow.util.Normalizer;

@Service
public class SupplierService {

    private final SupplierRepository supplierRepository;

    public SupplierService(SupplierRepository supplierRepository) {
        this.supplierRepository = supplierRepository;
    }

    @Transactional
    public SupplierResponse create(SupplierRequest request) {
        String document = Normalizer.document(request.document());
        if (supplierRepository.existsByDocument(document)) {
            throw new DuplicateResourceException("Já existe fornecedor com o CNPJ: " + document);
        }
        Supplier supplier = new Supplier(request.name(), document, request.email(), request.phone(),
                request.address());
        return SupplierResponse.from(supplierRepository.save(supplier));
    }

    @Transactional
    public SupplierResponse update(Long id, SupplierRequest request) {
        Supplier supplier = getSupplier(id);
        String document = Normalizer.document(request.document());
        if (!supplier.getDocument().equals(document) && supplierRepository.existsByDocumentAndIdNot(document, id)) {
            throw new DuplicateResourceException("Já existe fornecedor com o CNPJ: " + document);
        }
        supplier.setName(request.name());
        supplier.setDocument(document);
        supplier.setEmail(request.email());
        supplier.setPhone(request.phone());
        supplier.setAddress(request.address());
        return SupplierResponse.from(supplierRepository.save(supplier));
    }

    @Transactional(readOnly = true)
    public SupplierResponse findById(Long id) {
        return SupplierResponse.from(getSupplier(id));
    }

    @Transactional(readOnly = true)
    public PageResponse<SupplierResponse> list(String q, Boolean active, Pageable pageable) {
        String query = StringUtils.hasText(q) ? q.trim() : null;
        return PageResponse.from(supplierRepository.search(query, active, pageable).map(SupplierResponse::from));
    }

    @Transactional
    public void deactivate(Long id) {
        Supplier supplier = getSupplier(id);
        supplier.setActive(false);
        supplierRepository.save(supplier);
    }

    @Transactional
    public SupplierResponse activate(Long id) {
        Supplier supplier = getSupplier(id);
        supplier.setActive(true);
        return SupplierResponse.from(supplierRepository.save(supplier));
    }

    private Supplier getSupplier(Long id) {
        return supplierRepository.findById(id).orElseThrow(() -> ResourceNotFoundException.of("Fornecedor", id));
    }
}
