package com.ecobin.product_service.dto;

import jakarta.validation.constraints.NotNull;

import java.util.List;
import java.util.UUID;

public record ProductIdsRequest(

        @NotNull(message = "Product IDs cannot be null")
        List<UUID> productIds

) {}