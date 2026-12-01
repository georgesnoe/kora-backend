package com.kora.backend.service;

import com.kora.backend.dto.request.CreateInventoryLineRequest;
import com.kora.backend.dto.request.CreateInventoryRequest;
import com.kora.backend.dto.response.InventoryResponse;
import com.kora.backend.entity.Enterprise;
import com.kora.backend.entity.InventoryCount;
import com.kora.backend.entity.InventoryLine;
import com.kora.backend.entity.InventoryStatus;
import com.kora.backend.entity.MovementType;
import com.kora.backend.entity.ProductVariant;
import com.kora.backend.entity.Stock;
import com.kora.backend.entity.StockMovement;
import com.kora.backend.entity.Store;
import com.kora.backend.entity.Unit;
import com.kora.backend.exception.BadRequestException;
import com.kora.backend.repository.InventoryLineRepository;
import com.kora.backend.repository.InventoryRepository;
import com.kora.backend.repository.StockMovementRepository;
import com.kora.backend.repository.StockRepository;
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
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class InventoryServiceTest {

	private static final Instant NOW = Instant.parse("2026-11-28T10:00:00Z");
	private static final AuthenticatedUser PRINCIPAL = new AuthenticatedUser(
			"user-1", "owner@example.com", "session-1");

	@Mock
	private InventoryRepository inventoryRepository;

	@Mock
	private InventoryLineRepository lineRepository;

	@Mock
	private StockRepository stockRepository;

	@Mock
	private StockMovementRepository movementRepository;

	@Mock
	private EnterpriseAccessService enterpriseAccessService;

	@InjectMocks
	private InventoryService inventoryService;

	@Test
	void createCapturesExpectedQuantityFromCurrentStock() {
		when(enterpriseAccessService.requireStore(PRINCIPAL, "enterprise-1", "store-1"))
				.thenReturn(store());
		when(inventoryRepository.existsByReference("INV-1")).thenReturn(false);
		when(inventoryRepository.save(any(InventoryCount.class))).thenAnswer(invocation -> {
			InventoryCount inventory = invocation.getArgument(0);
			inventory.setId("inventory-1");
			inventory.setCreatedAt(NOW);
			inventory.setUpdatedAt(NOW);
			return inventory;
		});
		when(enterpriseAccessService.requireVariant("enterprise-1", "variant-1"))
				.thenReturn(variant());
		when(stockRepository.findByStoreIdAndVariantId("store-1", "variant-1"))
				.thenReturn(Optional.of(stock("100")));
		when(lineRepository.save(any(InventoryLine.class))).thenAnswer(invocation -> {
			InventoryLine line = invocation.getArgument(0);
			line.setId("line-1");
			line.setCreatedAt(NOW);
			line.setUpdatedAt(NOW);
			return line;
		});

		InventoryResponse response = inventoryService.create(
				PRINCIPAL,
				"enterprise-1",
				"store-1",
				new CreateInventoryRequest(
						"INV-1", NOW, null,
						List.of(new CreateInventoryLineRequest(
								"variant-1", new BigDecimal("110"), null))));

		assertThat(response.reference()).isEqualTo("INV-1");
		assertThat(response.status()).isEqualTo(InventoryStatus.DRAFT);
		assertThat(response.lines()).hasSize(1);
		assertThat(response.lines().get(0).expectedQuantity()).isEqualByComparingTo("100");
		assertThat(response.lines().get(0).countedQuantity()).isEqualByComparingTo("110");
		assertThat(response.lines().get(0).varianceQuantity()).isEqualByComparingTo("10");

		ArgumentCaptor<InventoryLine> lineCaptor = ArgumentCaptor.forClass(InventoryLine.class);
		verify(lineRepository).save(lineCaptor.capture());
		assertThat(lineCaptor.getValue().getInventory().getId()).isEqualTo("inventory-1");
		assertThat(lineCaptor.getValue().getExpectedQuantity()).isEqualByComparingTo("100");
		verify(movementRepository, never()).save(any(StockMovement.class));
	}

	@Test
	void completePostsPositiveVarianceAndRecordsInMovement() {
		InventoryCount inventory = inventory("10");
		Stock stock = stock("100");
		when(enterpriseAccessService.requireStore(PRINCIPAL, "enterprise-1", "store-1"))
				.thenReturn(store());
		when(inventoryRepository.findByIdAndStoreId("inventory-1", "store-1"))
				.thenReturn(Optional.of(inventory));
		when(stockRepository.findByStoreIdAndVariantIdForUpdate("store-1", "variant-1"))
				.thenReturn(Optional.of(stock));

		InventoryResponse response = inventoryService.complete(
				PRINCIPAL, "enterprise-1", "store-1", "inventory-1");

		assertThat(response.status()).isEqualTo(InventoryStatus.COMPLETED);
		assertThat(response.completedAt()).isNotNull();
		assertThat(stock.getAvailable()).isEqualByComparingTo("110");

		ArgumentCaptor<StockMovement> movementCaptor = ArgumentCaptor.forClass(StockMovement.class);
		verify(movementRepository).save(movementCaptor.capture());
		StockMovement movement = movementCaptor.getValue();
		assertThat(movement.getType()).isEqualTo(MovementType.IN);
		assertThat(movement.getQuantity()).isEqualByComparingTo("10");
		assertThat(movement.getReferenceType()).isEqualTo("INVENTORY");
		assertThat(movement.getReferenceId()).isEqualTo("INV-1");
		assertThat(movement.getStock()).isSameAs(stock);
	}

	@Test
	void completePostsNegativeVarianceWhenStockIsSufficient() {
		InventoryCount inventory = inventory("-10");
		Stock stock = stock("100");
		when(enterpriseAccessService.requireStore(PRINCIPAL, "enterprise-1", "store-1"))
				.thenReturn(store());
		when(inventoryRepository.findByIdAndStoreId("inventory-1", "store-1"))
				.thenReturn(Optional.of(inventory));
		when(stockRepository.findByStoreIdAndVariantIdForUpdate("store-1", "variant-1"))
				.thenReturn(Optional.of(stock));

		InventoryResponse response = inventoryService.complete(
				PRINCIPAL, "enterprise-1", "store-1", "inventory-1");

		assertThat(response.status()).isEqualTo(InventoryStatus.COMPLETED);
		assertThat(stock.getAvailable()).isEqualByComparingTo("90");

		ArgumentCaptor<StockMovement> movementCaptor = ArgumentCaptor.forClass(StockMovement.class);
		verify(movementRepository).save(movementCaptor.capture());
		assertThat(movementCaptor.getValue().getType()).isEqualTo(MovementType.OUT);
		assertThat(movementCaptor.getValue().getQuantity()).isEqualByComparingTo("10");
	}

	@Test
	void completeRejectsNegativeVarianceBeyondAvailableStock() {
		InventoryCount inventory = inventory("-20");
		Stock stock = stock("10");
		when(enterpriseAccessService.requireStore(PRINCIPAL, "enterprise-1", "store-1"))
				.thenReturn(store());
		when(inventoryRepository.findByIdAndStoreId("inventory-1", "store-1"))
				.thenReturn(Optional.of(inventory));
		when(stockRepository.findByStoreIdAndVariantIdForUpdate("store-1", "variant-1"))
				.thenReturn(Optional.of(stock));

		assertThatThrownBy(() -> inventoryService.complete(
				PRINCIPAL, "enterprise-1", "store-1", "inventory-1"))
				.isInstanceOf(BadRequestException.class)
				.hasMessage("Cannot apply a negative adjustment larger than the available stock of 'CEM-50'")
				.satisfies(error -> assertThat(((BadRequestException) error).getCode())
						.isEqualTo("INSUFFICIENT_STOCK"));

		assertThat(stock.getAvailable()).isEqualByComparingTo("10");
		assertThat(inventory.getStatus()).isEqualTo(InventoryStatus.DRAFT);
		verify(stockRepository, never()).save(any(Stock.class));
		verify(movementRepository, never()).save(any(StockMovement.class));
		verify(inventoryRepository, never()).save(any(InventoryCount.class));
	}

	private Enterprise enterprise() {
		Enterprise enterprise = Enterprise.builder()
				.name("Kora Retail")
				.currency("XOF")
				.build();
		enterprise.setId("enterprise-1");
		return enterprise;
	}

	private Store store() {
		Store store = Store.builder()
				.location("Lomé, Togo")
				.enterprise(enterprise())
				.build();
		store.setId("store-1");
		return store;
	}

	private ProductVariant variant() {
		ProductVariant variant = ProductVariant.builder()
				.name("Cement")
				.sku("CEM-50")
				.unit(Unit.KILOGRAM)
				.build();
		variant.setId("variant-1");
		return variant;
	}

	private Stock stock(String available) {
		Stock stock = Stock.builder()
				.available(new BigDecimal(available))
				.reserved(BigDecimal.ZERO)
				.averageCost(BigDecimal.ZERO)
				.store(store())
				.variant(variant())
				.build();
		stock.setId("stock-1");
		return stock;
	}

	private InventoryCount inventory(String variance) {
		InventoryCount inventory = InventoryCount.builder()
				.store(store())
				.reference("INV-1")
				.status(InventoryStatus.DRAFT)
				.countedAt(NOW)
				.build();
		inventory.setId("inventory-1");
		inventory.setCreatedAt(NOW);
		inventory.setUpdatedAt(NOW);

		InventoryLine line = InventoryLine.builder()
				.variant(variant())
				.expectedQuantity(new BigDecimal("100"))
				.countedQuantity(new BigDecimal("100").add(new BigDecimal(variance)))
				.varianceQuantity(new BigDecimal(variance))
				.build();
		line.setId("line-1");
		line.setCreatedAt(NOW);
		line.setUpdatedAt(NOW);
		inventory.addLine(line);
		return inventory;
	}

}
