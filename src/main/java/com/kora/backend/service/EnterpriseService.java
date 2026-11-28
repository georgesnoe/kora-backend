package com.kora.backend.service;

import com.kora.backend.dto.request.CreateEnterpriseRequest;
import com.kora.backend.dto.request.CreateStoreRequest;
import com.kora.backend.dto.request.UpdateEnterpriseRequest;
import com.kora.backend.dto.response.EnterpriseResponse;
import com.kora.backend.entity.Enterprise;
import com.kora.backend.entity.Store;
import com.kora.backend.entity.User;
import com.kora.backend.exception.BadRequestException;
import com.kora.backend.exception.ForbiddenException;
import com.kora.backend.exception.UnauthorizedException;
import com.kora.backend.repository.EnterpriseRepository;
import com.kora.backend.repository.UserRepository;
import com.kora.backend.security.AuthenticatedUser;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;

@Service
@RequiredArgsConstructor
public class EnterpriseService {

	private static final int MIN_NAME_LENGTH = 2;
	private static final int MAX_NAME_LENGTH = 255;

	private final EnterpriseRepository enterpriseRepository;
	private final UserRepository userRepository;
	private final EnterpriseAccessService enterpriseAccessService;

	@Transactional
	public EnterpriseResponse create(AuthenticatedUser principal, CreateEnterpriseRequest request) {
		User owner = currentUser(principal);

		if (request.stores() == null || request.stores().isEmpty()) {
			throw new BadRequestException(
					"AT_LEAST_ONE_STORE_REQUIRED",
					"An enterprise must have at least one store");
		}

		Enterprise enterprise = Enterprise.builder()
				.name(normalizeName(request.name()))
				.currency(normalizeCurrency(request.currency()))
				.owner(owner)
				.build();

		enterprise.addUser(owner);

		for (CreateStoreRequest storeRequest : request.stores()) {
			Store store = Store.builder()
					.name(normalizeOptionalName(storeRequest.name()))
					.location(storeRequest.location().trim())
					.build();
			store.addUser(owner);
			enterprise.addStore(store);
		}

		return EnterpriseResponse.from(enterpriseRepository.save(enterprise));
	}

	@Transactional(readOnly = true)
	public List<EnterpriseResponse> list(AuthenticatedUser principal) {
		return enterpriseRepository.findAllOwnedByOrMemberOf(currentUserId(principal)).stream()
				.map(EnterpriseResponse::from)
				.toList();
	}

	@Transactional(readOnly = true)
	public EnterpriseResponse get(AuthenticatedUser principal, String id) {
		return EnterpriseResponse.from(enterpriseAccessService.requireAccess(principal, id));
	}

	@Transactional
	public EnterpriseResponse update(
			AuthenticatedUser principal,
			String id,
			UpdateEnterpriseRequest request) {

		String userId = currentUserId(principal);
		Enterprise enterprise = enterpriseAccessService.requireAccess(principal, id);

		if (!enterprise.getOwner().getId().equals(userId)) {
			throw new ForbiddenException(
					"ENTERPRISE_UPDATE_FORBIDDEN",
					"Only the owner of the enterprise can update it");
		}

		if (request.name() == null && request.currency() == null) {
			throw new BadRequestException(
					"NOTHING_TO_UPDATE",
					"At least one of 'name' or 'currency' must be provided");
		}

		if (request.name() != null) {
			enterprise.setName(normalizeName(request.name()));
		}

		if (request.currency() != null) {
			enterprise.setCurrency(normalizeCurrency(request.currency()));
		}

		return EnterpriseResponse.from(enterpriseRepository.save(enterprise));
	}

	private User currentUser(AuthenticatedUser principal) {
		return userRepository.findById(currentUserId(principal))
				.orElseThrow(() -> new UnauthorizedException(
						"The authenticated account no longer exists"));
	}

	private String currentUserId(AuthenticatedUser principal) {
		return enterpriseAccessService.currentUserId(principal);
	}

	private String normalizeName(String name) {
		String trimmed = name.trim();

		if (trimmed.length() < MIN_NAME_LENGTH || trimmed.length() > MAX_NAME_LENGTH) {
			throw new BadRequestException(
					"INVALID_ENTERPRISE_NAME",
					"Name must be between " + MIN_NAME_LENGTH + " and " + MAX_NAME_LENGTH + " characters");
		}

		return trimmed;
	}

	private String normalizeOptionalName(String name) {
		if (name == null || name.isBlank()) {
			return null;
		}

		return name.trim();
	}

	private String normalizeCurrency(String currency) {
		return currency.trim().toUpperCase(Locale.ROOT);
	}

}
