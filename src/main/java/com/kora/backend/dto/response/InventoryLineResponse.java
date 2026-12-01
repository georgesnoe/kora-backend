package com.kora.backend.dto.response;

import com.kora.backend.entity.InventoryLine;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.Instant;

@Schema(name = "InventoryLineResponse", description = "One counted line of a stocktaking session.")
public record InventoryLineResponse(
		@Schema(description = "Line identifier", requiredMode = Schema.RequiredMode.REQUIRED) String id,

		@Schema(description = "Identifier of the stocktaking session", requiredMode = Schema.RequiredMode.REQUIRED) String inventoryId,

		@Schema(description = "Identifier of the product variant", requiredMode = Schema.RequiredMode.REQUIRED) String variantId,

		@Schema(description = "Variant label", requiredMode = Schema.RequiredMode.REQUIRED) String variantName,

		@Schema(description = "Variant SKU", requiredMode = Schema.RequiredMode.REQUIRED) String sku,

		@Schema(description = "Theoretical quantity captured when the line was created", example = "120.000", requiredMode = Schema.RequiredMode.REQUIRED) BigDecimal expectedQuantity,

		@Schema(description = "Physically counted quantity", example = "118.000", requiredMode = Schema.RequiredMode.REQUIRED) BigDecimal countedQuantity,

		@Schema(description = "Difference (counted minus expected)", example = "-2.000", requiredMode = Schema.RequiredMode.REQUIRED) BigDecimal varianceQuantity,

		@Schema(description = "Optional line note", requiredMode = Schema.RequiredMode.NOT_REQUIRED) String notes,

		@Schema(description = "Creation timestamp in UTC", requiredMode = Schema.RequiredMode.REQUIRED) Instant createdAt,

		@Schema(description = "Last update timestamp in UTC", requiredMode = Schema.RequiredMode.REQUIRED) Instant updatedAt) {

	public static InventoryLineResponse from(InventoryLine line) {
		return new InventoryLineResponse(
				line.getId(),
				line.getInventory().getId(),
				line.getVariant().getId(),
				line.getVariant().getName(),
				line.getVariant().getSku(),
				line.getExpectedQuantity(),
				line.getCountedQuantity(),
				line.getVarianceQuantity(),
				line.getNotes(),
				line.getCreatedAt(),
				line.getUpdatedAt());
	}

}
