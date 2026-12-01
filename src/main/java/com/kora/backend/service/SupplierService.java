package com.kora.backend.service;

import com.kora.backend.dto.request.CreateSupplierRequest;
import com.kora.backend.dto.request.UpdateSupplierRequest;
import com.kora.backend.dto.response.SupplierResponse;
import com.kora.backend.entity.Enterprise;
import com.kora.backend.entity.Supplier;
import com.kora.backend.exception.BadRequestException;
import com.kora.backend.exception.ConflictException;
import com.kora.backend.exception.NotFoundException;
import com.kora.backend.repository.PurchaseOrderRepository;
import com.kora.backend.repository.SupplierRepository;
import com.kora.backend.security.AuthenticatedUser;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class SupplierService {

	private final SupplierRepository supplierRepository;
	private final PurchaseOrderRepository purchaseOrderRepository;
	private final EnterpriseAccessService enterpriseAccessService;

	@Transactional
	public SupplierResponse create(
			AuthenticatedUser principal,
			String enterpriseId,
			CreateSupplierRequest request) {

		Enterprise enterprise = enterpriseAccessService.requireAccess(principal, enterpriseId);
		String name = requireText(request.name(), "Name");
		String code = normalizeOptional(request.code());

		if (code != null && supplierRepository.existsByEnterpriseIdAndCode(enterpriseId, code)) {
			throw new ConflictException(
					"SUPPLIER_CODE_ALREADY_EXISTS",
					"A supplier with code '" + code + "' already exists in this enterprise");
		}

		Supplier supplier = Supplier.builder()
				.enterprise(enterprise)
				.name(name)
				.code(code)
				.contactName(normalizeOptional(request.contactName()))
				.email(normalizeOptional(request.email()))
				.phone(normalizeOptional(request.phone()))
				.address(normalizeOptional(request.address()))
				.taxId(normalizeOptional(request.taxId()))
				.isActive(request.isActive() == null || request.isActive())
				.build();

		return SupplierResponse.from(supplierRepository.save(supplier));
	}

	@Transactional(readOnly = true)
	public List<SupplierResponse> list(AuthenticatedUser principal, String enterpriseId) {
		enterpriseAccessService.requireAccess(principal, enterpriseId);

		return supplierRepository.findAllByEnterpriseIdOrderByNameAsc(enterpriseId).stream()
				.map(SupplierResponse::from)
				.toList();
	}

	@Transactional(readOnly = true)
	public SupplierResponse get(
			AuthenticatedUser principal,
			String enterpriseId,
			String supplierId) {

		return SupplierResponse.from(requireSupplier(principal, enterpriseId, supplierId));
	}

	@Transactional
	public SupplierResponse update(
			AuthenticatedUser principal,
			String enterpriseId,
			String supplierId,
			UpdateSupplierRequest request) {

		Supplier supplier = requireSupplier(principal, enterpriseId, supplierId);

		if (request.name() == null && request.code() == null && request.contactName() == null
				&& request.email() == null && request.phone() == null && request.address() == null
				&& request.taxId() == null && request.isActive() == null) {
			throw new BadRequestException(
					"NOTHING_TO_UPDATE",
					"At least one supplier field must be provided");
		}

		if (request.name() != null) {
			supplier.setName(requireText(request.name(), "Name"));
		}

		if (request.code() != null) {
			String code = normalizeOptional(request.code());

			if (code != null && supplierRepository.existsByEnterpriseIdAndCodeAndIdNot(
					enterpriseId, code, supplierId)) {
				throw new ConflictException(
						"SUPPLIER_CODE_ALREADY_EXISTS",
						"A supplier with code '" + code + "' already exists in this enterprise");
			}

			supplier.setCode(code);
		}

		if (request.contactName() != null) {
			supplier.setContactName(normalizeOptional(request.contactName()));
		}

		if (request.email() != null) {
			supplier.setEmail(normalizeOptional(request.email()));
		}

		if (request.phone() != null) {
			supplier.setPhone(normalizeOptional(request.phone()));
		}

		if (request.address() != null) {
			supplier.setAddress(normalizeOptional(request.address()));
		}

		if (request.taxId() != null) {
			supplier.setTaxId(normalizeOptional(request.taxId()));
		}

		if (request.isActive() != null) {
			supplier.setActive(request.isActive());
		}

		return SupplierResponse.from(supplierRepository.save(supplier));
	}

	@Transactional
	public void delete(
			AuthenticatedUser principal,
			String enterpriseId,
			String supplierId) {

		Supplier supplier = requireSupplier(principal, enterpriseId, supplierId);

		if (purchaseOrderRepository.existsBySupplierId(supplierId)) {
			throw new ConflictException(
					"SUPPLIER_IN_USE",
					"This supplier is referenced by purchase orders and cannot be deleted");
		}

		supplierRepository.delete(supplier);
	}

	private Supplier requireSupplier(
			AuthenticatedUser principal,
			String enterpriseId,
			String supplierId) {

		enterpriseAccessService.requireAccess(principal, enterpriseId);
		return supplierRepository.findByIdAndEnterpriseId(supplierId, enterpriseId)
				.orElseThrow(() -> new NotFoundException(
						"SUPPLIER_NOT_FOUND",
						"Supplier '" + supplierId + "' was not found"));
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
