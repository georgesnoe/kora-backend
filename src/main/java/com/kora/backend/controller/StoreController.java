package com.kora.backend.controller;

import com.kora.backend.dto.request.CreateStoreRequest;
import com.kora.backend.dto.request.UpdateStoreRequest;
import com.kora.backend.dto.response.ErrorResponse;
import com.kora.backend.dto.response.StoreResponse;
import com.kora.backend.security.AuthenticatedUser;
import com.kora.backend.service.StoreService;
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
@RequestMapping(value = "/api/enterprises/{enterpriseId}/stores", produces = MediaType.APPLICATION_JSON_VALUE)
@RequiredArgsConstructor
@Tag(name = "Stores", description = "Stores belonging to an enterprise.")
public class StoreController {

	private final StoreService storeService;

	@Operation(summary = "Create a store", description = "Creates a store inside an enterprise the caller owns or belongs to.", operationId = "createStore", tags = "Stores", security = @SecurityRequirement(name = "bearerAuth"))
	@ApiResponses({
			@ApiResponse(responseCode = "201", description = "Store created", content = @Content(schema = @Schema(implementation = StoreResponse.class))),
			@ApiResponse(responseCode = "400", description = "Request validation failed", content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
			@ApiResponse(responseCode = "401", description = "Missing or invalid access token", content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
			@ApiResponse(responseCode = "404", description = "Enterprise not found or not accessible", content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
	})
	@PostMapping
	public ResponseEntity<StoreResponse> create(
			@AuthenticationPrincipal AuthenticatedUser principal,
			@Parameter(description = "Enterprise identifier", required = true) @PathVariable String enterpriseId,
			@Valid @RequestBody CreateStoreRequest request) {

		return ResponseEntity.status(HttpStatus.CREATED)
				.body(storeService.create(principal, enterpriseId, request));
	}

	@Operation(summary = "List stores", description = "Returns the stores of an enterprise the caller owns or belongs to.", operationId = "listStores", tags = "Stores", security = @SecurityRequirement(name = "bearerAuth"))
	@ApiResponses({
			@ApiResponse(responseCode = "200", description = "Stores of the enterprise", content = @Content(array = @ArraySchema(schema = @Schema(implementation = StoreResponse.class)))),
			@ApiResponse(responseCode = "401", description = "Missing or invalid access token", content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
			@ApiResponse(responseCode = "404", description = "Enterprise not found or not accessible", content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
	})
	@GetMapping
	public List<StoreResponse> list(
			@AuthenticationPrincipal AuthenticatedUser principal,
			@Parameter(description = "Enterprise identifier", required = true) @PathVariable String enterpriseId) {

		return storeService.list(principal, enterpriseId);
	}

	@Operation(summary = "Get a store", description = "Returns one store of an enterprise the caller owns or belongs to.", operationId = "getStore", tags = "Stores", security = @SecurityRequirement(name = "bearerAuth"))
	@ApiResponses({
			@ApiResponse(responseCode = "200", description = "Store details", content = @Content(schema = @Schema(implementation = StoreResponse.class))),
			@ApiResponse(responseCode = "401", description = "Missing or invalid access token", content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
			@ApiResponse(responseCode = "404", description = "Enterprise or store not found or not accessible", content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
	})
	@GetMapping("/{storeId}")
	public StoreResponse get(
			@AuthenticationPrincipal AuthenticatedUser principal,
			@Parameter(description = "Enterprise identifier", required = true) @PathVariable String enterpriseId,
			@Parameter(description = "Store identifier", required = true) @PathVariable String storeId) {

		return storeService.get(principal, enterpriseId, storeId);
	}

	@Operation(summary = "Update a store", description = "Updates the optional name and/or location of a store. Omitted fields are left unchanged.", operationId = "updateStore", tags = "Stores", security = @SecurityRequirement(name = "bearerAuth"))
	@ApiResponses({
			@ApiResponse(responseCode = "200", description = "Store updated", content = @Content(schema = @Schema(implementation = StoreResponse.class))),
			@ApiResponse(responseCode = "400", description = "Request validation failed, or no field was provided", content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
			@ApiResponse(responseCode = "401", description = "Missing or invalid access token", content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
			@ApiResponse(responseCode = "404", description = "Enterprise or store not found or not accessible", content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
	})
	@PutMapping("/{storeId}")
	public StoreResponse update(
			@AuthenticationPrincipal AuthenticatedUser principal,
			@Parameter(description = "Enterprise identifier", required = true) @PathVariable String enterpriseId,
			@Parameter(description = "Store identifier", required = true) @PathVariable String storeId,
			@Valid @RequestBody UpdateStoreRequest request) {

		return storeService.update(principal, enterpriseId, storeId, request);
	}

	@Operation(summary = "Delete a store", description = "Deletes a store. The last remaining store of an enterprise cannot be deleted.", operationId = "deleteStore", tags = "Stores", security = @SecurityRequirement(name = "bearerAuth"))
	@ApiResponses({
			@ApiResponse(responseCode = "204", description = "Store deleted"),
			@ApiResponse(responseCode = "401", description = "Missing or invalid access token", content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
			@ApiResponse(responseCode = "404", description = "Enterprise or store not found or not accessible", content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
			@ApiResponse(responseCode = "409", description = "The store is the last store of the enterprise", content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
	})
	@DeleteMapping("/{storeId}")
	public ResponseEntity<Void> delete(
			@AuthenticationPrincipal AuthenticatedUser principal,
			@Parameter(description = "Enterprise identifier", required = true) @PathVariable String enterpriseId,
			@Parameter(description = "Store identifier", required = true) @PathVariable String storeId) {

		storeService.delete(principal, enterpriseId, storeId);
		return ResponseEntity.noContent().build();
	}

}
