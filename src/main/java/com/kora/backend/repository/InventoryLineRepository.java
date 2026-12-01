package com.kora.backend.repository;

import com.kora.backend.entity.InventoryLine;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface InventoryLineRepository extends JpaRepository<InventoryLine, String> {

	List<InventoryLine> findAllByInventoryIdOrderByCreatedAtAsc(String inventoryId);

	Optional<InventoryLine> findByIdAndInventoryId(String id, String inventoryId);

}
