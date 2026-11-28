package com.kora.backend.repository;

import com.kora.backend.entity.ProductVariant;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ProductVariantRepository extends JpaRepository<ProductVariant, String> {

	List<ProductVariant> findAllByProductIdOrderByNameAsc(String productId);

	Optional<ProductVariant> findByIdAndProductId(String id, String productId);

	boolean existsBySku(String sku);

	boolean existsBySkuAndIdNot(String sku, String id);

	boolean existsByProductId(String productId);

}
