package com.kora.backend.dto.response;

import com.kora.backend.entity.PurchaseOrder;
import com.kora.backend.entity.PurchaseOrderLine;
import com.kora.backend.entity.PurchaseOrderStatus;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;

@Schema(name = "PurchaseOrderResponse", description = "A purchase order placed with a supplier.")
public record PurchaseOrderResponse(
		@Schema(description = "Purchase order identifier", requiredMode = Schema.RequiredMode.REQUIRED) String id,

		@Schema(description = "Identifier of the enterprise", requiredMode = Schema.RequiredMode.REQUIRED) String enterpriseId,

		@Schema(description = "Identifier of the supplier", requiredMode = Schema.RequiredMode.REQUIRED) String supplierId,

		@Schema(description = "Identifier of the receiving store", requiredMode = Schema.RequiredMode.REQUIRED) String storeId,

		@Schema(description = "Order reference", example = "PO-2026-001", requiredMode = Schema.RequiredMode.REQUIRED) String reference,

		@Schema(description = "Order status", example = "DRAFT", requiredMode = Schema.RequiredMode.REQUIRED) PurchaseOrderStatus status,

		@Schema(description = "Order date", example = "2026-11-28T09:00:00Z", requiredMode = Schema.RequiredMode.REQUIRED) Instant orderDate,

		@Schema(description = "Expected delivery date", requiredMode = Schema.RequiredMode.NOT_REQUIRED) Instant expectedDate,

		@Schema(description = "Order total", example = "22800.00", requiredMode = Schema.RequiredMode.REQUIRED) BigDecimal totalAmount,

		@Schema(description = "Optional order note", requiredMode = Schema.RequiredMode.NOT_REQUIRED) String notes,

		@ArraySchema(schema = @Schema(implementation = PurchaseOrderLineResponse.class)) List<PurchaseOrderLineResponse> lines,

		@Schema(description = "Creation timestamp in UTC", requiredMode = Schema.RequiredMode.REQUIRED) Instant createdAt,

		@Schema(description = "Last update timestamp in UTC", requiredMode = Schema.RequiredMode.REQUIRED) Instant updatedAt) {

	public static PurchaseOrderResponse from(PurchaseOrder order) {
		List<PurchaseOrderLineResponse> lines = order.getLines().stream()
				.sorted(Comparator.comparing(PurchaseOrderLine::getCreatedAt)
						.thenComparing(PurchaseOrderLine::getId))
				.map(PurchaseOrderLineResponse::from)
				.toList();

		return new PurchaseOrderResponse(
				order.getId(),
				order.getEnterprise().getId(),
				order.getSupplier().getId(),
				order.getStore().getId(),
				order.getReference(),
				order.getStatus(),
				order.getOrderDate(),
				order.getExpectedDate(),
				order.getTotalAmount(),
				order.getNotes(),
				lines,
				order.getCreatedAt(),
				order.getUpdatedAt());
	}

}
