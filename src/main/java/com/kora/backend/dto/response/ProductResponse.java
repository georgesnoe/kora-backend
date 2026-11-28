package com.kora.backend.dto.response;

import com.kora.backend.entity.Product;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;

@Schema(name = "ProductResponse", description = "Representation of an enterprise product.")
public record ProductResponse(
		@Schema(description = "Product identifier", example = "d2f9e4a1-7b3c-4d55-9e21-6a8b7c9d0e1f", requiredMode = Schema.RequiredMode.REQUIRED) String id,

		@Schema(description = "Identifier of the enterprise that owns the product", example = "bd8f8f95-5a27-4a6d-9e6b-0f6c3f2b49a1", requiredMode = Schema.RequiredMode.REQUIRED) String enterpriseId,

		@Schema(description = "Product name", example = "Green Olive", requiredMode = Schema.RequiredMode.REQUIRED) String name,

		@Schema(description = "Category identifier", example = "a0f0d0f4-67c1-4a10-8c01-5bc6c4e04a75", requiredMode = Schema.RequiredMode.REQUIRED) String categoryId,

		@Schema(description = "Category name", example = "Food", requiredMode = Schema.RequiredMode.REQUIRED) String categoryName,

		@Schema(description = "Creation timestamp in UTC", example = "2026-11-28T09:12:45.129Z", requiredMode = Schema.RequiredMode.REQUIRED) Instant createdAt,

		@Schema(description = "Last update timestamp in UTC", example = "2026-11-28T09:12:45.129Z", requiredMode = Schema.RequiredMode.REQUIRED) Instant updatedAt) {

	public static ProductResponse from(Product product) {
		return new ProductResponse(
				product.getId(),
				product.getEnterprise().getId(),
				product.getName(),
				product.getCategory().getId(),
				product.getCategory().getName(),
				product.getCreatedAt(),
				product.getUpdatedAt());
	}

}
