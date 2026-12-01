package com.kora.backend.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

@Schema(name = "UpdateSupplierRequest", description = "Payload for updating a supplier. Omitted fields keep their current value.")
public record UpdateSupplierRequest(
		@Schema(description = "New supplier name", requiredMode = Schema.RequiredMode.NOT_REQUIRED) @Size(max = 255, message = "Name must be at most 255 characters") @Pattern(regexp = ".*\\S.*", message = "Name must not be blank") String name,

		@Schema(description = "New supplier code", requiredMode = Schema.RequiredMode.NOT_REQUIRED) @Size(max = 64, message = "Code must be at most 64 characters") String code,

		@Schema(description = "New contact person", requiredMode = Schema.RequiredMode.NOT_REQUIRED) @Size(max = 255, message = "Contact name must be at most 255 characters") String contactName,

		@Schema(description = "New email address", requiredMode = Schema.RequiredMode.NOT_REQUIRED) @Email(message = "Email must be a valid email address") String email,

		@Schema(description = "New phone number", requiredMode = Schema.RequiredMode.NOT_REQUIRED) @Size(max = 64, message = "Phone must be at most 64 characters") String phone,

		@Schema(description = "New postal address", requiredMode = Schema.RequiredMode.NOT_REQUIRED) String address,

		@Schema(description = "New tax or VAT identifier", requiredMode = Schema.RequiredMode.NOT_REQUIRED) @Size(max = 64, message = "Tax id must be at most 64 characters") String taxId,

		@Schema(description = "Whether the supplier is active", requiredMode = Schema.RequiredMode.NOT_REQUIRED) Boolean isActive) {
}
