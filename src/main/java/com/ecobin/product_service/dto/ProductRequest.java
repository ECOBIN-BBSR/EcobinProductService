package com.ecobin.product_service.dto;

import jakarta.validation.constraints.*;

import java.time.LocalDateTime;
import java.util.UUID;

public record ProductRequest(

        @NotBlank
        String name,

        @NotBlank
        String description,

        @NotNull
        UUID categoryId,

        String brand,

        String model,

        LocalDateTime bidDeadline,

        @NotBlank
        String condition,

        @NotNull
        @Min(1)
        Integer quantity

) {}