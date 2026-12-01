package com.kora.backend.dto.response;

import com.kora.backend.entity.Sale;
import com.kora.backend.entity.SaleLine;
import com.kora.backend.entity.SaleStatus;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;

@Schema(name = "SaleResponse", description = "A sale made by a store.")
public record SaleResponse(
		@Schema(description = "Sale identifier", requiredMode = Schema.RequiredMode.REQUIRED) String id,

		@Schema(description = "Identifier of the enterprise", requiredMode = Schema.RequiredMode.REQUIRED) String enterpriseId,

		@Schema(description = "Identifier of the store", requiredMode = Schema.RequiredMode.REQUIRED) String storeId,

		@Schema(description = "Sale reference", example = "SALE-2026-001", requiredMode = Schema.RequiredMode.REQUIRED) String reference,

		@Schema(description = "Sale status", example = "DRAFT", requiredMode = Schema.RequiredMode.REQUIRED) SaleStatus status,

		@Schema(description = "Sale total", example = "3000.00", requiredMode = Schema.RequiredMode.REQUIRED) BigDecimal total,

		@Schema(description = "Amount paid so far", example = "1500.00", requiredMode = Schema.RequiredMode.REQUIRED) BigDecimal amountPaid,

		@Schema(description = "Outstanding amount (total minus payments)", example = "1500.00", requiredMode = Schema.RequiredMode.REQUIRED) BigDecimal amountDue,

		@Schema(description = "Sale date and time", example = "2026-11-28T14:30:00Z", requiredMode = Schema.RequiredMode.REQUIRED) Instant soldAt,

		@Schema(description = "Optional customer name", requiredMode = Schema.RequiredMode.NOT_REQUIRED) String customerName,

		@Schema(description = "Optional sale note", requiredMode = Schema.RequiredMode.NOT_REQUIRED) String notes,

		@ArraySchema(schema = @Schema(implementation = SaleLineResponse.class)) List<SaleLineResponse> lines,

		@Schema(description = "Creation timestamp in UTC", requiredMode = Schema.RequiredMode.REQUIRED) Instant createdAt,

		@Schema(description = "Last update timestamp in UTC", requiredMode = Schema.RequiredMode.REQUIRED) Instant updatedAt) {

	public static SaleResponse from(Sale sale, BigDecimal amountPaid) {
		List<SaleLineResponse> lines = sale.getLines().stream()
				.sorted(Comparator.comparing(SaleLine::getCreatedAt)
						.thenComparing(SaleLine::getId))
				.map(SaleLineResponse::from)
				.toList();

		BigDecimal paid = amountPaid == null ? BigDecimal.ZERO : amountPaid;

		return new SaleResponse(
				sale.getId(),
				sale.getEnterprise().getId(),
				sale.getStore().getId(),
				sale.getReference(),
				sale.getStatus(),
				sale.getTotal(),
				paid,
				sale.getTotal().subtract(paid).max(BigDecimal.ZERO),
				sale.getSoldAt(),
				sale.getCustomerName(),
				sale.getNotes(),
				lines,
				sale.getCreatedAt(),
				sale.getUpdatedAt());
	}

}
