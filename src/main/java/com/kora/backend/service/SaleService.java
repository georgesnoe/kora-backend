package com.kora.backend.service;

import com.kora.backend.dto.request.CreateSaleLineRequest;
import com.kora.backend.dto.request.CreateSaleRequest;
import com.kora.backend.dto.request.UpdateSaleRequest;
import com.kora.backend.dto.response.SaleResponse;
import com.kora.backend.entity.Batch;
import com.kora.backend.entity.BatchStatus;
import com.kora.backend.entity.Enterprise;
import com.kora.backend.entity.MovementType;
import com.kora.backend.entity.ProductVariant;
import com.kora.backend.entity.Sale;
import com.kora.backend.entity.SaleLine;
import com.kora.backend.entity.SaleStatus;
import com.kora.backend.entity.SerialNumber;
import com.kora.backend.entity.SerialNumberStatus;
import com.kora.backend.entity.Stock;
import com.kora.backend.entity.StockMovement;
import com.kora.backend.entity.Store;
import com.kora.backend.entity.TrackingMode;
import com.kora.backend.exception.BadRequestException;
import com.kora.backend.exception.ConflictException;
import com.kora.backend.exception.NotFoundException;
import com.kora.backend.repository.BatchRepository;
import com.kora.backend.repository.PaymentRepository;
import com.kora.backend.repository.SaleLineRepository;
import com.kora.backend.repository.SaleRepository;
import com.kora.backend.repository.SerialNumberRepository;
import com.kora.backend.repository.StockMovementRepository;
import com.kora.backend.repository.StockRepository;
import com.kora.backend.security.AuthenticatedUser;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class SaleService {

	private static final String REFERENCE_TYPE = "SALE";

	private final SaleRepository saleRepository;
	private final SaleLineRepository lineRepository;
	private final StockRepository stockRepository;
	private final StockMovementRepository movementRepository;
	private final PaymentRepository paymentRepository;
	private final BatchRepository batchRepository;
	private final SerialNumberRepository serialNumberRepository;
	private final EnterpriseAccessService enterpriseAccessService;

	@Transactional
	public SaleResponse create(
			AuthenticatedUser principal,
			String enterpriseId,
			String storeId,
			CreateSaleRequest request) {

		Enterprise enterprise = enterpriseAccessService.requireAccess(principal, enterpriseId);
		Store store = enterpriseAccessService.requireStore(principal, enterpriseId, storeId);
		String reference = requireText(request.reference(), "Reference");

		if (saleRepository.existsByReference(reference)) {
			throw new ConflictException(
					"SALE_REFERENCE_EXISTS",
					"A sale with reference '" + reference + "' already exists");
		}

		Sale sale = Sale.builder()
				.enterprise(enterprise)
				.store(store)
				.reference(reference)
				.status(SaleStatus.DRAFT)
				.soldAt(request.soldAt() == null ? Instant.now() : request.soldAt())
				.customerName(normalizeOptional(request.customerName()))
				.notes(normalizeOptional(request.notes()))
				.build();

		saleRepository.save(sale);
		createLines(enterpriseId, sale, request.lines());
		sale.recalculateTotal();
		saleRepository.save(sale);

		return toResponse(sale);
	}

	@Transactional(readOnly = true)
	public List<SaleResponse> list(AuthenticatedUser principal, String enterpriseId) {
		enterpriseAccessService.requireAccess(principal, enterpriseId);

		return saleRepository.findAllByEnterpriseIdOrderBySoldAtDesc(enterpriseId).stream()
				.map(this::toResponse)
				.toList();
	}

	@Transactional(readOnly = true)
	public List<SaleResponse> listByStore(
			AuthenticatedUser principal,
			String enterpriseId,
			String storeId) {

		enterpriseAccessService.requireStore(principal, enterpriseId, storeId);

		return saleRepository.findAllByStoreIdOrderBySoldAtDesc(storeId).stream()
				.map(this::toResponse)
				.toList();
	}

	@Transactional(readOnly = true)
	public SaleResponse get(
			AuthenticatedUser principal,
			String enterpriseId,
			String storeId,
			String saleId) {

		return toResponse(requireSale(principal, enterpriseId, storeId, saleId));
	}

	@Transactional
	public SaleResponse update(
			AuthenticatedUser principal,
			String enterpriseId,
			String storeId,
			String saleId,
			UpdateSaleRequest request) {

		Sale sale = requireSale(principal, enterpriseId, storeId, saleId);
		requireStatus(sale, SaleStatus.DRAFT, "updated");

		if (request.soldAt() == null && request.customerName() == null
				&& request.notes() == null && request.lines() == null) {
			throw new BadRequestException(
					"NOTHING_TO_UPDATE",
					"At least one of 'soldAt', 'customerName', 'notes' or 'lines' must be provided");
		}

		if (request.soldAt() != null) {
			sale.setSoldAt(request.soldAt());
		}

		if (request.customerName() != null) {
			sale.setCustomerName(normalizeOptional(request.customerName()));
		}

		if (request.notes() != null) {
			sale.setNotes(normalizeOptional(request.notes()));
		}

		if (request.lines() != null) {
			for (SaleLine line : List.copyOf(sale.getLines())) {
				sale.removeLine(line);
				lineRepository.delete(line);
			}

			createLines(enterpriseId, sale, request.lines());
			sale.recalculateTotal();
		}

		return toResponse(saleRepository.save(sale));
	}

	@Transactional
	public SaleResponse complete(
			AuthenticatedUser principal,
			String enterpriseId,
			String storeId,
			String saleId) {

		Sale sale = requireSale(principal, enterpriseId, storeId, saleId);
		requireStatus(sale, SaleStatus.DRAFT, "completed");

		for (SaleLine line : sale.getLines()) {
			Stock stock = stockRepository
					.findByStoreIdAndVariantIdForUpdate(storeId, line.getVariant().getId())
					.orElseThrow(() -> new BadRequestException(
							"INSUFFICIENT_STOCK",
							"No stock level exists for variant '" + line.getVariant().getSku() + "'"));

			if (stock.freeQuantity().compareTo(line.getQuantity()) < 0) {
				throw new BadRequestException(
						"INSUFFICIENT_STOCK",
						"Only " + stock.freeQuantity().toPlainString()
								+ " units of '" + line.getVariant().getSku() + "' are available");
			}

			allocateTrackedUnits(line.getVariant(), line.getQuantity());
			stock.issue(line.getQuantity());
			stockRepository.save(stock);

			StockMovement movement = StockMovement.builder()
					.type(MovementType.OUT)
					.quantity(line.getQuantity())
					.occurredAt(Instant.now())
					.referenceType(REFERENCE_TYPE)
					.referenceId(saleId)
					.note("Sale " + sale.getReference())
					.stock(stock)
					.build();
			movementRepository.save(movement);
		}

		sale.setStatus(SaleStatus.COMPLETED);
		return toResponse(saleRepository.save(sale));
	}

	@Transactional
	public SaleResponse cancel(
			AuthenticatedUser principal,
			String enterpriseId,
			String storeId,
			String saleId) {

		Sale sale = requireSale(principal, enterpriseId, storeId, saleId);
		requireStatus(sale, SaleStatus.DRAFT, "cancelled");

		sale.setStatus(SaleStatus.CANCELLED);
		return toResponse(saleRepository.save(sale));
	}

	@Transactional
	public SaleResponse refund(
			AuthenticatedUser principal,
			String enterpriseId,
			String storeId,
			String saleId) {

		Sale sale = requireSale(principal, enterpriseId, storeId, saleId);
		requireStatus(sale, SaleStatus.COMPLETED, "refunded");

		for (SaleLine line : sale.getLines()) {
			Stock stock = stockRepository
					.findByStoreIdAndVariantIdForUpdate(storeId, line.getVariant().getId())
					.orElseThrow(() -> new NotFoundException(
							"STOCK_NOT_FOUND",
							"No stock level exists for variant '" + line.getVariant().getSku() + "'"));

			stock.applyReceipt(line.getQuantity(), stock.getAverageCost());
			stockRepository.save(stock);
			restoreTrackedUnits(line.getVariant(), line.getQuantity());

			StockMovement movement = StockMovement.builder()
					.type(MovementType.IN)
					.quantity(line.getQuantity())
					.occurredAt(Instant.now())
					.referenceType("SALE_REFUND")
					.referenceId(saleId)
					.note("Refund of sale " + sale.getReference())
					.stock(stock)
					.build();
			movementRepository.save(movement);
		}

		sale.setStatus(SaleStatus.REFUNDED);
		return toResponse(saleRepository.save(sale));
	}

	private void createLines(String enterpriseId, Sale sale, List<CreateSaleLineRequest> requests) {
		Set<String> variantIds = new HashSet<>();

		for (CreateSaleLineRequest request : requests) {
			if (!variantIds.add(request.variantId())) {
				throw new BadRequestException(
						"DUPLICATE_VARIANT",
						"A variant cannot appear twice in the same sale");
			}

			ProductVariant variant = enterpriseAccessService.requireVariant(
					enterpriseId, request.variantId());
			SaleLine line = SaleLine.builder()
					.variant(variant)
					.quantity(request.quantity())
					.unitPrice(request.unitPrice())
					.discount(request.discount() == null ? BigDecimal.ZERO : request.discount())
					.build();
			sale.addLine(line);
			lineRepository.save(line);
		}
	}

	/** Consumes batches (FEFO) or serial numbers for tracked variants. */
	private void allocateTrackedUnits(ProductVariant variant, BigDecimal quantity) {
		TrackingMode mode = variant.getTrackingMode();

		if (mode == TrackingMode.BATCH) {
			BigDecimal remaining = quantity;

			for (Batch batch : batchRepository.findAllByVariantIdOrderByExpiryDateAsc(variant.getId())) {
				if (remaining.signum() <= 0) {
					break;
				}

				if (batch.getStatus() != BatchStatus.AVAILABLE
						|| (batch.getExpiryDate() != null
								&& batch.getExpiryDate().isBefore(LocalDate.now()))) {
					continue;
				}

				BigDecimal used = remaining.min(batch.getQuantity());
				batch.setQuantity(batch.getQuantity().subtract(used));
				batchRepository.save(batch);
				remaining = remaining.subtract(used);
			}

			if (remaining.signum() > 0) {
				throw new BadRequestException(
						"INSUFFICIENT_BATCH_STOCK",
						"Not enough available batches for variant '" + variant.getSku() + "'");
			}

			return;
		}

		if (mode == TrackingMode.SERIAL) {
			if (quantity.stripTrailingZeros().scale() > 0) {
				throw new BadRequestException(
						"INVALID_SERIAL_QUANTITY",
						"Serialized variants can only be sold in whole units");
			}

			List<SerialNumber> available = serialNumberRepository
					.findAllByVariantIdOrderByNumberAsc(variant.getId()).stream()
					.filter(serial -> serial.getStatus() == SerialNumberStatus.IN_STOCK)
					.limit(quantity.longValue())
					.sorted(Comparator.comparing(SerialNumber::getNumber))
					.toList();

			if (available.size() < quantity.longValue()) {
				throw new BadRequestException(
						"INSUFFICIENT_SERIAL_STOCK",
						"Not enough serial numbers in stock for variant '" + variant.getSku() + "'");
			}

			for (SerialNumber serial : available) {
				serial.setStatus(SerialNumberStatus.SOLD);
				serialNumberRepository.save(serial);
			}
		}
	}

	/** Best-effort reversal of tracked units consumed when the sale was completed. */
	private void restoreTrackedUnits(ProductVariant variant, BigDecimal quantity) {
		TrackingMode mode = variant.getTrackingMode();

		if (mode == TrackingMode.BATCH) {
			List<Batch> batches = batchRepository.findAllByVariantIdOrderByExpiryDateAsc(
					variant.getId());

			if (!batches.isEmpty()) {
				Batch batch = batches.getFirst();
				batch.setQuantity(batch.getQuantity().add(quantity));
				batchRepository.save(batch);
			}

			return;
		}

		if (mode == TrackingMode.SERIAL) {
			List<SerialNumber> sold = serialNumberRepository
					.findAllByVariantIdOrderByNumberAsc(variant.getId()).stream()
					.filter(serial -> serial.getStatus() == SerialNumberStatus.SOLD)
					.limit(quantity.longValue())
					.toList();

			for (SerialNumber serial : sold) {
				serial.setStatus(SerialNumberStatus.IN_STOCK);
				serialNumberRepository.save(serial);
			}
		}
	}

	private SaleResponse toResponse(Sale sale) {
		return SaleResponse.from(sale, paymentRepository.sumAmountBySaleId(sale.getId()));
	}

	private Sale requireSale(
			AuthenticatedUser principal,
			String enterpriseId,
			String storeId,
			String saleId) {

		enterpriseAccessService.requireStore(principal, enterpriseId, storeId);
		return saleRepository.findByIdAndEnterpriseIdAndStoreId(saleId, enterpriseId, storeId)
				.orElseThrow(() -> new NotFoundException(
						"SALE_NOT_FOUND",
						"Sale '" + saleId + "' was not found"));
	}

	private void requireStatus(Sale sale, SaleStatus expected, String action) {
		if (sale.getStatus() != expected) {
			throw new BadRequestException(
					"INVALID_SALE_STATUS",
					"Only a " + expected + " sale can be " + action);
		}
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
