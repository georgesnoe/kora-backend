package com.kora.backend.service;

import com.kora.backend.dto.request.CreateStoreRequest;
import com.kora.backend.dto.request.UpdateStoreRequest;
import com.kora.backend.dto.response.StoreResponse;
import com.kora.backend.entity.Enterprise;
import com.kora.backend.entity.Store;
import com.kora.backend.exception.BadRequestException;
import com.kora.backend.exception.ConflictException;
import com.kora.backend.exception.NotFoundException;
import com.kora.backend.repository.StoreRepository;
import com.kora.backend.security.AuthenticatedUser;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class StoreService {

	private final StoreRepository storeRepository;
	private final EnterpriseAccessService enterpriseAccessService;

	@Transactional
	public StoreResponse create(
			AuthenticatedUser principal,
			String enterpriseId,
			CreateStoreRequest request) {

		Enterprise enterprise = enterpriseAccessService.requireAccess(principal, enterpriseId);

		Store store = Store.builder()
				.name(normalizeOptionalName(request.name()))
				.location(normalizeLocation(request.location()))
				.enterprise(enterprise)
				.build();
		store.addUser(enterprise.getOwner());

		return StoreResponse.from(storeRepository.save(store));
	}

	@Transactional(readOnly = true)
	public List<StoreResponse> list(AuthenticatedUser principal, String enterpriseId) {
		enterpriseAccessService.requireAccess(principal, enterpriseId);

		return storeRepository.findAllByEnterpriseIdOrderByCreatedAtAsc(enterpriseId).stream()
				.map(StoreResponse::from)
				.toList();
	}

	@Transactional(readOnly = true)
	public StoreResponse get(
			AuthenticatedUser principal,
			String enterpriseId,
			String storeId) {

		return StoreResponse.from(requireStore(principal, enterpriseId, storeId));
	}

	@Transactional
	public StoreResponse update(
			AuthenticatedUser principal,
			String enterpriseId,
			String storeId,
			UpdateStoreRequest request) {

		Store store = requireStore(principal, enterpriseId, storeId);

		if (request.name() == null && request.location() == null) {
			throw new BadRequestException(
					"NOTHING_TO_UPDATE",
					"At least one of 'name' or 'location' must be provided");
		}

		if (request.name() != null) {
			store.setName(normalizeOptionalName(request.name()));
		}

		if (request.location() != null) {
			store.setLocation(normalizeLocation(request.location()));
		}

		return StoreResponse.from(storeRepository.save(store));
	}

	@Transactional
	public void delete(AuthenticatedUser principal, String enterpriseId, String storeId) {
		Store store = requireStore(principal, enterpriseId, storeId);

		if (storeRepository.countByEnterpriseId(enterpriseId) <= 1) {
			throw new ConflictException(
					"LAST_STORE",
					"An enterprise must have at least one store");
		}

		storeRepository.delete(store);
	}

	private Store requireStore(
			AuthenticatedUser principal,
			String enterpriseId,
			String storeId) {

		enterpriseAccessService.requireAccess(principal, enterpriseId);

		return storeRepository.findByIdAndEnterpriseId(storeId, enterpriseId)
				.orElseThrow(() -> new NotFoundException(
						"STORE_NOT_FOUND",
						"Store '" + storeId + "' was not found"));
	}

	private String normalizeOptionalName(String name) {
		if (name == null || name.isBlank()) {
			return null;
		}

		return name.trim();
	}

	private String normalizeLocation(String location) {
		String trimmed = location.trim();

		if (trimmed.isEmpty()) {
			throw new BadRequestException("INVALID_STORE_LOCATION", "Location is required");
		}

		return trimmed;
	}

}
