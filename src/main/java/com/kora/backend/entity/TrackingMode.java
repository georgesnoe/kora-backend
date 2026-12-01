package com.kora.backend.entity;

/**
 * How a product variant is tracked at stock-unit level.
 */
public enum TrackingMode {
	/** Tracked by quantity only. */
	NONE,
	/** Tracked by batch/lot number, typically with an expiry date. */
	BATCH,
	/** Tracked by a unique serial number. */
	SERIAL
}
