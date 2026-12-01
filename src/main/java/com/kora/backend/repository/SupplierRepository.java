package com.kora.backend.repository;

import com.kora.backend.entity.Supplier;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface SupplierRepository extends JpaRepository<Supplier, String> {

	List<Supplier> findAllByEnterpriseIdOrderByNameAsc(String enterpriseId);

	Optional<Supplier> findByIdAndEnterpriseId(String id, String enterpriseId);

	boolean existsByEnterpriseIdAndCode(String enterpriseId, String code);

	boolean existsByEnterpriseIdAndCodeAndIdNot(String enterpriseId, String code, String id);

}
