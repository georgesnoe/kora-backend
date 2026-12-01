package com.kora.backend.repository;

import com.kora.backend.entity.Stock;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface StockRepository extends JpaRepository<Stock, String> {

	List<Stock> findAllByStoreIdOrderByCreatedAtAsc(String storeId);

	Optional<Stock> findByIdAndStoreId(String id, String storeId);

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select s from Stock s where s.id = :id and s.store.id = :storeId")
	Optional<Stock> findByIdAndStoreIdForUpdate(
			@Param("id") String id,
			@Param("storeId") String storeId);

	boolean existsByStoreIdAndVariantId(String storeId, String variantId);

	java.util.Optional<Stock> findByStoreIdAndVariantId(String storeId, String variantId);

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select s from Stock s where s.store.id = :storeId and s.variant.id = :variantId")
	java.util.Optional<Stock> findByStoreIdAndVariantIdForUpdate(
			@Param("storeId") String storeId,
			@Param("variantId") String variantId);

}
