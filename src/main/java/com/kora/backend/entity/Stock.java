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
@Setter
@Getter
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "stocks")
public class Stock extends BaseEntity {

	/** Physical quantity on hand, expressed in the variant's base stock unit. */
	@Column(name = "available", nullable = false, precision = 14, scale = 3)
	private BigDecimal available;

	/** Quantity promised to documents but not yet issued. Always <= available. */
	@Column(name = "reserved", nullable = false, precision = 14, scale = 3)
	@Builder.Default
	private BigDecimal reserved = BigDecimal.ZERO;

	/** Weighted average unit cost (CUMP) in the enterprise currency. */
	@Column(name = "averageCost", nullable = false, precision = 14, scale = 4)
	@Builder.Default
	private BigDecimal averageCost = BigDecimal.ZERO;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "storeId", nullable = false)
	private Store store;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "variantId", nullable = false)
	private ProductVariant variant;

	public BigDecimal freeQuantity() {
		return available.subtract(reserved == null ? BigDecimal.ZERO : reserved);
	}

	/**
	 * Applies the weighted average cost formula when a receipt increases the
	 * quantity on hand. Issues do not change the average cost.
	 */
	public void applyReceipt(BigDecimal receivedQuantity, BigDecimal unitCost) {
		BigDecimal current = available == null ? BigDecimal.ZERO : available;
		BigDecimal cost = unitCost == null ? BigDecimal.ZERO : unitCost;
		BigDecimal newQuantity = current.add(receivedQuantity);

		if (newQuantity.signum() == 0) {
			averageCost = BigDecimal.ZERO;
			return;
		}

		averageCost = current.multiply(averageCost == null ? BigDecimal.ZERO : averageCost)
				.add(receivedQuantity.multiply(cost))
				.divide(newQuantity, 4, java.math.RoundingMode.HALF_UP);
		available = newQuantity;
	}

	public void issue(BigDecimal quantity) {
		available = (available == null ? BigDecimal.ZERO : available).subtract(quantity);
	}

}
