package com.kora.backend.dto.response;

import com.kora.backend.entity.SaleLine;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.Instant;

@Schema(name = "SaleLineResponse", description = "One line of a sale.")
public record SaleLineResponse(
		@Schema(description = "Line identifier", requiredMode = Schema.RequiredMode.REQUIRED) String id,

		@Schema(description = "Identifier of the sale", requiredMode = Schema.RequiredMode.REQUIRED) String saleId,

		@Schema(description = "Identifier of the product variant", requiredMode = Schema.RequiredMode.REQUIRED) String variantId,

		@Schema(description = "Variant label", requiredMode = Schema.RequiredMode.REQUIRED) String variantName,

		@Schema(description = "Variant SKU", requiredMode = Schema.RequiredMode.REQUIRED) String sku,

		@Schema(description = "Sold quantity", example = "2.000", requiredMode = Schema.RequiredMode.REQUIRED) BigDecimal quantity,

		@Schema(description = "Unit selling price", example = "1500.00", requiredMode = Schema.RequiredMode.REQUIRED) BigDecimal unitPrice,

		@Schema(description = "Line discount", example = "0.00", requiredMode = Schema.RequiredMode.REQUIRED) BigDecimal discount,

		@Schema(description = "Line total", example = "3000.00", requiredMode = Schema.RequiredMode.REQUIRED) BigDecimal lineTotal,

		@Schema(description = "Creation timestamp in UTC", requiredMode = Schema.RequiredMode.REQUIRED) Instant createdAt,

		@Schema(description = "Last update timestamp in UTC", requiredMode = Schema.RequiredMode.REQUIRED) Instant updatedAt) {

	public static SaleLineResponse from(SaleLine line) {
		return new SaleLineResponse(
				line.getId(),
				line.getSale().getId(),
				line.getVariant().getId(),
				line.getVariant().getName(),
				line.getVariant().getSku(),
				line.getQuantity(),
				line.getUnitPrice(),
				line.getDiscount(),
				line.lineTotal(),
				line.getCreatedAt(),
				line.getUpdatedAt());
	}

}
