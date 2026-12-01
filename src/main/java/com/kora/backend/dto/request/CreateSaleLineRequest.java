package com.kora.backend.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

@Schema(name = "CreateSaleLineRequest", description = "One line of a sale.")
public record CreateSaleLineRequest(
		@Schema(description = "Identifier of the product variant sold", example = "7a3b9c0d-2e1f-4a6b-9c8d-1e2f3a4b5c6d", requiredMode = Schema.RequiredMode.REQUIRED) @NotBlank(message = "Variant is required") String variantId,

		@Schema(description = "Sold quantity", example = "2", requiredMode = Schema.RequiredMode.REQUIRED) @NotNull(message = "Quantity is required") @DecimalMin(value = "0.001", message = "Quantity must be greater than zero") @Digits(integer = 11, fraction = 3, message = "Quantity must have at most 11 integer and 3 decimal digits") BigDecimal quantity,

		@Schema(description = "Unit selling price", example = "1500.00", requiredMode = Schema.RequiredMode.REQUIRED) @NotNull(message = "Unit price is required") @DecimalMin(value = "0", message = "Unit price must not be negative") @Digits(integer = 12, fraction = 2, message = "Unit price must have at most 12 integer and 2 decimal digits") BigDecimal unitPrice,

		@Schema(description = "Discount applied to the line", example = "0.00", requiredMode = Schema.RequiredMode.NOT_REQUIRED) @DecimalMin(value = "0", message = "Discount must not be negative") @Digits(integer = 12, fraction = 2, message = "Discount must have at most 12 integer and 2 decimal digits") BigDecimal discount) {
}
