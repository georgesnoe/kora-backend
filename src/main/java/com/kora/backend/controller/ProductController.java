package com.kora.backend.controller;

import com.kora.backend.dto.request.CreateProductRequest;
import com.kora.backend.dto.request.UpdateProductRequest;
import com.kora.backend.dto.response.ErrorResponse;
import com.kora.backend.dto.response.ProductResponse;
import com.kora.backend.security.AuthenticatedUser;
import com.kora.backend.service.ProductService;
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
@RequestMapping(value = "/api/enterprises/{enterpriseId}/products", produces = MediaType.APPLICATION_JSON_VALUE)
@RequiredArgsConstructor
@Tag(name = "Products", description = "Enterprise product catalogue and variants.")
public class ProductController {

	private final ProductService productService;

	@Operation(summary = "Create a product", description = "Creates a product in the catalogue of an enterprise the caller owns or belongs to.", operationId = "createProduct", tags = "Products", security = @SecurityRequirement(name = "bearerAuth"))
	@ApiResponses({
			@ApiResponse(responseCode = "201", description = "Product created", content = @Content(schema = @Schema(implementation = ProductResponse.class))),
			@ApiResponse(responseCode = "400", description = "Request validation failed", content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
			@ApiResponse(responseCode = "401", description = "Missing or invalid access token", content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
			@ApiResponse(responseCode = "404", description = "Enterprise or category not found", content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
			@ApiResponse(responseCode = "409", description = "A product with this name already exists in the enterprise", content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
	})
	@PostMapping
	public ResponseEntity<ProductResponse> create(
			@AuthenticationPrincipal AuthenticatedUser principal,
			@Parameter(description = "Enterprise identifier", required = true) @PathVariable String enterpriseId,
			@Valid @RequestBody CreateProductRequest request) {

		return ResponseEntity.status(HttpStatus.CREATED)
				.body(productService.create(principal, enterpriseId, request));
	}

	@Operation(summary = "List products", description = "Returns the product catalogue of an enterprise sorted by name.", operationId = "listProducts", tags = "Products", security = @SecurityRequirement(name = "bearerAuth"))
	@ApiResponses({
			@ApiResponse(responseCode = "200", description = "Products of the enterprise", content = @Content(array = @ArraySchema(schema = @Schema(implementation = ProductResponse.class)))),
			@ApiResponse(responseCode = "401", description = "Missing or invalid access token", content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
			@ApiResponse(responseCode = "404", description = "Enterprise not found or not accessible", content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
	})
	@GetMapping
	public List<ProductResponse> list(
			@AuthenticationPrincipal AuthenticatedUser principal,
			@Parameter(description = "Enterprise identifier", required = true) @PathVariable String enterpriseId) {

		return productService.list(principal, enterpriseId);
	}

	@Operation(summary = "Get a product", description = "Returns one product from an enterprise catalogue.", operationId = "getProduct", tags = "Products", security = @SecurityRequirement(name = "bearerAuth"))
	@ApiResponses({
			@ApiResponse(responseCode = "200", description = "Product details", content = @Content(schema = @Schema(implementation = ProductResponse.class))),
			@ApiResponse(responseCode = "401", description = "Missing or invalid access token", content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
			@ApiResponse(responseCode = "404", description = "Enterprise or product not found", content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
	})
	@GetMapping("/{productId}")
	public ProductResponse get(
			@AuthenticationPrincipal AuthenticatedUser principal,
			@Parameter(description = "Enterprise identifier", required = true) @PathVariable String enterpriseId,
			@Parameter(description = "Product identifier", required = true) @PathVariable String productId) {

		return productService.get(principal, enterpriseId, productId);
	}

	@Operation(summary = "Update a product", description = "Updates the name and/or category of a product. Omitted fields are left unchanged.", operationId = "updateProduct", tags = "Products", security = @SecurityRequirement(name = "bearerAuth"))
	@ApiResponses({
			@ApiResponse(responseCode = "200", description = "Product updated", content = @Content(schema = @Schema(implementation = ProductResponse.class))),
			@ApiResponse(responseCode = "400", description = "Request validation failed, or no field was provided", content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
			@ApiResponse(responseCode = "401", description = "Missing or invalid access token", content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
			@ApiResponse(responseCode = "404", description = "Enterprise, product, or category not found", content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
			@ApiResponse(responseCode = "409", description = "A product with this name already exists in the enterprise", content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
	})
	@PutMapping("/{productId}")
	public ProductResponse update(
			@AuthenticationPrincipal AuthenticatedUser principal,
			@Parameter(description = "Enterprise identifier", required = true) @PathVariable String enterpriseId,
			@Parameter(description = "Product identifier", required = true) @PathVariable String productId,
			@Valid @RequestBody UpdateProductRequest request) {

		return productService.update(principal, enterpriseId, productId, request);
	}

}
