package com.ecobin.product_service.service;

import com.ecobin.product_service.dto.ProductCategoryRequest;
import com.ecobin.product_service.dto.ProductCategoryResponse;
import com.ecobin.product_service.entity.ProductCategory;
import com.ecobin.product_service.exception.BadRequestException;
import com.ecobin.product_service.exception.ConflictException;
import com.ecobin.product_service.exception.ResourceNotFoundException;
import com.ecobin.product_service.repository.ProductCategoryRepository;
import com.ecobin.product_service.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ProductCategoryService {

    private final ProductCategoryRepository categoryRepository;
    private final ProductRepository productRepository;

    @Transactional(readOnly = true)
    public List<ProductCategoryResponse> getAllCategories() {
        return categoryRepository.findAll()
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public ProductCategoryResponse getCategoryById(UUID id) {
        return mapToResponse(findCategory(id));
    }

    @Transactional
    public ProductCategoryResponse createCategory(ProductCategoryRequest request) {
        String name = normalizeName(request.name());
        ensureNameAvailable(name, null);

        ProductCategory category = new ProductCategory();
        category.setName(name);
        return mapToResponse(categoryRepository.save(category));
    }

    @Transactional
    public ProductCategoryResponse updateCategory(
            UUID id,
            ProductCategoryRequest request) {
        ProductCategory category = findCategory(id);
        String name = normalizeName(request.name());
        ensureNameAvailable(name, category.getId());

        category.setName(name);
        return mapToResponse(categoryRepository.save(category));
    }

    @Transactional
    public void deleteCategory(UUID id) {
        ProductCategory category = findCategory(id);
        if (productRepository.existsByCategory_Id(id)) {
            throw new ConflictException(
                    "Product category cannot be deleted while products use it"
            );
        }

        categoryRepository.delete(category);
    }

    private ProductCategory findCategory(UUID id) {
        return categoryRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Product category not found")
                );
    }

    private String normalizeName(String name) {
        if (name == null || name.isBlank()) {
            throw new BadRequestException("Category name cannot be blank");
        }

        String normalized = name.trim();
        if (normalized.length() > 100) {
            throw new BadRequestException(
                    "Category name must not exceed 100 characters"
            );
        }

        return normalized;
    }

    private void ensureNameAvailable(String name, UUID currentCategoryId) {
        categoryRepository.findByNameIgnoreCase(name)
                .filter(existing ->
                        currentCategoryId == null ||
                                !Objects.equals(existing.getId(), currentCategoryId)
                )
                .ifPresent(existing -> {
                    throw new ConflictException(
                            "A product category with this name already exists"
                    );
                });
    }

    private ProductCategoryResponse mapToResponse(ProductCategory category) {
        return new ProductCategoryResponse(
                category.getId(),
                category.getName(),
                category.getCreatedAt(),
                category.getUpdatedAt()
        );
    }
}
