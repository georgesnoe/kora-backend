package com.kora.backend.repository;

import com.kora.backend.entity.InventoryCount;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface InventoryRepository extends JpaRepository<InventoryCount, String> {

	List<InventoryCount> findAllByStoreIdOrderByCountedAtDesc(String storeId);

	Optional<InventoryCount> findByIdAndStoreId(String id, String storeId);

	boolean existsByReference(String reference);

	boolean existsByReferenceAndIdNot(String reference, String id);

}
