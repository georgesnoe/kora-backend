package com.kora.backend.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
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
@Table(name = "products")
public class Product extends BaseEntity {

	@Column(name = "name", nullable = false)
	private String name;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "enterpriseId", nullable = false)
	private Enterprise enterprise;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "categoryId", nullable = false)
	private Category category;

	@OneToMany(mappedBy = "product", fetch = FetchType.LAZY)
	@Builder.Default
	private Set<ProductVariant> variants = new LinkedHashSet<>();

	public void addVariant(ProductVariant variant) {
		variants.add(variant);
		variant.setProduct(this);
	}

	public void removeVariant(ProductVariant variant) {
		variants.remove(variant);
		variant.setProduct(null);
	}

}
