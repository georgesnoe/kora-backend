package com.kora.backend.service;

import com.kora.backend.dto.request.CreateTransferLineRequest;
import com.kora.backend.dto.request.CreateTransferRequest;
import com.kora.backend.dto.response.TransferResponse;
import com.kora.backend.entity.Enterprise;
import com.kora.backend.entity.MovementType;
import com.kora.backend.entity.ProductVariant;
import com.kora.backend.entity.Stock;
import com.kora.backend.entity.StockMovement;
import com.kora.backend.entity.Store;
import com.kora.backend.entity.Transfer;
import com.kora.backend.entity.TransferLine;
import com.kora.backend.entity.TransferStatus;
import com.kora.backend.entity.Unit;
import com.kora.backend.exception.BadRequestException;
import com.kora.backend.repository.StockMovementRepository;
import com.kora.backend.repository.StockRepository;
import com.kora.backend.repository.StoreRepository;
import com.kora.backend.repository.TransferLineRepository;
import com.kora.backend.repository.TransferRepository;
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
class TransferServiceTest {

	private static final Instant NOW = Instant.parse("2026-11-28T10:00:00Z");
	private static final AuthenticatedUser PRINCIPAL = new AuthenticatedUser(
			"user-1", "owner@example.com", "session-1");

	@Mock
	private TransferRepository transferRepository;

	@Mock
	private TransferLineRepository lineRepository;

	@Mock
	private StoreRepository storeRepository;

	@Mock
	private StockRepository stockRepository;

	@Mock
	private StockMovementRepository movementRepository;

	@Mock
	private EnterpriseAccessService enterpriseAccessService;

	@InjectMocks
	private TransferService transferService;

	@Test
	void createsDraftTransferWithLines() {
		Store source = store("store-1", "Downtown");
		Store destination = store("store-2", "Airport");
		when(enterpriseAccessService.requireAccess(PRINCIPAL, "enterprise-1"))
				.thenReturn(enterprise());
		when(enterpriseAccessService.requireStore(PRINCIPAL, "enterprise-1", "store-1"))
				.thenReturn(source);
		when(enterpriseAccessService.requireStore(PRINCIPAL, "enterprise-1", "store-2"))
				.thenReturn(destination);
		when(transferRepository.existsByReference("TRF-1")).thenReturn(false);
		when(transferRepository.save(any(Transfer.class))).thenAnswer(invocation -> {
			Transfer transfer = invocation.getArgument(0);
			transfer.setId("transfer-1");
			transfer.setCreatedAt(NOW);
			transfer.setUpdatedAt(NOW);
			return transfer;
		});
		when(enterpriseAccessService.requireVariant("enterprise-1", "variant-1"))
				.thenReturn(variant());
		when(lineRepository.save(any(TransferLine.class))).thenAnswer(invocation -> {
			TransferLine line = invocation.getArgument(0);
			line.setId("line-1");
			line.setCreatedAt(NOW);
			line.setUpdatedAt(NOW);
			return line;
		});

		TransferResponse response = transferService.create(
				PRINCIPAL,
				"enterprise-1",
				new CreateTransferRequest(
						"  TRF-1  ", "store-1", "store-2", NOW, "  Weekly restock  ",
						List.of(new CreateTransferLineRequest("variant-1", new BigDecimal("5")))));

		assertThat(response.reference()).isEqualTo("TRF-1");
		assertThat(response.status()).isEqualTo(TransferStatus.DRAFT);
		assertThat(response.sourceStoreId()).isEqualTo("store-1");
		assertThat(response.destinationStoreId()).isEqualTo("store-2");
		assertThat(response.notes()).isEqualTo("Weekly restock");
		assertThat(response.lines()).hasSize(1);
		assertThat(response.lines().get(0).quantity()).isEqualByComparingTo("5");
		assertThat(response.lines().get(0).receivedQuantity()).isEqualByComparingTo("0");

		ArgumentCaptor<TransferLine> lineCaptor = ArgumentCaptor.forClass(TransferLine.class);
		verify(lineRepository).save(lineCaptor.capture());
		assertThat(lineCaptor.getValue().getTransfer().getId()).isEqualTo("transfer-1");
		verify(movementRepository, never()).save(any(StockMovement.class));
	}

	@Test
	void rejectsTransferBetweenTheSameStore() {
		Store store = store("store-1", "Downtown");
		when(enterpriseAccessService.requireAccess(PRINCIPAL, "enterprise-1"))
				.thenReturn(enterprise());
		when(enterpriseAccessService.requireStore(PRINCIPAL, "enterprise-1", "store-1"))
				.thenReturn(store);

		assertThatThrownBy(() -> transferService.create(
				PRINCIPAL,
				"enterprise-1",
				new CreateTransferRequest(
						"TRF-1", "store-1", "store-1", NOW, null,
						List.of(new CreateTransferLineRequest("variant-1", new BigDecimal("5"))))))
				.isInstanceOf(BadRequestException.class)
				.hasMessage("Source and destination stores must be different")
				.satisfies(error -> assertThat(((BadRequestException) error).getCode())
						.isEqualTo("SAME_STORE"));

		verify(transferRepository, never()).save(any(Transfer.class));
		verify(lineRepository, never()).save(any(TransferLine.class));
	}

	@Test
	void shipDebitsSourceStockAndMarksTransferInTransit() {
		Transfer transfer = transfer(TransferStatus.DRAFT);
		Stock sourceStock = stock(store("store-1", "Downtown"), "10");
		when(transferRepository.findByIdAndEnterpriseId("transfer-1", "enterprise-1"))
				.thenReturn(Optional.of(transfer));
		when(stockRepository.findByStoreIdAndVariantIdForUpdate("store-1", "variant-1"))
				.thenReturn(Optional.of(sourceStock));

		TransferResponse response = transferService.ship(PRINCIPAL, "enterprise-1", "transfer-1");

		assertThat(response.status()).isEqualTo(TransferStatus.IN_TRANSIT);
		assertThat(sourceStock.getAvailable()).isEqualByComparingTo("5");

		ArgumentCaptor<StockMovement> movementCaptor = ArgumentCaptor.forClass(StockMovement.class);
		verify(movementRepository).save(movementCaptor.capture());
		StockMovement movement = movementCaptor.getValue();
		assertThat(movement.getType()).isEqualTo(MovementType.OUT);
		assertThat(movement.getQuantity()).isEqualByComparingTo("5");
		assertThat(movement.getReferenceType()).isEqualTo("TRANSFER");
		assertThat(movement.getReferenceId()).isEqualTo("TRF-1");
		assertThat(movement.getStock()).isSameAs(sourceStock);
	}

	@Test
	void completeCreditsDestinationStockAndSetsReceivedQuantity() {
		Transfer transfer = transfer(TransferStatus.IN_TRANSIT);
		Stock destinationStock = stock(store("store-2", "Airport"), "3");
		when(transferRepository.findByIdAndEnterpriseId("transfer-1", "enterprise-1"))
				.thenReturn(Optional.of(transfer));
		when(stockRepository.findByStoreIdAndVariantIdForUpdate("store-2", "variant-1"))
				.thenReturn(Optional.of(destinationStock));

		TransferResponse response = transferService.complete(PRINCIPAL, "enterprise-1", "transfer-1");

		assertThat(response.status()).isEqualTo(TransferStatus.COMPLETED);
		assertThat(response.completedAt()).isNotNull();
		assertThat(destinationStock.getAvailable()).isEqualByComparingTo("8");
		assertThat(response.lines()).hasSize(1);
		assertThat(response.lines().get(0).receivedQuantity()).isEqualByComparingTo("5");
		assertThat(transfer.getLines().iterator().next().getReceivedQuantity())
				.isEqualByComparingTo("5");

		ArgumentCaptor<StockMovement> movementCaptor = ArgumentCaptor.forClass(StockMovement.class);
		verify(movementRepository).save(movementCaptor.capture());
		StockMovement movement = movementCaptor.getValue();
		assertThat(movement.getType()).isEqualTo(MovementType.IN);
		assertThat(movement.getQuantity()).isEqualByComparingTo("5");
		assertThat(movement.getReferenceType()).isEqualTo("TRANSFER");
		verify(lineRepository).save(any(TransferLine.class));
	}

	@Test
	void cancellingInTransitTransferReturnsStockToSource() {
		Transfer transfer = transfer(TransferStatus.IN_TRANSIT);
		Stock sourceStock = stock(store("store-1", "Downtown"), "5");
		when(transferRepository.findByIdAndEnterpriseId("transfer-1", "enterprise-1"))
				.thenReturn(Optional.of(transfer));
		when(stockRepository.findByStoreIdAndVariantIdForUpdate("store-1", "variant-1"))
				.thenReturn(Optional.of(sourceStock));

		TransferResponse response = transferService.cancel(PRINCIPAL, "enterprise-1", "transfer-1");

		assertThat(response.status()).isEqualTo(TransferStatus.CANCELLED);
		assertThat(sourceStock.getAvailable()).isEqualByComparingTo("10");

		ArgumentCaptor<StockMovement> movementCaptor = ArgumentCaptor.forClass(StockMovement.class);
		verify(movementRepository).save(movementCaptor.capture());
		StockMovement movement = movementCaptor.getValue();
		assertThat(movement.getType()).isEqualTo(MovementType.IN);
		assertThat(movement.getQuantity()).isEqualByComparingTo("5");
		assertThat(movement.getNote()).isEqualTo("Cancelled transfer returned to source");
	}

	private Enterprise enterprise() {
		Enterprise enterprise = Enterprise.builder()
				.name("Kora Retail")
				.currency("XOF")
				.build();
		enterprise.setId("enterprise-1");
		return enterprise;
	}

	private Store store(String id, String name) {
		Store store = Store.builder()
				.name(name)
				.location("Lomé, Togo")
				.enterprise(enterprise())
				.build();
		store.setId(id);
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

	private Stock stock(Store store, String available) {
		Stock stock = Stock.builder()
				.available(new BigDecimal(available))
				.reserved(BigDecimal.ZERO)
				.averageCost(BigDecimal.ZERO)
				.store(store)
				.variant(variant())
				.build();
		stock.setId("stock-1");
		return stock;
	}

	private Transfer transfer(TransferStatus status) {
		Transfer transfer = Transfer.builder()
				.enterprise(enterprise())
				.sourceStore(store("store-1", "Downtown"))
				.destinationStore(store("store-2", "Airport"))
				.reference("TRF-1")
				.status(status)
				.requestedAt(NOW)
				.build();
		transfer.setId("transfer-1");
		transfer.setCreatedAt(NOW);
		transfer.setUpdatedAt(NOW);

		TransferLine line = TransferLine.builder()
				.variant(variant())
				.quantity(new BigDecimal("5"))
				.receivedQuantity(BigDecimal.ZERO)
				.build();
		line.setId("line-1");
		line.setCreatedAt(NOW);
		line.setUpdatedAt(NOW);
		transfer.addLine(line);
		return transfer;
	}

}
