package com.pairing.admin.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record IngredientRequest(
        @NotBlank @Size(max = 100) String name,
        @Size(max = 30) String type
) {
}
