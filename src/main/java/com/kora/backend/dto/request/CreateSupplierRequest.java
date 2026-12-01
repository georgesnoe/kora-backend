package com.kora.backend.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Schema(name = "CreateSupplierRequest", description = "Payload for registering a supplier of an enterprise.")
public record CreateSupplierRequest(
		@Schema(description = "Supplier name", example = "Atlantic Foods", requiredMode = Schema.RequiredMode.REQUIRED) @NotBlank(message = "Name is required") @Size(max = 255, message = "Name must be at most 255 characters") String name,

		@Schema(description = "Unique supplier code within the enterprise", example = "ATLF", requiredMode = Schema.RequiredMode.NOT_REQUIRED) @Size(max = 64, message = "Code must be at most 64 characters") String code,

		@Schema(description = "Contact person", example = "Ama Kofi", requiredMode = Schema.RequiredMode.NOT_REQUIRED) @Size(max = 255, message = "Contact name must be at most 255 characters") String contactName,

		@Schema(description = "Email address", example = "sales@atlantic.example", format = "email", requiredMode = Schema.RequiredMode.NOT_REQUIRED) @Email(message = "Email must be a valid email address") String email,

		@Schema(description = "Phone number", example = "+228 90 00 00 00", requiredMode = Schema.RequiredMode.NOT_REQUIRED) @Size(max = 64, message = "Phone must be at most 64 characters") String phone,

		@Schema(description = "Postal address", requiredMode = Schema.RequiredMode.NOT_REQUIRED) String address,

		@Schema(description = "Tax or VAT identifier", requiredMode = Schema.RequiredMode.NOT_REQUIRED) @Size(max = 64, message = "Tax id must be at most 64 characters") String taxId,

		@Schema(description = "Whether the supplier can be used on new orders", example = "true", requiredMode = Schema.RequiredMode.NOT_REQUIRED) Boolean isActive) {
}
