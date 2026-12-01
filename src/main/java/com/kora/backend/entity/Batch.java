package com.kora.backend.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;

/** A lot/batch of a product variant, used for expiry (FEFO) tracking. */
@Builder
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "batches")
public class Batch extends BaseEntity {

	@Column(name = "number", nullable = false)
	private String number;

	@Column(name = "manufacturingDate")
	private LocalDate manufacturingDate;

	@Column(name = "expiryDate")
	private LocalDate expiryDate;

	@Column(name = "quantity", nullable = false, precision = 14, scale = 3)
	@Builder.Default
	private BigDecimal quantity = BigDecimal.ZERO;

	@Enumerated(EnumType.STRING)
	@Column(name = "status", nullable = false)
	@Builder.Default
	private BatchStatus status = BatchStatus.AVAILABLE;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "variantId", nullable = false)
	private ProductVariant variant;

}
