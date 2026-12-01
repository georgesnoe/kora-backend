package com.kora.backend.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;

@Schema(name = "CreateBatchRequest", description = "Payload for registering a lot/batch of a product variant.")
public record CreateBatchRequest(
		@Schema(description = "Batch number", example = "LOT-2026-001", requiredMode = Schema.RequiredMode.REQUIRED) @NotBlank(message = "Number is required") @Size(max = 255, message = "Number must be at most 255 characters") String number,

		@Schema(description = "Manufacturing date", example = "2026-01-15", requiredMode = Schema.RequiredMode.NOT_REQUIRED) LocalDate manufacturingDate,

		@Schema(description = "Expiry date used for FEFO picking", example = "2027-01-15", requiredMode = Schema.RequiredMode.NOT_REQUIRED) LocalDate expiryDate,

		@Schema(description = "Initial quantity received in the batch", example = "100", requiredMode = Schema.RequiredMode.NOT_REQUIRED) @DecimalMin(value = "0.000", message = "Quantity must not be negative") @Digits(integer = 11, fraction = 3, message = "Quantity must have at most 11 integer and 3 decimal digits") BigDecimal quantity) {
}
