package com.kora.backend.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

@Schema(name = "UpdateEnterpriseRequest", description = "Payload for updating an enterprise. Omitted fields keep their current value; at least one field must be provided.")
public record UpdateEnterpriseRequest(
		@Schema(description = "New enterprise name; surrounding whitespace is trimmed. Omit to keep the current name.", example = "Kora Retail Group", minLength = 2, maxLength = 255, requiredMode = Schema.RequiredMode.NOT_REQUIRED) @Size(min = 2, max = 255, message = "Name must be between 2 and 255 characters") @Pattern(regexp = ".*\\S.*", message = "Name must not be blank") String name,

		@Schema(description = "New ISO 4217 currency code (three letters); stored in uppercase. Omit to keep the current currency.", example = "EUR", minLength = 3, maxLength = 3, requiredMode = Schema.RequiredMode.NOT_REQUIRED) @Pattern(regexp = "^[A-Za-z]{3}$", message = "Currency must be a three-letter ISO 4217 code") String currency) {
}
