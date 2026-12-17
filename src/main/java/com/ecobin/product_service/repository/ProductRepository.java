package com.ecobin.product_service.repository;

import com.ecobin.product_service.entity.Product;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.Optional;
import java.util.UUID;
import java.util.List;

public interface ProductRepository
        extends JpaRepository<Product, UUID> {

    @EntityGraph(attributePaths = {"images", "category"})
    @Query("SELECT DISTINCT p FROM Product p")
    List<Product> findAllWithImages();

    @EntityGraph(attributePaths = {"images", "category"})
    List<Product> findByOwnerId(int ownerId);

    @EntityGraph(attributePaths = {"images", "category"})
    List<Product> findByCategory_Id(UUID categoryId);

    List<Product> findByStatus(String status);

    Product getProductById(UUID id);

    List<Product> findAllByActiveTrue();

    @EntityGraph(attributePaths = {"images", "category"})
    Optional<Product> findByIdAndActiveTrue(UUID id);

    @EntityGraph(attributePaths = {"images", "category"})
    List<Product> findByCategory_IdAndActiveTrue(UUID categoryId);

    boolean existsByCategory_Id(UUID categoryId);

    @EntityGraph(attributePaths = {"images", "category"})
    List<Product> findByOwnerIdAndActiveTrue(int ownerId);

    @Query("""
    SELECT DISTINCT p
    FROM Product p
    LEFT JOIN FETCH p.images
    LEFT JOIN FETCH p.category
    WHERE p.active = true
""")
    List<Product> findAllActiveWithImages();


    @Query("""
    SELECT DISTINCT p
    FROM Product p
    LEFT JOIN FETCH p.images
    LEFT JOIN FETCH p.category
    WHERE p.id IN :productIds
    AND p.active = true
""")
    List<Product> findAllByIdsWithImages(
            @Param("productIds") Collection<UUID> productIds
    );
}