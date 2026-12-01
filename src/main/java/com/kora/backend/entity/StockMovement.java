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
import java.time.Instant;

@Builder
@Setter
@Getter
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "stock_movements")
public class StockMovement extends BaseEntity {

	@Enumerated(EnumType.STRING)
	@Column(name = "type", nullable = false)
	private MovementType type;

	@Column(name = "quantity", nullable = false, precision = 14, scale = 3)
	private BigDecimal quantity;

	@Column(name = "occurredAt", nullable = false)
	private Instant occurredAt;

	/** Unit cost used for a receipt (nullable for manual and OUT movements). */
	@Column(name = "unitCost", precision = 14, scale = 4)
	private BigDecimal unitCost;

	/** Source document type, e.g. PURCHASE_ORDER, SALE, TRANSFER or INVENTORY. */
	@Column(name = "referenceType")
	private String referenceType;

	/** Identifier of the source document, when the movement is not manual. */
	@Column(name = "referenceId")
	private String referenceId;

	@Column(name = "note")
	private String note;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "stockId", nullable = false)
	private Stock stock;

}
