package com.kora.backend.service;

import com.kora.backend.dto.request.CreateSaleLineRequest;
import com.kora.backend.dto.request.CreateSaleRequest;
import com.kora.backend.dto.response.SaleResponse;
import com.kora.backend.entity.Enterprise;
import com.kora.backend.entity.MovementType;
import com.kora.backend.entity.ProductVariant;
import com.kora.backend.entity.Sale;
import com.kora.backend.entity.SaleLine;
import com.kora.backend.entity.SaleStatus;
import com.kora.backend.entity.Stock;
import com.kora.backend.entity.StockMovement;
import com.kora.backend.entity.Store;
import com.kora.backend.entity.TrackingMode;
import com.kora.backend.exception.BadRequestException;
import com.kora.backend.repository.BatchRepository;
import com.kora.backend.repository.PaymentRepository;
import com.kora.backend.repository.SaleLineRepository;
import com.kora.backend.repository.SaleRepository;
import com.kora.backend.repository.SerialNumberRepository;
import com.kora.backend.repository.StockMovementRepository;
import com.kora.backend.repository.StockRepository;
import com.kora.backend.security.AuthenticatedUser;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SaleServiceTest {

	private static final Instant NOW = Instant.parse("2026-11-28T10:00:00Z");
	private static final AuthenticatedUser PRINCIPAL = new AuthenticatedUser(
			"user-1", "owner@example.com", "session-1");

	@Mock
	private SaleRepository saleRepository;

	@Mock
	private SaleLineRepository lineRepository;

	@Mock
	private StockRepository stockRepository;

	@Mock
	private StockMovementRepository movementRepository;

	@Mock
	private PaymentRepository paymentRepository;

	@Mock
	private BatchRepository batchRepository;

	@Mock
	private SerialNumberRepository serialNumberRepository;

	@Mock
	private EnterpriseAccessService enterpriseAccessService;

	@Mock
	private DocumentReferenceService documentReferenceService;

	@InjectMocks
	private SaleService saleService;

	@BeforeEach
	void setUp() {
		// toResponse always asks for the paid amount; the response itself treats null as zero.
		lenient().when(paymentRepository.sumAmountBySaleId(anyString()))
				.thenReturn(BigDecimal.ZERO);
	}

	@Test
	void createDraftSaleComputesTotalFromLines() {
		Enterprise enterprise = enterprise("enterprise-1");
		Store store = store(enterprise, "store-1");
		ProductVariant firstVariant = variant("variant-1", "SKU-1", "Cotton Shirt");
		ProductVariant secondVariant = variant("variant-2", "SKU-2", "Leather Belt");
		AtomicInteger lineSequence = new AtomicInteger();

		when(enterpriseAccessService.requireAccess(PRINCIPAL, "enterprise-1"))
				.thenReturn(enterprise);
		when(enterpriseAccessService.requireStore(PRINCIPAL, "enterprise-1", "store-1"))
				.thenReturn(store);
		when(documentReferenceService.nextSaleReference(anyString(), any(Instant.class)))
				.thenReturn("VTE-20261128-000001");
		when(enterpriseAccessService.requireVariant("enterprise-1", "variant-1"))
				.thenReturn(firstVariant);
		when(enterpriseAccessService.requireVariant("enterprise-1", "variant-2"))
				.thenReturn(secondVariant);
		when(saleRepository.save(any(Sale.class))).thenAnswer(invocation -> {
			Sale saved = invocation.getArgument(0);
			if (saved.getId() == null) {
				saved.setId("sale-1");
				saved.setCreatedAt(NOW);
				saved.setUpdatedAt(NOW);
			}
			return saved;
		});
		when(lineRepository.save(any(SaleLine.class))).thenAnswer(invocation -> {
			SaleLine saved = invocation.getArgument(0);
			saved.setId("line-" + lineSequence.incrementAndGet());
			saved.setCreatedAt(NOW);
			saved.setUpdatedAt(NOW);
			return saved;
		});

		SaleResponse response = saleService.create(
				PRINCIPAL,
				"enterprise-1",
				"store-1",
				new CreateSaleRequest(
						"  Ada Lovelace  ",
						"  counter sale  ",
						List.of(
								new CreateSaleLineRequest(
										"variant-1", new BigDecimal("2"),
										new BigDecimal("1500.00"), new BigDecimal("100.00")),
								new CreateSaleLineRequest(
										"variant-2", new BigDecimal("3"),
										new BigDecimal("200.00"), null))));

		assertThat(response.id()).isEqualTo("sale-1");
		assertThat(response.reference()).isEqualTo("VTE-20261128-000001");
		assertThat(response.status()).isEqualTo(SaleStatus.DRAFT);
		assertThat(response.total()).isEqualByComparingTo("3500.00");
		assertThat(response.amountPaid()).isEqualByComparingTo("0");
		assertThat(response.amountDue()).isEqualByComparingTo("3500.00");
		assertThat(response.customerName()).isEqualTo("Ada Lovelace");
		assertThat(response.notes()).isEqualTo("counter sale");
		assertThat(response.lines()).hasSize(2);
		assertThat(response.lines().get(0).lineTotal()).isEqualByComparingTo("2900.00");
		assertThat(response.lines().get(1).lineTotal()).isEqualByComparingTo("600.00");

		verify(saleRepository, times(2)).save(any(Sale.class));
		verify(lineRepository, times(2)).save(any(SaleLine.class));
		verify(paymentRepository).sumAmountBySaleId("sale-1");
	}

	@Test
	void completeSaleDecrementsStockAndRecordsOutMovementForEachLine() {
		Enterprise enterprise = enterprise("enterprise-1");
		Store store = store(enterprise, "store-1");
		ProductVariant firstVariant = variant("variant-1", "SKU-1", "Cotton Shirt");
		ProductVariant secondVariant = variant("variant-2", "SKU-2", "Leather Belt");
		Sale sale = sale(
				"sale-1", enterprise, store, "SALE-2026-001", SaleStatus.DRAFT, "3500.00",
				saleLine("line-1", firstVariant, "2", "1500.00", "100.00"),
				saleLine("line-2", secondVariant, "3", "200.00", "0"));
		Stock firstStock = stock("stock-1", store, firstVariant, "10");
		Stock secondStock = stock("stock-2", store, secondVariant, "5");

		when(enterpriseAccessService.requireStore(PRINCIPAL, "enterprise-1", "store-1"))
				.thenReturn(store);
		when(saleRepository.findByIdAndEnterpriseIdAndStoreId(
				"sale-1", "enterprise-1", "store-1")).thenReturn(Optional.of(sale));
		when(stockRepository.findByStoreIdAndVariantIdForUpdate("store-1", "variant-1"))
				.thenReturn(Optional.of(firstStock));
		when(stockRepository.findByStoreIdAndVariantIdForUpdate("store-1", "variant-2"))
				.thenReturn(Optional.of(secondStock));
		when(stockRepository.save(any(Stock.class)))
				.thenAnswer(invocation -> invocation.getArgument(0));
		when(movementRepository.save(any(StockMovement.class)))
				.thenAnswer(invocation -> invocation.getArgument(0));
		when(saleRepository.save(sale)).thenReturn(sale);

		SaleResponse response = saleService.complete(
				PRINCIPAL, "enterprise-1", "store-1", "sale-1");

		assertThat(response.status()).isEqualTo(SaleStatus.COMPLETED);
		assertThat(firstStock.getAvailable()).isEqualByComparingTo("8");
		assertThat(secondStock.getAvailable()).isEqualByComparingTo("2");
		assertThat(firstStock.getReserved()).isEqualByComparingTo("0");

		ArgumentCaptor<StockMovement> movementCaptor = ArgumentCaptor.forClass(StockMovement.class);
		verify(movementRepository, times(2)).save(movementCaptor.capture());
		List<StockMovement> movements = movementCaptor.getAllValues();
		assertThat(movements).extracting(StockMovement::getType)
				.containsExactly(MovementType.OUT, MovementType.OUT);
		assertThat(movements).extracting(StockMovement::getReferenceId)
				.containsExactly("sale-1", "sale-1");
		assertThat(movements.get(0).getQuantity()).isEqualByComparingTo("2");
		assertThat(movements.get(1).getQuantity()).isEqualByComparingTo("3");
		assertThat(movements.get(0).getReferenceType()).isEqualTo("SALE");
		assertThat(movements.get(0).getNote()).isEqualTo("Sale SALE-2026-001");
		assertThat(movements.get(0).getStock()).isSameAs(firstStock);
		assertThat(movements.get(1).getStock()).isSameAs(secondStock);

		verify(stockRepository, times(2)).save(any(Stock.class));
		verify(saleRepository).save(sale);
		verifyNoInteractions(batchRepository, serialNumberRepository);
	}

	@Test
	void completeSaleRejectsInsufficientStock() {
		Enterprise enterprise = enterprise("enterprise-1");
		Store store = store(enterprise, "store-1");
		ProductVariant variant = variant("variant-1", "SKU-1", "Cotton Shirt");
		Sale sale = sale(
				"sale-1", enterprise, store, "SALE-2026-002", SaleStatus.DRAFT, "300.00",
				saleLine("line-1", variant, "12", "25.00", "0"));
		Stock stock = stock("stock-1", store, variant, "10");

		when(enterpriseAccessService.requireStore(PRINCIPAL, "enterprise-1", "store-1"))
				.thenReturn(store);
		when(saleRepository.findByIdAndEnterpriseIdAndStoreId(
				"sale-1", "enterprise-1", "store-1")).thenReturn(Optional.of(sale));
		when(stockRepository.findByStoreIdAndVariantIdForUpdate("store-1", "variant-1"))
				.thenReturn(Optional.of(stock));

		assertThatThrownBy(() -> saleService.complete(
				PRINCIPAL, "enterprise-1", "store-1", "sale-1"))
				.isInstanceOf(BadRequestException.class)
				.hasMessage("Only 10 units of 'SKU-1' are available");

		assertThat(sale.getStatus()).isEqualTo(SaleStatus.DRAFT);
		assertThat(stock.getAvailable()).isEqualByComparingTo("10");
		verify(stockRepository, never()).save(any(Stock.class));
		verify(movementRepository, never()).save(any(StockMovement.class));
		verify(saleRepository, never()).save(any(Sale.class));
	}

	@Test
	void refundSaleRestocksAndSetsRefundedStatus() {
		Enterprise enterprise = enterprise("enterprise-1");
		Store store = store(enterprise, "store-1");
		ProductVariant variant = variant("variant-1", "SKU-1", "Cotton Shirt");
		Sale sale = sale(
				"sale-1", enterprise, store, "SALE-2026-003", SaleStatus.COMPLETED, "300.00",
				saleLine("line-1", variant, "4", "75.00", "0"));
		Stock stock = stock("stock-1", store, variant, "6");

		when(enterpriseAccessService.requireStore(PRINCIPAL, "enterprise-1", "store-1"))
				.thenReturn(store);
		when(saleRepository.findByIdAndEnterpriseIdAndStoreId(
				"sale-1", "enterprise-1", "store-1")).thenReturn(Optional.of(sale));
		when(stockRepository.findByStoreIdAndVariantIdForUpdate("store-1", "variant-1"))
				.thenReturn(Optional.of(stock));
		when(stockRepository.save(any(Stock.class)))
				.thenAnswer(invocation -> invocation.getArgument(0));
		when(movementRepository.save(any(StockMovement.class)))
				.thenAnswer(invocation -> invocation.getArgument(0));
		when(saleRepository.save(sale)).thenReturn(sale);

		SaleResponse response = saleService.refund(
				PRINCIPAL, "enterprise-1", "store-1", "sale-1");

		assertThat(response.status()).isEqualTo(SaleStatus.REFUNDED);
		assertThat(stock.getAvailable()).isEqualByComparingTo("10");

		ArgumentCaptor<StockMovement> movementCaptor = ArgumentCaptor.forClass(StockMovement.class);
		verify(movementRepository).save(movementCaptor.capture());
		StockMovement movement = movementCaptor.getValue();
		assertThat(movement.getType()).isEqualTo(MovementType.IN);
		assertThat(movement.getQuantity()).isEqualByComparingTo("4");
		assertThat(movement.getReferenceType()).isEqualTo("SALE_REFUND");
		assertThat(movement.getReferenceId()).isEqualTo("sale-1");
		assertThat(movement.getNote()).isEqualTo("Refund of sale SALE-2026-003");
		assertThat(movement.getStock()).isSameAs(stock);

		verify(stockRepository).save(stock);
		verify(saleRepository).save(sale);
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

	private ProductVariant variant(String id, String sku, String name) {
		ProductVariant variant = ProductVariant.builder()
				.name(name)
				.sku(sku)
				.trackingMode(TrackingMode.NONE)
				.build();
		variant.setId(id);
		variant.setCreatedAt(NOW);
		variant.setUpdatedAt(NOW);
		return variant;
	}

	private Sale sale(
			String id,
			Enterprise enterprise,
			Store store,
			String reference,
			SaleStatus status,
			String total,
			SaleLine... lines) {

		Sale sale = Sale.builder()
				.enterprise(enterprise)
				.store(store)
				.reference(reference)
				.status(status)
				.total(new BigDecimal(total))
				.soldAt(NOW)
				.build();
		sale.setId(id);
		sale.setCreatedAt(NOW);
		sale.setUpdatedAt(NOW);
		for (SaleLine line : lines) {
			sale.addLine(line);
		}
		return sale;
	}

	private SaleLine saleLine(
			String id,
			ProductVariant variant,
			String quantity,
			String unitPrice,
			String discount) {

		SaleLine line = SaleLine.builder()
				.variant(variant)
				.quantity(new BigDecimal(quantity))
				.unitPrice(new BigDecimal(unitPrice))
				.discount(new BigDecimal(discount))
				.build();
		line.setId(id);
		line.setCreatedAt(NOW);
		line.setUpdatedAt(NOW);
		return line;
	}

	private Stock stock(
			String id,
			Store store,
			ProductVariant variant,
			String available) {

		Stock stock = Stock.builder()
				.available(new BigDecimal(available))
				.reserved(BigDecimal.ZERO)
				.averageCost(BigDecimal.ZERO)
				.store(store)
				.variant(variant)
				.build();
		stock.setId(id);
		stock.setCreatedAt(NOW);
		stock.setUpdatedAt(NOW);
		return stock;
	}

}
