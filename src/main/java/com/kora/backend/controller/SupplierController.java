package com.kora.backend.controller;

import com.kora.backend.dto.request.CreateSupplierRequest;
import com.kora.backend.dto.request.UpdateSupplierRequest;
import com.kora.backend.dto.response.ErrorResponse;
import com.kora.backend.dto.response.SupplierResponse;
import com.kora.backend.security.AuthenticatedUser;
import com.kora.backend.service.SupplierService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Validated
@RestController
@RequestMapping(value = "/api/enterprises/{enterpriseId}/suppliers", produces = MediaType.APPLICATION_JSON_VALUE)
@RequiredArgsConstructor
@Tag(name = "Suppliers", description = "Suppliers used by an enterprise's purchase orders.")
public class SupplierController {

	private final SupplierService supplierService;

	@Operation(summary = "Create a supplier", operationId = "createSupplier", tags = "Suppliers", security = @SecurityRequirement(name = "bearerAuth"))
	@ApiResponses({
			@ApiResponse(responseCode = "201", description = "Supplier created", content = @Content(schema = @Schema(implementation = SupplierResponse.class))),
			@ApiResponse(responseCode = "404", description = "Enterprise not found", content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
			@ApiResponse(responseCode = "409", description = "Supplier code already exists", content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
	})
	@PostMapping
	public ResponseEntity<SupplierResponse> create(
			@AuthenticationPrincipal AuthenticatedUser principal,
			@PathVariable String enterpriseId,
			@Valid @RequestBody CreateSupplierRequest request) {

		return ResponseEntity.status(HttpStatus.CREATED)
				.body(supplierService.create(principal, enterpriseId, request));
	}

	@Operation(summary = "List suppliers", operationId = "listSuppliers", tags = "Suppliers", security = @SecurityRequirement(name = "bearerAuth"))
	@GetMapping
	public List<SupplierResponse> list(
			@AuthenticationPrincipal AuthenticatedUser principal,
			@PathVariable String enterpriseId) {

		return supplierService.list(principal, enterpriseId);
	}

	@Operation(summary = "Get a supplier", operationId = "getSupplier", tags = "Suppliers", security = @SecurityRequirement(name = "bearerAuth"))
	@GetMapping("/{supplierId}")
	public SupplierResponse get(
			@AuthenticationPrincipal AuthenticatedUser principal,
			@PathVariable String enterpriseId,
			@PathVariable String supplierId) {

		return supplierService.get(principal, enterpriseId, supplierId);
	}

	@Operation(summary = "Update a supplier", operationId = "updateSupplier", tags = "Suppliers", security = @SecurityRequirement(name = "bearerAuth"))
	@PutMapping("/{supplierId}")
	public SupplierResponse update(
			@AuthenticationPrincipal AuthenticatedUser principal,
			@PathVariable String enterpriseId,
			@PathVariable String supplierId,
			@Valid @RequestBody UpdateSupplierRequest request) {

		return supplierService.update(principal, enterpriseId, supplierId, request);
	}

	@Operation(summary = "Delete a supplier", operationId = "deleteSupplier", tags = "Suppliers", security = @SecurityRequirement(name = "bearerAuth"))
	@DeleteMapping("/{supplierId}")
	public ResponseEntity<Void> delete(
			@AuthenticationPrincipal AuthenticatedUser principal,
			@PathVariable String enterpriseId,
			@PathVariable String supplierId) {

		supplierService.delete(principal, enterpriseId, supplierId);
		return ResponseEntity.noContent().build();
	}

}
