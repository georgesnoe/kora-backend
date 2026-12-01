package com.kora.backend.dto.request;

import com.kora.backend.entity.PaymentMethod;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.Instant;

@Schema(name = "CreatePaymentRequest", description = "Payload for recording a payment against a sale.")
public record CreatePaymentRequest(
		@Schema(description = "Amount paid", example = "1500.00", requiredMode = Schema.RequiredMode.REQUIRED) @NotNull(message = "Amount is required") @DecimalMin(value = "0.01", message = "Amount must be greater than zero") @Digits(integer = 12, fraction = 2, message = "Amount must have at most 12 integer and 2 decimal digits") BigDecimal amount,

		@Schema(description = "Payment method", example = "MOBILE_MONEY", requiredMode = Schema.RequiredMode.REQUIRED) @NotNull(message = "Method is required") PaymentMethod method,

		@Schema(description = "Payment date and time; defaults to now when omitted", example = "2026-11-28T14:35:00Z", requiredMode = Schema.RequiredMode.NOT_REQUIRED) Instant paidAt,

		@Schema(description = "Payment reference, e.g. a transaction identifier", requiredMode = Schema.RequiredMode.NOT_REQUIRED) @Size(max = 255, message = "Reference must be at most 255 characters") String reference,

		@Schema(description = "Optional payment note", requiredMode = Schema.RequiredMode.NOT_REQUIRED) @Size(max = 1000, message = "Note must be at most 1000 characters") String notes) {
}
