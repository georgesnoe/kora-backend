package com.kora.backend.repository;

import com.kora.backend.entity.Sale;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface SaleRepository extends JpaRepository<Sale, String> {

	List<Sale> findAllByEnterpriseIdOrderBySoldAtDesc(String enterpriseId);

	List<Sale> findAllByStoreIdOrderBySoldAtDesc(String storeId);

	Optional<Sale> findByIdAndEnterpriseId(String id, String enterpriseId);

	Optional<Sale> findByIdAndEnterpriseIdAndStoreId(String id, String enterpriseId, String storeId);

	boolean existsByReference(String reference);

	boolean existsByReferenceAndIdNot(String reference, String id);

}
