package com.kora.backend.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

import java.util.List;

@Schema(name = "CreateSaleRequest", description = "Payload for creating a sale. Its reference and timestamp are assigned by the server.")
public record CreateSaleRequest(
        @Schema(description = "Optional customer name", example = "Ada Lovelace", requiredMode = Schema.RequiredMode.NOT_REQUIRED)
        @Size(max = 255, message = "Customer name must be at most 255 characters") String customerName,

        @Schema(description = "Optional sale note", requiredMode = Schema.RequiredMode.NOT_REQUIRED)
        String notes,

        @Schema(description = "Sold lines; at least one is required", requiredMode = Schema.RequiredMode.REQUIRED)
        @NotEmpty(message = "At least one line is required") List<@Valid CreateSaleLineRequest> lines) {
}
