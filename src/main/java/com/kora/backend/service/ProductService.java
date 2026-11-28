package com.kora.backend.service;

import com.kora.backend.dto.request.CreateProductRequest;
import com.kora.backend.dto.request.UpdateProductRequest;
import com.kora.backend.dto.response.ProductResponse;
import com.kora.backend.entity.Category;
import com.kora.backend.entity.Enterprise;
import com.kora.backend.entity.Product;
import com.kora.backend.exception.BadRequestException;
import com.kora.backend.exception.ConflictException;
import com.kora.backend.exception.NotFoundException;
import com.kora.backend.repository.CategoryRepository;
import com.kora.backend.repository.ProductRepository;
import com.kora.backend.security.AuthenticatedUser;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ProductService {

	private final ProductRepository productRepository;
	private final CategoryRepository categoryRepository;
	private final EnterpriseAccessService enterpriseAccessService;

	@Transactional
	public ProductResponse create(
			AuthenticatedUser principal,
			String enterpriseId,
			CreateProductRequest request) {

		Enterprise enterprise = enterpriseAccessService.requireAccess(principal, enterpriseId);
		String name = normalizeName(request.name());
		Category category = requireCategory(request.categoryId());

		if (productRepository.existsByEnterpriseIdAndNameIgnoreCase(enterpriseId, name)) {
			throw new ConflictException(
					"PRODUCT_ALREADY_EXISTS",
					"A product named '" + name + "' already exists in this enterprise");
		}

		Product product = Product.builder()
				.name(name)
				.enterprise(enterprise)
				.category(category)
				.build();

		return ProductResponse.from(productRepository.save(product));
	}

	@Transactional(readOnly = true)
	public List<ProductResponse> list(AuthenticatedUser principal, String enterpriseId) {
		enterpriseAccessService.requireAccess(principal, enterpriseId);

		return productRepository.findAllByEnterpriseIdOrderByNameAsc(enterpriseId).stream()
				.map(ProductResponse::from)
				.toList();
	}

	@Transactional(readOnly = true)
	public ProductResponse get(
			AuthenticatedUser principal,
			String enterpriseId,
			String productId) {

		return ProductResponse.from(requireProduct(principal, enterpriseId, productId));
	}

	@Transactional
	public ProductResponse update(
			AuthenticatedUser principal,
			String enterpriseId,
			String productId,
			UpdateProductRequest request) {

		Product product = requireProduct(principal, enterpriseId, productId);

		if (request.name() == null && request.categoryId() == null) {
			throw new BadRequestException(
					"NOTHING_TO_UPDATE",
					"At least one of 'name' or 'categoryId' must be provided");
		}

		if (request.name() != null) {
			String name = normalizeName(request.name());

			if (productRepository.existsByEnterpriseIdAndNameIgnoreCaseAndIdNot(
					enterpriseId, name, productId)) {
				throw new ConflictException(
						"PRODUCT_ALREADY_EXISTS",
						"A product named '" + name + "' already exists in this enterprise");
			}

			product.setName(name);
		}

		if (request.categoryId() != null) {
			product.setCategory(requireCategory(request.categoryId()));
		}

		return ProductResponse.from(productRepository.save(product));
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

	private Category requireCategory(String categoryId) {
		return categoryRepository.findById(categoryId)
				.orElseThrow(() -> new NotFoundException(
						"CATEGORY_NOT_FOUND",
						"Category '" + categoryId + "' was not found"));
	}

	private String normalizeName(String name) {
		return name.trim();
	}

}
