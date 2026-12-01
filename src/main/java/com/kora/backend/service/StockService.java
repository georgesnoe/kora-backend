package com.kora.backend.service;

import com.kora.backend.dto.request.CreateStockRequest;
import com.kora.backend.dto.response.StockResponse;
import com.kora.backend.entity.MovementType;
import com.kora.backend.entity.ProductVariant;
import com.kora.backend.entity.Stock;
import com.kora.backend.entity.StockMovement;
import com.kora.backend.entity.Store;
import com.kora.backend.exception.ConflictException;
import com.kora.backend.exception.NotFoundException;
import com.kora.backend.repository.ProductVariantRepository;
import com.kora.backend.repository.StockMovementRepository;
import com.kora.backend.repository.StockRepository;
import com.kora.backend.repository.StoreRepository;
import com.kora.backend.security.AuthenticatedUser;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;

@Service
@RequiredArgsConstructor
public class StockService {

	private final StockRepository stockRepository;
	private final StockMovementRepository stockMovementRepository;
	private final StoreRepository storeRepository;
	private final ProductVariantRepository variantRepository;
	private final EnterpriseAccessService enterpriseAccessService;

	@Transactional
	public StockResponse create(
			AuthenticatedUser principal,
			String enterpriseId,
			String storeId,
			CreateStockRequest request) {

		Store store = requireStore(principal, enterpriseId, storeId);
		ProductVariant variant = requireVariant(enterpriseId, request.variantId());

		if (stockRepository.existsByStoreIdAndVariantId(storeId, variant.getId())) {
			throw new ConflictException(
					"STOCK_ALREADY_EXISTS",
					"This variant already has a stock level in the store");
		}

		BigDecimal quantity = request.initialQuantity() == null
				? BigDecimal.ZERO
				: request.initialQuantity();

		Stock stock = Stock.builder()
				.available(quantity)
				.reserved(BigDecimal.ZERO)
				.averageCost(BigDecimal.ZERO)
				.store(store)
				.variant(variant)
				.build();
		stockRepository.save(stock);

		if (quantity.signum() > 0) {
			StockMovement movement = StockMovement.builder()
					.type(MovementType.IN)
					.quantity(quantity)
					.occurredAt(Instant.now())
					.stock(stock)
					.build();
			stockMovementRepository.save(movement);
		}

		return StockResponse.from(stock);
	}

	@Transactional(readOnly = true)
	public List<StockResponse> list(
			AuthenticatedUser principal,
			String enterpriseId,
			String storeId) {

		requireStore(principal, enterpriseId, storeId);

		return stockRepository.findAllByStoreIdOrderByCreatedAtAsc(storeId).stream()
				.map(StockResponse::from)
				.sorted(Comparator
						.comparing(StockResponse::productName, String.CASE_INSENSITIVE_ORDER)
						.thenComparing(StockResponse::variantName, String.CASE_INSENSITIVE_ORDER))
				.toList();
	}

	@Transactional(readOnly = true)
	public StockResponse get(
			AuthenticatedUser principal,
			String enterpriseId,
			String storeId,
			String stockId) {

		return StockResponse.from(requireStock(principal, enterpriseId, storeId, stockId));
	}

	private Store requireStore(
			AuthenticatedUser principal,
			String enterpriseId,
			String storeId) {

		enterpriseAccessService.requireAccess(principal, enterpriseId);

		return storeRepository.findByIdAndEnterpriseId(storeId, enterpriseId)
				.orElseThrow(() -> new NotFoundException(
						"STORE_NOT_FOUND",
						"Store '" + storeId + "' was not found"));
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

	private ProductVariant requireVariant(String enterpriseId, String variantId) {
		ProductVariant variant = variantRepository.findById(variantId)
				.orElseThrow(() -> new NotFoundException(
						"VARIANT_NOT_FOUND",
						"Variant '" + variantId + "' was not found"));

		if (!variant.getProduct().getEnterprise().getId().equals(enterpriseId)) {
			throw new NotFoundException(
					"VARIANT_NOT_FOUND",
					"Variant '" + variantId + "' was not found");
		}

		return variant;
	}

}
