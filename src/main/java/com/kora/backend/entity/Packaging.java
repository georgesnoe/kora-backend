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

/** A saleable/purchasable unit and its conversion into the variant's base stock unit. */
@Builder
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "packagings")
public class Packaging extends BaseEntity {

	@Column(name = "label", nullable = false)
	private String label;

	@Column(name = "conversionFactor", nullable = false, precision = 12, scale = 6)
	private BigDecimal conversionFactor;

	@Column(name = "barcode")
	private String barcode;

	@Column(name = "isDefault", nullable = false)
	@Builder.Default
	private boolean isDefault = false;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "variantId", nullable = false)
	private ProductVariant variant;

}
