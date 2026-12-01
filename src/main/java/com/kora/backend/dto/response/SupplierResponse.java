package com.kora.backend.dto.response;

import com.kora.backend.entity.Supplier;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;

@Schema(name = "SupplierResponse", description = "A supplier of an enterprise.")
public record SupplierResponse(
		@Schema(description = "Supplier identifier", requiredMode = Schema.RequiredMode.REQUIRED) String id,

		@Schema(description = "Identifier of the enterprise", requiredMode = Schema.RequiredMode.REQUIRED) String enterpriseId,

		@Schema(description = "Supplier name", example = "Atlantic Foods", requiredMode = Schema.RequiredMode.REQUIRED) String name,

		@Schema(description = "Supplier code", example = "ATLF", requiredMode = Schema.RequiredMode.NOT_REQUIRED) String code,

		@Schema(description = "Contact person", requiredMode = Schema.RequiredMode.NOT_REQUIRED) String contactName,

		@Schema(description = "Email address", format = "email", requiredMode = Schema.RequiredMode.NOT_REQUIRED) String email,

		@Schema(description = "Phone number", requiredMode = Schema.RequiredMode.NOT_REQUIRED) String phone,

		@Schema(description = "Postal address", requiredMode = Schema.RequiredMode.NOT_REQUIRED) String address,

		@Schema(description = "Tax or VAT identifier", requiredMode = Schema.RequiredMode.NOT_REQUIRED) String taxId,

		@Schema(description = "Whether the supplier is active", example = "true", requiredMode = Schema.RequiredMode.REQUIRED) boolean isActive,

		@Schema(description = "Creation timestamp in UTC", requiredMode = Schema.RequiredMode.REQUIRED) Instant createdAt,

		@Schema(description = "Last update timestamp in UTC", requiredMode = Schema.RequiredMode.REQUIRED) Instant updatedAt) {

	public static SupplierResponse from(Supplier supplier) {
		return new SupplierResponse(
				supplier.getId(),
				supplier.getEnterprise().getId(),
				supplier.getName(),
				supplier.getCode(),
				supplier.getContactName(),
				supplier.getEmail(),
				supplier.getPhone(),
				supplier.getAddress(),
				supplier.getTaxId(),
				supplier.isActive(),
				supplier.getCreatedAt(),
				supplier.getUpdatedAt());
	}

}
