package com.kora.backend.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

@Schema(name = "CreateInventoryLineRequest", description = "One counted line of a stocktaking session. The expected quantity is captured from stock when the line is created.")
public record CreateInventoryLineRequest(
		@Schema(description = "Identifier of the product variant being counted", example = "7a3b9c0d-2e1f-4a6b-9c8d-1e2f3a4b5c6d", requiredMode = Schema.RequiredMode.REQUIRED) @NotBlank(message = "Variant is required") String variantId,

		@Schema(description = "Quantity physically counted", example = "118", requiredMode = Schema.RequiredMode.REQUIRED) @NotNull(message = "Counted quantity is required") @DecimalMin(value = "0.000", message = "Counted quantity must not be negative") @Digits(integer = 11, fraction = 3, message = "Counted quantity must have at most 11 integer and 3 decimal digits") BigDecimal countedQuantity,

		@Schema(description = "Optional line note", requiredMode = Schema.RequiredMode.NOT_REQUIRED) String notes) {
}
