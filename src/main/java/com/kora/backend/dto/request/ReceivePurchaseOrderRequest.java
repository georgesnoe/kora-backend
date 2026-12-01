package com.kora.backend.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.util.List;

@Schema(name = "ReceivePurchaseOrderRequest", description = "Payload for receiving quantities against purchase order lines.")
public record ReceivePurchaseOrderRequest(
		@Schema(description = "Lines being received; at least one is required", requiredMode = Schema.RequiredMode.REQUIRED) @NotEmpty(message = "At least one line is required") List<@Valid ReceivedLineRequest> lines) {

	@Schema(name = "ReceivedPurchaseOrderLine", description = "Quantity received for one purchase order line.")
	public record ReceivedLineRequest(
			@Schema(description = "Identifier of the purchase order line", requiredMode = Schema.RequiredMode.REQUIRED) @NotBlank(message = "Line is required") String lineId,

			@Schema(description = "Quantity received in this operation", example = "10", requiredMode = Schema.RequiredMode.REQUIRED) @NotNull(message = "Quantity is required") @DecimalMin(value = "0.001", message = "Quantity must be greater than zero") @Digits(integer = 11, fraction = 3, message = "Quantity must have at most 11 integer and 3 decimal digits") BigDecimal quantity) {
	}
}
