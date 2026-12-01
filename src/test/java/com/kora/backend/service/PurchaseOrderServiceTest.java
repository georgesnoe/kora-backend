package com.kora.backend.service;

import com.kora.backend.dto.request.CreatePurchaseOrderLineRequest;
import com.kora.backend.dto.request.CreatePurchaseOrderRequest;
import com.kora.backend.dto.request.ReceivePurchaseOrderRequest;
import com.kora.backend.dto.response.PurchaseOrderResponse;
import com.kora.backend.entity.Enterprise;
import com.kora.backend.entity.MovementType;
import com.kora.backend.entity.ProductVariant;
import com.kora.backend.entity.PurchaseOrder;
import com.kora.backend.entity.PurchaseOrderLine;
import com.kora.backend.entity.PurchaseOrderStatus;
import com.kora.backend.entity.Stock;
import com.kora.backend.entity.StockMovement;
import com.kora.backend.entity.Store;
import com.kora.backend.entity.Supplier;
import com.kora.backend.exception.BadRequestException;
import com.kora.backend.repository.PurchaseOrderLineRepository;
import com.kora.backend.repository.PurchaseOrderRepository;
import com.kora.backend.repository.StockMovementRepository;
import com.kora.backend.repository.StockRepository;
import com.kora.backend.repository.StoreRepository;
import com.kora.backend.repository.SupplierRepository;
import com.kora.backend.security.AuthenticatedUser;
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

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PurchaseOrderServiceTest {

	private static final Instant NOW = Instant.parse("2026-11-28T10:00:00Z");
	private static final AuthenticatedUser PRINCIPAL = new AuthenticatedUser(
			"user-1", "owner@example.com", "session-1");

	@Mock
	private PurchaseOrderRepository orderRepository;

	@Mock
	private PurchaseOrderLineRepository lineRepository;

	@Mock
	private SupplierRepository supplierRepository;

	@Mock
	private StoreRepository storeRepository;

	@Mock
	private StockRepository stockRepository;

	@Mock
	private StockMovementRepository movementRepository;

	@Mock
	private EnterpriseAccessService enterpriseAccessService;

	@InjectMocks
	private PurchaseOrderService purchaseOrderService;

	@Test
	void createsOrderWithLinesAndRecalculatesTotal() {
		Enterprise enterprise = enterprise();
		Supplier supplier = supplier(enterprise);
		Store store = store(enterprise);
		ProductVariant variant = variant("variant-1", "Rice", "RICE-1");

		when(enterpriseAccessService.requireAccess(PRINCIPAL, "enterprise-1"))
				.thenReturn(enterprise);
		when(supplierRepository.findByIdAndEnterpriseId("supplier-1", "enterprise-1"))
				.thenReturn(Optional.of(supplier));
		when(enterpriseAccessService.requireStore(PRINCIPAL, "enterprise-1", "store-1"))
				.thenReturn(store);
		when(enterpriseAccessService.requireVariant("enterprise-1", "variant-1"))
				.thenReturn(variant);
		when(orderRepository.save(any(PurchaseOrder.class))).thenAnswer(invocation -> {
			PurchaseOrder saved = invocation.getArgument(0);
			saved.setId("order-1");
			saved.setCreatedAt(NOW);
			saved.setUpdatedAt(NOW);
			return saved;
		});
		when(lineRepository.save(any(PurchaseOrderLine.class))).thenAnswer(invocation -> {
			PurchaseOrderLine saved = invocation.getArgument(0);
			saved.setId("line-1");
			saved.setCreatedAt(NOW);
			saved.setUpdatedAt(NOW);
			return saved;
		});

		PurchaseOrderResponse response = purchaseOrderService.create(
				PRINCIPAL,
				"enterprise-1",
				new CreatePurchaseOrderRequest(
						"  PO-2026-001  ",
						"supplier-1",
						"store-1",
						NOW,
						NOW.plusSeconds(3600),
						"  first order  ",
						List.of(new CreatePurchaseOrderLineRequest(
								"variant-1",
								new BigDecimal("12"),
								new BigDecimal("950.0000"),
								"  line note  "))));

		assertThat(response.reference()).isEqualTo("PO-2026-001");
		assertThat(response.status()).isEqualTo(PurchaseOrderStatus.DRAFT);
		assertThat(response.notes()).isEqualTo("first order");
		assertThat(response.totalAmount()).isEqualByComparingTo("11400.00");
		assertThat(response.lines()).hasSize(1);
		assertThat(response.lines().get(0).variantId()).isEqualTo("variant-1");
		assertThat(response.lines().get(0).quantity()).isEqualByComparingTo("12");
		assertThat(response.lines().get(0).receivedQuantity()).isEqualByComparingTo("0");
		assertThat(response.lines().get(0).notes()).isEqualTo("line note");

		ArgumentCaptor<PurchaseOrder> orderCaptor = ArgumentCaptor.forClass(PurchaseOrder.class);
		verify(orderRepository, times(2)).save(orderCaptor.capture());
		assertThat(orderCaptor.getValue().getLines()).hasSize(1);
		assertThat(orderCaptor.getValue().getTotalAmount()).isEqualByComparingTo("11400.00");
		verify(lineRepository).save(any(PurchaseOrderLine.class));
	}

	@Test
	void fullReceiptUpdatesStockWithWeightedAverageCostAndMarksOrderReceived() {
		Enterprise enterprise = enterprise();
		Supplier supplier = supplier(enterprise);
		Store store = store(enterprise);
		ProductVariant variant = variant("variant-1", "Rice", "RICE-1");
		PurchaseOrderLine line = line("line-1", "10", "200.0000", "0", variant);
		PurchaseOrder order = order(enterprise, supplier, store, PurchaseOrderStatus.SENT, line);
		Stock stock = stock(store, variant, "10", "100.0000");

		when(enterpriseAccessService.requireAccess(PRINCIPAL, "enterprise-1"))
				.thenReturn(enterprise);
		when(orderRepository.findByIdAndEnterpriseId("order-1", "enterprise-1"))
				.thenReturn(Optional.of(order));
		when(lineRepository.findByIdAndPurchaseOrderId("line-1", "order-1"))
				.thenReturn(Optional.of(line));
		when(stockRepository.findByStoreIdAndVariantIdForUpdate("store-1", "variant-1"))
				.thenReturn(Optional.of(stock));
		when(orderRepository.save(any(PurchaseOrder.class)))
				.thenAnswer(invocation -> invocation.getArgument(0));

		PurchaseOrderResponse response = purchaseOrderService.receive(
				PRINCIPAL,
				"enterprise-1",
				"order-1",
				new ReceivePurchaseOrderRequest(List.of(
						new ReceivePurchaseOrderRequest.ReceivedLineRequest(
								"line-1", new BigDecimal("10")))));

		assertThat(response.status()).isEqualTo(PurchaseOrderStatus.RECEIVED);
		assertThat(response.lines().get(0).receivedQuantity()).isEqualByComparingTo("10");
		assertThat(stock.getAvailable()).isEqualByComparingTo("20");
		// (10 * 100.0000 + 10 * 200.0000) / 20 = 150.0000
		assertThat(stock.getAverageCost()).isEqualByComparingTo("150.0000");
		assertThat(line.getReceivedQuantity()).isEqualByComparingTo("10");

		ArgumentCaptor<StockMovement> movementCaptor = ArgumentCaptor.forClass(StockMovement.class);
		verify(movementRepository).save(movementCaptor.capture());
		StockMovement movement = movementCaptor.getValue();
		assertThat(movement.getType()).isEqualTo(MovementType.IN);
		assertThat(movement.getQuantity()).isEqualByComparingTo("10");
		assertThat(movement.getUnitCost()).isEqualByComparingTo("200.0000");
		assertThat(movement.getReferenceType()).isEqualTo("PURCHASE_ORDER");
		assertThat(movement.getReferenceId()).isEqualTo("order-1");
		assertThat(movement.getNote()).isEqualTo("Receipt of PO-2026-001");
		assertThat(movement.getStock()).isSameAs(stock);
		assertThat(movement.getOccurredAt()).isNotNull();

		verify(stockRepository).save(stock);
		verify(lineRepository).save(line);
		verify(orderRepository).save(order);
	}

	@Test
	void partialReceiptMarksOrderPartiallyReceived() {
		Enterprise enterprise = enterprise();
		Supplier supplier = supplier(enterprise);
		Store store = store(enterprise);
		ProductVariant variant = variant("variant-1", "Rice", "RICE-1");
		PurchaseOrderLine line = line("line-1", "10", "200.0000", "0", variant);
		PurchaseOrder order = order(enterprise, supplier, store, PurchaseOrderStatus.SENT, line);
		Stock stock = stock(store, variant, "0", "0");

		when(enterpriseAccessService.requireAccess(PRINCIPAL, "enterprise-1"))
				.thenReturn(enterprise);
		when(orderRepository.findByIdAndEnterpriseId("order-1", "enterprise-1"))
				.thenReturn(Optional.of(order));
		when(lineRepository.findByIdAndPurchaseOrderId("line-1", "order-1"))
				.thenReturn(Optional.of(line));
		when(stockRepository.findByStoreIdAndVariantIdForUpdate("store-1", "variant-1"))
				.thenReturn(Optional.of(stock));
		when(orderRepository.save(any(PurchaseOrder.class)))
				.thenAnswer(invocation -> invocation.getArgument(0));

		PurchaseOrderResponse response = purchaseOrderService.receive(
				PRINCIPAL,
				"enterprise-1",
				"order-1",
				new ReceivePurchaseOrderRequest(List.of(
						new ReceivePurchaseOrderRequest.ReceivedLineRequest(
								"line-1", new BigDecimal("4")))));

		assertThat(response.status()).isEqualTo(PurchaseOrderStatus.PARTIALLY_RECEIVED);
		assertThat(response.lines().get(0).receivedQuantity()).isEqualByComparingTo("4");
		assertThat(stock.getAvailable()).isEqualByComparingTo("4");
		assertThat(stock.getAverageCost()).isEqualByComparingTo("200.0000");

		ArgumentCaptor<StockMovement> movementCaptor = ArgumentCaptor.forClass(StockMovement.class);
		verify(movementRepository).save(movementCaptor.capture());
		assertThat(movementCaptor.getValue().getQuantity()).isEqualByComparingTo("4");
		assertThat(movementCaptor.getValue().getReferenceId()).isEqualTo("order-1");
	}

	@Test
	void receiptCreatesStockWithUnitCostAsInitialAverageCost() {
		Enterprise enterprise = enterprise();
		Supplier supplier = supplier(enterprise);
		Store store = store(enterprise);
		ProductVariant variant = variant("variant-1", "Rice", "RICE-1");
		PurchaseOrderLine line = line("line-1", "10", "200.0000", "0", variant);
		PurchaseOrder order = order(enterprise, supplier, store, PurchaseOrderStatus.SENT, line);

		when(enterpriseAccessService.requireAccess(PRINCIPAL, "enterprise-1"))
				.thenReturn(enterprise);
		when(orderRepository.findByIdAndEnterpriseId("order-1", "enterprise-1"))
				.thenReturn(Optional.of(order));
		when(lineRepository.findByIdAndPurchaseOrderId("line-1", "order-1"))
				.thenReturn(Optional.of(line));
		when(stockRepository.findByStoreIdAndVariantIdForUpdate("store-1", "variant-1"))
				.thenReturn(Optional.empty());
		when(storeRepository.findById("store-1")).thenReturn(Optional.of(store));
		when(enterpriseAccessService.requireVariant("enterprise-1", "variant-1"))
				.thenReturn(variant);
		when(stockRepository.save(any(Stock.class))).thenAnswer(invocation -> {
			Stock saved = invocation.getArgument(0);
			saved.setId("stock-1");
			return saved;
		});
		when(orderRepository.save(any(PurchaseOrder.class)))
				.thenAnswer(invocation -> invocation.getArgument(0));

		purchaseOrderService.receive(
				PRINCIPAL,
				"enterprise-1",
				"order-1",
				new ReceivePurchaseOrderRequest(List.of(
						new ReceivePurchaseOrderRequest.ReceivedLineRequest(
								"line-1", new BigDecimal("5")))));

		ArgumentCaptor<Stock> stockCaptor = ArgumentCaptor.forClass(Stock.class);
		verify(stockRepository, times(2)).save(stockCaptor.capture());
		Stock saved = stockCaptor.getValue();
		assertThat(saved.getStore()).isSameAs(store);
		assertThat(saved.getVariant()).isSameAs(variant);
		assertThat(saved.getAvailable()).isEqualByComparingTo("5");
		assertThat(saved.getAverageCost()).isEqualByComparingTo("200.0000");
		verify(movementRepository).save(any(StockMovement.class));
	}

	@Test
	void rejectsReceiptBeyondRemainingQuantity() {
		Enterprise enterprise = enterprise();
		Supplier supplier = supplier(enterprise);
		Store store = store(enterprise);
		ProductVariant variant = variant("variant-1", "Rice", "RICE-1");
		PurchaseOrderLine line = line("line-1", "10", "200.0000", "0", variant);
		PurchaseOrder order = order(enterprise, supplier, store, PurchaseOrderStatus.SENT, line);

		when(enterpriseAccessService.requireAccess(PRINCIPAL, "enterprise-1"))
				.thenReturn(enterprise);
		when(orderRepository.findByIdAndEnterpriseId("order-1", "enterprise-1"))
				.thenReturn(Optional.of(order));
		when(lineRepository.findByIdAndPurchaseOrderId("line-1", "order-1"))
				.thenReturn(Optional.of(line));

		assertThatThrownBy(() -> purchaseOrderService.receive(
				PRINCIPAL,
				"enterprise-1",
				"order-1",
				new ReceivePurchaseOrderRequest(List.of(
						new ReceivePurchaseOrderRequest.ReceivedLineRequest(
								"line-1", new BigDecimal("11"))))))
				.isInstanceOf(BadRequestException.class)
				.hasMessage("Only 10 units remain to be received on line 'line-1'");

		assertThat(line.remainingQuantity()).isEqualByComparingTo("10");
		verify(stockRepository, never()).save(any(Stock.class));
		verify(movementRepository, never()).save(any(StockMovement.class));
		verify(lineRepository, never()).save(any(PurchaseOrderLine.class));
		verify(orderRepository, never()).save(any(PurchaseOrder.class));
	}

	@Test
	void rejectsReceiptOnReceivedOrder() {
		Enterprise enterprise = enterprise();
		Supplier supplier = supplier(enterprise);
		Store store = store(enterprise);
		ProductVariant variant = variant("variant-1", "Rice", "RICE-1");
		PurchaseOrderLine line = line("line-1", "10", "200.0000", "10", variant);
		PurchaseOrder order = order(enterprise, supplier, store, PurchaseOrderStatus.RECEIVED, line);

		when(enterpriseAccessService.requireAccess(PRINCIPAL, "enterprise-1"))
				.thenReturn(enterprise);
		when(orderRepository.findByIdAndEnterpriseId("order-1", "enterprise-1"))
				.thenReturn(Optional.of(order));

		assertThatThrownBy(() -> purchaseOrderService.receive(
				PRINCIPAL,
				"enterprise-1",
				"order-1",
				new ReceivePurchaseOrderRequest(List.of(
						new ReceivePurchaseOrderRequest.ReceivedLineRequest(
								"line-1", new BigDecimal("1"))))))
				.isInstanceOf(BadRequestException.class)
				.hasMessage("This purchase order is RECEIVED and cannot be received");

		verifyNoReceiptSideEffects();
	}

	private void verifyNoReceiptSideEffects() {
		verify(stockRepository, never()).save(any(Stock.class));
		verify(movementRepository, never()).save(any(StockMovement.class));
		verify(lineRepository, never()).save(any(PurchaseOrderLine.class));
		verify(orderRepository, never()).save(any(PurchaseOrder.class));
	}

	private Enterprise enterprise() {
		Enterprise enterprise = Enterprise.builder()
				.name("Kora Retail")
				.currency("XOF")
				.build();
		enterprise.setId("enterprise-1");
		return enterprise;
	}

	private Supplier supplier(Enterprise enterprise) {
		Supplier supplier = Supplier.builder()
				.name("Atlantic Foods")
				.code("ATLF")
				.enterprise(enterprise)
				.build();
		supplier.setId("supplier-1");
		return supplier;
	}

	private Store store(Enterprise enterprise) {
		Store store = Store.builder()
				.location("Lomé, Togo")
				.enterprise(enterprise)
				.build();
		store.setId("store-1");
		return store;
	}

	private ProductVariant variant(String id, String name, String sku) {
		ProductVariant variant = ProductVariant.builder()
				.name(name)
				.sku(sku)
				.build();
		variant.setId(id);
		return variant;
	}

	private PurchaseOrderLine line(
			String id, String quantity, String unitCost, String receivedQuantity, ProductVariant variant) {
		PurchaseOrderLine line = PurchaseOrderLine.builder()
				.quantity(new BigDecimal(quantity))
				.unitCost(new BigDecimal(unitCost))
				.receivedQuantity(new BigDecimal(receivedQuantity))
				.variant(variant)
				.notes("line note")
				.build();
		line.setId(id);
		line.setCreatedAt(NOW);
		line.setUpdatedAt(NOW);
		return line;
	}

	private PurchaseOrder order(
			Enterprise enterprise,
			Supplier supplier,
			Store store,
			PurchaseOrderStatus status,
			PurchaseOrderLine... lines) {

		PurchaseOrder order = PurchaseOrder.builder()
				.enterprise(enterprise)
				.supplier(supplier)
				.store(store)
				.reference("PO-2026-001")
				.status(status)
				.orderDate(NOW)
				.build();
		order.setId("order-1");
		order.setCreatedAt(NOW);
		order.setUpdatedAt(NOW);
		for (PurchaseOrderLine line : lines) {
			order.addLine(line);
		}
		return order;
	}

	private Stock stock(Store store, ProductVariant variant, String available, String averageCost) {
		Stock stock = Stock.builder()
				.available(new BigDecimal(available))
				.reserved(BigDecimal.ZERO)
				.averageCost(new BigDecimal(averageCost))
				.store(store)
				.variant(variant)
				.build();
		stock.setId("stock-1");
		return stock;
	}

}
