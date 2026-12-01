package com.kora.backend.dto.response;

import com.kora.backend.entity.TransferLine;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.Instant;

@Schema(name = "TransferLineResponse", description = "One line of a stock transfer.")
public record TransferLineResponse(
		@Schema(description = "Line identifier", requiredMode = Schema.RequiredMode.REQUIRED) String id,

		@Schema(description = "Identifier of the transfer", requiredMode = Schema.RequiredMode.REQUIRED) String transferId,

		@Schema(description = "Identifier of the product variant", requiredMode = Schema.RequiredMode.REQUIRED) String variantId,

		@Schema(description = "Variant label", requiredMode = Schema.RequiredMode.REQUIRED) String variantName,

		@Schema(description = "Variant SKU", requiredMode = Schema.RequiredMode.REQUIRED) String sku,

		@Schema(description = "Quantity transferred", example = "12.000", requiredMode = Schema.RequiredMode.REQUIRED) BigDecimal quantity,

		@Schema(description = "Quantity received at destination", example = "12.000", requiredMode = Schema.RequiredMode.REQUIRED) BigDecimal receivedQuantity,

		@Schema(description = "Creation timestamp in UTC", requiredMode = Schema.RequiredMode.REQUIRED) Instant createdAt,

		@Schema(description = "Last update timestamp in UTC", requiredMode = Schema.RequiredMode.REQUIRED) Instant updatedAt) {

	public static TransferLineResponse from(TransferLine line) {
		return new TransferLineResponse(
				line.getId(),
				line.getTransfer().getId(),
				line.getVariant().getId(),
				line.getVariant().getName(),
				line.getVariant().getSku(),
				line.getQuantity(),
				line.getReceivedQuantity(),
				line.getCreatedAt(),
				line.getUpdatedAt());
	}

}
