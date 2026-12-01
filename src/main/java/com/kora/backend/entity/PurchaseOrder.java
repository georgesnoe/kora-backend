package com.kora.backend.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.LinkedHashSet;
import java.util.Set;

/** A purchase order placed with a supplier by an enterprise. */
@Builder
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "purchase_orders")
public class PurchaseOrder extends BaseEntity {

	@Column(name = "reference", nullable = false, unique = true)
	private String reference;

	@Enumerated(EnumType.STRING)
	@Column(name = "status", nullable = false)
	@Builder.Default
	private PurchaseOrderStatus status = PurchaseOrderStatus.DRAFT;

	@Column(name = "orderDate", nullable = false)
	private Instant orderDate;

	@Column(name = "expectedDate")
	private Instant expectedDate;

	@Column(name = "totalAmount", nullable = false, precision = 14, scale = 2)
	@Builder.Default
	private BigDecimal totalAmount = BigDecimal.ZERO;

	@Column(name = "notes")
	private String notes;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "enterpriseId", nullable = false)
	private Enterprise enterprise;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "supplierId", nullable = false)
	private Supplier supplier;

	/** Store into which the ordered goods are received. */
	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "storeId", nullable = false)
	private Store store;

	@OneToMany(mappedBy = "purchaseOrder", fetch = FetchType.LAZY)
	@Builder.Default
	private Set<PurchaseOrderLine> lines = new LinkedHashSet<>();

	public void addLine(PurchaseOrderLine line) {
		lines.add(line);
		line.setPurchaseOrder(this);
	}

	public void removeLine(PurchaseOrderLine line) {
		lines.remove(line);
		line.setPurchaseOrder(null);
	}

	public void recalculateTotal() {
		totalAmount = lines.stream()
				.map(PurchaseOrderLine::lineTotal)
				.reduce(BigDecimal.ZERO, BigDecimal::add)
				.setScale(2, java.math.RoundingMode.HALF_UP);
	}

}
