package com.kora.backend.controller;

import com.kora.backend.dto.request.CreateEnterpriseRequest;
import com.kora.backend.dto.request.UpdateEnterpriseRequest;
import com.kora.backend.dto.response.EnterpriseResponse;
import com.kora.backend.dto.response.ErrorResponse;
import com.kora.backend.security.AuthenticatedUser;
import com.kora.backend.service.EnterpriseService;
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
@RequestMapping(value = "/api/enterprises", produces = MediaType.APPLICATION_JSON_VALUE)
@RequiredArgsConstructor
@Tag(name = "Enterprises", description = "Create and manage enterprises owned by or shared with the authenticated user.")
public class EnterpriseController {

	private final EnterpriseService enterpriseService;

	@Operation(summary = "Create an enterprise", description = "Creates an enterprise owned by the authenticated caller, together with at least one store. The caller is also added as a member of the enterprise and of each created store.", operationId = "createEnterprise", tags = "Enterprises", security = @SecurityRequirement(name = "bearerAuth"))
	@ApiResponses({
			@ApiResponse(responseCode = "201", description = "Enterprise created", content = @Content(schema = @Schema(implementation = EnterpriseResponse.class))),
			@ApiResponse(responseCode = "400", description = "Request validation failed", content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
			@ApiResponse(responseCode = "401", description = "Missing or invalid access token", content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
	})
	@PostMapping
	public ResponseEntity<EnterpriseResponse> create(
			@AuthenticationPrincipal AuthenticatedUser principal,
			@Valid @RequestBody CreateEnterpriseRequest request) {

		return ResponseEntity.status(HttpStatus.CREATED)
				.body(enterpriseService.create(principal, request));
	}

	@Operation(summary = "List my enterprises", description = "Returns every enterprise the authenticated caller owns or is a member of, sorted by name.", operationId = "listEnterprises", tags = "Enterprises", security = @SecurityRequirement(name = "bearerAuth"))
	@ApiResponses({
			@ApiResponse(responseCode = "200", description = "Enterprises owned by or shared with the caller", content = @Content(array = @ArraySchema(schema = @Schema(implementation = EnterpriseResponse.class)))),
			@ApiResponse(responseCode = "401", description = "Missing or invalid access token", content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
	})
	@GetMapping
	public List<EnterpriseResponse> list(@AuthenticationPrincipal AuthenticatedUser principal) {
		return enterpriseService.list(principal);
	}

	@Operation(summary = "Get an enterprise", description = "Returns an enterprise the authenticated caller owns or is a member of. Enterprises the caller cannot access are reported as not found.", operationId = "getEnterprise", tags = "Enterprises", security = @SecurityRequirement(name = "bearerAuth"))
	@ApiResponses({
			@ApiResponse(responseCode = "200", description = "Enterprise details", content = @Content(schema = @Schema(implementation = EnterpriseResponse.class))),
			@ApiResponse(responseCode = "401", description = "Missing or invalid access token", content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
			@ApiResponse(responseCode = "404", description = "Enterprise not found or not accessible to the caller", content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
	})
	@GetMapping("/{id}")
	public EnterpriseResponse get(
			@AuthenticationPrincipal AuthenticatedUser principal,
			@Parameter(description = "Enterprise identifier", example = "bd8f8f95-5a27-4a6d-9e6b-0f6c3f2b49a1", required = true) @PathVariable String id) {

		return enterpriseService.get(principal, id);
	}

	@Operation(summary = "Update an enterprise", description = "Updates the name and/or currency of an enterprise owned by the authenticated caller. Omitted fields are left unchanged. Members who do not own the enterprise cannot update it.", operationId = "updateEnterprise", tags = "Enterprises", security = @SecurityRequirement(name = "bearerAuth"))
	@ApiResponses({
			@ApiResponse(responseCode = "200", description = "Enterprise updated", content = @Content(schema = @Schema(implementation = EnterpriseResponse.class))),
			@ApiResponse(responseCode = "400", description = "Request validation failed, or no field was provided", content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
			@ApiResponse(responseCode = "401", description = "Missing or invalid access token", content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
			@ApiResponse(responseCode = "403", description = "The caller is a member but not the owner of the enterprise", content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
			@ApiResponse(responseCode = "404", description = "Enterprise not found or not accessible to the caller", content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
	})
	@PutMapping("/{id}")
	public EnterpriseResponse update(
			@AuthenticationPrincipal AuthenticatedUser principal,
			@Parameter(description = "Enterprise identifier", example = "bd8f8f95-5a27-4a6d-9e6b-0f6c3f2b49a1", required = true) @PathVariable String id,
			@Valid @RequestBody UpdateEnterpriseRequest request) {

		return enterpriseService.update(principal, id, request);
	}

}
