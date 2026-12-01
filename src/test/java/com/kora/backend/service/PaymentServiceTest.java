package com.kora.backend.service;

import com.kora.backend.dto.request.CreatePaymentRequest;
import com.kora.backend.dto.response.PaymentResponse;
import com.kora.backend.entity.Enterprise;
import com.kora.backend.entity.Payment;
import com.kora.backend.entity.PaymentMethod;
import com.kora.backend.entity.Sale;
import com.kora.backend.entity.SaleStatus;
import com.kora.backend.entity.Store;
import com.kora.backend.exception.BadRequestException;
import com.kora.backend.repository.PaymentRepository;
import com.kora.backend.repository.SaleRepository;
import com.kora.backend.security.AuthenticatedUser;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PaymentServiceTest {

	private static final Instant NOW = Instant.parse("2026-11-28T14:35:00Z");
	private static final AuthenticatedUser PRINCIPAL = new AuthenticatedUser(
			"user-1", "owner@example.com", "session-1");

	@Mock
	private PaymentRepository paymentRepository;

	@Mock
	private SaleRepository saleRepository;

	@Mock
	private EnterpriseAccessService enterpriseAccessService;

	@InjectMocks
	private PaymentService paymentService;

	@Test
	void recordsPaymentForCompletedSale() {
		Enterprise enterprise = enterprise("enterprise-1");
		Store store = store(enterprise, "store-1");
		Sale sale = sale("sale-1", enterprise, store, SaleStatus.COMPLETED, "500.00");

		when(enterpriseAccessService.requireStore(PRINCIPAL, "enterprise-1", "store-1"))
				.thenReturn(store);
		when(saleRepository.findByIdAndEnterpriseIdAndStoreId(
				"sale-1", "enterprise-1", "store-1")).thenReturn(Optional.of(sale));
		when(paymentRepository.sumAmountBySaleId("sale-1")).thenReturn(BigDecimal.ZERO);
		when(paymentRepository.save(any(Payment.class))).thenAnswer(invocation -> {
			Payment saved = invocation.getArgument(0);
			saved.setId("payment-1");
			saved.setCreatedAt(NOW);
			saved.setUpdatedAt(NOW);
			return saved;
		});

		PaymentResponse response = paymentService.create(
				PRINCIPAL,
				"enterprise-1",
				"store-1",
				"sale-1",
				new CreatePaymentRequest(
						new BigDecimal("250.00"),
						PaymentMethod.MOBILE_MONEY,
						NOW,
						"  TXN-123  ",
						"  paid at the counter  "));

		assertThat(response.id()).isEqualTo("payment-1");
		assertThat(response.saleId()).isEqualTo("sale-1");
		assertThat(response.amount()).isEqualByComparingTo("250.00");
		assertThat(response.method()).isEqualTo(PaymentMethod.MOBILE_MONEY);
		assertThat(response.paidAt()).isEqualTo(NOW);
		assertThat(response.reference()).isEqualTo("TXN-123");
		assertThat(response.notes()).isEqualTo("paid at the counter");
		assertThat(response.createdAt()).isEqualTo(NOW);

		ArgumentCaptor<Payment> paymentCaptor = ArgumentCaptor.forClass(Payment.class);
		verify(paymentRepository).save(paymentCaptor.capture());
		Payment saved = paymentCaptor.getValue();
		assertThat(saved.getSale()).isSameAs(sale);
		assertThat(saved.getAmount()).isEqualByComparingTo("250.00");
		assertThat(saved.getMethod()).isEqualTo(PaymentMethod.MOBILE_MONEY);
		assertThat(saved.getReference()).isEqualTo("TXN-123");
		verify(paymentRepository).sumAmountBySaleId("sale-1");
	}

	@Test
	void rejectsPaymentForDraftSale() {
		Enterprise enterprise = enterprise("enterprise-1");
		Store store = store(enterprise, "store-1");
		Sale sale = sale("sale-1", enterprise, store, SaleStatus.DRAFT, "500.00");

		when(enterpriseAccessService.requireStore(PRINCIPAL, "enterprise-1", "store-1"))
				.thenReturn(store);
		when(saleRepository.findByIdAndEnterpriseIdAndStoreId(
				"sale-1", "enterprise-1", "store-1")).thenReturn(Optional.of(sale));

		assertThatThrownBy(() -> paymentService.create(
				PRINCIPAL,
				"enterprise-1",
				"store-1",
				"sale-1",
				new CreatePaymentRequest(
						new BigDecimal("100.00"), PaymentMethod.CASH, NOW, null, null)))
				.isInstanceOf(BadRequestException.class)
				.hasMessage("Payments can only be recorded for a completed sale");

		verify(paymentRepository, never()).sumAmountBySaleId(anyString());
		verify(paymentRepository, never()).save(any(Payment.class));
	}

	@Test
	void rejectsPaymentThatWouldExceedSaleTotal() {
		Enterprise enterprise = enterprise("enterprise-1");
		Store store = store(enterprise, "store-1");
		Sale sale = sale("sale-1", enterprise, store, SaleStatus.COMPLETED, "500.00");

		when(enterpriseAccessService.requireStore(PRINCIPAL, "enterprise-1", "store-1"))
				.thenReturn(store);
		when(saleRepository.findByIdAndEnterpriseIdAndStoreId(
				"sale-1", "enterprise-1", "store-1")).thenReturn(Optional.of(sale));
		when(paymentRepository.sumAmountBySaleId("sale-1")).thenReturn(new BigDecimal("250.00"));

		assertThatThrownBy(() -> paymentService.create(
				PRINCIPAL,
				"enterprise-1",
				"store-1",
				"sale-1",
				new CreatePaymentRequest(
						new BigDecimal("300.00"), PaymentMethod.CASH, NOW, null, null)))
				.isInstanceOf(BadRequestException.class)
				.hasMessage("Payments cannot exceed the sale total of 500.00");

		verify(paymentRepository).sumAmountBySaleId("sale-1");
		verify(paymentRepository, never()).save(any(Payment.class));
	}

	@Test
	void rejectsNonPositivePaymentAmount() {
		Enterprise enterprise = enterprise("enterprise-1");
		Store store = store(enterprise, "store-1");
		Sale sale = sale("sale-1", enterprise, store, SaleStatus.COMPLETED, "500.00");

		when(enterpriseAccessService.requireStore(PRINCIPAL, "enterprise-1", "store-1"))
				.thenReturn(store);
		when(saleRepository.findByIdAndEnterpriseIdAndStoreId(
				"sale-1", "enterprise-1", "store-1")).thenReturn(Optional.of(sale));

		assertThatThrownBy(() -> paymentService.create(
				PRINCIPAL,
				"enterprise-1",
				"store-1",
				"sale-1",
				new CreatePaymentRequest(
						new BigDecimal("-1.00"), PaymentMethod.CASH, NOW, null, null)))
				.isInstanceOf(BadRequestException.class)
				.hasMessage("Amount must be greater than zero");

		verify(paymentRepository, never()).sumAmountBySaleId(anyString());
		verify(paymentRepository, never()).save(any(Payment.class));
	}

	private Enterprise enterprise(String id) {
		Enterprise enterprise = Enterprise.builder()
				.name("Kora Retail")
				.currency("XOF")
				.build();
		enterprise.setId(id);
		enterprise.setCreatedAt(NOW);
		enterprise.setUpdatedAt(NOW);
		return enterprise;
	}

	private Store store(Enterprise enterprise, String id) {
		Store store = Store.builder()
				.name("Downtown")
				.location("Lomé, Togo")
				.enterprise(enterprise)
				.build();
		store.setId(id);
		store.setCreatedAt(NOW);
		store.setUpdatedAt(NOW);
		return store;
	}

	private Sale sale(
			String id,
			Enterprise enterprise,
			Store store,
			SaleStatus status,
			String total) {

		Sale sale = Sale.builder()
				.enterprise(enterprise)
				.store(store)
				.reference("SALE-2026-001")
				.status(status)
				.total(new BigDecimal(total))
				.soldAt(NOW)
				.build();
		sale.setId(id);
		sale.setCreatedAt(NOW);
		sale.setUpdatedAt(NOW);
		return sale;
	}

}
