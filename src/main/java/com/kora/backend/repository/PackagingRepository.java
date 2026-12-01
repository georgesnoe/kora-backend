package com.kora.backend.repository;

import com.kora.backend.entity.Packaging;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PackagingRepository extends JpaRepository<Packaging, String> {

	List<Packaging> findAllByVariantIdOrderByLabelAsc(String variantId);

	Optional<Packaging> findByVariantIdAndLabelIgnoreCase(String variantId, String label);

	boolean existsByVariantIdAndLabelIgnoreCaseAndIdNot(String variantId, String label, String id);

	Optional<Packaging> findByVariantIdAndIsDefaultTrue(String variantId);

}
