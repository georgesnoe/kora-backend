package com.kora.backend.dto.response;

import com.kora.backend.entity.Category;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;

@Schema(name = "CategoryResponse", description = "Product category lookup value.")
public record CategoryResponse(
		@Schema(description = "Category identifier", example = "a0f0d0f4-67c1-4a10-8c01-5bc6c4e04a75", requiredMode = Schema.RequiredMode.REQUIRED) String id,

		@Schema(description = "Category name", example = "Food", requiredMode = Schema.RequiredMode.REQUIRED) String name,

		@Schema(description = "Creation timestamp in UTC", example = "2026-11-28T09:12:45.129Z", requiredMode = Schema.RequiredMode.REQUIRED) Instant createdAt,

		@Schema(description = "Last update timestamp in UTC", example = "2026-11-28T09:12:45.129Z", requiredMode = Schema.RequiredMode.REQUIRED) Instant updatedAt) {

	public static CategoryResponse from(Category category) {
		return new CategoryResponse(
				category.getId(),
				category.getName(),
				category.getCreatedAt(),
				category.getUpdatedAt());
	}

}
