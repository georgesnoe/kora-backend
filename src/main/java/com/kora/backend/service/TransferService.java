package com.kora.backend.service;

import com.kora.backend.dto.request.CreateTransferLineRequest;
import com.kora.backend.dto.request.CreateTransferRequest;
import com.kora.backend.dto.request.UpdateTransferRequest;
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
import com.kora.backend.exception.BadRequestException;
import com.kora.backend.exception.ConflictException;
import com.kora.backend.exception.NotFoundException;
import com.kora.backend.repository.StockMovementRepository;
import com.kora.backend.repository.StockRepository;
import com.kora.backend.repository.TransferLineRepository;
import com.kora.backend.repository.TransferRepository;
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
public class TransferService {

	private static final String REFERENCE_TYPE = "TRANSFER";

	private final TransferRepository transferRepository;
	private final TransferLineRepository lineRepository;
	private final StockRepository stockRepository;
	private final StockMovementRepository movementRepository;
	private final EnterpriseAccessService enterpriseAccessService;

	@Transactional
	public TransferResponse create(
			AuthenticatedUser principal,
			String enterpriseId,
			CreateTransferRequest request) {

		Enterprise enterprise = enterpriseAccessService.requireAccess(principal, enterpriseId);
		Store source = enterpriseAccessService.requireStore(
				principal, enterpriseId, request.sourceStoreId());
		Store destination = enterpriseAccessService.requireStore(
				principal, enterpriseId, request.destinationStoreId());

		if (source.getId().equals(destination.getId())) {
			throw new BadRequestException(
					"SAME_STORE",
					"Source and destination stores must be different");
		}

		String reference = requireText(request.reference(), "Reference");

		if (transferRepository.existsByReference(reference)) {
			throw new ConflictException(
					"TRANSFER_REFERENCE_EXISTS",
					"A transfer with reference '" + reference + "' already exists");
		}

		Transfer transfer = Transfer.builder()
				.enterprise(enterprise)
				.sourceStore(source)
				.destinationStore(destination)
				.reference(reference)
				.status(TransferStatus.DRAFT)
				.requestedAt(request.requestedAt() == null ? Instant.now() : request.requestedAt())
				.notes(normalizeOptional(request.notes()))
				.build();

		transferRepository.save(transfer);
		createLines(enterpriseId, transfer, request.lines());
		transferRepository.save(transfer);

		return TransferResponse.from(transfer);
	}

	@Transactional(readOnly = true)
	public List<TransferResponse> list(AuthenticatedUser principal, String enterpriseId) {
		enterpriseAccessService.requireAccess(principal, enterpriseId);

		return transferRepository.findAllByEnterpriseIdOrderByRequestedAtDesc(enterpriseId).stream()
				.map(TransferResponse::from)
				.toList();
	}

	@Transactional(readOnly = true)
	public TransferResponse get(
			AuthenticatedUser principal,
			String enterpriseId,
			String transferId) {

		return TransferResponse.from(requireTransfer(principal, enterpriseId, transferId));
	}

	@Transactional
	public TransferResponse update(
			AuthenticatedUser principal,
			String enterpriseId,
			String transferId,
			UpdateTransferRequest request) {

		Transfer transfer = requireTransfer(principal, enterpriseId, transferId);

		if (transfer.getStatus() != TransferStatus.DRAFT) {
			throw new BadRequestException(
					"INVALID_TRANSFER_STATUS",
					"Only a draft transfer can be updated");
		}

		if (request.requestedAt() == null && request.notes() == null && request.lines() == null) {
			throw new BadRequestException(
					"NOTHING_TO_UPDATE",
					"At least one of 'requestedAt', 'notes' or 'lines' must be provided");
		}

		if (request.requestedAt() != null) {
			transfer.setRequestedAt(request.requestedAt());
		}

		if (request.notes() != null) {
			transfer.setNotes(normalizeOptional(request.notes()));
		}

		if (request.lines() != null) {
			for (TransferLine line : List.copyOf(transfer.getLines())) {
				transfer.removeLine(line);
				lineRepository.delete(line);
			}

			createLines(enterpriseId, transfer, request.lines());
		}

		transferRepository.save(transfer);

		return TransferResponse.from(transfer);
	}

	/** Debits the source store and puts the transfer in transit. */
	@Transactional
	public TransferResponse ship(
			AuthenticatedUser principal,
			String enterpriseId,
			String transferId) {

		Transfer transfer = requireTransfer(principal, enterpriseId, transferId);

		if (transfer.getStatus() != TransferStatus.DRAFT) {
			throw new BadRequestException(
					"INVALID_TRANSFER_STATUS",
					"Only a draft transfer can be shipped");
		}

		for (TransferLine line : transfer.getLines()) {
			Stock stock = stockRepository.findByStoreIdAndVariantIdForUpdate(
					transfer.getSourceStore().getId(), line.getVariant().getId())
					.orElseThrow(() -> new BadRequestException(
							"INSUFFICIENT_STOCK",
							"No stock level exists for variant '" + line.getVariant().getSku() + "'"));

			if (stock.freeQuantity().compareTo(line.getQuantity()) < 0) {
				throw new BadRequestException(
						"INSUFFICIENT_STOCK",
						"Only " + stock.freeQuantity().toPlainString()
								+ " units of '" + line.getVariant().getSku() + "' are available");
			}

			stock.issue(line.getQuantity());
			stockRepository.save(stock);
			recordMovement(stock, MovementType.OUT, line.getQuantity(), transfer.getReference(),
					"Transfer out to " + transfer.getDestinationStore().getName());
		}

		transfer.setStatus(TransferStatus.IN_TRANSIT);
		transferRepository.save(transfer);
		return TransferResponse.from(transfer);
	}

	/** Credits the destination store and closes the transfer. */
	@Transactional
	public TransferResponse complete(
			AuthenticatedUser principal,
			String enterpriseId,
			String transferId) {

		Transfer transfer = requireTransfer(principal, enterpriseId, transferId);

		if (transfer.getStatus() != TransferStatus.IN_TRANSIT) {
			throw new BadRequestException(
					"INVALID_TRANSFER_STATUS",
					"Only a transfer in transit can be completed");
		}

		for (TransferLine line : transfer.getLines()) {
			Stock stock = stockRepository.findByStoreIdAndVariantIdForUpdate(
					transfer.getDestinationStore().getId(), line.getVariant().getId())
					.orElseGet(() -> createStock(transfer.getDestinationStore(), line.getVariant()));

			stock.applyReceipt(line.getQuantity(), stock.getAverageCost());
			stockRepository.save(stock);
			recordMovement(stock, MovementType.IN, line.getQuantity(), transfer.getReference(),
					"Transfer in from " + transfer.getSourceStore().getName());

			line.setReceivedQuantity(line.getQuantity());
			lineRepository.save(line);
		}

		transfer.setStatus(TransferStatus.COMPLETED);
		transfer.setCompletedAt(Instant.now());
		transferRepository.save(transfer);
		return TransferResponse.from(transfer);
	}

	@Transactional
	public TransferResponse cancel(
			AuthenticatedUser principal,
			String enterpriseId,
			String transferId) {

		Transfer transfer = requireTransfer(principal, enterpriseId, transferId);

		if (transfer.getStatus() == TransferStatus.COMPLETED
				|| transfer.getStatus() == TransferStatus.CANCELLED) {
			throw new BadRequestException(
					"INVALID_TRANSFER_STATUS",
					"This transfer is " + transfer.getStatus() + " and cannot be cancelled");
		}

		if (transfer.getStatus() == TransferStatus.IN_TRANSIT) {
			for (TransferLine line : transfer.getLines()) {
				Stock stock = stockRepository.findByStoreIdAndVariantIdForUpdate(
						transfer.getSourceStore().getId(), line.getVariant().getId())
						.orElseThrow(() -> new NotFoundException(
								"STOCK_NOT_FOUND",
								"No stock level exists for variant '" + line.getVariant().getSku() + "'"));

				stock.applyReceipt(line.getQuantity(), stock.getAverageCost());
				stockRepository.save(stock);
				recordMovement(stock, MovementType.IN, line.getQuantity(), transfer.getReference(),
						"Cancelled transfer returned to source");
			}
		}

		transfer.setStatus(TransferStatus.CANCELLED);
		transferRepository.save(transfer);
		return TransferResponse.from(transfer);
	}

	private void createLines(
			String enterpriseId,
			Transfer transfer,
			List<CreateTransferLineRequest> requests) {

		Set<String> variantIds = new HashSet<>();

		for (CreateTransferLineRequest request : requests) {
			if (!variantIds.add(request.variantId())) {
				throw new BadRequestException(
						"DUPLICATE_VARIANT",
						"A variant cannot appear twice in the same transfer");
			}

			ProductVariant variant = enterpriseAccessService.requireVariant(
					enterpriseId, request.variantId());
			TransferLine line = TransferLine.builder()
					.variant(variant)
					.quantity(request.quantity())
					.receivedQuantity(BigDecimal.ZERO)
					.build();
			transfer.addLine(line);
			lineRepository.save(line);
		}
	}

	private Stock createStock(Store store, ProductVariant variant) {
		return stockRepository.save(Stock.builder()
				.available(BigDecimal.ZERO)
				.reserved(BigDecimal.ZERO)
				.averageCost(BigDecimal.ZERO)
				.store(store)
				.variant(variant)
				.build());
	}

	private void recordMovement(
			Stock stock,
			MovementType type,
			BigDecimal quantity,
			String reference,
			String note) {

		StockMovement movement = StockMovement.builder()
				.type(type)
				.quantity(quantity)
				.occurredAt(Instant.now())
				.referenceType(REFERENCE_TYPE)
				.referenceId(reference)
				.note(note)
				.stock(stock)
				.build();
		movementRepository.save(movement);
	}

	private Transfer requireTransfer(
			AuthenticatedUser principal,
			String enterpriseId,
			String transferId) {

		enterpriseAccessService.requireAccess(principal, enterpriseId);
		return transferRepository.findByIdAndEnterpriseId(transferId, enterpriseId)
				.orElseThrow(() -> new NotFoundException(
						"TRANSFER_NOT_FOUND",
						"Transfer '" + transferId + "' was not found"));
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
