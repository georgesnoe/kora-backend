package com.kora.backend.service;

import com.kora.backend.dto.request.CreateEnterpriseRequest;
import com.kora.backend.dto.request.CreateStoreRequest;
import com.kora.backend.dto.request.UpdateEnterpriseRequest;
import com.kora.backend.dto.response.EnterpriseResponse;
import com.kora.backend.dto.response.StoreResponse;
import com.kora.backend.entity.Enterprise;
import com.kora.backend.entity.Store;
import com.kora.backend.entity.User;
import com.kora.backend.exception.BadRequestException;
import com.kora.backend.exception.EnterpriseNotFoundException;
import com.kora.backend.exception.ForbiddenException;
import com.kora.backend.repository.EnterpriseRepository;
import com.kora.backend.repository.UserRepository;
import com.kora.backend.security.AuthenticatedUser;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class EnterpriseServiceTest {

	private static final Instant NOW = Instant.parse("2026-11-14T09:00:00Z");
	private static final AuthenticatedUser PRINCIPAL = new AuthenticatedUser(
			"user-1", "owner@example.com", "session-1");

	@Mock
	private EnterpriseRepository enterpriseRepository;

	@Mock
	private UserRepository userRepository;

	@Mock
	private EnterpriseAccessService enterpriseAccessService;

	@InjectMocks
	private EnterpriseService enterpriseService;

	@BeforeEach
	void setUp() {
		lenient().when(enterpriseAccessService.currentUserId(PRINCIPAL)).thenReturn("user-1");
	}

	@Test
	void createsEnterpriseAndAddsOwnerAsMember() {
		User owner = user("user-1", "Owner");
		when(userRepository.findById("user-1")).thenReturn(Optional.of(owner));
		when(enterpriseRepository.save(any(Enterprise.class))).thenAnswer(invocation -> {
			Enterprise enterprise = invocation.getArgument(0);
			enterprise.setId("enterprise-1");
			enterprise.setCreatedAt(NOW);
			enterprise.setUpdatedAt(NOW);

			int index = 0;
			for (Store store : enterprise.getStores()) {
				store.setId("store-" + (++index));
				store.setCreatedAt(NOW.plusSeconds(index));
				store.setUpdatedAt(NOW.plusSeconds(index));
			}

			return enterprise;
		});

		EnterpriseResponse response = enterpriseService.create(
				PRINCIPAL,
				new CreateEnterpriseRequest(
						"  Kora Retail  ",
						"xof",
						List.of(new CreateStoreRequest("Downtown", "  Lomé, Togo  "))));

		assertThat(response.id()).isEqualTo("enterprise-1");
		assertThat(response.name()).isEqualTo("Kora Retail");
		assertThat(response.currency()).isEqualTo("XOF");
		assertThat(response.ownerId()).isEqualTo("user-1");
		assertThat(response.stores()).extracting(StoreResponse::name)
				.containsExactly("Downtown");
		assertThat(response.stores()).extracting(StoreResponse::location)
				.containsExactly("Lomé, Togo");

		ArgumentCaptor<Enterprise> captor = ArgumentCaptor.forClass(Enterprise.class);
		verify(enterpriseRepository).save(captor.capture());
		assertThat(captor.getValue().getOwner()).isSameAs(owner);
		assertThat(captor.getValue().getUsers()).containsExactly(owner);
		assertThat(captor.getValue().getStores()).hasSize(1);
		assertThat(captor.getValue().getStores().iterator().next().getUsers())
				.containsExactly(owner);
	}

	@Test
	void rejectsEnterpriseWithoutAnyStore() {
		User owner = user("user-1", "Owner");
		when(userRepository.findById("user-1")).thenReturn(Optional.of(owner));

		assertThatThrownBy(() -> enterpriseService.create(
				PRINCIPAL,
				new CreateEnterpriseRequest("Kora Retail", "XOF", List.of())))
				.isInstanceOf(BadRequestException.class)
				.hasMessage("An enterprise must have at least one store");

		verify(enterpriseRepository, never()).save(any(Enterprise.class));
	}

	@Test
	void listsEnterprisesOwnedByOrSharedWithUser() {
		User owner = user("user-1", "Owner");
		Enterprise first = enterprise("enterprise-1", "Alpha", "XOF", owner);
		Enterprise second = enterprise("enterprise-2", "Beta", "EUR", owner);
		when(enterpriseRepository.findAllOwnedByOrMemberOf("user-1"))
				.thenReturn(List.of(first, second));

		List<EnterpriseResponse> responses = enterpriseService.list(PRINCIPAL);

		assertThat(responses).extracting((response) -> response.name())
				.containsExactly("Alpha", "Beta");
	}

	@Test
	void returnsAccessibleEnterprise() {
		User owner = user("user-1", "Owner");
		Enterprise enterprise = enterprise("enterprise-1", "Kora Retail", "XOF", owner);
		when(enterpriseAccessService.requireAccess(PRINCIPAL, "enterprise-1"))
				.thenReturn(enterprise);

		EnterpriseResponse response = enterpriseService.get(PRINCIPAL, "enterprise-1");

		assertThat(response.id()).isEqualTo("enterprise-1");
		assertThat(response.name()).isEqualTo("Kora Retail");
	}

	@Test
	void reportsInaccessibleEnterpriseAsNotFound() {
		when(enterpriseAccessService.requireAccess(PRINCIPAL, "enterprise-1"))
				.thenThrow(new EnterpriseNotFoundException("enterprise-1"));

		assertThatThrownBy(() -> enterpriseService.get(PRINCIPAL, "enterprise-1"))
				.isInstanceOf(EnterpriseNotFoundException.class)
				.hasMessage("Enterprise 'enterprise-1' was not found");
	}

	@Test
	void ownerCanUpdateNameAndCurrency() {
		User owner = user("user-1", "Owner");
		Enterprise enterprise = enterprise("enterprise-1", "Kora Retail", "XOF", owner);
		when(enterpriseAccessService.requireAccess(PRINCIPAL, "enterprise-1"))
				.thenReturn(enterprise);
		when(enterpriseRepository.save(enterprise)).thenReturn(enterprise);

		EnterpriseResponse response = enterpriseService.update(
				PRINCIPAL,
				"enterprise-1",
				new UpdateEnterpriseRequest("  Kora Group  ", "eur"));

		assertThat(response.name()).isEqualTo("Kora Group");
		assertThat(response.currency()).isEqualTo("EUR");
	}

	@Test
	void memberWhoDoesNotOwnEnterpriseCannotUpdateIt() {
		User owner = user("user-2", "Another Owner");
		Enterprise enterprise = enterprise("enterprise-1", "Kora Retail", "XOF", owner);
		when(enterpriseAccessService.requireAccess(PRINCIPAL, "enterprise-1"))
				.thenReturn(enterprise);

		assertThatThrownBy(() -> enterpriseService.update(
				PRINCIPAL,
				"enterprise-1",
				new UpdateEnterpriseRequest("New name", null)))
				.isInstanceOf(ForbiddenException.class)
				.hasMessage("Only the owner of the enterprise can update it");

		verify(enterpriseRepository, never()).save(any(Enterprise.class));
	}

	@Test
	void rejectsUpdateWithoutAnyField() {
		User owner = user("user-1", "Owner");
		Enterprise enterprise = enterprise("enterprise-1", "Kora Retail", "XOF", owner);
		when(enterpriseAccessService.requireAccess(PRINCIPAL, "enterprise-1"))
				.thenReturn(enterprise);

		assertThatThrownBy(() -> enterpriseService.update(
				PRINCIPAL,
				"enterprise-1",
				new UpdateEnterpriseRequest(null, null)))
				.isInstanceOf(BadRequestException.class)
				.hasMessage("At least one of 'name' or 'currency' must be provided");

		verify(enterpriseRepository, never()).save(any(Enterprise.class));
	}

	private User user(String id, String name) {
		User user = User.builder()
				.name(name)
				.email(id + "@example.com")
				.emailVerified(true)
				.build();
		user.setId(id);
		return user;
	}

	private Enterprise enterprise(String id, String name, String currency, User owner) {
		Enterprise enterprise = Enterprise.builder()
				.name(name)
				.currency(currency)
				.owner(owner)
				.build();
		enterprise.setId(id);
		enterprise.setCreatedAt(NOW);
		enterprise.setUpdatedAt(NOW);
		return enterprise;
	}

}
