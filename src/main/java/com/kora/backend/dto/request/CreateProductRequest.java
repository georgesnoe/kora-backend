package com.kora.backend.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Schema(name = "CreateProductRequest", description = "Payload for creating a product in an enterprise catalogue.")
public record CreateProductRequest(
		@Schema(description = "Product name; surrounding whitespace is trimmed", example = "Green Olive", maxLength = 255, requiredMode = Schema.RequiredMode.REQUIRED) @NotBlank(message = "Name is required") @Size(max = 255, message = "Name must be at most 255 characters") String name,

		@Schema(description = "Identifier of the product category", example = "a0f0d0f4-67c1-4a10-8c01-5bc6c4e04a75", requiredMode = Schema.RequiredMode.REQUIRED) @NotBlank(message = "Category is required") String categoryId) {
}
