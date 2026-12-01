package com.kora.backend.repository;

import com.kora.backend.entity.TransferLine;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface TransferLineRepository extends JpaRepository<TransferLine, String> {

	List<TransferLine> findAllByTransferIdOrderByCreatedAtAsc(String transferId);

	Optional<TransferLine> findByIdAndTransferId(String id, String transferId);

}
