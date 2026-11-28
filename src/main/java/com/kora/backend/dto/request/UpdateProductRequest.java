package com.kora.backend.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;

@Schema(name = "UpdateProductRequest", description = "Payload for updating a product. Omitted fields keep their current value; at least one field must be provided.")
public record UpdateProductRequest(
		@Schema(description = "New product name; surrounding whitespace is trimmed. Omit to keep the current name.", example = "Green Olive", maxLength = 255, requiredMode = Schema.RequiredMode.NOT_REQUIRED) @Size(max = 255, message = "Name must be at most 255 characters") String name,

		@Schema(description = "New category identifier. Omit to keep the current category.", example = "a0f0d0f4-67c1-4a10-8c01-5bc6c4e04a75", requiredMode = Schema.RequiredMode.NOT_REQUIRED) String categoryId) {
}
