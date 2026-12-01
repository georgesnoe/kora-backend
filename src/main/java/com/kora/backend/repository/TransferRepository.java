package com.kora.backend.repository;

import com.kora.backend.entity.Transfer;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface TransferRepository extends JpaRepository<Transfer, String> {

	List<Transfer> findAllByEnterpriseIdOrderByRequestedAtDesc(String enterpriseId);

	Optional<Transfer> findByIdAndEnterpriseId(String id, String enterpriseId);

	boolean existsByReference(String reference);

	boolean existsByReferenceAndIdNot(String reference, String id);

}
