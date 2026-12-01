package com.kora.backend.service;

import com.kora.backend.dto.request.CreateBatchRequest;
import com.kora.backend.dto.request.CreatePackagingRequest;
import com.kora.backend.dto.request.CreateSerialNumberRequest;
import com.kora.backend.dto.request.UpdateBatchRequest;
import com.kora.backend.dto.request.UpdatePackagingRequest;
import com.kora.backend.dto.request.UpdateSerialNumberRequest;
import com.kora.backend.dto.response.BatchResponse;
import com.kora.backend.dto.response.PackagingResponse;
import com.kora.backend.dto.response.SerialNumberResponse;
import com.kora.backend.entity.Batch;
import com.kora.backend.entity.BatchStatus;
import com.kora.backend.entity.Packaging;
import com.kora.backend.entity.Product;
import com.kora.backend.entity.ProductVariant;
import com.kora.backend.entity.SerialNumber;
import com.kora.backend.entity.SerialNumberStatus;
import com.kora.backend.exception.BadRequestException;
import com.kora.backend.exception.ConflictException;
import com.kora.backend.exception.NotFoundException;
import com.kora.backend.repository.BatchRepository;
import com.kora.backend.repository.PackagingRepository;
import com.kora.backend.repository.ProductRepository;
import com.kora.backend.repository.ProductVariantRepository;
import com.kora.backend.repository.SerialNumberRepository;
import com.kora.backend.security.AuthenticatedUser;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

/** Manages the packaging, lot/batch and serial-number master data of a variant. */
@Service
@RequiredArgsConstructor
public class VariantTrackingService {

	private final PackagingRepository packagingRepository;
	private final BatchRepository batchRepository;
	private final SerialNumberRepository serialNumberRepository;
	private final ProductRepository productRepository;
	private final ProductVariantRepository variantRepository;
	private final EnterpriseAccessService enterpriseAccessService;

	@Transactional
	public PackagingResponse createPackaging(
			AuthenticatedUser principal,
			String enterpriseId,
			String productId,
			String variantId,
			CreatePackagingRequest request) {

		ProductVariant variant = requireVariant(principal, enterpriseId, productId, variantId);
		String label = requireText(request.label(), "Label");

		if (packagingRepository.findByVariantIdAndLabelIgnoreCase(variantId, label).isPresent()) {
			throw new ConflictException(
					"PACKAGING_ALREADY_EXISTS",
					"A packaging named '" + label + "' already exists for this variant");
		}

		boolean makeDefault = Boolean.TRUE.equals(request.isDefault())
				|| packagingRepository.findByVariantIdAndIsDefaultTrue(variantId).isEmpty();

		if (makeDefault) {
			clearDefaultPackaging(variantId);
		}

		Packaging packaging = Packaging.builder()
				.variant(variant)
				.label(label)
				.conversionFactor(request.conversionFactor())
				.barcode(normalizeOptional(request.barcode()))
				.isDefault(makeDefault)
				.build();

		return PackagingResponse.from(packagingRepository.save(packaging));
	}

	@Transactional(readOnly = true)
	public List<PackagingResponse> listPackagings(
			AuthenticatedUser principal,
			String enterpriseId,
			String productId,
			String variantId) {

		requireVariant(principal, enterpriseId, productId, variantId);
		return packagingRepository.findAllByVariantIdOrderByLabelAsc(variantId).stream()
				.map(PackagingResponse::from)
				.toList();
	}

	@Transactional
	public PackagingResponse updatePackaging(
			AuthenticatedUser principal,
			String enterpriseId,
			String productId,
			String variantId,
			String packagingId,
			UpdatePackagingRequest request) {

		requireVariant(principal, enterpriseId, productId, variantId);
		Packaging packaging = packagingRepository.findById(packagingId)
				.filter(candidate -> candidate.getVariant().getId().equals(variantId))
				.orElseThrow(() -> new NotFoundException(
						"PACKAGING_NOT_FOUND",
						"Packaging '" + packagingId + "' was not found"));

		if (request.label() == null && request.conversionFactor() == null
				&& request.barcode() == null && request.isDefault() == null) {
			throw new BadRequestException(
					"NOTHING_TO_UPDATE",
					"At least one of 'label', 'conversionFactor', 'barcode' or 'isDefault' must be provided");
		}

		if (request.label() != null) {
			String label = requireText(request.label(), "Label");

			if (packagingRepository.existsByVariantIdAndLabelIgnoreCaseAndIdNot(
					variantId, label, packagingId)) {
				throw new ConflictException(
						"PACKAGING_ALREADY_EXISTS",
						"A packaging named '" + label + "' already exists for this variant");
			}

			packaging.setLabel(label);
		}

		if (request.conversionFactor() != null) {
			packaging.setConversionFactor(request.conversionFactor());
		}

		if (request.barcode() != null) {
			packaging.setBarcode(normalizeOptional(request.barcode()));
		}

		if (Boolean.TRUE.equals(request.isDefault())) {
			clearDefaultPackaging(variantId);
			packaging.setDefault(true);
		}

		return PackagingResponse.from(packagingRepository.save(packaging));
	}

	@Transactional
	public void deletePackaging(
			AuthenticatedUser principal,
			String enterpriseId,
			String productId,
			String variantId,
			String packagingId) {

		requireVariant(principal, enterpriseId, productId, variantId);
		Packaging packaging = packagingRepository.findById(packagingId)
				.filter(candidate -> candidate.getVariant().getId().equals(variantId))
				.orElseThrow(() -> new NotFoundException(
						"PACKAGING_NOT_FOUND",
						"Packaging '" + packagingId + "' was not found"));

		packagingRepository.delete(packaging);
	}

	@Transactional
	public BatchResponse createBatch(
			AuthenticatedUser principal,
			String enterpriseId,
			String productId,
			String variantId,
			CreateBatchRequest request) {

		ProductVariant variant = requireVariant(principal, enterpriseId, productId, variantId);
		String number = requireText(request.number(), "Number");

		if (batchRepository.existsByVariantIdAndNumber(variantId, number)) {
			throw new ConflictException(
					"BATCH_ALREADY_EXISTS",
					"A batch numbered '" + number + "' already exists for this variant");
		}

		validateDates(request.manufacturingDate(), request.expiryDate());

		Batch batch = Batch.builder()
				.variant(variant)
				.number(number)
				.manufacturingDate(request.manufacturingDate())
				.expiryDate(request.expiryDate())
				.quantity(request.quantity() == null ? BigDecimal.ZERO : request.quantity())
				.status(BatchStatus.AVAILABLE)
				.build();

		return BatchResponse.from(batchRepository.save(batch));
	}

	@Transactional(readOnly = true)
	public List<BatchResponse> listBatches(
			AuthenticatedUser principal,
			String enterpriseId,
			String productId,
			String variantId) {

		requireVariant(principal, enterpriseId, productId, variantId);
		return batchRepository.findAllByVariantIdOrderByExpiryDateAsc(variantId).stream()
				.map(BatchResponse::from)
				.toList();
	}

	@Transactional
	public BatchResponse updateBatch(
			AuthenticatedUser principal,
			String enterpriseId,
			String productId,
			String variantId,
			String batchId,
			UpdateBatchRequest request) {

		requireVariant(principal, enterpriseId, productId, variantId);
		Batch batch = batchRepository.findById(batchId)
				.filter(candidate -> candidate.getVariant().getId().equals(variantId))
				.orElseThrow(() -> new NotFoundException(
						"BATCH_NOT_FOUND",
						"Batch '" + batchId + "' was not found"));

		if (request.number() == null && request.manufacturingDate() == null
				&& request.expiryDate() == null && request.quantity() == null
				&& request.status() == null) {
			throw new BadRequestException(
					"NOTHING_TO_UPDATE",
					"At least one batch field must be provided");
		}

		if (request.number() != null) {
			String number = requireText(request.number(), "Number");

			if (batchRepository.existsByVariantIdAndNumberAndIdNot(variantId, number, batchId)) {
				throw new ConflictException(
						"BATCH_ALREADY_EXISTS",
						"A batch numbered '" + number + "' already exists for this variant");
			}

			batch.setNumber(number);
		}

		java.time.LocalDate manufacturingDate = request.manufacturingDate() != null
				? request.manufacturingDate() : batch.getManufacturingDate();
		java.time.LocalDate expiryDate = request.expiryDate() != null
				? request.expiryDate() : batch.getExpiryDate();
		validateDates(manufacturingDate, expiryDate);
		batch.setManufacturingDate(manufacturingDate);
		batch.setExpiryDate(expiryDate);

		if (request.quantity() != null) {
			batch.setQuantity(request.quantity());
		}

		if (request.status() != null) {
			batch.setStatus(request.status());
		}

		return BatchResponse.from(batchRepository.save(batch));
	}

	@Transactional
	public void deleteBatch(
			AuthenticatedUser principal,
			String enterpriseId,
			String productId,
			String variantId,
			String batchId) {

		requireVariant(principal, enterpriseId, productId, variantId);
		Batch batch = batchRepository.findById(batchId)
				.filter(candidate -> candidate.getVariant().getId().equals(variantId))
				.orElseThrow(() -> new NotFoundException(
						"BATCH_NOT_FOUND",
						"Batch '" + batchId + "' was not found"));

		batchRepository.delete(batch);
	}

	@Transactional
	public SerialNumberResponse createSerialNumber(
			AuthenticatedUser principal,
			String enterpriseId,
			String productId,
			String variantId,
			CreateSerialNumberRequest request) {

		ProductVariant variant = requireVariant(principal, enterpriseId, productId, variantId);
		String number = requireText(request.number(), "Number");

		if (serialNumberRepository.existsByVariantIdAndNumber(variantId, number)) {
			throw new ConflictException(
					"SERIAL_NUMBER_ALREADY_EXISTS",
					"Serial number '" + number + "' already exists for this variant");
		}

		SerialNumber serialNumber = SerialNumber.builder()
				.variant(variant)
				.number(number)
				.note(normalizeOptional(request.note()))
				.status(SerialNumberStatus.IN_STOCK)
				.build();

		return SerialNumberResponse.from(serialNumberRepository.save(serialNumber));
	}

	@Transactional(readOnly = true)
	public List<SerialNumberResponse> listSerialNumbers(
			AuthenticatedUser principal,
			String enterpriseId,
			String productId,
			String variantId) {

		requireVariant(principal, enterpriseId, productId, variantId);
		return serialNumberRepository.findAllByVariantIdOrderByNumberAsc(variantId).stream()
				.map(SerialNumberResponse::from)
				.toList();
	}

	@Transactional
	public SerialNumberResponse updateSerialNumber(
			AuthenticatedUser principal,
			String enterpriseId,
			String productId,
			String variantId,
			String serialNumberId,
			UpdateSerialNumberRequest request) {

		requireVariant(principal, enterpriseId, productId, variantId);
		SerialNumber serialNumber = serialNumberRepository.findById(serialNumberId)
				.filter(candidate -> candidate.getVariant().getId().equals(variantId))
				.orElseThrow(() -> new NotFoundException(
						"SERIAL_NUMBER_NOT_FOUND",
						"Serial number '" + serialNumberId + "' was not found"));

		if (request.status() == null && request.note() == null) {
			throw new BadRequestException(
					"NOTHING_TO_UPDATE",
					"At least one of 'status' or 'note' must be provided");
		}

		if (request.status() != null) {
			serialNumber.setStatus(request.status());
		}

		if (request.note() != null) {
			serialNumber.setNote(normalizeOptional(request.note()));
		}

		return SerialNumberResponse.from(serialNumberRepository.save(serialNumber));
	}

	@Transactional
	public void deleteSerialNumber(
			AuthenticatedUser principal,
			String enterpriseId,
			String productId,
			String variantId,
			String serialNumberId) {

		requireVariant(principal, enterpriseId, productId, variantId);
		SerialNumber serialNumber = serialNumberRepository.findById(serialNumberId)
				.filter(candidate -> candidate.getVariant().getId().equals(variantId))
				.orElseThrow(() -> new NotFoundException(
						"SERIAL_NUMBER_NOT_FOUND",
						"Serial number '" + serialNumberId + "' was not found"));

		serialNumberRepository.delete(serialNumber);
	}

	private ProductVariant requireVariant(
			AuthenticatedUser principal,
			String enterpriseId,
			String productId,
			String variantId) {

		enterpriseAccessService.requireAccess(principal, enterpriseId);
		Product product = productRepository.findByIdAndEnterpriseId(productId, enterpriseId)
				.orElseThrow(() -> new NotFoundException(
						"PRODUCT_NOT_FOUND",
						"Product '" + productId + "' was not found"));

		return variantRepository.findByIdAndProductId(variantId, productId)
				.orElseThrow(() -> new NotFoundException(
						"VARIANT_NOT_FOUND",
						"Variant '" + variantId + "' was not found"));
	}

	private void clearDefaultPackaging(String variantId) {
		packagingRepository.findByVariantIdAndIsDefaultTrue(variantId)
				.ifPresent(existing -> {
					existing.setDefault(false);
					packagingRepository.saveAndFlush(existing);
				});
	}

	private void validateDates(java.time.LocalDate manufacturingDate, java.time.LocalDate expiryDate) {
		if (manufacturingDate != null && expiryDate != null && expiryDate.isBefore(manufacturingDate)) {
			throw new BadRequestException(
					"INVALID_BATCH_DATES",
					"Expiry date cannot be before the manufacturing date");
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
