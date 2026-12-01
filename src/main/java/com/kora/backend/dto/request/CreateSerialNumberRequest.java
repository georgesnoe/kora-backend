package com.kora.backend.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Schema(name = "CreateSerialNumberRequest", description = "Payload for registering a serialized item of a product variant.")
public record CreateSerialNumberRequest(
		@Schema(description = "Unique serial number within the variant", example = "SN-000123", requiredMode = Schema.RequiredMode.REQUIRED) @NotBlank(message = "Number is required") @Size(max = 255, message = "Number must be at most 255 characters") String number,

		@Schema(description = "Optional note", example = "Received in good condition", requiredMode = Schema.RequiredMode.NOT_REQUIRED) @Size(max = 1000, message = "Note must be at most 1000 characters") String note) {
}
