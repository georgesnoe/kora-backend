package com.kora.backend.dto.response;

import com.kora.backend.entity.InventoryCount;
import com.kora.backend.entity.InventoryLine;
import com.kora.backend.entity.InventoryStatus;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;

@Schema(name = "InventoryResponse", description = "A stocktaking session for a store.")
public record InventoryResponse(
		@Schema(description = "Stocktaking identifier", requiredMode = Schema.RequiredMode.REQUIRED) String id,

		@Schema(description = "Identifier of the store", requiredMode = Schema.RequiredMode.REQUIRED) String storeId,

		@Schema(description = "Stocktaking reference", example = "INV-2026-001", requiredMode = Schema.RequiredMode.REQUIRED) String reference,

		@Schema(description = "Stocktaking status", example = "DRAFT", requiredMode = Schema.RequiredMode.REQUIRED) InventoryStatus status,

		@Schema(description = "Count date and time", requiredMode = Schema.RequiredMode.REQUIRED) Instant countedAt,

		@Schema(description = "Completion date and time", requiredMode = Schema.RequiredMode.NOT_REQUIRED) Instant completedAt,

		@Schema(description = "Optional stocktaking note", requiredMode = Schema.RequiredMode.NOT_REQUIRED) String notes,

		@ArraySchema(schema = @Schema(implementation = InventoryLineResponse.class)) List<InventoryLineResponse> lines,

		@Schema(description = "Creation timestamp in UTC", requiredMode = Schema.RequiredMode.REQUIRED) Instant createdAt,

		@Schema(description = "Last update timestamp in UTC", requiredMode = Schema.RequiredMode.REQUIRED) Instant updatedAt) {

	public static InventoryResponse from(InventoryCount inventory) {
		List<InventoryLineResponse> lines = inventory.getLines().stream()
				.sorted(Comparator.comparing(InventoryLine::getCreatedAt)
						.thenComparing(InventoryLine::getId))
				.map(InventoryLineResponse::from)
				.toList();

		return new InventoryResponse(
				inventory.getId(),
				inventory.getStore().getId(),
				inventory.getReference(),
				inventory.getStatus(),
				inventory.getCountedAt(),
				inventory.getCompletedAt(),
				inventory.getNotes(),
				lines,
				inventory.getCreatedAt(),
				inventory.getUpdatedAt());
	}

}
