package com.kora.backend.service;

import com.kora.backend.dto.request.CreateStoreRequest;
import com.kora.backend.dto.response.StoreResponse;
import com.kora.backend.entity.Enterprise;
import com.kora.backend.entity.Store;
import com.kora.backend.entity.User;
import com.kora.backend.exception.ConflictException;
import com.kora.backend.repository.StoreRepository;
import com.kora.backend.security.AuthenticatedUser;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class StoreServiceTest {

	private static final Instant NOW = Instant.parse("2026-11-28T09:00:00Z");
	private static final AuthenticatedUser PRINCIPAL = new AuthenticatedUser(
			"user-1", "owner@example.com", "session-1");

	@Mock
	private StoreRepository storeRepository;

	@Mock
	private EnterpriseAccessService enterpriseAccessService;

	@InjectMocks
	private StoreService storeService;

	@Test
	void createsStoreWithOptionalNameNormalized() {
		Enterprise enterprise = enterprise();
		when(enterpriseAccessService.requireAccess(PRINCIPAL, "enterprise-1"))
				.thenReturn(enterprise);
		when(storeRepository.save(any(Store.class))).thenAnswer(invocation -> {
			Store store = invocation.getArgument(0);
			store.setId("store-1");
			store.setCreatedAt(NOW);
			store.setUpdatedAt(NOW);
			return store;
		});

		StoreResponse response = storeService.create(
				PRINCIPAL,
				"enterprise-1",
				new CreateStoreRequest("   ", "  Lomé, Togo  "));

		assertThat(response.id()).isEqualTo("store-1");
		assertThat(response.enterpriseId()).isEqualTo("enterprise-1");
		assertThat(response.name()).isNull();
		assertThat(response.location()).isEqualTo("Lomé, Togo");
	}

	@Test
	void preventsDeletingTheLastStoreOfAnEnterprise() {
		Store store = store();
		when(storeRepository.findByIdAndEnterpriseId("store-1", "enterprise-1"))
				.thenReturn(Optional.of(store));
		when(storeRepository.countByEnterpriseId("enterprise-1")).thenReturn(1L);

		assertThatThrownBy(() -> storeService.delete(PRINCIPAL, "enterprise-1", "store-1"))
				.isInstanceOf(ConflictException.class)
				.hasMessage("An enterprise must have at least one store");

		verify(storeRepository, never()).delete(any(Store.class));
	}

	@Test
	void deletesStoreWhenAnotherRemains() {
		Store store = store();
		when(storeRepository.findByIdAndEnterpriseId("store-1", "enterprise-1"))
				.thenReturn(Optional.of(store));
		when(storeRepository.countByEnterpriseId("enterprise-1")).thenReturn(2L);

		storeService.delete(PRINCIPAL, "enterprise-1", "store-1");

		verify(storeRepository).delete(store);
	}

	private Enterprise enterprise() {
		User owner = User.builder()
				.name("Owner")
				.email("owner@example.com")
				.emailVerified(true)
				.build();
		owner.setId("user-1");

		Enterprise enterprise = Enterprise.builder()
				.name("Kora Retail")
				.currency("XOF")
				.owner(owner)
				.build();
		enterprise.setId("enterprise-1");
		return enterprise;
	}

	private Store store() {
		Store store = Store.builder()
				.name("Downtown")
				.location("Lomé, Togo")
				.enterprise(enterprise())
				.build();
		store.setId("store-1");
		return store;
	}

}
