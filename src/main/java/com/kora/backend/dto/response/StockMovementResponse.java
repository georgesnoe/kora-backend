package com.kora.backend.dto.response;

import com.kora.backend.entity.MovementType;
import com.kora.backend.entity.StockMovement;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.Instant;

@Schema(name = "StockMovementResponse", description = "Immutable record of an inbound or outbound stock change.")
public record StockMovementResponse(
		@Schema(description = "Movement identifier", example = "f1e2d3c4-b5a6-4789-8abc-def012345678", requiredMode = Schema.RequiredMode.REQUIRED) String id,

		@Schema(description = "Identifier of the stock level that was changed", example = "c7e1a2b3-4d5f-4a6b-8c9d-0e1f2a3b4c5d", requiredMode = Schema.RequiredMode.REQUIRED) String stockId,

		@Schema(description = "Movement direction", example = "IN", requiredMode = Schema.RequiredMode.REQUIRED) MovementType type,

		@Schema(description = "Moved quantity", example = "24.000", requiredMode = Schema.RequiredMode.REQUIRED) BigDecimal quantity,

		@Schema(description = "Date and time the movement occurred", example = "2026-11-28T10:15:30Z", requiredMode = Schema.RequiredMode.REQUIRED) Instant occurredAt,

		@Schema(description = "Creation timestamp in UTC", example = "2026-11-28T10:15:30.129Z", requiredMode = Schema.RequiredMode.REQUIRED) Instant createdAt,

		@Schema(description = "Last update timestamp in UTC", example = "2026-11-28T10:15:30.129Z", requiredMode = Schema.RequiredMode.REQUIRED) Instant updatedAt) {

	public static StockMovementResponse from(StockMovement movement) {
		return new StockMovementResponse(
				movement.getId(),
				movement.getStock().getId(),
				movement.getType(),
				movement.getQuantity(),
				movement.getOccurredAt(),
				movement.getCreatedAt(),
				movement.getUpdatedAt());
	}

}
