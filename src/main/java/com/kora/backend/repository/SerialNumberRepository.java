package com.kora.backend.repository;

import com.kora.backend.entity.SerialNumber;
import com.kora.backend.entity.SerialNumberStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface SerialNumberRepository extends JpaRepository<SerialNumber, String> {

	List<SerialNumber> findAllByVariantIdOrderByNumberAsc(String variantId);

	Optional<SerialNumber> findByVariantIdAndNumber(String variantId, String number);

	boolean existsByVariantIdAndNumber(String variantId, String number);

	boolean existsByVariantIdAndNumberAndIdNot(String variantId, String number, String id);

	long countByVariantIdAndStatus(String variantId, SerialNumberStatus status);

}
