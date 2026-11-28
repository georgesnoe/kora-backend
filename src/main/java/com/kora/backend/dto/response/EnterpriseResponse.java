package com.kora.backend.dto.response;

import com.kora.backend.entity.Enterprise;
import com.kora.backend.entity.Store;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;

@Schema(name = "EnterpriseResponse", description = "Representation of an enterprise owned by or shared with the caller.")
public record EnterpriseResponse(
		@Schema(description = "Enterprise identifier", example = "bd8f8f95-5a27-4a6d-9e6b-0f6c3f2b49a1", requiredMode = Schema.RequiredMode.REQUIRED) String id,

		@Schema(description = "Enterprise name", example = "Kora Retail", requiredMode = Schema.RequiredMode.REQUIRED) String name,

		@Schema(description = "ISO 4217 currency code", example = "XOF", requiredMode = Schema.RequiredMode.REQUIRED) String currency,

		@Schema(description = "Identifier of the user who owns the enterprise", example = "61d252f5-d9b2-4760-aee5-972e90083712", requiredMode = Schema.RequiredMode.REQUIRED) String ownerId,

		@ArraySchema(schema = @Schema(description = "Store belonging to the enterprise", implementation = StoreResponse.class), arraySchema = @Schema(description = "Stores belonging to the enterprise")) List<StoreResponse> stores,

		@Schema(description = "Creation timestamp in UTC", example = "2026-11-14T09:12:45.129Z", requiredMode = Schema.RequiredMode.REQUIRED) Instant createdAt,

		@Schema(description = "Last update timestamp in UTC", example = "2026-11-14T09:12:45.129Z", requiredMode = Schema.RequiredMode.REQUIRED) Instant updatedAt) {

	public static EnterpriseResponse from(Enterprise enterprise) {
		List<StoreResponse> stores = enterprise.getStores().stream()
				.sorted(Comparator.comparing(Store::getCreatedAt)
						.thenComparing(Store::getId))
				.map(StoreResponse::from)
				.toList();

		return new EnterpriseResponse(
				enterprise.getId(),
				enterprise.getName(),
				enterprise.getCurrency(),
				enterprise.getOwner().getId(),
				stores,
				enterprise.getCreatedAt(),
				enterprise.getUpdatedAt());
	}

}
