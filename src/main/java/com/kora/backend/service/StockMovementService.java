package com.kora.backend.service;

import com.kora.backend.dto.request.CreateStockMovementRequest;
import com.kora.backend.dto.response.StockMovementResponse;
import com.kora.backend.entity.MovementType;
import com.kora.backend.entity.Stock;
import com.kora.backend.entity.StockMovement;
import com.kora.backend.exception.BadRequestException;
import com.kora.backend.exception.NotFoundException;
import com.kora.backend.repository.StockMovementRepository;
import com.kora.backend.repository.StockRepository;
import com.kora.backend.repository.StoreRepository;
import com.kora.backend.security.AuthenticatedUser;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

@Service
@RequiredArgsConstructor
public class StockMovementService {

	private final StockMovementRepository movementRepository;
	private final StockRepository stockRepository;
	private final StoreRepository storeRepository;
	private final EnterpriseAccessService enterpriseAccessService;

	@Transactional
	public StockMovementResponse record(
			AuthenticatedUser principal,
			String enterpriseId,
			String storeId,
			String stockId,
			CreateStockMovementRequest request) {

		Stock stock = requireStockForUpdate(principal, enterpriseId, storeId, stockId);
		BigDecimal quantity = request.quantity();

		if (quantity == null || quantity.signum() <= 0) {
			throw new BadRequestException(
					"INVALID_MOVEMENT_QUANTITY",
					"Quantity must be greater than zero");
		}

		if (request.type() == MovementType.OUT
				&& stock.freeQuantity().compareTo(quantity) < 0) {
			throw new BadRequestException(
					"INSUFFICIENT_STOCK",
					"Only " + stock.freeQuantity().toPlainString()
							+ " units are available in this stock level");
		}

		if (request.type() == MovementType.IN) {
			stock.setAvailable(stock.getAvailable().add(quantity));
		} else {
			stock.issue(quantity);
		}
		stockRepository.save(stock);

		StockMovement movement = StockMovement.builder()
				.type(request.type())
				.quantity(quantity)
				.occurredAt(request.occurredAt() == null ? Instant.now() : request.occurredAt())
				.stock(stock)
				.build();

		return StockMovementResponse.from(movementRepository.save(movement));
	}

	@Transactional(readOnly = true)
	public List<StockMovementResponse> list(
			AuthenticatedUser principal,
			String enterpriseId,
			String storeId,
			String stockId) {

		requireStock(principal, enterpriseId, storeId, stockId);

		return movementRepository.findAllByStockIdOrderByOccurredAtDesc(stockId).stream()
				.map(StockMovementResponse::from)
				.toList();
	}

	private Stock requireStockForUpdate(
			AuthenticatedUser principal,
			String enterpriseId,
			String storeId,
			String stockId) {

		requireStore(principal, enterpriseId, storeId);

		return stockRepository.findByIdAndStoreIdForUpdate(stockId, storeId)
				.orElseThrow(() -> new NotFoundException(
						"STOCK_NOT_FOUND",
						"Stock '" + stockId + "' was not found"));
	}

	private Stock requireStock(
			AuthenticatedUser principal,
			String enterpriseId,
			String storeId,
			String stockId) {

		requireStore(principal, enterpriseId, storeId);

		return stockRepository.findByIdAndStoreId(stockId, storeId)
				.orElseThrow(() -> new NotFoundException(
						"STOCK_NOT_FOUND",
						"Stock '" + stockId + "' was not found"));
	}

	private void requireStore(
			AuthenticatedUser principal,
			String enterpriseId,
			String storeId) {

		enterpriseAccessService.requireAccess(principal, enterpriseId);
		storeRepository.findByIdAndEnterpriseId(storeId, enterpriseId)
				.orElseThrow(() -> new NotFoundException(
						"STORE_NOT_FOUND",
						"Store '" + storeId + "' was not found"));
	}

}
