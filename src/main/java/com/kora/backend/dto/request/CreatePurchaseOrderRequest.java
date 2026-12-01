package com.kora.backend.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.List;

@Schema(name = "CreatePurchaseOrderRequest", description = "Payload for creating a purchase order with its ordered lines.")
public record CreatePurchaseOrderRequest(
		@Schema(description = "Unique order reference", example = "PO-2026-001", requiredMode = Schema.RequiredMode.REQUIRED) @NotBlank(message = "Reference is required") @Size(max = 255, message = "Reference must be at most 255 characters") String reference,

		@Schema(description = "Identifier of the supplier", example = "fd30dfe1-2d5a-4f2e-8c10-6f7be4a9f4e1", requiredMode = Schema.RequiredMode.REQUIRED) @NotBlank(message = "Supplier is required") String supplierId,

		@Schema(description = "Identifier of the store receiving the goods", example = "1b4f2d30-3b3e-4f8b-9a35-0a3f54e5c9f0", requiredMode = Schema.RequiredMode.REQUIRED) @NotBlank(message = "Store is required") String storeId,

		@Schema(description = "Order date; defaults to now when omitted", example = "2026-11-28T09:00:00Z", requiredMode = Schema.RequiredMode.NOT_REQUIRED) Instant orderDate,

		@Schema(description = "Expected delivery date", example = "2026-12-05T09:00:00Z", requiredMode = Schema.RequiredMode.NOT_REQUIRED) Instant expectedDate,

		@Schema(description = "Optional order note", requiredMode = Schema.RequiredMode.NOT_REQUIRED) String notes,

		@Schema(description = "Ordered lines; at least one is required", requiredMode = Schema.RequiredMode.REQUIRED) @NotEmpty(message = "At least one line is required") List<@Valid CreatePurchaseOrderLineRequest> lines) {
}
