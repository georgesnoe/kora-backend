package com.kora.backend.repository;

import com.kora.backend.entity.PurchaseOrderLine;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PurchaseOrderLineRepository extends JpaRepository<PurchaseOrderLine, String> {

	List<PurchaseOrderLine> findAllByPurchaseOrderIdOrderByCreatedAtAsc(String purchaseOrderId);

	Optional<PurchaseOrderLine> findByIdAndPurchaseOrderId(String id, String purchaseOrderId);

}
