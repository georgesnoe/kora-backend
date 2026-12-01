package com.kora.backend.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;

import java.time.Instant;
import java.util.List;

@Schema(name = "UpdateInventoryRequest", description = "Payload for updating a draft stocktaking session.")
public record UpdateInventoryRequest(
		@Schema(description = "New count date", requiredMode = Schema.RequiredMode.NOT_REQUIRED) Instant countedAt,

		@Schema(description = "New stocktaking note", requiredMode = Schema.RequiredMode.NOT_REQUIRED) String notes,

		@Schema(description = "Replacement list of counted lines", requiredMode = Schema.RequiredMode.NOT_REQUIRED) @NotEmpty(message = "At least one line is required") List<@Valid CreateInventoryLineRequest> lines) {
}
