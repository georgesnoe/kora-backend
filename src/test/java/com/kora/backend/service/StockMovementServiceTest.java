package com.kora.backend.service;

import com.kora.backend.dto.request.CreateStockMovementRequest;
import com.kora.backend.dto.response.StockMovementResponse;
import com.kora.backend.entity.Enterprise;
import com.kora.backend.entity.MovementType;
import com.kora.backend.entity.Stock;
import com.kora.backend.entity.StockMovement;
import com.kora.backend.entity.Store;
import com.kora.backend.exception.BadRequestException;
import com.kora.backend.repository.StockMovementRepository;
import com.kora.backend.repository.StockRepository;
import com.kora.backend.repository.StoreRepository;
import com.kora.backend.security.AuthenticatedUser;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class StockMovementServiceTest {

	private static final Instant NOW = Instant.parse("2026-11-28T10:00:00Z");
	private static final AuthenticatedUser PRINCIPAL = new AuthenticatedUser(
			"user-1", "owner@example.com", "session-1");

	@Mock
	private StockMovementRepository movementRepository;

	@Mock
	private StockRepository stockRepository;

	@Mock
	private StoreRepository storeRepository;

	@Mock
	private EnterpriseAccessService enterpriseAccessService;

	@InjectMocks
	private StockMovementService movementService;

	@Test
	void inboundMovementIncreasesAvailableQuantity() {
		Store store = store();
		Stock stock = stock(store, "10");
		when(storeRepository.findByIdAndEnterpriseId("store-1", "enterprise-1"))
				.thenReturn(Optional.of(store));
		when(stockRepository.findByIdAndStoreIdForUpdate("stock-1", "store-1"))
				.thenReturn(Optional.of(stock));
		when(movementRepository.save(any(StockMovement.class))).thenAnswer(invocation -> {
			StockMovement movement = invocation.getArgument(0);
			movement.setId("movement-1");
			movement.setCreatedAt(NOW);
			movement.setUpdatedAt(NOW);
			return movement;
		});

		StockMovementResponse response = movementService.record(
				PRINCIPAL,
				"enterprise-1",
				"store-1",
				"stock-1",
				new CreateStockMovementRequest(
						MovementType.IN, new BigDecimal("5"), NOW));

		assertThat(stock.getAvailable()).isEqualByComparingTo("15");
		assertThat(response.id()).isEqualTo("movement-1");
		assertThat(response.type()).isEqualTo(MovementType.IN);
		assertThat(response.quantity()).isEqualByComparingTo("5");
		assertThat(response.occurredAt()).isEqualTo(NOW);
	}

	@Test
	void outboundMovementDecreasesAvailableQuantity() {
		Store store = store();
		Stock stock = stock(store, "10");
		when(storeRepository.findByIdAndEnterpriseId("store-1", "enterprise-1"))
				.thenReturn(Optional.of(store));
		when(stockRepository.findByIdAndStoreIdForUpdate("stock-1", "store-1"))
				.thenReturn(Optional.of(stock));
		when(movementRepository.save(any(StockMovement.class)))
				.thenAnswer(invocation -> invocation.getArgument(0));

		movementService.record(
				PRINCIPAL,
				"enterprise-1",
				"store-1",
				"stock-1",
				new CreateStockMovementRequest(
						MovementType.OUT, new BigDecimal("4"), NOW));

		assertThat(stock.getAvailable()).isEqualByComparingTo("6");
	}

	@Test
	void rejectsOutboundMovementBeyondAvailableQuantity() {
		Store store = store();
		Stock stock = stock(store, "10");
		when(storeRepository.findByIdAndEnterpriseId("store-1", "enterprise-1"))
				.thenReturn(Optional.of(store));
		when(stockRepository.findByIdAndStoreIdForUpdate("stock-1", "store-1"))
				.thenReturn(Optional.of(stock));

		assertThatThrownBy(() -> movementService.record(
				PRINCIPAL,
				"enterprise-1",
				"store-1",
				"stock-1",
				new CreateStockMovementRequest(
						MovementType.OUT, new BigDecimal("11"), NOW)))
				.isInstanceOf(BadRequestException.class)
				.hasMessage("Only 10 units are available in this stock level");

		assertThat(stock.getAvailable()).isEqualByComparingTo("10");
		verify(stockRepository, never()).save(any(Stock.class));
		verify(movementRepository, never()).save(any(StockMovement.class));
	}

	private Store store() {
		Enterprise enterprise = Enterprise.builder()
				.name("Kora Retail")
				.currency("XOF")
				.build();
		enterprise.setId("enterprise-1");

		Store store = Store.builder()
				.location("Lomé, Togo")
				.enterprise(enterprise)
				.build();
		store.setId("store-1");
		return store;
	}

	private Stock stock(Store store, String quantity) {
		Stock stock = Stock.builder()
				.available(new BigDecimal(quantity))
				.reserved(BigDecimal.ZERO)
				.averageCost(BigDecimal.ZERO)
				.store(store)
				.build();
		stock.setId("stock-1");
		return stock;
	}

}
