package com.kora.backend.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.List;

@Schema(name = "UpdateSaleRequest", description = "Payload for updating a draft sale. Providing lines replaces all existing lines.")
public record UpdateSaleRequest(
		@Schema(description = "New sale date and time", requiredMode = Schema.RequiredMode.NOT_REQUIRED) Instant soldAt,

		@Schema(description = "New customer name", requiredMode = Schema.RequiredMode.NOT_REQUIRED) @Size(max = 255, message = "Customer name must be at most 255 characters") String customerName,

		@Schema(description = "New sale note", requiredMode = Schema.RequiredMode.NOT_REQUIRED) String notes,

		@Schema(description = "Replacement list of lines", requiredMode = Schema.RequiredMode.NOT_REQUIRED) @NotEmpty(message = "At least one line is required") List<@Valid CreateSaleLineRequest> lines) {
}
