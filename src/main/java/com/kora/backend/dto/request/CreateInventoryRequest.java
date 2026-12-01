package com.kora.backend.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.List;

@Schema(name = "CreateInventoryRequest", description = "Payload for opening a stocktaking session in a store.")
public record CreateInventoryRequest(
		@Schema(description = "Unique stocktaking reference", example = "INV-2026-001", requiredMode = Schema.RequiredMode.REQUIRED) @NotBlank(message = "Reference is required") @Size(max = 255, message = "Reference must be at most 255 characters") String reference,

		@Schema(description = "Count date; defaults to now when omitted", example = "2026-11-28T08:00:00Z", requiredMode = Schema.RequiredMode.NOT_REQUIRED) Instant countedAt,

		@Schema(description = "Optional stocktaking note", requiredMode = Schema.RequiredMode.NOT_REQUIRED) String notes,

		@Schema(description = "Counted lines; at least one is required", requiredMode = Schema.RequiredMode.REQUIRED) @NotEmpty(message = "At least one line is required") List<@Valid CreateInventoryLineRequest> lines) {
}
