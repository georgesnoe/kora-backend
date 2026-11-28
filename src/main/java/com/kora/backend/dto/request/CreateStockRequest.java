package com.kora.backend.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;

import java.math.BigDecimal;

@Schema(name = "CreateStockRequest", description = "Payload for opening a stock level for a product variant in a store.")
public record CreateStockRequest(
		@Schema(description = "Identifier of the product variant to stock", example = "7a3b9c0d-2e1f-4a6b-9c8d-1e2f3a4b5c6d", requiredMode = Schema.RequiredMode.REQUIRED) @NotBlank(message = "Variant is required") String variantId,

		@Schema(description = "Initial available quantity. A positive value also records an IN movement for auditability.", example = "0", requiredMode = Schema.RequiredMode.NOT_REQUIRED) @DecimalMin(value = "0.000", message = "Initial quantity must not be negative") @Digits(integer = 11, fraction = 3, message = "Initial quantity must have at most 11 integer and 3 decimal digits") BigDecimal initialQuantity) {
}
