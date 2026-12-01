package com.kora.backend.dto.request;

import com.kora.backend.entity.TrackingMode;
import com.kora.backend.entity.Unit;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;

@Schema(name = "UpdateVariantRequest", description = "Payload for updating a product variant. Omitted fields keep their current value; at least one field must be provided.")
public record UpdateVariantRequest(
		@Schema(description = "New variant label. Omit to keep the current label.", example = "500g", maxLength = 255, requiredMode = Schema.RequiredMode.NOT_REQUIRED) @Size(max = 255, message = "Name must be at most 255 characters") String name,

		@Schema(description = "New measurement unit. Omit to keep the current unit.", example = "GRAM", requiredMode = Schema.RequiredMode.NOT_REQUIRED) Unit unit,

		@Schema(description = "New globally unique SKU. Omit to keep the current SKU.", example = "OLV-GREEN-500G", maxLength = 255, requiredMode = Schema.RequiredMode.NOT_REQUIRED) @Size(max = 255, message = "SKU must be at most 255 characters") String sku,

		@Schema(description = "New stock tracking mode. Omit to keep the current mode.", example = "SERIAL", requiredMode = Schema.RequiredMode.NOT_REQUIRED) TrackingMode trackingMode) {
}
