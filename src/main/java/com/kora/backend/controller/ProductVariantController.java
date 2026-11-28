package com.kora.backend.controller;

import com.kora.backend.dto.request.CreateVariantRequest;
import com.kora.backend.dto.request.UpdateVariantRequest;
import com.kora.backend.dto.response.ErrorResponse;
import com.kora.backend.dto.response.VariantResponse;
import com.kora.backend.security.AuthenticatedUser;
import com.kora.backend.service.ProductVariantService;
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
@RequestMapping(value = "/api/enterprises/{enterpriseId}/products/{productId}/variants", produces = MediaType.APPLICATION_JSON_VALUE)
@RequiredArgsConstructor
@Tag(name = "Products", description = "Enterprise product catalogue and variants.")
public class ProductVariantController {

	private final ProductVariantService variantService;

	@Operation(summary = "Create a product variant", description = "Creates a variant with a unit and globally unique SKU for a product.", operationId = "createProductVariant", tags = "Products", security = @SecurityRequirement(name = "bearerAuth"))
	@ApiResponses({
			@ApiResponse(responseCode = "201", description = "Variant created", content = @Content(schema = @Schema(implementation = VariantResponse.class))),
			@ApiResponse(responseCode = "400", description = "Request validation failed", content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
			@ApiResponse(responseCode = "401", description = "Missing or invalid access token", content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
			@ApiResponse(responseCode = "404", description = "Enterprise or product not found", content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
			@ApiResponse(responseCode = "409", description = "A variant with this SKU already exists", content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
	})
	@PostMapping
	public ResponseEntity<VariantResponse> create(
			@AuthenticationPrincipal AuthenticatedUser principal,
			@Parameter(description = "Enterprise identifier", required = true) @PathVariable String enterpriseId,
			@Parameter(description = "Product identifier", required = true) @PathVariable String productId,
			@Valid @RequestBody CreateVariantRequest request) {

		return ResponseEntity.status(HttpStatus.CREATED)
				.body(variantService.create(principal, enterpriseId, productId, request));
	}

	@Operation(summary = "List product variants", description = "Returns the variants of a product sorted by name.", operationId = "listProductVariants", tags = "Products", security = @SecurityRequirement(name = "bearerAuth"))
	@ApiResponses({
			@ApiResponse(responseCode = "200", description = "Variants of the product", content = @Content(array = @ArraySchema(schema = @Schema(implementation = VariantResponse.class)))),
			@ApiResponse(responseCode = "401", description = "Missing or invalid access token", content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
			@ApiResponse(responseCode = "404", description = "Enterprise or product not found", content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
	})
	@GetMapping
	public List<VariantResponse> list(
			@AuthenticationPrincipal AuthenticatedUser principal,
			@Parameter(description = "Enterprise identifier", required = true) @PathVariable String enterpriseId,
			@Parameter(description = "Product identifier", required = true) @PathVariable String productId) {

		return variantService.list(principal, enterpriseId, productId);
	}

	@Operation(summary = "Get a product variant", description = "Returns one variant of a product.", operationId = "getProductVariant", tags = "Products", security = @SecurityRequirement(name = "bearerAuth"))
	@ApiResponses({
			@ApiResponse(responseCode = "200", description = "Variant details", content = @Content(schema = @Schema(implementation = VariantResponse.class))),
			@ApiResponse(responseCode = "401", description = "Missing or invalid access token", content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
			@ApiResponse(responseCode = "404", description = "Enterprise, product, or variant not found", content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
	})
	@GetMapping("/{variantId}")
	public VariantResponse get(
			@AuthenticationPrincipal AuthenticatedUser principal,
			@Parameter(description = "Enterprise identifier", required = true) @PathVariable String enterpriseId,
			@Parameter(description = "Product identifier", required = true) @PathVariable String productId,
			@Parameter(description = "Variant identifier", required = true) @PathVariable String variantId) {

		return variantService.get(principal, enterpriseId, productId, variantId);
	}

	@Operation(summary = "Update a product variant", description = "Updates the name, unit, and/or SKU of a variant. Omitted fields are left unchanged.", operationId = "updateProductVariant", tags = "Products", security = @SecurityRequirement(name = "bearerAuth"))
	@ApiResponses({
			@ApiResponse(responseCode = "200", description = "Variant updated", content = @Content(schema = @Schema(implementation = VariantResponse.class))),
			@ApiResponse(responseCode = "400", description = "Request validation failed, or no field was provided", content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
			@ApiResponse(responseCode = "401", description = "Missing or invalid access token", content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
			@ApiResponse(responseCode = "404", description = "Enterprise, product, or variant not found", content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
			@ApiResponse(responseCode = "409", description = "A variant with this SKU already exists", content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
	})
	@PutMapping("/{variantId}")
	public VariantResponse update(
			@AuthenticationPrincipal AuthenticatedUser principal,
			@Parameter(description = "Enterprise identifier", required = true) @PathVariable String enterpriseId,
			@Parameter(description = "Product identifier", required = true) @PathVariable String productId,
			@Parameter(description = "Variant identifier", required = true) @PathVariable String variantId,
			@Valid @RequestBody UpdateVariantRequest request) {

		return variantService.update(principal, enterpriseId, productId, variantId, request);
	}

}
