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

/** A sale made by one store of an enterprise. */
@Builder
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "sales")
public class Sale extends BaseEntity {

	@Column(name = "reference", nullable = false, unique = true)
	private String reference;

	@Enumerated(EnumType.STRING)
	@Column(name = "status", nullable = false)
	@Builder.Default
	private SaleStatus status = SaleStatus.DRAFT;

	@Column(name = "total", nullable = false, precision = 14, scale = 2)
	@Builder.Default
	private BigDecimal total = BigDecimal.ZERO;

	@Column(name = "soldAt", nullable = false)
	private Instant soldAt;

	@Column(name = "customerName")
	private String customerName;

	@Column(name = "notes")
	private String notes;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "enterpriseId", nullable = false)
	private Enterprise enterprise;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "storeId", nullable = false)
	private Store store;

	@OneToMany(mappedBy = "sale", fetch = FetchType.LAZY)
	@Builder.Default
	private Set<SaleLine> lines = new LinkedHashSet<>();

	@OneToMany(mappedBy = "sale", fetch = FetchType.LAZY)
	@Builder.Default
	private Set<Payment> payments = new LinkedHashSet<>();

	public void addLine(SaleLine line) {
		lines.add(line);
		line.setSale(this);
	}

	public void removeLine(SaleLine line) {
		lines.remove(line);
		line.setSale(null);
	}

	public void recalculateTotal() {
		total = lines.stream()
				.map(SaleLine::lineTotal)
				.reduce(BigDecimal.ZERO, BigDecimal::add)
				.setScale(2, java.math.RoundingMode.HALF_UP);
	}

}
