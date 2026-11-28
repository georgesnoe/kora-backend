package com.kora.backend.repository;

import com.kora.backend.entity.Store;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface StoreRepository extends JpaRepository<Store, String> {

	List<Store> findAllByEnterpriseIdOrderByCreatedAtAsc(String enterpriseId);

	Optional<Store> findByIdAndEnterpriseId(String id, String enterpriseId);

	long countByEnterpriseId(String enterpriseId);

}
