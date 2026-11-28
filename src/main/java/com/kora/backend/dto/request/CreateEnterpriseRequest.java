package com.kora.backend.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.List;

@Schema(name = "CreateEnterpriseRequest", description = "Payload for creating an enterprise. The authenticated caller becomes the owner and a member of the enterprise. At least one store is required.")
public record CreateEnterpriseRequest(
		@Schema(description = "Enterprise name; surrounding whitespace is trimmed", example = "Kora Retail", minLength = 2, maxLength = 255, requiredMode = Schema.RequiredMode.REQUIRED) @NotBlank(message = "Name is required") @Size(min = 2, max = 255, message = "Name must be between 2 and 255 characters") String name,

		@Schema(description = "ISO 4217 currency code (three letters); stored in uppercase", example = "XOF", minLength = 3, maxLength = 3, requiredMode = Schema.RequiredMode.REQUIRED) @NotBlank(message = "Currency is required") @Pattern(regexp = "^[A-Za-z]{3}$", message = "Currency must be a three-letter ISO 4217 code") String currency,

		@Schema(description = "Stores created with the enterprise; at least one is required", requiredMode = Schema.RequiredMode.REQUIRED) @NotEmpty(message = "At least one store is required") List<@Valid CreateStoreRequest> stores) {
}
