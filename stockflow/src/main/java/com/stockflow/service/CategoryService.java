package com.stockflow.service;

import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import com.stockflow.domain.Category;
import com.stockflow.dto.category.CategoryRequest;
import com.stockflow.dto.category.CategoryResponse;
import com.stockflow.dto.common.PageResponse;
import com.stockflow.exception.BusinessException;
import com.stockflow.exception.DuplicateResourceException;
import com.stockflow.exception.ResourceNotFoundException;
import com.stockflow.repository.CategoryRepository;
import com.stockflow.repository.ProductRepository;

@Service
public class CategoryService {

    private final CategoryRepository categoryRepository;
    private final ProductRepository productRepository;

    public CategoryService(CategoryRepository categoryRepository, ProductRepository productRepository) {
        this.categoryRepository = categoryRepository;
        this.productRepository = productRepository;
    }

    @Transactional
    public CategoryResponse create(CategoryRequest request) {
        if (categoryRepository.existsByNameIgnoreCase(request.name())) {
            throw new DuplicateResourceException("Já existe categoria com o nome: " + request.name());
        }
        Category category = new Category(request.name(), request.description());
        return CategoryResponse.from(categoryRepository.save(category));
    }

    @Transactional
    public CategoryResponse update(Long id, CategoryRequest request) {
        Category category = getCategory(id);
        if (!category.getName().equalsIgnoreCase(request.name())
                && categoryRepository.existsByNameIgnoreCaseAndIdNot(request.name(), id)) {
            throw new DuplicateResourceException("Já existe categoria com o nome: " + request.name());
        }
        category.setName(request.name());
        category.setDescription(request.description());
        return CategoryResponse.from(categoryRepository.save(category));
    }

    @Transactional(readOnly = true)
    public CategoryResponse findById(Long id) {
        return CategoryResponse.from(getCategory(id));
    }

    @Transactional(readOnly = true)
    public PageResponse<CategoryResponse> list(String q, Boolean active, Pageable pageable) {
        String query = StringUtils.hasText(q) ? q.trim() : null;
        return PageResponse.from(categoryRepository.search(query, active, pageable).map(CategoryResponse::from));
    }

    @Transactional
    public void deactivate(Long id) {
        Category category = getCategory(id);
        if (productRepository.existsByCategoryIdAndActiveTrue(id)) {
            throw new BusinessException("Não é possível desativar uma categoria com produtos ativos.");
        }
        category.setActive(false);
        categoryRepository.save(category);
    }

    @Transactional
    public CategoryResponse activate(Long id) {
        Category category = getCategory(id);
        category.setActive(true);
        return CategoryResponse.from(categoryRepository.save(category));
    }

    private Category getCategory(Long id) {
        return categoryRepository.findById(id).orElseThrow(() -> ResourceNotFoundException.of("Categoria", id));
    }
}
