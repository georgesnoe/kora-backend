package com.kora.backend.controller;

import com.kora.backend.dto.request.CreateTransferRequest;
import com.kora.backend.dto.request.UpdateTransferRequest;
import com.kora.backend.dto.response.ErrorResponse;
import com.kora.backend.dto.response.TransferResponse;
import com.kora.backend.security.AuthenticatedUser;
import com.kora.backend.service.TransferService;
import io.swagger.v3.oas.annotations.Operation;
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
@RequestMapping(value = "/api/enterprises/{enterpriseId}/transfers", produces = MediaType.APPLICATION_JSON_VALUE)
@RequiredArgsConstructor
@Tag(name = "Transfers", description = "Stock transfers between stores of an enterprise.")
public class TransferController {

	private final TransferService transferService;

	@Operation(summary = "Create a transfer", operationId = "createTransfer", tags = "Transfers", security = @SecurityRequirement(name = "bearerAuth"))
	@ApiResponses({
			@ApiResponse(responseCode = "201", description = "Transfer created in draft status", content = @Content(schema = @Schema(implementation = TransferResponse.class))),
			@ApiResponse(responseCode = "400", description = "Source and destination stores are identical", content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
			@ApiResponse(responseCode = "404", description = "Enterprise, store or variant not found", content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
	})
	@PostMapping
	public ResponseEntity<TransferResponse> create(
			@AuthenticationPrincipal AuthenticatedUser principal,
			@PathVariable String enterpriseId,
			@Valid @RequestBody CreateTransferRequest request) {

		return ResponseEntity.status(HttpStatus.CREATED)
				.body(transferService.create(principal, enterpriseId, request));
	}

	@Operation(summary = "List transfers", operationId = "listTransfers", tags = "Transfers", security = @SecurityRequirement(name = "bearerAuth"))
	@GetMapping
	public List<TransferResponse> list(
			@AuthenticationPrincipal AuthenticatedUser principal,
			@PathVariable String enterpriseId) {

		return transferService.list(principal, enterpriseId);
	}

	@Operation(summary = "Get a transfer", operationId = "getTransfer", tags = "Transfers", security = @SecurityRequirement(name = "bearerAuth"))
	@GetMapping("/{transferId}")
	public TransferResponse get(
			@AuthenticationPrincipal AuthenticatedUser principal,
			@PathVariable String enterpriseId,
			@PathVariable String transferId) {

		return transferService.get(principal, enterpriseId, transferId);
	}

	@Operation(summary = "Update a draft transfer", operationId = "updateTransfer", tags = "Transfers", security = @SecurityRequirement(name = "bearerAuth"))
	@PutMapping("/{transferId}")
	public TransferResponse update(
			@AuthenticationPrincipal AuthenticatedUser principal,
			@PathVariable String enterpriseId,
			@PathVariable String transferId,
			@Valid @RequestBody UpdateTransferRequest request) {

		return transferService.update(principal, enterpriseId, transferId, request);
	}

	@Operation(summary = "Ship a transfer", description = "Debits the source store stock and marks the transfer as in transit.", operationId = "shipTransfer", tags = "Transfers", security = @SecurityRequirement(name = "bearerAuth"))
	@PostMapping("/{transferId}/ship")
	public TransferResponse ship(
			@AuthenticationPrincipal AuthenticatedUser principal,
			@PathVariable String enterpriseId,
			@PathVariable String transferId) {

		return transferService.ship(principal, enterpriseId, transferId);
	}

	@Operation(summary = "Complete a transfer", description = "Credits the destination store stock and closes the transfer.", operationId = "completeTransfer", tags = "Transfers", security = @SecurityRequirement(name = "bearerAuth"))
	@PostMapping("/{transferId}/complete")
	public TransferResponse complete(
			@AuthenticationPrincipal AuthenticatedUser principal,
			@PathVariable String enterpriseId,
			@PathVariable String transferId) {

		return transferService.complete(principal, enterpriseId, transferId);
	}

	@Operation(summary = "Cancel a transfer", description = "Cancels a draft or in-transit transfer; an in-transit transfer returns stock to the source store.", operationId = "cancelTransfer", tags = "Transfers", security = @SecurityRequirement(name = "bearerAuth"))
	@PostMapping("/{transferId}/cancel")
	public TransferResponse cancel(
			@AuthenticationPrincipal AuthenticatedUser principal,
			@PathVariable String enterpriseId,
			@PathVariable String transferId) {

		return transferService.cancel(principal, enterpriseId, transferId);
	}

}
