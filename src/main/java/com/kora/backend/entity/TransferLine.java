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
@Table(name = "transfer_lines")
public class TransferLine extends BaseEntity {

	@Column(name = "quantity", nullable = false, precision = 14, scale = 3)
	private BigDecimal quantity;

	@Column(name = "receivedQuantity", nullable = false, precision = 14, scale = 3)
	@Builder.Default
	private BigDecimal receivedQuantity = BigDecimal.ZERO;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "transferId", nullable = false)
	private Transfer transfer;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "variantId", nullable = false)
	private ProductVariant variant;

}
