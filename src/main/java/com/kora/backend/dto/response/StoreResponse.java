package com.kora.backend.dto.response;

import com.kora.backend.entity.Store;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;

@Schema(name = "StoreResponse", description = "Representation of a store inside an enterprise.")
public record StoreResponse(
		@Schema(description = "Store identifier", example = "1b4f2d30-3b3e-4f8b-9a35-0a3f54e5c9f0", requiredMode = Schema.RequiredMode.REQUIRED) String id,

		@Schema(description = "Identifier of the enterprise that owns the store", example = "bd8f8f95-5a27-4a6d-9e6b-0f6c3f2b49a1", requiredMode = Schema.RequiredMode.REQUIRED) String enterpriseId,

		@Schema(description = "Optional store name", example = "Downtown", requiredMode = Schema.RequiredMode.NOT_REQUIRED) String name,

		@Schema(description = "Store location", example = "Lomé, Togo", requiredMode = Schema.RequiredMode.REQUIRED) String location,

		@Schema(description = "Creation timestamp in UTC", example = "2026-11-28T09:12:45.129Z", requiredMode = Schema.RequiredMode.REQUIRED) Instant createdAt,

		@Schema(description = "Last update timestamp in UTC", example = "2026-11-28T09:12:45.129Z", requiredMode = Schema.RequiredMode.REQUIRED) Instant updatedAt) {

	public static StoreResponse from(Store store) {
		return new StoreResponse(
				store.getId(),
				store.getEnterprise().getId(),
				store.getName(),
				store.getLocation(),
				store.getCreatedAt(),
				store.getUpdatedAt());
	}

}
