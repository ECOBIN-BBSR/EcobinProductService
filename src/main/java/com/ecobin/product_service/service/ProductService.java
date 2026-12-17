
package com.ecobin.product_service.service;

import com.ecobin.product_service.dto.ProductRequest;
import com.ecobin.product_service.dto.ProductResponse;
import com.ecobin.product_service.dto.UpdateProductRequest;
import com.ecobin.product_service.entity.Product;
import com.ecobin.product_service.entity.ProductCategory;
import com.ecobin.product_service.entity.ProductImage;
import com.ecobin.product_service.enums.ProductStatus;
import com.ecobin.product_service.exception.ResourceNotFoundException;
import com.ecobin.product_service.repository.ProductCategoryRepository;
import com.ecobin.product_service.repository.ProductImageRepository;
import com.ecobin.product_service.repository.ProductRepository;
import com.ecobin.product_service.storage.ObjectStorageService;

import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.util.*;

@Service
@RequiredArgsConstructor
public class ProductService {

    private final ProductRepository productRepository;
    private final ProductCategoryRepository categoryRepository;
    private final ProductImageRepository imageRepository;
    private final ObjectStorageService storageService;
    private final ProductImageService productImageService;

    // CREATE PRODUCT

    @Transactional
    public ProductResponse createProduct(
            ProductRequest request,
            List<MultipartFile> files,
            int ownerId) throws IOException {

        ProductCategory category = categoryRepository.findById(request.categoryId())
                .orElseThrow(() ->
                        new ResourceNotFoundException("Product category not found")
                );

        Product product = new Product();

        product.setName(request.name());
        product.setDescription(request.description());
        product.setCategory(category);
        product.setBrand(request.brand());
        product.setModel(request.model());
        product.setCondition(request.condition());
        product.setQuantity(request.quantity());
        product.setOwnerId(ownerId);
        product.setStatus(ProductStatus.AVAILABLE);
        product.setBidDeadline(request.bidDeadline());
        product.setActive(true);

        product = productRepository.save(product);

        List<String> uploadedKeys = new ArrayList<>();

        try {

            for (MultipartFile file : files) {

                String extension = productImageService.getExtension(file);

                String objectKey =
                        "products/" + product.getId()
                                + "/" + UUID.randomUUID()
                                + "." + extension;

                storageService.upload(
                        file.getBytes(),
                        objectKey,
                        file.getContentType()
                );

                uploadedKeys.add(objectKey);

                ProductImage image = new ProductImage();

                image.setProduct(product);
                image.setObjectKey(objectKey);
                image.setOriginalFilename(file.getOriginalFilename());
                image.setContentType(file.getContentType());

                product.getImages().add(image);
                imageRepository.save(image);
            }

            return mapToProductResponse(product);

        } catch (Exception exception) {

            for (String key : uploadedKeys) {
                try {
                    storageService.delete(key);
                } catch (Exception cleanupException) {
                    exception.addSuppressed(cleanupException);
                }
            }

            throw new RuntimeException(
                    "Product upload failed", exception
            );
        }
    }

    // GET PRODUCT BY ID

    @Transactional(readOnly = true)
    public ProductResponse getProductById(UUID id) {

        Product product = productRepository
                .findByIdAndActiveTrue(id)
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Product not found"
                        ));

        return mapToProductResponse(product);
    }

    // GET ALL ACTIVE PRODUCTS

    @Transactional(readOnly = true)
    public List<ProductResponse> getAllProducts() {

        List<Product> products =
                productRepository.findAllActiveWithImages();

        return products.stream()
                .map(this::mapToProductResponse)
                .toList();
    }

    // MAP ENTITY TO RESPONSE

    private ProductResponse mapToProductResponse(Product product) {

        List<String> imageUrls = product.getImages()
                .stream()
                .map(image -> productImageService
                        .generatePresignedUrl(image.getObjectKey()))
                .toList();

        return new ProductResponse(
                product.getId(),
                product.getName(),
                product.getDescription(),
                product.getCategory().getId(),
                product.getCategory().getName(),
                product.getBrand(),
                product.getModel(),
                product.getCondition(),
                product.getQuantity(),
                product.getOwnerId(),
                product.getStatus(),
                imageUrls,
                product.getCreatedAt(),
                product.getBidDeadline()
        );
    }

    // GET PRODUCTS BY CATEGORY

    @Transactional(readOnly = true)
    public List<ProductResponse> getProductsByCategory(
            UUID categoryId) {

        return productRepository
                .findByCategory_IdAndActiveTrue(categoryId)
                .stream()
                .map(this::mapToProductResponse)
                .toList();
    }

    // GET PRODUCTS BY OWNER

    @Transactional(readOnly = true)
    public List<ProductResponse> getProductsByOwnerId(int ownerId) {

        return productRepository
                .findByOwnerIdAndActiveTrue(ownerId)
                .stream()
                .map(this::mapToProductResponse)
                .toList();
    }

    // UPDATE PRODUCT DETAILS

    @Transactional
    public ProductResponse updateProduct(
            UUID productId,
            int ownerId,
            UpdateProductRequest request) {

        Product product = productRepository
                .findByIdAndActiveTrue(productId)
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Product not found"
                        ));

        if (product.getOwnerId() != ownerId) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "You are not authorized to edit this product"
            );
        }

        // Prevent editing sold products
        if (product.getStatus() == ProductStatus.SOLD) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Sold products cannot be edited"
            );
        }

        if (request.name() != null) {
            product.setName(request.name());
        }

        if (request.description() != null) {
            product.setDescription(request.description());
        }

        if (request.categoryId() != null) {
            ProductCategory category = categoryRepository
                    .findById(request.categoryId())
                    .orElseThrow(() ->
                            new ResourceNotFoundException("Product category not found")
                    );
            product.setCategory(category);
        }

        if (request.quantity() != null) {
            product.setQuantity(request.quantity());
        }

        if (request.brand() != null) {
            product.setBrand(request.brand());
        }

        if (request.model() != null) {
            product.setModel(request.model());
        }

        if (request.condition() != null) {
            product.setCondition(request.condition());
        }

        productRepository.save(product);

        return mapToProductResponse(product);
    }

    // SOFT DELETE PRODUCT

    @Transactional
    public void softDeleteProduct(UUID productId, int ownerId) {

        Product product = productRepository
                .findByIdAndActiveTrue(productId)
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Product not found"
                        ));

        if (product.getOwnerId() != ownerId) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "You are not authorized to delete this product"
            );
        }

        if (product.getStatus() == ProductStatus.SOLD) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Sold products cannot be deleted"
            );
        }

        product.setActive(false);

        productRepository.save(product);
    }

    // UPDATE PRODUCT STATUS

    @Transactional
    public ProductResponse updateProductStatus(
            UUID productId,
            ProductStatus status) {

        Product product = productRepository
                .findByIdAndActiveTrue(productId)
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Product not found"
                        ));

        product.setStatus(status);

        productRepository.save(product);

        return mapToProductResponse(product);
    }

    @Transactional(readOnly = true)
    public List<ProductResponse> getProductsByIds(List<UUID> productIds) {

        // Handle empty input
        if (productIds == null || productIds.isEmpty()) {
            return List.of();
        }

        // Remove duplicate IDs while preserving input order
        Set<UUID> uniqueIds = new LinkedHashSet<>(productIds);

        // Fetch all matching active products in one database query
        List<Product> products =
                productRepository.findAllByIdsWithImages(uniqueIds);

        // Reuse existing mapping to generate complete DTOs and image URLs
        return products.stream()
                .map(this::mapToProductResponse)
                .toList();
    }
}
