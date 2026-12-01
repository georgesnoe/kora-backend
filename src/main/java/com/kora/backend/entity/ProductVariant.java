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

import java.util.LinkedHashSet;
import java.util.Set;

@Builder
@Setter
@Getter
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "product_variants")
public class ProductVariant extends BaseEntity {

	@Column(name = "name", nullable = false)
	private String name;

	@Enumerated(EnumType.STRING)
	@Column(name = "unit", nullable = false)
	private Unit unit;

	@Column(name = "sku", nullable = false, unique = true)
	private String sku;

	@Enumerated(EnumType.STRING)
	@Column(name = "trackingMode", nullable = false)
	@Builder.Default
	private TrackingMode trackingMode = TrackingMode.NONE;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "productId", nullable = false)
	private Product product;

	@OneToMany(mappedBy = "variant", fetch = FetchType.LAZY)
	@Builder.Default
	private Set<Packaging> packagings = new LinkedHashSet<>();

	@OneToMany(mappedBy = "variant", fetch = FetchType.LAZY)
	@Builder.Default
	private Set<Batch> batches = new LinkedHashSet<>();

	@OneToMany(mappedBy = "variant", fetch = FetchType.LAZY)
	@Builder.Default
	private Set<SerialNumber> serialNumbers = new LinkedHashSet<>();

}
