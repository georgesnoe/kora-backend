package com.kora.backend.service;

import com.kora.backend.dto.request.CreatePurchaseOrderLineRequest;
import com.kora.backend.dto.request.CreatePurchaseOrderRequest;
import com.kora.backend.dto.request.ReceivePurchaseOrderRequest;
import com.kora.backend.dto.request.UpdatePurchaseOrderRequest;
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
import com.kora.backend.exception.ConflictException;
import com.kora.backend.exception.NotFoundException;
import com.kora.backend.repository.PurchaseOrderLineRepository;
import com.kora.backend.repository.PurchaseOrderRepository;
import com.kora.backend.repository.StockMovementRepository;
import com.kora.backend.repository.StockRepository;
import com.kora.backend.repository.StoreRepository;
import com.kora.backend.repository.SupplierRepository;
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
public class PurchaseOrderService {

	private static final String REFERENCE_TYPE = "PURCHASE_ORDER";

	private final PurchaseOrderRepository orderRepository;
	private final PurchaseOrderLineRepository lineRepository;
	private final SupplierRepository supplierRepository;
	private final StoreRepository storeRepository;
	private final StockRepository stockRepository;
	private final StockMovementRepository movementRepository;
	private final EnterpriseAccessService enterpriseAccessService;

	@Transactional
	public PurchaseOrderResponse create(
			AuthenticatedUser principal,
			String enterpriseId,
			CreatePurchaseOrderRequest request) {

		Enterprise enterprise = enterpriseAccessService.requireAccess(principal, enterpriseId);
		String reference = requireText(request.reference(), "Reference");

		if (orderRepository.existsByReference(reference)) {
			throw new ConflictException(
					"PURCHASE_ORDER_REFERENCE_EXISTS",
					"A purchase order with reference '" + reference + "' already exists");
		}

		Supplier supplier = requireSupplier(enterpriseId, request.supplierId());
		Store store = enterpriseAccessService.requireStore(principal, enterpriseId, request.storeId());

		PurchaseOrder order = PurchaseOrder.builder()
				.enterprise(enterprise)
				.supplier(supplier)
				.store(store)
				.reference(reference)
				.status(PurchaseOrderStatus.DRAFT)
				.orderDate(request.orderDate() == null ? Instant.now() : request.orderDate())
				.expectedDate(request.expectedDate())
				.notes(normalizeOptional(request.notes()))
				.build();

		orderRepository.save(order);
		createLines(order, request.lines());
		order.recalculateTotal();
		orderRepository.save(order);

		return PurchaseOrderResponse.from(order);
	}

	@Transactional(readOnly = true)
	public List<PurchaseOrderResponse> list(AuthenticatedUser principal, String enterpriseId) {
		enterpriseAccessService.requireAccess(principal, enterpriseId);

		return orderRepository.findAllByEnterpriseIdOrderByOrderDateDesc(enterpriseId).stream()
				.map(PurchaseOrderResponse::from)
				.toList();
	}

	@Transactional(readOnly = true)
	public PurchaseOrderResponse get(
			AuthenticatedUser principal,
			String enterpriseId,
			String orderId) {

		return PurchaseOrderResponse.from(requireOrder(principal, enterpriseId, orderId));
	}

	@Transactional
	public PurchaseOrderResponse update(
			AuthenticatedUser principal,
			String enterpriseId,
			String orderId,
			UpdatePurchaseOrderRequest request) {

		PurchaseOrder order = requireOrder(principal, enterpriseId, orderId);
		requireDraft(order);

		if (request.expectedDate() == null && request.notes() == null && request.lines() == null) {
			throw new BadRequestException(
					"NOTHING_TO_UPDATE",
					"At least one of 'expectedDate', 'notes' or 'lines' must be provided");
		}

		if (request.expectedDate() != null) {
			order.setExpectedDate(request.expectedDate());
		}

		if (request.notes() != null) {
			order.setNotes(normalizeOptional(request.notes()));
		}

		if (request.lines() != null) {
			for (PurchaseOrderLine line : List.copyOf(order.getLines())) {
				order.removeLine(line);
				lineRepository.delete(line);
			}

			createLines(order, request.lines());
			order.recalculateTotal();
		}

		return PurchaseOrderResponse.from(orderRepository.save(order));
	}

	@Transactional
	public PurchaseOrderResponse send(
			AuthenticatedUser principal,
			String enterpriseId,
			String orderId) {

		PurchaseOrder order = requireOrder(principal, enterpriseId, orderId);

		if (order.getStatus() != PurchaseOrderStatus.DRAFT) {
			throw new BadRequestException(
					"INVALID_ORDER_STATUS",
					"Only a draft purchase order can be sent");
		}

		order.setStatus(PurchaseOrderStatus.SENT);
		return PurchaseOrderResponse.from(orderRepository.save(order));
	}

	@Transactional
	public PurchaseOrderResponse receive(
			AuthenticatedUser principal,
			String enterpriseId,
			String orderId,
			ReceivePurchaseOrderRequest request) {

		PurchaseOrder order = requireOrder(principal, enterpriseId, orderId);

		if (order.getStatus() == PurchaseOrderStatus.RECEIVED
				|| order.getStatus() == PurchaseOrderStatus.CANCELLED) {
			throw new BadRequestException(
					"INVALID_ORDER_STATUS",
					"This purchase order is " + order.getStatus() + " and cannot be received");
		}

		Set<String> seenLineIds = new HashSet<>();

		for (ReceivePurchaseOrderRequest.ReceivedLineRequest received : request.lines()) {
			String lineId = requireText(received.lineId(), "Line");

			if (!seenLineIds.add(lineId)) {
				throw new BadRequestException(
						"DUPLICATE_LINE",
						"Line '" + lineId + "' appears more than once in the request");
			}

			PurchaseOrderLine line = lineRepository.findByIdAndPurchaseOrderId(lineId, orderId)
					.orElseThrow(() -> new NotFoundException(
							"PURCHASE_ORDER_LINE_NOT_FOUND",
							"Purchase order line '" + lineId + "' was not found"));

			BigDecimal quantity = received.quantity();

			if (quantity == null || quantity.signum() <= 0) {
				throw new BadRequestException(
						"INVALID_RECEIVED_QUANTITY",
						"Received quantity must be greater than zero");
			}

			if (quantity.compareTo(line.remainingQuantity()) > 0) {
				throw new BadRequestException(
						"OVER_RECEIPT",
						"Only " + line.remainingQuantity().toPlainString()
								+ " units remain to be received on line '" + lineId + "'");
			}

			Stock stock = requireOrCreateStock(
					enterpriseId, order.getStore().getId(), line.getVariant().getId());
			stock.applyReceipt(quantity, line.getUnitCost());
			stockRepository.save(stock);

			StockMovement movement = StockMovement.builder()
					.type(MovementType.IN)
					.quantity(quantity)
					.occurredAt(Instant.now())
					.unitCost(line.getUnitCost())
					.referenceType(REFERENCE_TYPE)
					.referenceId(orderId)
					.note("Receipt of " + order.getReference())
					.stock(stock)
					.build();
			movementRepository.save(movement);

			line.setReceivedQuantity(line.getReceivedQuantity().add(quantity));
			lineRepository.save(line);
		}

		boolean fullyReceived = order.getLines().stream()
				.allMatch(line -> line.getReceivedQuantity().compareTo(line.getQuantity()) >= 0);
		order.setStatus(fullyReceived
				? PurchaseOrderStatus.RECEIVED
				: PurchaseOrderStatus.PARTIALLY_RECEIVED);

		return PurchaseOrderResponse.from(orderRepository.save(order));
	}

	@Transactional
	public PurchaseOrderResponse cancel(
			AuthenticatedUser principal,
			String enterpriseId,
			String orderId) {

		PurchaseOrder order = requireOrder(principal, enterpriseId, orderId);

		if (order.getStatus() == PurchaseOrderStatus.RECEIVED
				|| order.getStatus() == PurchaseOrderStatus.CANCELLED) {
			throw new BadRequestException(
					"INVALID_ORDER_STATUS",
					"This purchase order is " + order.getStatus() + " and cannot be cancelled");
		}

		order.setStatus(PurchaseOrderStatus.CANCELLED);
		return PurchaseOrderResponse.from(orderRepository.save(order));
	}

	private void createLines(PurchaseOrder order, List<CreatePurchaseOrderLineRequest> requests) {
		Set<String> variantIds = new HashSet<>();

		for (CreatePurchaseOrderLineRequest request : requests) {
			if (!variantIds.add(request.variantId())) {
				throw new BadRequestException(
						"DUPLICATE_VARIANT",
						"A variant cannot appear twice in the same purchase order");
			}

			ProductVariant variant = enterpriseAccessService.requireVariant(
					order.getEnterprise().getId(), request.variantId());

			PurchaseOrderLine line = PurchaseOrderLine.builder()
					.variant(variant)
					.quantity(request.quantity())
					.unitCost(request.unitCost())
					.receivedQuantity(BigDecimal.ZERO)
					.notes(normalizeOptional(request.notes()))
					.build();
			order.addLine(line);
			lineRepository.save(line);
		}
	}

	private Stock requireOrCreateStock(String enterpriseId, String storeId, String variantId) {
		return stockRepository.findByStoreIdAndVariantIdForUpdate(storeId, variantId)
				.orElseGet(() -> {
					Store store = storeRepository.findById(storeId)
							.orElseThrow(() -> new NotFoundException(
									"STORE_NOT_FOUND",
									"Store '" + storeId + "' was not found"));
					ProductVariant variant = enterpriseAccessService.requireVariant(
							enterpriseId, variantId);
					Stock stock = Stock.builder()
							.available(BigDecimal.ZERO)
							.reserved(BigDecimal.ZERO)
							.averageCost(BigDecimal.ZERO)
							.store(store)
							.variant(variant)
							.build();

					return stockRepository.save(stock);
				});
	}

	private Supplier requireSupplier(String enterpriseId, String supplierId) {
		if (supplierId == null || supplierId.isBlank()) {
			throw new BadRequestException("INVALID_SUPPLIER", "Supplier is required");
		}

		return supplierRepository.findByIdAndEnterpriseId(supplierId, enterpriseId)
				.orElseThrow(() -> new NotFoundException(
						"SUPPLIER_NOT_FOUND",
						"Supplier '" + supplierId + "' was not found"));
	}

	private PurchaseOrder requireOrder(
			AuthenticatedUser principal,
			String enterpriseId,
			String orderId) {

		enterpriseAccessService.requireAccess(principal, enterpriseId);
		return orderRepository.findByIdAndEnterpriseId(orderId, enterpriseId)
				.orElseThrow(() -> new NotFoundException(
						"PURCHASE_ORDER_NOT_FOUND",
						"Purchase order '" + orderId + "' was not found"));
	}

	private void requireDraft(PurchaseOrder order) {
		if (order.getStatus() != PurchaseOrderStatus.DRAFT) {
			throw new BadRequestException(
					"INVALID_ORDER_STATUS",
					"Only a draft purchase order can be updated");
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
