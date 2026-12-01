package com.kora.backend.controller;

import com.kora.backend.dto.request.CreateBatchRequest;
import com.kora.backend.dto.request.CreatePackagingRequest;
import com.kora.backend.dto.request.CreateSerialNumberRequest;
import com.kora.backend.dto.request.UpdateBatchRequest;
import com.kora.backend.dto.request.UpdatePackagingRequest;
import com.kora.backend.dto.request.UpdateSerialNumberRequest;
import com.kora.backend.dto.response.BatchResponse;
import com.kora.backend.dto.response.ErrorResponse;
import com.kora.backend.dto.response.PackagingResponse;
import com.kora.backend.dto.response.SerialNumberResponse;
import com.kora.backend.security.AuthenticatedUser;
import com.kora.backend.service.VariantTrackingService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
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
@RequestMapping(value = "/api/enterprises/{enterpriseId}/products/{productId}/variants/{variantId}",
		produces = MediaType.APPLICATION_JSON_VALUE)
@RequiredArgsConstructor
@Tag(name = "Variant tracking", description = "Packaging conversions, batches and serial numbers of a product variant.")
public class VariantTrackingController {

	private final VariantTrackingService trackingService;

	@Operation(summary = "Create a packaging", operationId = "createPackaging", tags = "Variant tracking", security = @SecurityRequirement(name = "bearerAuth"))
	@ApiResponses({
			@ApiResponse(responseCode = "201", description = "Packaging created", content = @Content(schema = @Schema(implementation = PackagingResponse.class))),
			@ApiResponse(responseCode = "404", description = "Enterprise, product or variant not found", content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
			@ApiResponse(responseCode = "409", description = "A packaging with this label already exists", content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
	})
	@PostMapping("/packagings")
	public ResponseEntity<PackagingResponse> createPackaging(
			@AuthenticationPrincipal AuthenticatedUser principal,
			@PathVariable String enterpriseId,
			@PathVariable String productId,
			@PathVariable String variantId,
			@Valid @RequestBody CreatePackagingRequest request) {

		return ResponseEntity.status(HttpStatus.CREATED).body(trackingService.createPackaging(
				principal, enterpriseId, productId, variantId, request));
	}

	@Operation(summary = "List packagings", operationId = "listPackagings", tags = "Variant tracking", security = @SecurityRequirement(name = "bearerAuth"))
	@GetMapping("/packagings")
	public List<PackagingResponse> listPackagings(
			@AuthenticationPrincipal AuthenticatedUser principal,
			@PathVariable String enterpriseId,
			@PathVariable String productId,
			@PathVariable String variantId) {

		return trackingService.listPackagings(principal, enterpriseId, productId, variantId);
	}

	@Operation(summary = "Update a packaging", operationId = "updatePackaging", tags = "Variant tracking", security = @SecurityRequirement(name = "bearerAuth"))
	@PutMapping("/packagings/{packagingId}")
	public PackagingResponse updatePackaging(
			@AuthenticationPrincipal AuthenticatedUser principal,
			@PathVariable String enterpriseId,
			@PathVariable String productId,
			@PathVariable String variantId,
			@PathVariable String packagingId,
			@Valid @RequestBody UpdatePackagingRequest request) {

		return trackingService.updatePackaging(
				principal, enterpriseId, productId, variantId, packagingId, request);
	}

	@Operation(summary = "Delete a packaging", operationId = "deletePackaging", tags = "Variant tracking", security = @SecurityRequirement(name = "bearerAuth"))
	@DeleteMapping("/packagings/{packagingId}")
	public ResponseEntity<Void> deletePackaging(
			@AuthenticationPrincipal AuthenticatedUser principal,
			@PathVariable String enterpriseId,
			@PathVariable String productId,
			@PathVariable String variantId,
			@PathVariable String packagingId) {

		trackingService.deletePackaging(principal, enterpriseId, productId, variantId, packagingId);
		return ResponseEntity.noContent().build();
	}

	@Operation(summary = "Create a batch", operationId = "createBatch", tags = "Variant tracking", security = @SecurityRequirement(name = "bearerAuth"))
	@PostMapping("/batches")
	public ResponseEntity<BatchResponse> createBatch(
			@AuthenticationPrincipal AuthenticatedUser principal,
			@PathVariable String enterpriseId,
			@PathVariable String productId,
			@PathVariable String variantId,
			@Valid @RequestBody CreateBatchRequest request) {

		return ResponseEntity.status(HttpStatus.CREATED).body(trackingService.createBatch(
				principal, enterpriseId, productId, variantId, request));
	}

	@Operation(summary = "List batches", operationId = "listBatches", tags = "Variant tracking", security = @SecurityRequirement(name = "bearerAuth"))
	@GetMapping("/batches")
	public List<BatchResponse> listBatches(
			@AuthenticationPrincipal AuthenticatedUser principal,
			@PathVariable String enterpriseId,
			@PathVariable String productId,
			@PathVariable String variantId) {

		return trackingService.listBatches(principal, enterpriseId, productId, variantId);
	}

	@Operation(summary = "Update a batch", operationId = "updateBatch", tags = "Variant tracking", security = @SecurityRequirement(name = "bearerAuth"))
	@PutMapping("/batches/{batchId}")
	public BatchResponse updateBatch(
			@AuthenticationPrincipal AuthenticatedUser principal,
			@PathVariable String enterpriseId,
			@PathVariable String productId,
			@PathVariable String variantId,
			@PathVariable String batchId,
			@Valid @RequestBody UpdateBatchRequest request) {

		return trackingService.updateBatch(
				principal, enterpriseId, productId, variantId, batchId, request);
	}

	@Operation(summary = "Delete a batch", operationId = "deleteBatch", tags = "Variant tracking", security = @SecurityRequirement(name = "bearerAuth"))
	@DeleteMapping("/batches/{batchId}")
	public ResponseEntity<Void> deleteBatch(
			@AuthenticationPrincipal AuthenticatedUser principal,
			@PathVariable String enterpriseId,
			@PathVariable String productId,
			@PathVariable String variantId,
			@PathVariable String batchId) {

		trackingService.deleteBatch(principal, enterpriseId, productId, variantId, batchId);
		return ResponseEntity.noContent().build();
	}

	@Operation(summary = "Create a serial number", operationId = "createSerialNumber", tags = "Variant tracking", security = @SecurityRequirement(name = "bearerAuth"))
	@PostMapping("/serial-numbers")
	public ResponseEntity<SerialNumberResponse> createSerialNumber(
			@AuthenticationPrincipal AuthenticatedUser principal,
			@PathVariable String enterpriseId,
			@PathVariable String productId,
			@PathVariable String variantId,
			@Valid @RequestBody CreateSerialNumberRequest request) {

		return ResponseEntity.status(HttpStatus.CREATED).body(trackingService.createSerialNumber(
				principal, enterpriseId, productId, variantId, request));
	}

	@Operation(summary = "List serial numbers", operationId = "listSerialNumbers", tags = "Variant tracking", security = @SecurityRequirement(name = "bearerAuth"))
	@GetMapping("/serial-numbers")
	public List<SerialNumberResponse> listSerialNumbers(
			@AuthenticationPrincipal AuthenticatedUser principal,
			@PathVariable String enterpriseId,
			@PathVariable String productId,
			@PathVariable String variantId) {

		return trackingService.listSerialNumbers(principal, enterpriseId, productId, variantId);
	}

	@Operation(summary = "Update a serial number", operationId = "updateSerialNumber", tags = "Variant tracking", security = @SecurityRequirement(name = "bearerAuth"))
	@PutMapping("/serial-numbers/{serialNumberId}")
	public SerialNumberResponse updateSerialNumber(
			@AuthenticationPrincipal AuthenticatedUser principal,
			@PathVariable String enterpriseId,
			@PathVariable String productId,
			@PathVariable String variantId,
			@PathVariable String serialNumberId,
			@Valid @RequestBody UpdateSerialNumberRequest request) {

		return trackingService.updateSerialNumber(
				principal, enterpriseId, productId, variantId, serialNumberId, request);
	}

	@Operation(summary = "Delete a serial number", operationId = "deleteSerialNumber", tags = "Variant tracking", security = @SecurityRequirement(name = "bearerAuth"))
	@DeleteMapping("/serial-numbers/{serialNumberId}")
	public ResponseEntity<Void> deleteSerialNumber(
			@AuthenticationPrincipal AuthenticatedUser principal,
			@PathVariable String enterpriseId,
			@PathVariable String productId,
			@PathVariable String variantId,
			@PathVariable String serialNumberId) {

		trackingService.deleteSerialNumber(
				principal, enterpriseId, productId, variantId, serialNumberId);
		return ResponseEntity.noContent().build();
	}

}
