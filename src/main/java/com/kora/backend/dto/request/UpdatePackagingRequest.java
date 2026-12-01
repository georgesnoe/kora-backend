package com.kora.backend.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

@Schema(name = "UpdatePackagingRequest", description = "Payload for updating a packaging. Omitted fields keep their current value.")
public record UpdatePackagingRequest(
		@Schema(description = "New packaging label", example = "Box of 12", requiredMode = Schema.RequiredMode.NOT_REQUIRED) @Size(max = 255, message = "Label must be at most 255 characters") String label,

		@Schema(description = "New conversion factor", example = "12.000000", requiredMode = Schema.RequiredMode.NOT_REQUIRED) @DecimalMin(value = "0.000001", message = "Conversion factor must be greater than zero") @Digits(integer = 6, fraction = 6, message = "Conversion factor must have at most 6 integer and 6 decimal digits") BigDecimal conversionFactor,

		@Schema(description = "New barcode; send a blank value to clear it", requiredMode = Schema.RequiredMode.NOT_REQUIRED) @Size(max = 255, message = "Barcode must be at most 255 characters") String barcode,

		@Schema(description = "Whether this packaging becomes the default", requiredMode = Schema.RequiredMode.NOT_REQUIRED) Boolean isDefault) {
}
