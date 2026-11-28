package com.kora.backend.repository;

import com.kora.backend.entity.StockMovement;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface StockMovementRepository extends JpaRepository<StockMovement, String> {

	List<StockMovement> findAllByStockIdOrderByOccurredAtDesc(String stockId);

}
