package com.kora.backend.dto.response;

import com.kora.backend.entity.SerialNumber;
import com.kora.backend.entity.SerialNumberStatus;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;

@Schema(name = "SerialNumberResponse", description = "A serialized item of a product variant.")
public record SerialNumberResponse(
		@Schema(description = "Serial number identifier", requiredMode = Schema.RequiredMode.REQUIRED) String id,

		@Schema(description = "Identifier of the product variant", requiredMode = Schema.RequiredMode.REQUIRED) String variantId,

		@Schema(description = "Serial number", example = "SN-000123", requiredMode = Schema.RequiredMode.REQUIRED) String number,

		@Schema(description = "Lifecycle status", example = "IN_STOCK", requiredMode = Schema.RequiredMode.REQUIRED) SerialNumberStatus status,

		@Schema(description = "Optional note", requiredMode = Schema.RequiredMode.NOT_REQUIRED) String note,

		@Schema(description = "Creation timestamp in UTC", requiredMode = Schema.RequiredMode.REQUIRED) Instant createdAt,

		@Schema(description = "Last update timestamp in UTC", requiredMode = Schema.RequiredMode.REQUIRED) Instant updatedAt) {

	public static SerialNumberResponse from(SerialNumber serialNumber) {
		return new SerialNumberResponse(
				serialNumber.getId(),
				serialNumber.getVariant().getId(),
				serialNumber.getNumber(),
				serialNumber.getStatus(),
				serialNumber.getNote(),
				serialNumber.getCreatedAt(),
				serialNumber.getUpdatedAt());
	}

}
