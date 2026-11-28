package com.kora.backend.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;

@Schema(name = "UpdateStoreRequest", description = "Payload for updating a store. Omitted fields keep their current value; at least one field must be provided.")
public record UpdateStoreRequest(
		@Schema(description = "New store name; send a blank value to clear it. Omit to keep the current name.", example = "Downtown", maxLength = 255, requiredMode = Schema.RequiredMode.NOT_REQUIRED) @Size(max = 255, message = "Name must be at most 255 characters") String name,

		@Schema(description = "New store location; surrounding whitespace is trimmed. Omit to keep the current location.", example = "Lomé, Togo", maxLength = 255, requiredMode = Schema.RequiredMode.NOT_REQUIRED) @Size(max = 255, message = "Location must be at most 255 characters") String location) {
}
