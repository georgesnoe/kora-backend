package com.kora.backend.service;

import com.kora.backend.entity.Enterprise;
import com.kora.backend.exception.EnterpriseNotFoundException;
import com.kora.backend.exception.ForbiddenException;
import com.kora.backend.exception.UnauthorizedException;
import com.kora.backend.repository.EnterpriseRepository;
import com.kora.backend.security.AuthenticatedUser;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class EnterpriseAccessService {

	private final EnterpriseRepository enterpriseRepository;

	@Transactional(readOnly = true)
	public Enterprise requireAccess(AuthenticatedUser principal, String enterpriseId) {
		return enterpriseRepository
				.findByIdOwnedByOrMemberOf(enterpriseId, currentUserId(principal))
				.orElseThrow(() -> new EnterpriseNotFoundException(enterpriseId));
	}

	@Transactional(readOnly = true)
	public Enterprise requireOwnership(AuthenticatedUser principal, String enterpriseId) {
		String userId = currentUserId(principal);
		Enterprise enterprise = enterpriseRepository
				.findByIdOwnedByOrMemberOf(enterpriseId, userId)
				.orElseThrow(() -> new EnterpriseNotFoundException(enterpriseId));

		if (!enterprise.getOwner().getId().equals(userId)) {
			throw new ForbiddenException(
					"ENTERPRISE_UPDATE_FORBIDDEN",
					"Only the owner of the enterprise can update it");
		}

		return enterprise;
	}

	public String currentUserId(AuthenticatedUser principal) {
		if (principal == null) {
			throw new UnauthorizedException("Authentication is required");
		}

		return principal.id();
	}

}
