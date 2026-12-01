package com.kora.backend.dto.request;

import com.kora.backend.entity.TrackingMode;
import com.kora.backend.entity.Unit;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

@Schema(name = "CreateVariantRequest", description = "Payload for creating a product variant.")
public record CreateVariantRequest(
		@Schema(description = "Variant label, for example the size printed on the packaging", example = "450g", maxLength = 255, requiredMode = Schema.RequiredMode.REQUIRED) @NotBlank(message = "Name is required") @Size(max = 255, message = "Name must be at most 255 characters") String name,

		@Schema(description = "Measurement unit of the variant", example = "GRAM", requiredMode = Schema.RequiredMode.REQUIRED) @NotNull(message = "Unit is required") Unit unit,

		@Schema(description = "Globally unique stock keeping unit", example = "OLV-GREEN-450G", maxLength = 255, requiredMode = Schema.RequiredMode.REQUIRED) @NotBlank(message = "SKU is required") @Size(max = 255, message = "SKU must be at most 255 characters") String sku,

		@Schema(description = "Stock tracking mode; defaults to NONE when omitted", example = "BATCH", requiredMode = Schema.RequiredMode.NOT_REQUIRED) TrackingMode trackingMode) {
}
