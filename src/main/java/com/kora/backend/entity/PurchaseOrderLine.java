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
@Table(name = "purchase_order_lines")
public class PurchaseOrderLine extends BaseEntity {

	@Column(name = "quantity", nullable = false, precision = 14, scale = 3)
	private BigDecimal quantity;

	@Column(name = "unitCost", nullable = false, precision = 14, scale = 4)
	private BigDecimal unitCost;

	@Column(name = "receivedQuantity", nullable = false, precision = 14, scale = 3)
	@Builder.Default
	private BigDecimal receivedQuantity = BigDecimal.ZERO;

	@Column(name = "notes")
	private String notes;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "purchaseOrderId", nullable = false)
	private PurchaseOrder purchaseOrder;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "variantId", nullable = false)
	private ProductVariant variant;

	public BigDecimal lineTotal() {
		return quantity.multiply(unitCost).setScale(2, java.math.RoundingMode.HALF_UP);
	}

	public BigDecimal remainingQuantity() {
		return quantity.subtract(receivedQuantity == null ? BigDecimal.ZERO : receivedQuantity);
	}

}
