package com.kora.backend.dto.request;

import com.kora.backend.entity.MovementType;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.Instant;

@Schema(name = "CreateStockMovementRequest", description = "Payload for recording an inbound or outbound stock movement.")
public record CreateStockMovementRequest(
		@Schema(description = "Movement direction", example = "IN", requiredMode = Schema.RequiredMode.REQUIRED) @NotNull(message = "Type is required") MovementType type,

		@Schema(description = "Moved quantity; must be greater than zero", example = "24", requiredMode = Schema.RequiredMode.REQUIRED) @NotNull(message = "Quantity is required") @DecimalMin(value = "0.001", message = "Quantity must be greater than zero") @Digits(integer = 11, fraction = 3, message = "Quantity must have at most 11 integer and 3 decimal digits") BigDecimal quantity,

		@Schema(description = "Date and time the movement occurred. Defaults to now when omitted.", example = "2026-11-28T10:15:30Z", requiredMode = Schema.RequiredMode.NOT_REQUIRED) Instant occurredAt) {
}
