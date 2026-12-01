package com.kora.backend.service;

import com.kora.backend.dto.request.CreatePaymentRequest;
import com.kora.backend.dto.response.PaymentResponse;
import com.kora.backend.entity.Payment;
import com.kora.backend.entity.Sale;
import com.kora.backend.entity.SaleStatus;
import com.kora.backend.exception.BadRequestException;
import com.kora.backend.exception.NotFoundException;
import com.kora.backend.repository.PaymentRepository;
import com.kora.backend.repository.SaleRepository;
import com.kora.backend.security.AuthenticatedUser;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

@Service
@RequiredArgsConstructor
public class PaymentService {

	private final PaymentRepository paymentRepository;
	private final SaleRepository saleRepository;
	private final EnterpriseAccessService enterpriseAccessService;

	@Transactional
	public PaymentResponse create(
			AuthenticatedUser principal,
			String enterpriseId,
			String storeId,
			String saleId,
			CreatePaymentRequest request) {

		Sale sale = requireSale(principal, enterpriseId, storeId, saleId);

		if (sale.getStatus() != SaleStatus.COMPLETED) {
			throw new BadRequestException(
					"INVALID_SALE_STATUS",
					"Payments can only be recorded for a completed sale");
		}

		BigDecimal amount = request.amount();

		if (amount == null || amount.signum() <= 0) {
			throw new BadRequestException(
					"INVALID_PAYMENT_AMOUNT",
					"Amount must be greater than zero");
		}

		BigDecimal alreadyPaid = paymentRepository.sumAmountBySaleId(saleId);
		BigDecimal totalPaid = (alreadyPaid == null ? BigDecimal.ZERO : alreadyPaid).add(amount);

		if (totalPaid.compareTo(sale.getTotal()) > 0) {
			throw new BadRequestException(
					"OVERPAYMENT",
					"Payments cannot exceed the sale total of " + sale.getTotal().toPlainString());
		}

		Payment payment = Payment.builder()
				.sale(sale)
				.amount(amount)
				.method(request.method())
				.paidAt(request.paidAt() == null ? Instant.now() : request.paidAt())
				.reference(normalizeOptional(request.reference()))
				.notes(normalizeOptional(request.notes()))
				.build();

		return PaymentResponse.from(paymentRepository.save(payment));
	}

	@Transactional(readOnly = true)
	public List<PaymentResponse> list(
			AuthenticatedUser principal,
			String enterpriseId,
			String storeId,
			String saleId) {

		requireSale(principal, enterpriseId, storeId, saleId);

		return paymentRepository.findAllBySaleIdOrderByPaidAtDesc(saleId).stream()
				.map(PaymentResponse::from)
				.toList();
	}

	@Transactional(readOnly = true)
	public PaymentResponse get(
			AuthenticatedUser principal,
			String enterpriseId,
			String storeId,
			String saleId,
			String paymentId) {

		requireSale(principal, enterpriseId, storeId, saleId);
		return PaymentResponse.from(paymentRepository.findByIdAndSaleId(paymentId, saleId)
				.orElseThrow(() -> new NotFoundException(
						"PAYMENT_NOT_FOUND",
						"Payment '" + paymentId + "' was not found")));
	}

	@Transactional
	public void delete(
			AuthenticatedUser principal,
			String enterpriseId,
			String storeId,
			String saleId,
			String paymentId) {

		requireSale(principal, enterpriseId, storeId, saleId);
		Payment payment = paymentRepository.findByIdAndSaleId(paymentId, saleId)
				.orElseThrow(() -> new NotFoundException(
						"PAYMENT_NOT_FOUND",
						"Payment '" + paymentId + "' was not found"));

		paymentRepository.delete(payment);
	}

	private Sale requireSale(
			AuthenticatedUser principal,
			String enterpriseId,
			String storeId,
			String saleId) {

		enterpriseAccessService.requireStore(principal, enterpriseId, storeId);
		return saleRepository.findByIdAndEnterpriseIdAndStoreId(saleId, enterpriseId, storeId)
				.orElseThrow(() -> new NotFoundException(
						"SALE_NOT_FOUND",
						"Sale '" + saleId + "' was not found"));
	}

	private String normalizeOptional(String value) {
		if (value == null || value.isBlank()) {
			return null;
		}

		return value.trim();
	}

}
