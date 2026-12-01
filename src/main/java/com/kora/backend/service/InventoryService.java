package com.kora.backend.service;

import com.kora.backend.dto.request.CreateInventoryLineRequest;
import com.kora.backend.dto.request.CreateInventoryRequest;
import com.kora.backend.dto.request.UpdateInventoryRequest;
import com.kora.backend.dto.response.InventoryResponse;
import com.kora.backend.entity.InventoryCount;
import com.kora.backend.entity.InventoryLine;
import com.kora.backend.entity.InventoryStatus;
import com.kora.backend.entity.MovementType;
import com.kora.backend.entity.ProductVariant;
import com.kora.backend.entity.Stock;
import com.kora.backend.entity.StockMovement;
import com.kora.backend.entity.Store;
import com.kora.backend.exception.BadRequestException;
import com.kora.backend.exception.ConflictException;
import com.kora.backend.exception.NotFoundException;
import com.kora.backend.repository.InventoryLineRepository;
import com.kora.backend.repository.InventoryRepository;
import com.kora.backend.repository.StockMovementRepository;
import com.kora.backend.repository.StockRepository;
import com.kora.backend.security.AuthenticatedUser;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class InventoryService {

	private static final String REFERENCE_TYPE = "INVENTORY";

	private final InventoryRepository inventoryRepository;
	private final InventoryLineRepository lineRepository;
	private final StockRepository stockRepository;
	private final StockMovementRepository movementRepository;
	private final EnterpriseAccessService enterpriseAccessService;

	@Transactional
	public InventoryResponse create(
			AuthenticatedUser principal,
			String enterpriseId,
			String storeId,
			CreateInventoryRequest request) {

		Store store = enterpriseAccessService.requireStore(principal, enterpriseId, storeId);
		String reference = requireText(request.reference(), "Reference");

		if (inventoryRepository.existsByReference(reference)) {
			throw new ConflictException(
					"INVENTORY_REFERENCE_EXISTS",
					"A stocktaking session with reference '" + reference + "' already exists");
		}

		InventoryCount inventory = InventoryCount.builder()
				.store(store)
				.reference(reference)
				.status(InventoryStatus.DRAFT)
				.countedAt(request.countedAt() == null ? Instant.now() : request.countedAt())
				.notes(normalizeOptional(request.notes()))
				.build();

		inventoryRepository.save(inventory);
		createLines(enterpriseId, storeId, inventory, request.lines());
		inventoryRepository.save(inventory);

		return InventoryResponse.from(inventory);
	}

	@Transactional(readOnly = true)
	public List<InventoryResponse> list(
			AuthenticatedUser principal,
			String enterpriseId,
			String storeId) {

		enterpriseAccessService.requireStore(principal, enterpriseId, storeId);

		return inventoryRepository.findAllByStoreIdOrderByCountedAtDesc(storeId).stream()
				.map(InventoryResponse::from)
				.toList();
	}

	@Transactional(readOnly = true)
	public InventoryResponse get(
			AuthenticatedUser principal,
			String enterpriseId,
			String storeId,
			String inventoryId) {

		return InventoryResponse.from(requireInventory(principal, enterpriseId, storeId, inventoryId));
	}

	@Transactional
	public InventoryResponse update(
			AuthenticatedUser principal,
			String enterpriseId,
			String storeId,
			String inventoryId,
			UpdateInventoryRequest request) {

		InventoryCount inventory = requireInventory(principal, enterpriseId, storeId, inventoryId);

		if (inventory.getStatus() == InventoryStatus.COMPLETED
				|| inventory.getStatus() == InventoryStatus.CANCELLED) {
			throw new BadRequestException(
					"INVALID_INVENTORY_STATUS",
					"This stocktaking session is " + inventory.getStatus() + " and cannot be updated");
		}

		if (request.countedAt() == null && request.notes() == null && request.lines() == null) {
			throw new BadRequestException(
					"NOTHING_TO_UPDATE",
					"At least one of 'countedAt', 'notes' or 'lines' must be provided");
		}

		if (request.countedAt() != null) {
			inventory.setCountedAt(request.countedAt());
		}

		if (request.notes() != null) {
			inventory.setNotes(normalizeOptional(request.notes()));
		}

		if (request.lines() != null) {
			for (InventoryLine line : List.copyOf(inventory.getLines())) {
				inventory.removeLine(line);
				lineRepository.delete(line);
			}

			createLines(enterpriseId, storeId, inventory, request.lines());
		}

		inventoryRepository.save(inventory);

		return InventoryResponse.from(inventory);
	}

	@Transactional
	public InventoryResponse start(
			AuthenticatedUser principal,
			String enterpriseId,
			String storeId,
			String inventoryId) {

		InventoryCount inventory = requireInventory(principal, enterpriseId, storeId, inventoryId);

		if (inventory.getStatus() != InventoryStatus.DRAFT) {
			throw new BadRequestException(
					"INVALID_INVENTORY_STATUS",
					"Only a draft stocktaking session can be started");
		}

		inventory.setStatus(InventoryStatus.IN_PROGRESS);
		inventoryRepository.save(inventory);
		return InventoryResponse.from(inventory);
	}

	/** Posts the variance of each line as a signed stock adjustment. */
	@Transactional
	public InventoryResponse complete(
			AuthenticatedUser principal,
			String enterpriseId,
			String storeId,
			String inventoryId) {

		InventoryCount inventory = requireInventory(principal, enterpriseId, storeId, inventoryId);

		if (inventory.getStatus() == InventoryStatus.COMPLETED
				|| inventory.getStatus() == InventoryStatus.CANCELLED) {
			throw new BadRequestException(
					"INVALID_INVENTORY_STATUS",
					"This stocktaking session is " + inventory.getStatus() + " and cannot be completed");
		}

		for (InventoryLine line : inventory.getLines()) {
			BigDecimal variance = line.getVarianceQuantity();

			if (variance.signum() == 0) {
				continue;
			}

			Stock stock = stockRepository.findByStoreIdAndVariantIdForUpdate(
					storeId, line.getVariant().getId())
					.orElseThrow(() -> new NotFoundException(
							"STOCK_NOT_FOUND",
							"No stock level exists for variant '" + line.getVariant().getSku() + "'"));

			if (variance.signum() < 0
					&& stock.freeQuantity().compareTo(variance.abs()) < 0) {
				throw new BadRequestException(
						"INSUFFICIENT_STOCK",
						"Cannot apply a negative adjustment larger than the available stock of '"
								+ line.getVariant().getSku() + "'");
			}

			if (variance.signum() > 0) {
				stock.applyReceipt(variance, stock.getAverageCost());
			} else {
				stock.issue(variance.abs());
			}
			stockRepository.save(stock);

			StockMovement movement = StockMovement.builder()
					.type(variance.signum() > 0 ? MovementType.IN : MovementType.OUT)
					.quantity(variance.abs())
					.occurredAt(Instant.now())
					.referenceType(REFERENCE_TYPE)
					.referenceId(inventory.getReference())
					.note("Stocktaking adjustment for " + inventory.getReference())
					.stock(stock)
					.build();
			movementRepository.save(movement);
		}

		inventory.setStatus(InventoryStatus.COMPLETED);
		inventory.setCompletedAt(Instant.now());
		inventoryRepository.save(inventory);
		return InventoryResponse.from(inventory);
	}

	@Transactional
	public InventoryResponse cancel(
			AuthenticatedUser principal,
			String enterpriseId,
			String storeId,
			String inventoryId) {

		InventoryCount inventory = requireInventory(principal, enterpriseId, storeId, inventoryId);

		if (inventory.getStatus() == InventoryStatus.COMPLETED
				|| inventory.getStatus() == InventoryStatus.CANCELLED) {
			throw new BadRequestException(
					"INVALID_INVENTORY_STATUS",
					"This stocktaking session is " + inventory.getStatus() + " and cannot be cancelled");
		}

		inventory.setStatus(InventoryStatus.CANCELLED);
		inventoryRepository.save(inventory);
		return InventoryResponse.from(inventory);
	}

	private void createLines(
			String enterpriseId,
			String storeId,
			InventoryCount inventory,
			List<CreateInventoryLineRequest> requests) {

		Set<String> variantIds = new HashSet<>();

		for (CreateInventoryLineRequest request : requests) {
			if (!variantIds.add(request.variantId())) {
				throw new BadRequestException(
						"DUPLICATE_VARIANT",
						"A variant cannot appear twice in the same stocktaking session");
			}

			ProductVariant variant = enterpriseAccessService.requireVariant(
					enterpriseId, request.variantId());
			BigDecimal expected = stockRepository
					.findByStoreIdAndVariantId(storeId, variant.getId())
					.map(Stock::getAvailable)
					.orElse(BigDecimal.ZERO);

			InventoryLine line = InventoryLine.builder()
					.variant(variant)
					.expectedQuantity(expected)
					.countedQuantity(request.countedQuantity())
					.varianceQuantity(request.countedQuantity().subtract(expected))
					.notes(normalizeOptional(request.notes()))
					.build();
			inventory.addLine(line);
			lineRepository.save(line);
		}
	}

	private InventoryCount requireInventory(
			AuthenticatedUser principal,
			String enterpriseId,
			String storeId,
			String inventoryId) {

		enterpriseAccessService.requireStore(principal, enterpriseId, storeId);
		return inventoryRepository.findByIdAndStoreId(inventoryId, storeId)
				.orElseThrow(() -> new NotFoundException(
						"INVENTORY_NOT_FOUND",
						"Stocktaking session '" + inventoryId + "' was not found"));
	}

	private String requireText(String value, String field) {
		if (value == null || value.isBlank()) {
			throw new BadRequestException("INVALID_VALUE", field + " is required");
		}

		return value.trim();
	}

	private String normalizeOptional(String value) {
		if (value == null || value.isBlank()) {
			return null;
		}

		return value.trim();
	}

}
