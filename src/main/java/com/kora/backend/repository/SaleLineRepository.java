package com.kora.backend.repository;

import com.kora.backend.entity.SaleLine;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface SaleLineRepository extends JpaRepository<SaleLine, String> {

	List<SaleLine> findAllBySaleIdOrderByCreatedAtAsc(String saleId);

	Optional<SaleLine> findByIdAndSaleId(String id, String saleId);

}
