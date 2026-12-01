package com.kora.backend.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

@Schema(name = "CreatePurchaseOrderLineRequest", description = "One ordered line of a purchase order.")
public record CreatePurchaseOrderLineRequest(
		@Schema(description = "Identifier of the product variant to purchase", example = "7a3b9c0d-2e1f-4a6b-9c8d-1e2f3a4b5c6d", requiredMode = Schema.RequiredMode.REQUIRED) @NotBlank(message = "Variant is required") String variantId,

		@Schema(description = "Ordered quantity", example = "24", requiredMode = Schema.RequiredMode.REQUIRED) @NotNull(message = "Quantity is required") @DecimalMin(value = "0.001", message = "Quantity must be greater than zero") @Digits(integer = 11, fraction = 3, message = "Quantity must have at most 11 integer and 3 decimal digits") BigDecimal quantity,

		@Schema(description = "Unit purchase cost", example = "950.0000", requiredMode = Schema.RequiredMode.REQUIRED) @NotNull(message = "Unit cost is required") @DecimalMin(value = "0", message = "Unit cost must not be negative") @Digits(integer = 10, fraction = 4, message = "Unit cost must have at most 10 integer and 4 decimal digits") BigDecimal unitCost,

		@Schema(description = "Optional line note", requiredMode = Schema.RequiredMode.NOT_REQUIRED) @Size(max = 1000, message = "Note must be at most 1000 characters") String notes) {
}
