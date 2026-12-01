package com.kora.backend.dto.response;

import com.kora.backend.entity.ProductVariant;
import com.kora.backend.entity.TrackingMode;
import com.kora.backend.entity.Unit;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;

@Schema(name = "VariantResponse", description = "Representation of a product variant with its unit and unique SKU.")
public record VariantResponse(
		@Schema(description = "Variant identifier", example = "7a3b9c0d-2e1f-4a6b-9c8d-1e2f3a4b5c6d", requiredMode = Schema.RequiredMode.REQUIRED) String id,

		@Schema(description = "Identifier of the parent product", example = "d2f9e4a1-7b3c-4d55-9e21-6a8b7c9d0e1f", requiredMode = Schema.RequiredMode.REQUIRED) String productId,

		@Schema(description = "Variant label", example = "450g", requiredMode = Schema.RequiredMode.REQUIRED) String name,

		@Schema(description = "Measurement unit", example = "GRAM", requiredMode = Schema.RequiredMode.REQUIRED) Unit unit,

		@Schema(description = "Globally unique stock keeping unit", example = "OLV-GREEN-450G", requiredMode = Schema.RequiredMode.REQUIRED) String sku,

		@Schema(description = "Stock tracking mode", example = "BATCH", requiredMode = Schema.RequiredMode.REQUIRED) TrackingMode trackingMode,

		@Schema(description = "Creation timestamp in UTC", example = "2026-11-28T09:12:45.129Z", requiredMode = Schema.RequiredMode.REQUIRED) Instant createdAt,

		@Schema(description = "Last update timestamp in UTC", example = "2026-11-28T09:12:45.129Z", requiredMode = Schema.RequiredMode.REQUIRED) Instant updatedAt) {

	public static VariantResponse from(ProductVariant variant) {
		return new VariantResponse(
				variant.getId(),
				variant.getProduct().getId(),
				variant.getName(),
				variant.getUnit(),
				variant.getSku(),
				variant.getTrackingMode(),
				variant.getCreatedAt(),
				variant.getUpdatedAt());
	}

}
