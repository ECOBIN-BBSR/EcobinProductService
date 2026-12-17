package com.ecobin.product_service.service;

import com.ecobin.product_service.dto.ProductCategoryRequest;
import com.ecobin.product_service.entity.ProductCategory;
import com.ecobin.product_service.exception.BadRequestException;
import com.ecobin.product_service.exception.ConflictException;
import com.ecobin.product_service.exception.ResourceNotFoundException;
import com.ecobin.product_service.repository.ProductCategoryRepository;
import com.ecobin.product_service.repository.ProductRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProductCategoryServiceTest {

    @Mock
    private ProductCategoryRepository categoryRepository;

    @Mock
    private ProductRepository productRepository;

    @InjectMocks
    private ProductCategoryService categoryService;

    @Test
    void createCategoryTrimsNameAndPersistsCategory() {
        when(categoryRepository.findByNameIgnoreCase("Home Appliances"))
                .thenReturn(Optional.empty());
        when(categoryRepository.save(any(ProductCategory.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        var response = categoryService.createCategory(
                new ProductCategoryRequest("  Home Appliances  ")
        );

        assertEquals("Home Appliances", response.name());
        verify(categoryRepository).save(any(ProductCategory.class));
    }

    @Test
    void createCategoryRejectsDuplicateNameIgnoringCase() {
        when(categoryRepository.findByNameIgnoreCase("home appliances"))
                .thenReturn(Optional.of(new ProductCategory()));

        assertThrows(
                ConflictException.class,
                () -> categoryService.createCategory(
                        new ProductCategoryRequest(" home appliances ")
                )
        );
        verify(categoryRepository, never()).save(any(ProductCategory.class));
    }

    @Test
    void updateCategoryAllowsUnchangedNameForSameCategory() {
        UUID id = UUID.randomUUID();
        ProductCategory existing = new ProductCategory();
        existing.setId(id);
        existing.setName("Home Appliances");
        when(categoryRepository.findById(id)).thenReturn(Optional.of(existing));
        when(categoryRepository.findByNameIgnoreCase("home appliances"))
                .thenReturn(Optional.of(existing));
        when(categoryRepository.save(existing)).thenReturn(existing);

        var response = categoryService.updateCategory(
                id,
                new ProductCategoryRequest("home appliances")
        );

        assertEquals("home appliances", response.name());
    }

    @Test
    void createCategoryRejectsBlankName() {
        assertThrows(
                BadRequestException.class,
                () -> categoryService.createCategory(new ProductCategoryRequest("  "))
        );
        verify(categoryRepository, never()).save(any(ProductCategory.class));
    }

    @Test
    void deleteCategoryRejectsCategoriesUsedByProducts() {
        UUID id = UUID.randomUUID();
        ProductCategory existing = new ProductCategory();
        existing.setId(id);
        when(categoryRepository.findById(id)).thenReturn(Optional.of(existing));
        when(productRepository.existsByCategory_Id(id)).thenReturn(true);

        assertThrows(
                ConflictException.class,
                () -> categoryService.deleteCategory(id)
        );
        verify(categoryRepository, never()).delete(existing);
    }

    @Test
    void categoryLookupRejectsUnknownId() {
        UUID id = UUID.randomUUID();
        when(categoryRepository.findById(id)).thenReturn(Optional.empty());

        assertThrows(
                ResourceNotFoundException.class,
                () -> categoryService.getCategoryById(id)
        );
    }
}
