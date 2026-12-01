package com.kora.backend.dto.request;

import com.kora.backend.entity.SerialNumberStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;

@Schema(name = "UpdateSerialNumberRequest", description = "Payload for updating the status or note of a serial number.")
public record UpdateSerialNumberRequest(
		@Schema(description = "New lifecycle status", example = "SOLD", requiredMode = Schema.RequiredMode.NOT_REQUIRED) SerialNumberStatus status,

		@Schema(description = "New note", requiredMode = Schema.RequiredMode.NOT_REQUIRED) @Size(max = 1000, message = "Note must be at most 1000 characters") String note) {
}
