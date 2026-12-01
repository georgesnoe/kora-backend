package com.kora.backend.dto.response;

import com.kora.backend.entity.Transfer;
import com.kora.backend.entity.TransferLine;
import com.kora.backend.entity.TransferStatus;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;

@Schema(name = "TransferResponse", description = "A stock transfer between two stores of an enterprise.")
public record TransferResponse(
		@Schema(description = "Transfer identifier", requiredMode = Schema.RequiredMode.REQUIRED) String id,

		@Schema(description = "Identifier of the enterprise", requiredMode = Schema.RequiredMode.REQUIRED) String enterpriseId,

		@Schema(description = "Identifier of the source store", requiredMode = Schema.RequiredMode.REQUIRED) String sourceStoreId,

		@Schema(description = "Identifier of the destination store", requiredMode = Schema.RequiredMode.REQUIRED) String destinationStoreId,

		@Schema(description = "Transfer reference", example = "TRF-2026-001", requiredMode = Schema.RequiredMode.REQUIRED) String reference,

		@Schema(description = "Transfer status", example = "DRAFT", requiredMode = Schema.RequiredMode.REQUIRED) TransferStatus status,

		@Schema(description = "Request date and time", requiredMode = Schema.RequiredMode.REQUIRED) Instant requestedAt,

		@Schema(description = "Completion date and time", requiredMode = Schema.RequiredMode.NOT_REQUIRED) Instant completedAt,

		@Schema(description = "Optional transfer note", requiredMode = Schema.RequiredMode.NOT_REQUIRED) String notes,

		@ArraySchema(schema = @Schema(implementation = TransferLineResponse.class)) List<TransferLineResponse> lines,

		@Schema(description = "Creation timestamp in UTC", requiredMode = Schema.RequiredMode.REQUIRED) Instant createdAt,

		@Schema(description = "Last update timestamp in UTC", requiredMode = Schema.RequiredMode.REQUIRED) Instant updatedAt) {

	public static TransferResponse from(Transfer transfer) {
		List<TransferLineResponse> lines = transfer.getLines().stream()
				.sorted(Comparator.comparing(TransferLine::getCreatedAt)
						.thenComparing(TransferLine::getId))
				.map(TransferLineResponse::from)
				.toList();

		return new TransferResponse(
				transfer.getId(),
				transfer.getEnterprise().getId(),
				transfer.getSourceStore().getId(),
				transfer.getDestinationStore().getId(),
				transfer.getReference(),
				transfer.getStatus(),
				transfer.getRequestedAt(),
				transfer.getCompletedAt(),
				transfer.getNotes(),
				lines,
				transfer.getCreatedAt(),
				transfer.getUpdatedAt());
	}

}
