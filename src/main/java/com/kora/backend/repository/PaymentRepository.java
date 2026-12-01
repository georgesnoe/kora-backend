package com.kora.backend.repository;

import com.kora.backend.entity.Payment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

public interface PaymentRepository extends JpaRepository<Payment, String> {

	List<Payment> findAllBySaleIdOrderByPaidAtDesc(String saleId);

	Optional<Payment> findByIdAndSaleId(String id, String saleId);

	@Query("select coalesce(sum(p.amount), 0) from Payment p where p.sale.id = :saleId")
	BigDecimal sumAmountBySaleId(@Param("saleId") String saleId);

}
