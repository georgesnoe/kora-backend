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

/** One counted line of a stocktaking session. */
@Builder
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "inventory_lines")
public class InventoryLine extends BaseEntity {

	@Column(name = "expectedQuantity", nullable = false, precision = 14, scale = 3)
	private BigDecimal expectedQuantity;

	@Column(name = "countedQuantity", nullable = false, precision = 14, scale = 3)
	private BigDecimal countedQuantity;

	@Column(name = "varianceQuantity", nullable = false, precision = 14, scale = 3)
	private BigDecimal varianceQuantity;

	@Column(name = "notes")
	private String notes;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "inventoryId", nullable = false)
	private InventoryCount inventory;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "variantId", nullable = false)
	private ProductVariant variant;

	public void recalculateVariance() {
		varianceQuantity = countedQuantity.subtract(expectedQuantity);
	}

}
