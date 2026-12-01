package com.kora.backend.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.List;

@Schema(name = "CreateTransferRequest", description = "Payload for creating a stock transfer between two stores.")
public record CreateTransferRequest(
		@Schema(description = "Unique transfer reference", example = "TRF-2026-001", requiredMode = Schema.RequiredMode.REQUIRED) @NotBlank(message = "Reference is required") @Size(max = 255, message = "Reference must be at most 255 characters") String reference,

		@Schema(description = "Identifier of the source store", example = "1b4f2d30-3b3e-4f8b-9a35-0a3f54e5c9f0", requiredMode = Schema.RequiredMode.REQUIRED) @NotBlank(message = "Source store is required") String sourceStoreId,

		@Schema(description = "Identifier of the destination store", example = "2c5f3e41-4d6g-5h9i-0b46-1e2f3a4b5c6d", requiredMode = Schema.RequiredMode.REQUIRED) @NotBlank(message = "Destination store is required") String destinationStoreId,

		@Schema(description = "Request date; defaults to now when omitted", example = "2026-11-28T09:00:00Z", requiredMode = Schema.RequiredMode.NOT_REQUIRED) Instant requestedAt,

		@Schema(description = "Optional transfer note", requiredMode = Schema.RequiredMode.NOT_REQUIRED) String notes,

		@Schema(description = "Transferred lines; at least one is required", requiredMode = Schema.RequiredMode.REQUIRED) @NotEmpty(message = "At least one line is required") List<@Valid CreateTransferLineRequest> lines) {
}
