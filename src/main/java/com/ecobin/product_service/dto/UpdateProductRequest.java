package com.ecobin.product_service.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;

import java.util.UUID;

public record UpdateProductRequest(

        @Size(min = 3, max = 150)
        String name,

        @Size(max = 5000)
        String description,

        UUID categoryId,

        @Min(1)
        Integer quantity,

        String brand,

        String model,

        String condition

) {}