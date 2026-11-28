package com.kora.backend.controller;

import com.kora.backend.dto.request.CreateStockRequest;
import com.kora.backend.dto.response.ErrorResponse;
import com.kora.backend.dto.response.StockResponse;
import com.kora.backend.security.AuthenticatedUser;
import com.kora.backend.service.StockService;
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
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Validated
@RestController
@RequestMapping(value = "/api/enterprises/{enterpriseId}/stores/{storeId}/stock", produces = MediaType.APPLICATION_JSON_VALUE)
@RequiredArgsConstructor
@Tag(name = "Stock", description = "Store stock levels and their inbound/outbound movements.")
public class StockController {

	private final StockService stockService;

	@Operation(summary = "Open a stock level", description = "Creates the stock level of one product variant in a store. A positive initial quantity also records an IN movement.", operationId = "createStock", tags = "Stock", security = @SecurityRequirement(name = "bearerAuth"))
	@ApiResponses({
			@ApiResponse(responseCode = "201", description = "Stock level created", content = @Content(schema = @Schema(implementation = StockResponse.class))),
			@ApiResponse(responseCode = "400", description = "Request validation failed", content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
			@ApiResponse(responseCode = "401", description = "Missing or invalid access token", content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
			@ApiResponse(responseCode = "404", description = "Enterprise, store, or variant not found", content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
			@ApiResponse(responseCode = "409", description = "The variant already has a stock level in this store", content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
	})
	@PostMapping
	public ResponseEntity<StockResponse> create(
			@AuthenticationPrincipal AuthenticatedUser principal,
			@Parameter(description = "Enterprise identifier", required = true) @PathVariable String enterpriseId,
			@Parameter(description = "Store identifier", required = true) @PathVariable String storeId,
			@Valid @RequestBody CreateStockRequest request) {

		return ResponseEntity.status(HttpStatus.CREATED)
				.body(stockService.create(principal, enterpriseId, storeId, request));
	}

	@Operation(summary = "List store stock", description = "Returns every stock level in a store with product, variant, and category details.", operationId = "listStock", tags = "Stock", security = @SecurityRequirement(name = "bearerAuth"))
	@ApiResponses({
			@ApiResponse(responseCode = "200", description = "Stock levels of the store", content = @Content(array = @ArraySchema(schema = @Schema(implementation = StockResponse.class)))),
			@ApiResponse(responseCode = "401", description = "Missing or invalid access token", content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
			@ApiResponse(responseCode = "404", description = "Enterprise or store not found", content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
	})
	@GetMapping
	public List<StockResponse> list(
			@AuthenticationPrincipal AuthenticatedUser principal,
			@Parameter(description = "Enterprise identifier", required = true) @PathVariable String enterpriseId,
			@Parameter(description = "Store identifier", required = true) @PathVariable String storeId) {

		return stockService.list(principal, enterpriseId, storeId);
	}

	@Operation(summary = "Get a stock level", description = "Returns one stock level of a store.", operationId = "getStock", tags = "Stock", security = @SecurityRequirement(name = "bearerAuth"))
	@ApiResponses({
			@ApiResponse(responseCode = "200", description = "Stock level details", content = @Content(schema = @Schema(implementation = StockResponse.class))),
			@ApiResponse(responseCode = "401", description = "Missing or invalid access token", content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
			@ApiResponse(responseCode = "404", description = "Enterprise, store, or stock not found", content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
	})
	@GetMapping("/{stockId}")
	public StockResponse get(
			@AuthenticationPrincipal AuthenticatedUser principal,
			@Parameter(description = "Enterprise identifier", required = true) @PathVariable String enterpriseId,
			@Parameter(description = "Store identifier", required = true) @PathVariable String storeId,
			@Parameter(description = "Stock identifier", required = true) @PathVariable String stockId) {

		return stockService.get(principal, enterpriseId, storeId, stockId);
	}

}
