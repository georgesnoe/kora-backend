package com.kora.backend.service;

import com.kora.backend.dto.request.CreateVariantRequest;
import com.kora.backend.dto.request.UpdateVariantRequest;
import com.kora.backend.dto.response.VariantResponse;
import com.kora.backend.entity.Product;
import com.kora.backend.entity.ProductVariant;
import com.kora.backend.entity.TrackingMode;
import com.kora.backend.exception.BadRequestException;
import com.kora.backend.exception.ConflictException;
import com.kora.backend.exception.NotFoundException;
import com.kora.backend.repository.ProductRepository;
import com.kora.backend.repository.ProductVariantRepository;
import com.kora.backend.security.AuthenticatedUser;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ProductVariantService {

	private final ProductVariantRepository variantRepository;
	private final ProductRepository productRepository;
	private final EnterpriseAccessService enterpriseAccessService;

	@Transactional
	public VariantResponse create(
			AuthenticatedUser principal,
			String enterpriseId,
			String productId,
			CreateVariantRequest request) {

		Product product = requireProduct(principal, enterpriseId, productId);
		String sku = normalizeSku(request.sku());

		if (variantRepository.existsBySku(sku)) {
			throw new ConflictException(
					"SKU_ALREADY_EXISTS",
					"A variant with SKU '" + sku + "' already exists");
		}

		ProductVariant variant = ProductVariant.builder()
				.name(normalizeName(request.name()))
				.unit(request.unit())
				.sku(sku)
				.trackingMode(request.trackingMode() == null
						? TrackingMode.NONE : request.trackingMode())
				.product(product)
				.build();

		return VariantResponse.from(variantRepository.save(variant));
	}

	@Transactional(readOnly = true)
	public List<VariantResponse> list(
			AuthenticatedUser principal,
			String enterpriseId,
			String productId) {

		requireProduct(principal, enterpriseId, productId);

		return variantRepository.findAllByProductIdOrderByNameAsc(productId).stream()
				.map(VariantResponse::from)
				.toList();
	}

	@Transactional(readOnly = true)
	public VariantResponse get(
			AuthenticatedUser principal,
			String enterpriseId,
			String productId,
			String variantId) {

		return VariantResponse.from(requireVariant(principal, enterpriseId, productId, variantId));
	}

	@Transactional
	public VariantResponse update(
			AuthenticatedUser principal,
			String enterpriseId,
			String productId,
			String variantId,
			UpdateVariantRequest request) {

		ProductVariant variant = requireVariant(principal, enterpriseId, productId, variantId);

		if (request.name() == null && request.unit() == null
				&& request.sku() == null && request.trackingMode() == null) {
			throw new BadRequestException(
					"NOTHING_TO_UPDATE",
					"At least one of 'name', 'unit', 'sku' or 'trackingMode' must be provided");
		}

		if (request.name() != null) {
			variant.setName(normalizeName(request.name()));
		}

		if (request.unit() != null) {
			variant.setUnit(request.unit());
		}

		if (request.trackingMode() != null) {
			variant.setTrackingMode(request.trackingMode());
		}

		if (request.sku() != null) {
			String sku = normalizeSku(request.sku());

			if (variantRepository.existsBySkuAndIdNot(sku, variantId)) {
				throw new ConflictException(
						"SKU_ALREADY_EXISTS",
						"A variant with SKU '" + sku + "' already exists");
			}

			variant.setSku(sku);
		}

		return VariantResponse.from(variantRepository.save(variant));
	}

	private Product requireProduct(
			AuthenticatedUser principal,
			String enterpriseId,
			String productId) {

		enterpriseAccessService.requireAccess(principal, enterpriseId);

		return productRepository.findByIdAndEnterpriseId(productId, enterpriseId)
				.orElseThrow(() -> new NotFoundException(
						"PRODUCT_NOT_FOUND",
						"Product '" + productId + "' was not found"));
	}

	private ProductVariant requireVariant(
			AuthenticatedUser principal,
			String enterpriseId,
			String productId,
			String variantId) {

		requireProduct(principal, enterpriseId, productId);

		return variantRepository.findByIdAndProductId(variantId, productId)
				.orElseThrow(() -> new NotFoundException(
						"VARIANT_NOT_FOUND",
						"Variant '" + variantId + "' was not found"));
	}

	private String normalizeName(String name) {
		return name.trim();
	}

	private String normalizeSku(String sku) {
		return sku.trim();
	}

}
