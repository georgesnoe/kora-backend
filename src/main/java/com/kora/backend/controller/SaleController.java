package com.kora.backend.controller;

import com.kora.backend.dto.request.CreateSaleRequest;
import com.kora.backend.dto.request.UpdateSaleRequest;
import com.kora.backend.dto.response.ErrorResponse;
import com.kora.backend.dto.response.SaleResponse;
import com.kora.backend.security.AuthenticatedUser;
import com.kora.backend.service.SaleService;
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
@RequestMapping(value = "/api/enterprises/{enterpriseId}/stores/{storeId}/sales", produces = MediaType.APPLICATION_JSON_VALUE)
@RequiredArgsConstructor
@Tag(name = "Sales", description = "Store sales, line items and fulfilment.")
public class SaleController {

	private final SaleService saleService;

	@Operation(summary = "Create a sale", operationId = "createSale", tags = "Sales", security = @SecurityRequirement(name = "bearerAuth"))
	@ApiResponses({
			@ApiResponse(responseCode = "201", description = "Sale created in draft status", content = @Content(schema = @Schema(implementation = SaleResponse.class))),
			@ApiResponse(responseCode = "404", description = "Enterprise, store or variant not found", content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
			@ApiResponse(responseCode = "409", description = "Sale reference already exists", content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
	})
	@PostMapping
	public ResponseEntity<SaleResponse> create(
			@AuthenticationPrincipal AuthenticatedUser principal,
			@PathVariable String enterpriseId,
			@PathVariable String storeId,
			@Valid @RequestBody CreateSaleRequest request) {

		return ResponseEntity.status(HttpStatus.CREATED)
				.body(saleService.create(principal, enterpriseId, storeId, request));
	}

	@Operation(summary = "List sales of an enterprise", operationId = "listSales", tags = "Sales", security = @SecurityRequirement(name = "bearerAuth"))
	@GetMapping
	public List<SaleResponse> list(
			@AuthenticationPrincipal AuthenticatedUser principal,
			@PathVariable String enterpriseId,
			@PathVariable String storeId) {

		return saleService.listByStore(principal, enterpriseId, storeId);
	}

	@Operation(summary = "Get a sale", operationId = "getSale", tags = "Sales", security = @SecurityRequirement(name = "bearerAuth"))
	@GetMapping("/{saleId}")
	public SaleResponse get(
			@AuthenticationPrincipal AuthenticatedUser principal,
			@PathVariable String enterpriseId,
			@PathVariable String storeId,
			@PathVariable String saleId) {

		return saleService.get(principal, enterpriseId, storeId, saleId);
	}

	@Operation(summary = "Update a draft sale", operationId = "updateSale", tags = "Sales", security = @SecurityRequirement(name = "bearerAuth"))
	@PutMapping("/{saleId}")
	public SaleResponse update(
			@AuthenticationPrincipal AuthenticatedUser principal,
			@PathVariable String enterpriseId,
			@PathVariable String storeId,
			@PathVariable String saleId,
			@Valid @RequestBody UpdateSaleRequest request) {

		return saleService.update(principal, enterpriseId, storeId, saleId, request);
	}

	@Operation(summary = "Complete a sale", description = "Debits stock, consumes tracked batches/serials and marks the sale as completed.", operationId = "completeSale", tags = "Sales", security = @SecurityRequirement(name = "bearerAuth"))
	@ApiResponses({
			@ApiResponse(responseCode = "200", description = "Sale completed", content = @Content(schema = @Schema(implementation = SaleResponse.class))),
			@ApiResponse(responseCode = "400", description = "Invalid status or insufficient stock", content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
			@ApiResponse(responseCode = "404", description = "Sale or stock not found", content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
	})
	@PostMapping("/{saleId}/complete")
	public SaleResponse complete(
			@AuthenticationPrincipal AuthenticatedUser principal,
			@PathVariable String enterpriseId,
			@PathVariable String storeId,
			@PathVariable String saleId) {

		return saleService.complete(principal, enterpriseId, storeId, saleId);
	}

	@Operation(summary = "Cancel a draft sale", operationId = "cancelSale", tags = "Sales", security = @SecurityRequirement(name = "bearerAuth"))
	@PostMapping("/{saleId}/cancel")
	public SaleResponse cancel(
			@AuthenticationPrincipal AuthenticatedUser principal,
			@PathVariable String enterpriseId,
			@PathVariable String storeId,
			@PathVariable String saleId) {

		return saleService.cancel(principal, enterpriseId, storeId, saleId);
	}

	@Operation(summary = "Refund a completed sale", description = "Restocks the sold items and marks the sale as refunded.", operationId = "refundSale", tags = "Sales", security = @SecurityRequirement(name = "bearerAuth"))
	@PostMapping("/{saleId}/refund")
	public SaleResponse refund(
			@AuthenticationPrincipal AuthenticatedUser principal,
			@PathVariable String enterpriseId,
			@PathVariable String storeId,
			@PathVariable String saleId) {

		return saleService.refund(principal, enterpriseId, storeId, saleId);
	}

}
