package com.kora.backend.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;

import java.time.Instant;
import java.util.List;

@Schema(name = "UpdateTransferRequest", description = "Payload for updating a draft transfer. Providing lines replaces all existing lines.")
public record UpdateTransferRequest(
		@Schema(description = "New request date", requiredMode = Schema.RequiredMode.NOT_REQUIRED) Instant requestedAt,

		@Schema(description = "New transfer note", requiredMode = Schema.RequiredMode.NOT_REQUIRED) String notes,

		@Schema(description = "Replacement list of lines", requiredMode = Schema.RequiredMode.NOT_REQUIRED) @NotEmpty(message = "At least one line is required") List<@Valid CreateTransferLineRequest> lines) {
}
