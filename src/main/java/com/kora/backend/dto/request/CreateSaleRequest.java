package com.kora.backend.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.List;

@Schema(name = "CreateSaleRequest", description = "Payload for creating a sale in a store with its lines.")
public record CreateSaleRequest(
		@Schema(description = "Unique sale reference", example = "SALE-2026-001", requiredMode = Schema.RequiredMode.REQUIRED) @NotBlank(message = "Reference is required") @Size(max = 255, message = "Reference must be at most 255 characters") String reference,

		@Schema(description = "Sale date and time; defaults to now when omitted", example = "2026-11-28T14:30:00Z", requiredMode = Schema.RequiredMode.NOT_REQUIRED) Instant soldAt,

		@Schema(description = "Optional customer name", example = "Ada Lovelace", requiredMode = Schema.RequiredMode.NOT_REQUIRED) @Size(max = 255, message = "Customer name must be at most 255 characters") String customerName,

		@Schema(description = "Optional sale note", requiredMode = Schema.RequiredMode.NOT_REQUIRED) String notes,

		@Schema(description = "Sold lines; at least one is required", requiredMode = Schema.RequiredMode.REQUIRED) @NotEmpty(message = "At least one line is required") List<@Valid CreateSaleLineRequest> lines) {
}
