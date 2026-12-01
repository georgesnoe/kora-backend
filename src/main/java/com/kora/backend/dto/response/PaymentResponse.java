package com.kora.backend.dto.response;

import com.kora.backend.entity.Payment;
import com.kora.backend.entity.PaymentMethod;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.Instant;

@Schema(name = "PaymentResponse", description = "A payment recorded against a sale.")
public record PaymentResponse(
		@Schema(description = "Payment identifier", requiredMode = Schema.RequiredMode.REQUIRED) String id,

		@Schema(description = "Identifier of the sale", requiredMode = Schema.RequiredMode.REQUIRED) String saleId,

		@Schema(description = "Amount paid", example = "1500.00", requiredMode = Schema.RequiredMode.REQUIRED) BigDecimal amount,

		@Schema(description = "Payment method", example = "MOBILE_MONEY", requiredMode = Schema.RequiredMode.REQUIRED) PaymentMethod method,

		@Schema(description = "Payment date and time", example = "2026-11-28T14:35:00Z", requiredMode = Schema.RequiredMode.REQUIRED) Instant paidAt,

		@Schema(description = "Payment reference", requiredMode = Schema.RequiredMode.NOT_REQUIRED) String reference,

		@Schema(description = "Optional payment note", requiredMode = Schema.RequiredMode.NOT_REQUIRED) String notes,

		@Schema(description = "Creation timestamp in UTC", requiredMode = Schema.RequiredMode.REQUIRED) Instant createdAt,

		@Schema(description = "Last update timestamp in UTC", requiredMode = Schema.RequiredMode.REQUIRED) Instant updatedAt) {

	public static PaymentResponse from(Payment payment) {
		return new PaymentResponse(
				payment.getId(),
				payment.getSale().getId(),
				payment.getAmount(),
				payment.getMethod(),
				payment.getPaidAt(),
				payment.getReference(),
				payment.getNotes(),
				payment.getCreatedAt(),
				payment.getUpdatedAt());
	}

}
