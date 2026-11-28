package com.kora.backend.controller;

import com.kora.backend.dto.request.CreateStockMovementRequest;
import com.kora.backend.dto.response.ErrorResponse;
import com.kora.backend.dto.response.StockMovementResponse;
import com.kora.backend.security.AuthenticatedUser;
import com.kora.backend.service.StockMovementService;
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
@RequestMapping(value = "/api/enterprises/{enterpriseId}/stores/{storeId}/stock/{stockId}/movements", produces = MediaType.APPLICATION_JSON_VALUE)
@RequiredArgsConstructor
@Tag(name = "Stock", description = "Store stock levels and their inbound/outbound movements.")
public class StockMovementController {

	private final StockMovementService movementService;

	@Operation(summary = "Record a stock movement", description = "Records an IN or OUT movement and updates the stock availability atomically. OUT movements cannot exceed the available quantity.", operationId = "recordStockMovement", tags = "Stock", security = @SecurityRequirement(name = "bearerAuth"))
	@ApiResponses({
			@ApiResponse(responseCode = "201", description = "Movement recorded", content = @Content(schema = @Schema(implementation = StockMovementResponse.class))),
			@ApiResponse(responseCode = "400", description = "Request validation failed, invalid quantity, or insufficient stock", content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
			@ApiResponse(responseCode = "401", description = "Missing or invalid access token", content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
			@ApiResponse(responseCode = "404", description = "Enterprise, store, or stock not found", content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
	})
	@PostMapping
	public ResponseEntity<StockMovementResponse> record(
			@AuthenticationPrincipal AuthenticatedUser principal,
			@Parameter(description = "Enterprise identifier", required = true) @PathVariable String enterpriseId,
			@Parameter(description = "Store identifier", required = true) @PathVariable String storeId,
			@Parameter(description = "Stock identifier", required = true) @PathVariable String stockId,
			@Valid @RequestBody CreateStockMovementRequest request) {

		return ResponseEntity.status(HttpStatus.CREATED)
				.body(movementService.record(principal, enterpriseId, storeId, stockId, request));
	}

	@Operation(summary = "List stock movements", description = "Returns the movement history of a stock level, most recent first.", operationId = "listStockMovements", tags = "Stock", security = @SecurityRequirement(name = "bearerAuth"))
	@ApiResponses({
			@ApiResponse(responseCode = "200", description = "Movements of the stock level", content = @Content(array = @ArraySchema(schema = @Schema(implementation = StockMovementResponse.class)))),
			@ApiResponse(responseCode = "401", description = "Missing or invalid access token", content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
			@ApiResponse(responseCode = "404", description = "Enterprise, store, or stock not found", content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
	})
	@GetMapping
	public List<StockMovementResponse> list(
			@AuthenticationPrincipal AuthenticatedUser principal,
			@Parameter(description = "Enterprise identifier", required = true) @PathVariable String enterpriseId,
			@Parameter(description = "Store identifier", required = true) @PathVariable String storeId,
			@Parameter(description = "Stock identifier", required = true) @PathVariable String stockId) {

		return movementService.list(principal, enterpriseId, storeId, stockId);
	}

}
