package com.kora.backend.repository;

import com.kora.backend.entity.Product;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ProductRepository extends JpaRepository<Product, String> {

	List<Product> findAllByEnterpriseIdOrderByNameAsc(String enterpriseId);

	Optional<Product> findByIdAndEnterpriseId(String id, String enterpriseId);

	boolean existsByEnterpriseIdAndNameIgnoreCase(String enterpriseId, String name);

	boolean existsByEnterpriseIdAndNameIgnoreCaseAndIdNot(String enterpriseId, String name, String id);

	boolean existsByCategoryId(String categoryId);

}
