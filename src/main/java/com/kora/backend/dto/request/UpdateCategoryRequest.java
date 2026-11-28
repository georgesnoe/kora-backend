package com.kora.backend.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Schema(name = "UpdateCategoryRequest", description = "Payload for renaming a product category.")
public record UpdateCategoryRequest(
		@Schema(description = "New category name; surrounding whitespace is trimmed", example = "Pantry", maxLength = 255, requiredMode = Schema.RequiredMode.REQUIRED) @NotBlank(message = "Name is required") @Size(max = 255, message = "Name must be at most 255 characters") String name) {
}
