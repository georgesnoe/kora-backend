package com.kora.backend.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Schema(name = "CreateStoreRequest", description = "Payload for creating a store inside an enterprise.")
public record CreateStoreRequest(
		@Schema(description = "Optional store name; blank values are stored as null", example = "Downtown", maxLength = 255, requiredMode = Schema.RequiredMode.NOT_REQUIRED) @Size(max = 255, message = "Name must be at most 255 characters") String name,

		@Schema(description = "Store location; surrounding whitespace is trimmed", example = "Lomé, Togo", maxLength = 255, requiredMode = Schema.RequiredMode.REQUIRED) @NotBlank(message = "Location is required") @Size(max = 255, message = "Location must be at most 255 characters") String location) {
}
