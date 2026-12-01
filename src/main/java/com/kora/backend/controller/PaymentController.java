package com.kora.backend.controller;

import com.kora.backend.dto.request.CreatePaymentRequest;
import com.kora.backend.dto.response.ErrorResponse;
import com.kora.backend.dto.response.PaymentResponse;
import com.kora.backend.security.AuthenticatedUser;
import com.kora.backend.service.PaymentService;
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
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Validated
@RestController
@RequestMapping(value = "/api/enterprises/{enterpriseId}/stores/{storeId}/sales/{saleId}/payments", produces = MediaType.APPLICATION_JSON_VALUE)
@RequiredArgsConstructor
@Tag(name = "Payments", description = "Payments received against completed sales.")
public class PaymentController {

	private final PaymentService paymentService;

	@Operation(summary = "Record a payment", operationId = "createPayment", tags = "Payments", security = @SecurityRequirement(name = "bearerAuth"))
	@ApiResponses({
			@ApiResponse(responseCode = "201", description = "Payment recorded", content = @Content(schema = @Schema(implementation = PaymentResponse.class))),
			@ApiResponse(responseCode = "400", description = "Sale is not completed, or payment would exceed the sale total", content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
			@ApiResponse(responseCode = "404", description = "Sale not found", content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
	})
	@PostMapping
	public ResponseEntity<PaymentResponse> create(
			@AuthenticationPrincipal AuthenticatedUser principal,
			@PathVariable String enterpriseId,
			@PathVariable String storeId,
			@PathVariable String saleId,
			@Valid @RequestBody CreatePaymentRequest request) {

		return ResponseEntity.status(HttpStatus.CREATED)
				.body(paymentService.create(principal, enterpriseId, storeId, saleId, request));
	}

	@Operation(summary = "List payments of a sale", operationId = "listPayments", tags = "Payments", security = @SecurityRequirement(name = "bearerAuth"))
	@GetMapping
	public List<PaymentResponse> list(
			@AuthenticationPrincipal AuthenticatedUser principal,
			@PathVariable String enterpriseId,
			@PathVariable String storeId,
			@PathVariable String saleId) {

		return paymentService.list(principal, enterpriseId, storeId, saleId);
	}

	@Operation(summary = "Get a payment", operationId = "getPayment", tags = "Payments", security = @SecurityRequirement(name = "bearerAuth"))
	@GetMapping("/{paymentId}")
	public PaymentResponse get(
			@AuthenticationPrincipal AuthenticatedUser principal,
			@PathVariable String enterpriseId,
			@PathVariable String storeId,
			@PathVariable String saleId,
			@PathVariable String paymentId) {

		return paymentService.get(principal, enterpriseId, storeId, saleId, paymentId);
	}

	@Operation(summary = "Delete a payment", operationId = "deletePayment", tags = "Payments", security = @SecurityRequirement(name = "bearerAuth"))
	@DeleteMapping("/{paymentId}")
	public ResponseEntity<Void> delete(
			@AuthenticationPrincipal AuthenticatedUser principal,
			@PathVariable String enterpriseId,
			@PathVariable String storeId,
			@PathVariable String saleId,
			@PathVariable String paymentId) {

		paymentService.delete(principal, enterpriseId, storeId, saleId, paymentId);
		return ResponseEntity.noContent().build();
	}

}
