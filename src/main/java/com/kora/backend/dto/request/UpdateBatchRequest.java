package com.kora.backend.dto.request;

import com.kora.backend.entity.BatchStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;

@Schema(name = "UpdateBatchRequest", description = "Payload for updating a batch. Omitted fields keep their current value.")
public record UpdateBatchRequest(
		@Schema(description = "New batch number", example = "LOT-2026-002", requiredMode = Schema.RequiredMode.NOT_REQUIRED) @Size(max = 255, message = "Number must be at most 255 characters") String number,

		@Schema(description = "New manufacturing date", requiredMode = Schema.RequiredMode.NOT_REQUIRED) LocalDate manufacturingDate,

		@Schema(description = "New expiry date", requiredMode = Schema.RequiredMode.NOT_REQUIRED) LocalDate expiryDate,

		@Schema(description = "New batch quantity", requiredMode = Schema.RequiredMode.NOT_REQUIRED) @DecimalMin(value = "0.000", message = "Quantity must not be negative") @Digits(integer = 11, fraction = 3, message = "Quantity must have at most 11 integer and 3 decimal digits") BigDecimal quantity,

		@Schema(description = "New quality status", requiredMode = Schema.RequiredMode.NOT_REQUIRED) BatchStatus status) {
}
