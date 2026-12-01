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

import java.time.Instant;
import java.util.LinkedHashSet;
import java.util.Set;

/** A stocktaking session for a store. */
@Builder
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "inventories")
public class InventoryCount extends BaseEntity {

	@Column(name = "reference", nullable = false, unique = true)
	private String reference;

	@Enumerated(EnumType.STRING)
	@Column(name = "status", nullable = false)
	@Builder.Default
	private InventoryStatus status = InventoryStatus.DRAFT;

	@Column(name = "countedAt", nullable = false)
	private Instant countedAt;

	@Column(name = "completedAt")
	private Instant completedAt;

	@Column(name = "notes")
	private String notes;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "storeId", nullable = false)
	private Store store;

	@OneToMany(mappedBy = "inventory", fetch = FetchType.LAZY)
	@Builder.Default
	private Set<InventoryLine> lines = new LinkedHashSet<>();

	public void addLine(InventoryLine line) {
		lines.add(line);
		line.setInventory(this);
	}

	public void removeLine(InventoryLine line) {
		lines.remove(line);
		line.setInventory(null);
	}

}
