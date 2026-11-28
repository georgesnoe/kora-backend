package com.kora.backend.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Schema(name = "CreateCategoryRequest", description = "Payload for creating a global product category.")
public record CreateCategoryRequest(
		@Schema(description = "Category name; surrounding whitespace is trimmed", example = "Food", maxLength = 255, requiredMode = Schema.RequiredMode.REQUIRED) @NotBlank(message = "Name is required") @Size(max = 255, message = "Name must be at most 255 characters") String name) {
}
