package com.kora.backend.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;

import java.time.Instant;
import java.util.List;

@Schema(name = "UpdatePurchaseOrderRequest", description = "Payload for updating a draft purchase order. Providing lines replaces all existing lines.")
public record UpdatePurchaseOrderRequest(
		@Schema(description = "New expected delivery date", requiredMode = Schema.RequiredMode.NOT_REQUIRED) Instant expectedDate,

		@Schema(description = "New order note", requiredMode = Schema.RequiredMode.NOT_REQUIRED) String notes,

		@Schema(description = "Replacement list of ordered lines", requiredMode = Schema.RequiredMode.NOT_REQUIRED) @NotEmpty(message = "At least one line is required") List<@Valid CreatePurchaseOrderLineRequest> lines) {
}
