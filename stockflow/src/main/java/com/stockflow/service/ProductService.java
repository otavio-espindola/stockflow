package com.stockflow.service;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import com.stockflow.domain.Category;
import com.stockflow.domain.Product;
import com.stockflow.dto.common.PageResponse;
import com.stockflow.dto.product.ProductRequest;
import com.stockflow.dto.product.ProductResponse;
import com.stockflow.exception.BusinessException;
import com.stockflow.exception.DuplicateResourceException;
import com.stockflow.exception.ResourceNotFoundException;
import com.stockflow.repository.CategoryRepository;
import com.stockflow.repository.ProductRepository;
import com.stockflow.repository.StockRepository;
import com.stockflow.repository.spec.ProductSpecifications;
import com.stockflow.util.Normalizer;

@Service
public class ProductService {

    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;
    private final StockRepository stockRepository;

    public ProductService(ProductRepository productRepository, CategoryRepository categoryRepository,
            StockRepository stockRepository) {
        this.productRepository = productRepository;
        this.categoryRepository = categoryRepository;
        this.stockRepository = stockRepository;
    }

    @Transactional
    public ProductResponse create(ProductRequest request) {
        String sku = Normalizer.sku(request.sku());
        if (productRepository.existsBySkuIgnoreCase(sku)) {
            throw new DuplicateResourceException("Já existe produto com o SKU: " + sku);
        }

        Category category = getActiveCategory(request.categoryId());

        Product product = new Product(
                sku,
                request.name(),
                request.description(),
                request.unit(),
                category,
                Normalizer.quantity(request.minStock()),
                Normalizer.cost(request.lastUnitCost()));

        return ProductResponse.from(productRepository.save(product), BigDecimal.ZERO);
    }

    @Transactional
    public ProductResponse update(Long id, ProductRequest request) {
        Product product = getProduct(id);
        String sku = Normalizer.sku(request.sku());

        if (!product.getSku().equalsIgnoreCase(sku) && productRepository.existsBySkuIgnoreCaseAndIdNot(sku, id)) {
            throw new DuplicateResourceException("Já existe produto com o SKU: " + sku);
        }
        if (product.getUnit() != request.unit()
                && stockRepository.existsByProductIdAndQuantityGreaterThan(id, BigDecimal.ZERO)) {
            throw new BusinessException("Não é possível alterar a unidade de um produto com saldo em estoque.");
        }

        Category category = getActiveCategory(request.categoryId());

        product.setSku(sku);
        product.setName(request.name());
        product.setDescription(request.description());
        product.setUnit(request.unit());
        product.setCategory(category);
        product.setMinStock(Normalizer.quantity(request.minStock()));
        product.setLastUnitCost(Normalizer.cost(request.lastUnitCost()));

        return ProductResponse.from(productRepository.save(product), totalStock(id));
    }

    @Transactional(readOnly = true)
    public ProductResponse findById(Long id) {
        return ProductResponse.from(getProduct(id), totalStock(id));
    }

    @Transactional(readOnly = true)
    public PageResponse<ProductResponse> list(String q, Long categoryId, Boolean active, Boolean lowStock,
            Pageable pageable) {
        String query = StringUtils.hasText(q) ? q.trim() : null;
        Page<Product> page = productRepository.findAll(
                ProductSpecifications.filter(query, categoryId, active, lowStock), pageable);

        Map<Long, BigDecimal> totals = totalStockByProduct(page.getContent());
        Page<ProductResponse> response = page.map(product -> ProductResponse.from(
                product, totals.getOrDefault(product.getId(), BigDecimal.ZERO)));

        return PageResponse.from(response);
    }

    @Transactional
    public void deactivate(Long id) {
        Product product = getProduct(id);
        if (stockRepository.existsByProductIdAndQuantityGreaterThan(id, BigDecimal.ZERO)) {
            throw new BusinessException("Não é possível desativar um produto com saldo em estoque.");
        }
        product.setActive(false);
        productRepository.save(product);
    }

    @Transactional
    public ProductResponse activate(Long id) {
        Product product = getProduct(id);
        if (!product.getCategory().isActive()) {
            throw new BusinessException("Ative a categoria do produto antes de ativá-lo.");
        }
        product.setActive(true);
        return ProductResponse.from(productRepository.save(product), totalStock(id));
    }

    private Category getActiveCategory(Long categoryId) {
        Category category = categoryRepository.findById(categoryId)
                .orElseThrow(() -> ResourceNotFoundException.of("Categoria", categoryId));
        if (!category.isActive()) {
            throw new BusinessException("A categoria informada está inativa.");
        }
        return category;
    }

    private Product getProduct(Long id) {
        return productRepository.findById(id).orElseThrow(() -> ResourceNotFoundException.of("Produto", id));
    }

    private BigDecimal totalStock(Long productId) {
        return totalStockByProductIds(List.of(productId)).getOrDefault(productId, BigDecimal.ZERO);
    }

    private Map<Long, BigDecimal> totalStockByProduct(List<Product> products) {
        return totalStockByProductIds(products.stream().map(Product::getId).toList());
    }

    private Map<Long, BigDecimal> totalStockByProductIds(List<Long> ids) {
        if (ids.isEmpty()) {
            return Map.of();
        }
        Map<Long, BigDecimal> totals = new HashMap<>();
        for (Object[] row : productRepository.sumQuantitiesByProductIds(ids)) {
            Long productId = ((Number) row[0]).longValue();
            BigDecimal total = row[1] == null ? BigDecimal.ZERO : (BigDecimal) row[1];
            totals.put(productId, total);
        }
        return totals;
    }
}
