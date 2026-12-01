package com.kora.backend.repository;

import com.kora.backend.entity.PurchaseOrder;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PurchaseOrderRepository extends JpaRepository<PurchaseOrder, String> {

	List<PurchaseOrder> findAllByEnterpriseIdOrderByOrderDateDesc(String enterpriseId);

	Optional<PurchaseOrder> findByIdAndEnterpriseId(String id, String enterpriseId);

	boolean existsByReference(String reference);

	boolean existsByReferenceAndIdNot(String reference, String id);

	boolean existsBySupplierId(String supplierId);

}
