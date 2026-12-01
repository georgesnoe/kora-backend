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

/** Stock transfer between two stores of the same enterprise. */
@Builder
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "transfers")
public class Transfer extends BaseEntity {

	@Column(name = "reference", nullable = false, unique = true)
	private String reference;

	@Enumerated(EnumType.STRING)
	@Column(name = "status", nullable = false)
	@Builder.Default
	private TransferStatus status = TransferStatus.DRAFT;

	@Column(name = "requestedAt", nullable = false)
	private Instant requestedAt;

	@Column(name = "completedAt")
	private Instant completedAt;

	@Column(name = "notes")
	private String notes;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "enterpriseId", nullable = false)
	private Enterprise enterprise;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "sourceStoreId", nullable = false)
	private Store sourceStore;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "destinationStoreId", nullable = false)
	private Store destinationStore;

	@OneToMany(mappedBy = "transfer", fetch = FetchType.LAZY)
	@Builder.Default
	private Set<TransferLine> lines = new LinkedHashSet<>();

	public void addLine(TransferLine line) {
		lines.add(line);
		line.setTransfer(this);
	}

	public void removeLine(TransferLine line) {
		lines.remove(line);
		line.setTransfer(null);
	}

}
