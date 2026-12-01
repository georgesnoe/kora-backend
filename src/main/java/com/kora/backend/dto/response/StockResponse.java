package com.kora.backend.dto.response;

import com.kora.backend.entity.Stock;
import com.kora.backend.entity.Unit;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.Instant;

@Schema(name = "StockResponse", description = "Available quantity of one product variant in one store.")
public record StockResponse(
		@Schema(description = "Stock identifier", example = "c7e1a2b3-4d5f-4a6b-8c9d-0e1f2a3b4c5d", requiredMode = Schema.RequiredMode.REQUIRED) String id,

		@Schema(description = "Identifier of the store holding the stock", example = "1b4f2d30-3b3e-4f8b-9a35-0a3f54e5c9f0", requiredMode = Schema.RequiredMode.REQUIRED) String storeId,

		@Schema(description = "Identifier of the product variant", example = "7a3b9c0d-2e1f-4a6b-9c8d-1e2f3a4b5c6d", requiredMode = Schema.RequiredMode.REQUIRED) String variantId,

		@Schema(description = "Variant label", example = "450g", requiredMode = Schema.RequiredMode.REQUIRED) String variantName,

		@Schema(description = "Variant measurement unit", example = "GRAM", requiredMode = Schema.RequiredMode.REQUIRED) Unit unit,

		@Schema(description = "Variant SKU", example = "OLV-GREEN-450G", requiredMode = Schema.RequiredMode.REQUIRED) String sku,

		@Schema(description = "Identifier of the product", example = "d2f9e4a1-7b3c-4d55-9e21-6a8b7c9d0e1f", requiredMode = Schema.RequiredMode.REQUIRED) String productId,

		@Schema(description = "Product name", example = "Green Olive", requiredMode = Schema.RequiredMode.REQUIRED) String productName,

		@Schema(description = "Category identifier", example = "a0f0d0f4-67c1-4a10-8c01-5bc6c4e04a75", requiredMode = Schema.RequiredMode.REQUIRED) String categoryId,

		@Schema(description = "Category name", example = "Food", requiredMode = Schema.RequiredMode.REQUIRED) String categoryName,

		@Schema(description = "Physical quantity on hand in the variant's base stock unit", example = "120.000", requiredMode = Schema.RequiredMode.REQUIRED) BigDecimal available,

		@Schema(description = "Quantity reserved for documents but not yet issued", example = "10.000", requiredMode = Schema.RequiredMode.REQUIRED) BigDecimal reserved,

		@Schema(description = "Weighted average unit cost (CUMP)", example = "1250.0000", requiredMode = Schema.RequiredMode.REQUIRED) BigDecimal averageCost,

		@Schema(description = "Creation timestamp in UTC", example = "2026-11-28T09:12:45.129Z", requiredMode = Schema.RequiredMode.REQUIRED) Instant createdAt,

		@Schema(description = "Last update timestamp in UTC", example = "2026-11-28T09:12:45.129Z", requiredMode = Schema.RequiredMode.REQUIRED) Instant updatedAt) {

	public static StockResponse from(Stock stock) {
		return new StockResponse(
				stock.getId(),
				stock.getStore().getId(),
				stock.getVariant().getId(),
				stock.getVariant().getName(),
				stock.getVariant().getUnit(),
				stock.getVariant().getSku(),
				stock.getVariant().getProduct().getId(),
				stock.getVariant().getProduct().getName(),
				stock.getVariant().getProduct().getCategory().getId(),
				stock.getVariant().getProduct().getCategory().getName(),
				stock.getAvailable(),
				stock.getReserved(),
				stock.getAverageCost(),
				stock.getCreatedAt(),
				stock.getUpdatedAt());
	}

}
