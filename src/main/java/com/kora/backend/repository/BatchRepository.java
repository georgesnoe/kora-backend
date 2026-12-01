package com.kora.backend.repository;

import com.kora.backend.entity.Batch;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface BatchRepository extends JpaRepository<Batch, String> {

	List<Batch> findAllByVariantIdOrderByExpiryDateAsc(String variantId);

	Optional<Batch> findByVariantIdAndNumber(String variantId, String number);

	boolean existsByVariantIdAndNumber(String variantId, String number);

	boolean existsByVariantIdAndNumberAndIdNot(String variantId, String number, String id);

}
