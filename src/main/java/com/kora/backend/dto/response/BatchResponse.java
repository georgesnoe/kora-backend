package com.kora.backend.dto.response;

import com.kora.backend.entity.Batch;
import com.kora.backend.entity.BatchStatus;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

@Schema(name = "BatchResponse", description = "A lot/batch of a product variant.")
public record BatchResponse(
		@Schema(description = "Batch identifier", requiredMode = Schema.RequiredMode.REQUIRED) String id,

		@Schema(description = "Identifier of the product variant", requiredMode = Schema.RequiredMode.REQUIRED) String variantId,

		@Schema(description = "Batch number", example = "LOT-2026-001", requiredMode = Schema.RequiredMode.REQUIRED) String number,

		@Schema(description = "Manufacturing date", example = "2026-01-15", requiredMode = Schema.RequiredMode.NOT_REQUIRED) LocalDate manufacturingDate,

		@Schema(description = "Expiry date", example = "2027-01-15", requiredMode = Schema.RequiredMode.NOT_REQUIRED) LocalDate expiryDate,

		@Schema(description = "Batch quantity", example = "100.000", requiredMode = Schema.RequiredMode.REQUIRED) BigDecimal quantity,

		@Schema(description = "Quality status", example = "AVAILABLE", requiredMode = Schema.RequiredMode.REQUIRED) BatchStatus status,

		@Schema(description = "Creation timestamp in UTC", requiredMode = Schema.RequiredMode.REQUIRED) Instant createdAt,

		@Schema(description = "Last update timestamp in UTC", requiredMode = Schema.RequiredMode.REQUIRED) Instant updatedAt) {

	public static BatchResponse from(Batch batch) {
		return new BatchResponse(
				batch.getId(),
				batch.getVariant().getId(),
				batch.getNumber(),
				batch.getManufacturingDate(),
				batch.getExpiryDate(),
				batch.getQuantity(),
				batch.getStatus(),
				batch.getCreatedAt(),
				batch.getUpdatedAt());
	}

}
