package com.ecobin.product_service.dto;

import com.ecobin.product_service.enums.ProductCategory;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;

public record UpdateProductRequest(

        @Size(min = 3, max = 150)
        String name,

        @Size(max = 5000)
        String description,

        ProductCategory category,

        @Min(1)
        Integer quantity,

        String brand,

        String model,

        String condition

) {}