package com.kora.backend.dto.response;

import com.kora.backend.entity.PurchaseOrderLine;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.Instant;

@Schema(name = "PurchaseOrderLineResponse", description = "One ordered line of a purchase order.")
public record PurchaseOrderLineResponse(
		@Schema(description = "Line identifier", requiredMode = Schema.RequiredMode.REQUIRED) String id,

		@Schema(description = "Identifier of the purchase order", requiredMode = Schema.RequiredMode.REQUIRED) String purchaseOrderId,

		@Schema(description = "Identifier of the product variant", requiredMode = Schema.RequiredMode.REQUIRED) String variantId,

		@Schema(description = "Variant label", requiredMode = Schema.RequiredMode.REQUIRED) String variantName,

		@Schema(description = "Variant SKU", requiredMode = Schema.RequiredMode.REQUIRED) String sku,

		@Schema(description = "Ordered quantity", example = "24.000", requiredMode = Schema.RequiredMode.REQUIRED) BigDecimal quantity,

		@Schema(description = "Unit purchase cost", example = "950.0000", requiredMode = Schema.RequiredMode.REQUIRED) BigDecimal unitCost,

		@Schema(description = "Quantity received so far", example = "10.000", requiredMode = Schema.RequiredMode.REQUIRED) BigDecimal receivedQuantity,

		@Schema(description = "Line total", example = "22800.00", requiredMode = Schema.RequiredMode.REQUIRED) BigDecimal lineTotal,

		@Schema(description = "Optional line note", requiredMode = Schema.RequiredMode.NOT_REQUIRED) String notes,

		@Schema(description = "Creation timestamp in UTC", requiredMode = Schema.RequiredMode.REQUIRED) Instant createdAt,

		@Schema(description = "Last update timestamp in UTC", requiredMode = Schema.RequiredMode.REQUIRED) Instant updatedAt) {

	public static PurchaseOrderLineResponse from(PurchaseOrderLine line) {
		return new PurchaseOrderLineResponse(
				line.getId(),
				line.getPurchaseOrder().getId(),
				line.getVariant().getId(),
				line.getVariant().getName(),
				line.getVariant().getSku(),
				line.getQuantity(),
				line.getUnitCost(),
				line.getReceivedQuantity(),
				line.lineTotal(),
				line.getNotes(),
				line.getCreatedAt(),
				line.getUpdatedAt());
	}

}
