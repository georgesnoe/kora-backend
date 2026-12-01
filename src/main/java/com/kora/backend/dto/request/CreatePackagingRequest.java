package com.kora.backend.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

@Schema(name = "CreatePackagingRequest", description = "Payload for adding a saleable unit to a product variant.")
public record CreatePackagingRequest(
		@Schema(description = "Label of the packaging, e.g. 'Box of 6'", example = "Box of 6", requiredMode = Schema.RequiredMode.REQUIRED) @NotBlank(message = "Label is required") @Size(max = 255, message = "Label must be at most 255 characters") String label,

		@Schema(description = "Conversion factor into the variant's base stock unit", example = "6.000000", requiredMode = Schema.RequiredMode.REQUIRED) @NotNull(message = "Conversion factor is required") @DecimalMin(value = "0.000001", message = "Conversion factor must be greater than zero") @Digits(integer = 6, fraction = 6, message = "Conversion factor must have at most 6 integer and 6 decimal digits") BigDecimal conversionFactor,

		@Schema(description = "Optional barcode of the packaging", example = "0123456789012", requiredMode = Schema.RequiredMode.NOT_REQUIRED) @Size(max = 255, message = "Barcode must be at most 255 characters") String barcode,

		@Schema(description = "Whether this is the default packaging of the variant", example = "false", requiredMode = Schema.RequiredMode.NOT_REQUIRED) Boolean isDefault) {
}
