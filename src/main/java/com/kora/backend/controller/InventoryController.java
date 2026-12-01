package com.kora.backend.controller;

import com.kora.backend.dto.request.CreateInventoryRequest;
import com.kora.backend.dto.request.UpdateInventoryRequest;
import com.kora.backend.dto.response.ErrorResponse;
import com.kora.backend.dto.response.InventoryResponse;
import com.kora.backend.security.AuthenticatedUser;
import com.kora.backend.service.InventoryService;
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
@RequestMapping(value = "/api/enterprises/{enterpriseId}/stores/{storeId}/inventories", produces = MediaType.APPLICATION_JSON_VALUE)
@RequiredArgsConstructor
@Tag(name = "Inventory counts", description = "Stocktaking sessions and variance adjustments.")
public class InventoryController {

	private final InventoryService inventoryService;

	@Operation(summary = "Open a stocktaking session", description = "Captures the theoretical quantity from current stock when each line is created.", operationId = "createInventory", tags = "Inventory counts", security = @SecurityRequirement(name = "bearerAuth"))
	@ApiResponses({
			@ApiResponse(responseCode = "201", description = "Stocktaking session created", content = @Content(schema = @Schema(implementation = InventoryResponse.class))),
			@ApiResponse(responseCode = "404", description = "Enterprise, store or variant not found", content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
			@ApiResponse(responseCode = "409", description = "Reference already exists", content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
	})
	@PostMapping
	public ResponseEntity<InventoryResponse> create(
			@AuthenticationPrincipal AuthenticatedUser principal,
			@PathVariable String enterpriseId,
			@PathVariable String storeId,
			@Valid @RequestBody CreateInventoryRequest request) {

		return ResponseEntity.status(HttpStatus.CREATED)
				.body(inventoryService.create(principal, enterpriseId, storeId, request));
	}

	@Operation(summary = "List stocktaking sessions", operationId = "listInventories", tags = "Inventory counts", security = @SecurityRequirement(name = "bearerAuth"))
	@GetMapping
	public List<InventoryResponse> list(
			@AuthenticationPrincipal AuthenticatedUser principal,
			@PathVariable String enterpriseId,
			@PathVariable String storeId) {

		return inventoryService.list(principal, enterpriseId, storeId);
	}

	@Operation(summary = "Get a stocktaking session", operationId = "getInventory", tags = "Inventory counts", security = @SecurityRequirement(name = "bearerAuth"))
	@GetMapping("/{inventoryId}")
	public InventoryResponse get(
			@AuthenticationPrincipal AuthenticatedUser principal,
			@PathVariable String enterpriseId,
			@PathVariable String storeId,
			@PathVariable String inventoryId) {

		return inventoryService.get(principal, enterpriseId, storeId, inventoryId);
	}

	@Operation(summary = "Update a stocktaking session", operationId = "updateInventory", tags = "Inventory counts", security = @SecurityRequirement(name = "bearerAuth"))
	@PutMapping("/{inventoryId}")
	public InventoryResponse update(
			@AuthenticationPrincipal AuthenticatedUser principal,
			@PathVariable String enterpriseId,
			@PathVariable String storeId,
			@PathVariable String inventoryId,
			@Valid @RequestBody UpdateInventoryRequest request) {

		return inventoryService.update(
				principal, enterpriseId, storeId, inventoryId, request);
	}

	@Operation(summary = "Start a stocktaking session", operationId = "startInventory", tags = "Inventory counts", security = @SecurityRequirement(name = "bearerAuth"))
	@PostMapping("/{inventoryId}/start")
	public InventoryResponse start(
			@AuthenticationPrincipal AuthenticatedUser principal,
			@PathVariable String enterpriseId,
			@PathVariable String storeId,
			@PathVariable String inventoryId) {

		return inventoryService.start(principal, enterpriseId, storeId, inventoryId);
	}

	@Operation(summary = "Complete a stocktaking session", description = "Posts each line's variance as a signed stock movement.", operationId = "completeInventory", tags = "Inventory counts", security = @SecurityRequirement(name = "bearerAuth"))
	@PostMapping("/{inventoryId}/complete")
	public InventoryResponse complete(
			@AuthenticationPrincipal AuthenticatedUser principal,
			@PathVariable String enterpriseId,
			@PathVariable String storeId,
			@PathVariable String inventoryId) {

		return inventoryService.complete(principal, enterpriseId, storeId, inventoryId);
	}

	@Operation(summary = "Cancel a stocktaking session", operationId = "cancelInventory", tags = "Inventory counts", security = @SecurityRequirement(name = "bearerAuth"))
	@PostMapping("/{inventoryId}/cancel")
	public InventoryResponse cancel(
			@AuthenticationPrincipal AuthenticatedUser principal,
			@PathVariable String enterpriseId,
			@PathVariable String storeId,
			@PathVariable String inventoryId) {

		return inventoryService.cancel(principal, enterpriseId, storeId, inventoryId);
	}

}
