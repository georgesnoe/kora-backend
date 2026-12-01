package com.kora.backend.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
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

@Builder
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "sale_lines")
public class SaleLine extends BaseEntity {

	@Column(name = "quantity", nullable = false, precision = 14, scale = 3)
	private BigDecimal quantity;

	@Column(name = "unitPrice", nullable = false, precision = 14, scale = 2)
	private BigDecimal unitPrice;

	@Column(name = "discount", nullable = false, precision = 14, scale = 2)
	@Builder.Default
	private BigDecimal discount = BigDecimal.ZERO;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "saleId", nullable = false)
	private Sale sale;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "variantId", nullable = false)
	private ProductVariant variant;

	public BigDecimal lineTotal() {
		return quantity.multiply(unitPrice)
				.subtract(discount == null ? BigDecimal.ZERO : discount)
				.setScale(2, java.math.RoundingMode.HALF_UP);
	}

}
