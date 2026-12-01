package com.kora.backend.dto.response;

import com.kora.backend.entity.Packaging;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.Instant;

@Schema(name = "PackagingResponse", description = "A saleable/purchasable unit of a product variant.")
public record PackagingResponse(
		@Schema(description = "Packaging identifier", example = "0b4c1f2e-3d5a-4b6c-8e9f-0a1b2c3d4e5f", requiredMode = Schema.RequiredMode.REQUIRED) String id,

		@Schema(description = "Identifier of the product variant", requiredMode = Schema.RequiredMode.REQUIRED) String variantId,

		@Schema(description = "Packaging label", example = "Box of 6", requiredMode = Schema.RequiredMode.REQUIRED) String label,

		@Schema(description = "Conversion factor into the base stock unit", example = "6.000000", requiredMode = Schema.RequiredMode.REQUIRED) BigDecimal conversionFactor,

		@Schema(description = "Optional barcode", example = "0123456789012", requiredMode = Schema.RequiredMode.NOT_REQUIRED) String barcode,

		@Schema(description = "Whether this is the default packaging", example = "false", requiredMode = Schema.RequiredMode.REQUIRED) boolean isDefault,

		@Schema(description = "Creation timestamp in UTC", requiredMode = Schema.RequiredMode.REQUIRED) Instant createdAt,

		@Schema(description = "Last update timestamp in UTC", requiredMode = Schema.RequiredMode.REQUIRED) Instant updatedAt) {

	public static PackagingResponse from(Packaging packaging) {
		return new PackagingResponse(
				packaging.getId(),
				packaging.getVariant().getId(),
				packaging.getLabel(),
				packaging.getConversionFactor(),
				packaging.getBarcode(),
				packaging.isDefault(),
				packaging.getCreatedAt(),
				packaging.getUpdatedAt());
	}

}
