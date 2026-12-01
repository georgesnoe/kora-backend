package com.kora.backend.controller;

import com.kora.backend.dto.request.CreatePurchaseOrderRequest;
import com.kora.backend.dto.request.ReceivePurchaseOrderRequest;
import com.kora.backend.dto.request.UpdatePurchaseOrderRequest;
import com.kora.backend.dto.response.ErrorResponse;
import com.kora.backend.dto.response.PurchaseOrderResponse;
import com.kora.backend.security.AuthenticatedUser;
import com.kora.backend.service.PurchaseOrderService;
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
@RequestMapping(value = "/api/enterprises/{enterpriseId}/purchase-orders", produces = MediaType.APPLICATION_JSON_VALUE)
@RequiredArgsConstructor
@Tag(name = "Purchase orders", description = "Supplier orders and receipt of goods into stock.")
public class PurchaseOrderController {

	private final PurchaseOrderService orderService;

	@Operation(summary = "Create a purchase order", operationId = "createPurchaseOrder", tags = "Purchase orders", security = @SecurityRequirement(name = "bearerAuth"))
	@ApiResponses({
			@ApiResponse(responseCode = "201", description = "Purchase order created", content = @Content(schema = @Schema(implementation = PurchaseOrderResponse.class))),
			@ApiResponse(responseCode = "404", description = "Enterprise, supplier, store or variant not found", content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
			@ApiResponse(responseCode = "409", description = "Reference already exists", content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
	})
	@PostMapping
	public ResponseEntity<PurchaseOrderResponse> create(
			@AuthenticationPrincipal AuthenticatedUser principal,
			@PathVariable String enterpriseId,
			@Valid @RequestBody CreatePurchaseOrderRequest request) {

		return ResponseEntity.status(HttpStatus.CREATED)
				.body(orderService.create(principal, enterpriseId, request));
	}

	@Operation(summary = "List purchase orders", operationId = "listPurchaseOrders", tags = "Purchase orders", security = @SecurityRequirement(name = "bearerAuth"))
	@GetMapping
	public List<PurchaseOrderResponse> list(
			@AuthenticationPrincipal AuthenticatedUser principal,
			@PathVariable String enterpriseId) {

		return orderService.list(principal, enterpriseId);
	}

	@Operation(summary = "Get a purchase order", operationId = "getPurchaseOrder", tags = "Purchase orders", security = @SecurityRequirement(name = "bearerAuth"))
	@GetMapping("/{orderId}")
	public PurchaseOrderResponse get(
			@AuthenticationPrincipal AuthenticatedUser principal,
			@PathVariable String enterpriseId,
			@PathVariable String orderId) {

		return orderService.get(principal, enterpriseId, orderId);
	}

	@Operation(summary = "Update a draft purchase order", operationId = "updatePurchaseOrder", tags = "Purchase orders", security = @SecurityRequirement(name = "bearerAuth"))
	@PutMapping("/{orderId}")
	public PurchaseOrderResponse update(
			@AuthenticationPrincipal AuthenticatedUser principal,
			@PathVariable String enterpriseId,
			@PathVariable String orderId,
			@Valid @RequestBody UpdatePurchaseOrderRequest request) {

		return orderService.update(principal, enterpriseId, orderId, request);
	}

	@Operation(summary = "Send a purchase order", operationId = "sendPurchaseOrder", tags = "Purchase orders", security = @SecurityRequirement(name = "bearerAuth"))
	@PostMapping("/{orderId}/send")
	public PurchaseOrderResponse send(
			@AuthenticationPrincipal AuthenticatedUser principal,
			@PathVariable String enterpriseId,
			@PathVariable String orderId) {

		return orderService.send(principal, enterpriseId, orderId);
	}

	@Operation(summary = "Receive goods against a purchase order", description = "Each receipt increases the receiving store's stock, records an IN movement and updates the weighted average cost.", operationId = "receivePurchaseOrder", tags = "Purchase orders", security = @SecurityRequirement(name = "bearerAuth"))
	@ApiResponses({
			@ApiResponse(responseCode = "200", description = "Goods received", content = @Content(schema = @Schema(implementation = PurchaseOrderResponse.class))),
			@ApiResponse(responseCode = "400", description = "Invalid status or quantity exceeds the remaining quantity", content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
			@ApiResponse(responseCode = "404", description = "Purchase order or line not found", content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
	})
	@PostMapping("/{orderId}/receive")
	public PurchaseOrderResponse receive(
			@AuthenticationPrincipal AuthenticatedUser principal,
			@PathVariable String enterpriseId,
			@PathVariable String orderId,
			@Valid @RequestBody ReceivePurchaseOrderRequest request) {

		return orderService.receive(principal, enterpriseId, orderId, request);
	}

	@Operation(summary = "Cancel a purchase order", operationId = "cancelPurchaseOrder", tags = "Purchase orders", security = @SecurityRequirement(name = "bearerAuth"))
	@PostMapping("/{orderId}/cancel")
	public PurchaseOrderResponse cancel(
			@AuthenticationPrincipal AuthenticatedUser principal,
			@PathVariable String enterpriseId,
			@PathVariable String orderId) {

		return orderService.cancel(principal, enterpriseId, orderId);
	}

}
