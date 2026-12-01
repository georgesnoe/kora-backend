package com.kora.backend.service;

import com.kora.backend.dto.request.CreateSupplierRequest;
import com.kora.backend.dto.response.SupplierResponse;
import com.kora.backend.entity.Enterprise;
import com.kora.backend.entity.Supplier;
import com.kora.backend.exception.ConflictException;
import com.kora.backend.repository.PurchaseOrderRepository;
import com.kora.backend.repository.SupplierRepository;
import com.kora.backend.security.AuthenticatedUser;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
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
class SupplierServiceTest {

	private static final Instant NOW = Instant.parse("2026-11-28T10:00:00Z");
	private static final AuthenticatedUser PRINCIPAL = new AuthenticatedUser(
			"user-1", "owner@example.com", "session-1");

	@Mock
	private SupplierRepository supplierRepository;

	@Mock
	private PurchaseOrderRepository purchaseOrderRepository;

	@Mock
	private EnterpriseAccessService enterpriseAccessService;

	@InjectMocks
	private SupplierService supplierService;

	@Test
	void createsSupplierWithNormalizedFields() {
		Enterprise enterprise = enterprise();

		when(enterpriseAccessService.requireAccess(PRINCIPAL, "enterprise-1"))
				.thenReturn(enterprise);
		when(supplierRepository.existsByEnterpriseIdAndCode("enterprise-1", "ATLF"))
				.thenReturn(false);
		when(supplierRepository.save(any(Supplier.class))).thenAnswer(invocation -> {
			Supplier saved = invocation.getArgument(0);
			saved.setId("supplier-1");
			saved.setCreatedAt(NOW);
			saved.setUpdatedAt(NOW);
			return saved;
		});

		SupplierResponse response = supplierService.create(
				PRINCIPAL,
				"enterprise-1",
				new CreateSupplierRequest(
						"  Atlantic Foods  ",
						"  ATLF  ",
						"  Ama Kofi  ",
						"  sales@atlantic.example  ",
						"  +228 90 00 00 00  ",
						"  Lomé, Togo  ",
						"  TAX-1  ",
						null));

		assertThat(response.id()).isEqualTo("supplier-1");
		assertThat(response.enterpriseId()).isEqualTo("enterprise-1");
		assertThat(response.name()).isEqualTo("Atlantic Foods");
		assertThat(response.code()).isEqualTo("ATLF");
		assertThat(response.contactName()).isEqualTo("Ama Kofi");
		assertThat(response.email()).isEqualTo("sales@atlantic.example");
		assertThat(response.phone()).isEqualTo("+228 90 00 00 00");
		assertThat(response.address()).isEqualTo("Lomé, Togo");
		assertThat(response.taxId()).isEqualTo("TAX-1");
		assertThat(response.isActive()).isTrue();
		assertThat(response.createdAt()).isEqualTo(NOW);

		ArgumentCaptor<Supplier> captor = ArgumentCaptor.forClass(Supplier.class);
		verify(supplierRepository).save(captor.capture());
		assertThat(captor.getValue().getEnterprise()).isSameAs(enterprise);
		assertThat(captor.getValue().getName()).isEqualTo("Atlantic Foods");
	}

	@Test
	void rejectsDuplicateSupplierCode() {
		when(enterpriseAccessService.requireAccess(PRINCIPAL, "enterprise-1"))
				.thenReturn(enterprise());
		when(supplierRepository.existsByEnterpriseIdAndCode("enterprise-1", "ATLF"))
				.thenReturn(true);

		assertThatThrownBy(() -> supplierService.create(
				PRINCIPAL,
				"enterprise-1",
				new CreateSupplierRequest("Atlantic Foods", "ATLF", null, null, null, null, null, null)))
				.isInstanceOf(ConflictException.class)
				.hasMessage("A supplier with code 'ATLF' already exists in this enterprise");

		verify(supplierRepository, never()).save(any(Supplier.class));
	}

	@Test
	void deletesSupplierWithoutPurchaseOrders() {
		Supplier supplier = supplier();

		when(enterpriseAccessService.requireAccess(PRINCIPAL, "enterprise-1"))
				.thenReturn(enterprise());
		when(supplierRepository.findByIdAndEnterpriseId("supplier-1", "enterprise-1"))
				.thenReturn(Optional.of(supplier));
		when(purchaseOrderRepository.existsBySupplierId("supplier-1"))
				.thenReturn(false);

		supplierService.delete(PRINCIPAL, "enterprise-1", "supplier-1");

		verify(supplierRepository).delete(supplier);
	}

	@Test
	void refusesToDeleteSupplierReferencedByPurchaseOrders() {
		Supplier supplier = supplier();

		when(enterpriseAccessService.requireAccess(PRINCIPAL, "enterprise-1"))
				.thenReturn(enterprise());
		when(supplierRepository.findByIdAndEnterpriseId("supplier-1", "enterprise-1"))
				.thenReturn(Optional.of(supplier));
		when(purchaseOrderRepository.existsBySupplierId("supplier-1"))
				.thenReturn(true);

		assertThatThrownBy(() -> supplierService.delete(
				PRINCIPAL, "enterprise-1", "supplier-1"))
				.isInstanceOf(ConflictException.class)
				.hasMessage("This supplier is referenced by purchase orders and cannot be deleted");

		verify(supplierRepository, never()).delete(any(Supplier.class));
	}

	private Enterprise enterprise() {
		Enterprise enterprise = Enterprise.builder()
				.name("Kora Retail")
				.currency("XOF")
				.build();
		enterprise.setId("enterprise-1");
		return enterprise;
	}

	private Supplier supplier() {
		Supplier supplier = Supplier.builder()
				.name("Atlantic Foods")
				.code("ATLF")
				.enterprise(enterprise())
				.isActive(true)
				.build();
		supplier.setId("supplier-1");
		return supplier;
	}

}
