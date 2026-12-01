-- Extend the inventory domain to cover packaging, lot/serial tracking,
-- purchasing, sales, payments, transfers and stocktaking.

ALTER TABLE "product_variants" ADD COLUMN IF NOT EXISTS "trackingMode" VARCHAR(16) NOT NULL DEFAULT 'NONE';
ALTER TABLE "product_variants" ADD CONSTRAINT "product_variants_trackingMode_check"
  CHECK ("trackingMode" IN ('NONE', 'BATCH', 'SERIAL'));

ALTER TABLE "stocks" RENAME COLUMN "quantity" TO "available";
ALTER TABLE "stocks" ADD COLUMN IF NOT EXISTS "reserved" NUMERIC(14,3) NOT NULL DEFAULT 0;
ALTER TABLE "stocks" ADD COLUMN IF NOT EXISTS "averageCost" NUMERIC(14,4) NOT NULL DEFAULT 0;
ALTER TABLE "stocks" ADD CONSTRAINT "stocks_reserved_check" CHECK ("reserved" >= 0);

ALTER TABLE "stock_movements" ADD COLUMN IF NOT EXISTS "unitCost" NUMERIC(14,4);
ALTER TABLE "stock_movements" ADD COLUMN IF NOT EXISTS "referenceType" VARCHAR(32);
ALTER TABLE "stock_movements" ADD COLUMN IF NOT EXISTS "referenceId" VARCHAR(36);
ALTER TABLE "stock_movements" ADD COLUMN IF NOT EXISTS "note" TEXT;

CREATE TABLE IF NOT EXISTS "packagings" (
  "id" VARCHAR(36) NOT NULL PRIMARY KEY,
  "variantId" VARCHAR(36) NOT NULL,
  "label" VARCHAR(255) NOT NULL,
  "conversionFactor" NUMERIC(12,6) NOT NULL,
  "barcode" VARCHAR(255),
  "isDefault" BOOLEAN NOT NULL DEFAULT false,
  "createdAt" TIMESTAMPTZ NOT NULL,
  "updatedAt" TIMESTAMPTZ NOT NULL,
  CONSTRAINT "packagings_conversionFactor_check" CHECK ("conversionFactor" > 0),
  FOREIGN KEY ("variantId") REFERENCES "product_variants" ("id") ON DELETE CASCADE
);
CREATE INDEX IF NOT EXISTS "packagings_variantId_idx" ON "packagings" ("variantId");
CREATE UNIQUE INDEX IF NOT EXISTS "packagings_default_idx" ON "packagings" ("variantId") WHERE "isDefault" = true;

CREATE TABLE IF NOT EXISTS "batches" (
  "id" VARCHAR(36) NOT NULL PRIMARY KEY,
  "variantId" VARCHAR(36) NOT NULL,
  "number" VARCHAR(255) NOT NULL,
  "manufacturingDate" DATE,
  "expiryDate" DATE,
  "quantity" NUMERIC(14,3) NOT NULL DEFAULT 0,
  "status" VARCHAR(16) NOT NULL DEFAULT 'AVAILABLE',
  "createdAt" TIMESTAMPTZ NOT NULL,
  "updatedAt" TIMESTAMPTZ NOT NULL,
  CONSTRAINT "batches_variantId_number_key" UNIQUE ("variantId", "number"),
  CONSTRAINT "batches_status_check" CHECK ("status" IN ('AVAILABLE', 'QUARANTINE', 'BLOCKED', 'EXPIRED')),
  FOREIGN KEY ("variantId") REFERENCES "product_variants" ("id") ON DELETE CASCADE
);
CREATE INDEX IF NOT EXISTS "batches_variantId_expiryDate_idx" ON "batches" ("variantId", "expiryDate");

CREATE TABLE IF NOT EXISTS "serial_numbers" (
  "id" VARCHAR(36) NOT NULL PRIMARY KEY,
  "variantId" VARCHAR(36) NOT NULL,
  "number" VARCHAR(255) NOT NULL,
  "status" VARCHAR(16) NOT NULL DEFAULT 'IN_STOCK',
  "note" TEXT,
  "createdAt" TIMESTAMPTZ NOT NULL,
  "updatedAt" TIMESTAMPTZ NOT NULL,
  CONSTRAINT "serial_numbers_variantId_number_key" UNIQUE ("variantId", "number"),
  CONSTRAINT "serial_numbers_status_check" CHECK ("status" IN
    ('IN_STOCK', 'RESERVED', 'SOLD', 'RETURNED', 'IN_REPAIR', 'SCRAPPED')),
  FOREIGN KEY ("variantId") REFERENCES "product_variants" ("id") ON DELETE CASCADE
);
CREATE INDEX IF NOT EXISTS "serial_numbers_variantId_idx" ON "serial_numbers" ("variantId");

CREATE TABLE IF NOT EXISTS "suppliers" (
  "id" VARCHAR(36) NOT NULL PRIMARY KEY,
  "enterpriseId" VARCHAR(36) NOT NULL,
  "name" VARCHAR(255) NOT NULL,
  "code" VARCHAR(64),
  "contactName" VARCHAR(255),
  "email" VARCHAR(255),
  "phone" VARCHAR(64),
  "address" TEXT,
  "taxId" VARCHAR(64),
  "isActive" BOOLEAN NOT NULL DEFAULT true,
  "createdAt" TIMESTAMPTZ NOT NULL,
  "updatedAt" TIMESTAMPTZ NOT NULL,
  CONSTRAINT "suppliers_enterpriseId_code_key" UNIQUE ("enterpriseId", "code"),
  FOREIGN KEY ("enterpriseId") REFERENCES "enterprises" ("id") ON DELETE CASCADE
);
CREATE INDEX IF NOT EXISTS "suppliers_enterpriseId_idx" ON "suppliers" ("enterpriseId");

CREATE TABLE IF NOT EXISTS "purchase_orders" (
  "id" VARCHAR(36) NOT NULL PRIMARY KEY,
  "enterpriseId" VARCHAR(36) NOT NULL,
  "supplierId" VARCHAR(36) NOT NULL,
  "storeId" VARCHAR(36) NOT NULL,
  "reference" VARCHAR(255) NOT NULL UNIQUE,
  "status" VARCHAR(24) NOT NULL DEFAULT 'DRAFT',
  "orderDate" TIMESTAMPTZ NOT NULL,
  "expectedDate" TIMESTAMPTZ,
  "totalAmount" NUMERIC(14,2) NOT NULL DEFAULT 0,
  "notes" TEXT,
  "createdAt" TIMESTAMPTZ NOT NULL,
  "updatedAt" TIMESTAMPTZ NOT NULL,
  CONSTRAINT "purchase_orders_status_check" CHECK ("status" IN
    ('DRAFT', 'SENT', 'PARTIALLY_RECEIVED', 'RECEIVED', 'CANCELLED')),
  FOREIGN KEY ("enterpriseId") REFERENCES "enterprises" ("id") ON DELETE CASCADE,
  FOREIGN KEY ("supplierId") REFERENCES "suppliers" ("id") ON DELETE RESTRICT,
  FOREIGN KEY ("storeId") REFERENCES "stores" ("id") ON DELETE RESTRICT
);
CREATE INDEX IF NOT EXISTS "purchase_orders_enterpriseId_idx" ON "purchase_orders" ("enterpriseId");
CREATE INDEX IF NOT EXISTS "purchase_orders_supplierId_idx" ON "purchase_orders" ("supplierId");

CREATE TABLE IF NOT EXISTS "purchase_order_lines" (
  "id" VARCHAR(36) NOT NULL PRIMARY KEY,
  "purchaseOrderId" VARCHAR(36) NOT NULL,
  "variantId" VARCHAR(36) NOT NULL,
  "quantity" NUMERIC(14,3) NOT NULL,
  "unitCost" NUMERIC(14,4) NOT NULL,
  "receivedQuantity" NUMERIC(14,3) NOT NULL DEFAULT 0,
  "notes" TEXT,
  "createdAt" TIMESTAMPTZ NOT NULL,
  "updatedAt" TIMESTAMPTZ NOT NULL,
  CONSTRAINT "purchase_order_lines_quantity_check" CHECK ("quantity" > 0),
  CONSTRAINT "purchase_order_lines_received_check" CHECK ("receivedQuantity" >= 0 AND "receivedQuantity" <= "quantity"),
  FOREIGN KEY ("purchaseOrderId") REFERENCES "purchase_orders" ("id") ON DELETE CASCADE,
  FOREIGN KEY ("variantId") REFERENCES "product_variants" ("id") ON DELETE RESTRICT
);
CREATE INDEX IF NOT EXISTS "purchase_order_lines_orderId_idx" ON "purchase_order_lines" ("purchaseOrderId");

CREATE TABLE IF NOT EXISTS "sales" (
  "id" VARCHAR(36) NOT NULL PRIMARY KEY,
  "enterpriseId" VARCHAR(36) NOT NULL,
  "storeId" VARCHAR(36) NOT NULL,
  "reference" VARCHAR(255) NOT NULL UNIQUE,
  "status" VARCHAR(16) NOT NULL DEFAULT 'DRAFT',
  "total" NUMERIC(14,2) NOT NULL DEFAULT 0,
  "soldAt" TIMESTAMPTZ NOT NULL,
  "customerName" VARCHAR(255),
  "notes" TEXT,
  "createdAt" TIMESTAMPTZ NOT NULL,
  "updatedAt" TIMESTAMPTZ NOT NULL,
  CONSTRAINT "sales_status_check" CHECK ("status" IN ('DRAFT', 'COMPLETED', 'CANCELLED', 'REFUNDED')),
  FOREIGN KEY ("enterpriseId") REFERENCES "enterprises" ("id") ON DELETE CASCADE,
  FOREIGN KEY ("storeId") REFERENCES "stores" ("id") ON DELETE RESTRICT
);
CREATE INDEX IF NOT EXISTS "sales_enterpriseId_idx" ON "sales" ("enterpriseId");
CREATE INDEX IF NOT EXISTS "sales_storeId_idx" ON "sales" ("storeId");

CREATE TABLE IF NOT EXISTS "sale_lines" (
  "id" VARCHAR(36) NOT NULL PRIMARY KEY,
  "saleId" VARCHAR(36) NOT NULL,
  "variantId" VARCHAR(36) NOT NULL,
  "quantity" NUMERIC(14,3) NOT NULL,
  "unitPrice" NUMERIC(14,2) NOT NULL,
  "discount" NUMERIC(14,2) NOT NULL DEFAULT 0,
  "createdAt" TIMESTAMPTZ NOT NULL,
  "updatedAt" TIMESTAMPTZ NOT NULL,
  CONSTRAINT "sale_lines_quantity_check" CHECK ("quantity" > 0),
  CONSTRAINT "sale_lines_discount_check" CHECK ("discount" >= 0),
  FOREIGN KEY ("saleId") REFERENCES "sales" ("id") ON DELETE CASCADE,
  FOREIGN KEY ("variantId") REFERENCES "product_variants" ("id") ON DELETE RESTRICT
);
CREATE INDEX IF NOT EXISTS "sale_lines_saleId_idx" ON "sale_lines" ("saleId");

CREATE TABLE IF NOT EXISTS "payments" (
  "id" VARCHAR(36) NOT NULL PRIMARY KEY,
  "saleId" VARCHAR(36) NOT NULL,
  "amount" NUMERIC(14,2) NOT NULL,
  "method" VARCHAR(20) NOT NULL,
  "paidAt" TIMESTAMPTZ NOT NULL,
  "reference" VARCHAR(255),
  "notes" TEXT,
  "createdAt" TIMESTAMPTZ NOT NULL,
  "updatedAt" TIMESTAMPTZ NOT NULL,
  CONSTRAINT "payments_amount_check" CHECK ("amount" > 0),
  CONSTRAINT "payments_method_check" CHECK ("method" IN
    ('CASH', 'CARD', 'BANK_TRANSFER', 'MOBILE_MONEY', 'CHECK', 'OTHER')),
  FOREIGN KEY ("saleId") REFERENCES "sales" ("id") ON DELETE CASCADE
);
CREATE INDEX IF NOT EXISTS "payments_saleId_idx" ON "payments" ("saleId");

CREATE TABLE IF NOT EXISTS "transfers" (
  "id" VARCHAR(36) NOT NULL PRIMARY KEY,
  "enterpriseId" VARCHAR(36) NOT NULL,
  "sourceStoreId" VARCHAR(36) NOT NULL,
  "destinationStoreId" VARCHAR(36) NOT NULL,
  "reference" VARCHAR(255) NOT NULL UNIQUE,
  "status" VARCHAR(20) NOT NULL DEFAULT 'DRAFT',
  "requestedAt" TIMESTAMPTZ NOT NULL,
  "completedAt" TIMESTAMPTZ,
  "notes" TEXT,
  "createdAt" TIMESTAMPTZ NOT NULL,
  "updatedAt" TIMESTAMPTZ NOT NULL,
  CONSTRAINT "transfers_status_check" CHECK ("status" IN ('DRAFT', 'IN_TRANSIT', 'COMPLETED', 'CANCELLED')),
  CONSTRAINT "transfers_different_stores_check" CHECK ("sourceStoreId" <> "destinationStoreId"),
  FOREIGN KEY ("enterpriseId") REFERENCES "enterprises" ("id") ON DELETE CASCADE,
  FOREIGN KEY ("sourceStoreId") REFERENCES "stores" ("id") ON DELETE RESTRICT,
  FOREIGN KEY ("destinationStoreId") REFERENCES "stores" ("id") ON DELETE RESTRICT
);
CREATE INDEX IF NOT EXISTS "transfers_enterpriseId_idx" ON "transfers" ("enterpriseId");

CREATE TABLE IF NOT EXISTS "transfer_lines" (
  "id" VARCHAR(36) NOT NULL PRIMARY KEY,
  "transferId" VARCHAR(36) NOT NULL,
  "variantId" VARCHAR(36) NOT NULL,
  "quantity" NUMERIC(14,3) NOT NULL,
  "receivedQuantity" NUMERIC(14,3) NOT NULL DEFAULT 0,
  "createdAt" TIMESTAMPTZ NOT NULL,
  "updatedAt" TIMESTAMPTZ NOT NULL,
  CONSTRAINT "transfer_lines_quantity_check" CHECK ("quantity" > 0),
  CONSTRAINT "transfer_lines_received_check" CHECK ("receivedQuantity" >= 0 AND "receivedQuantity" <= "quantity"),
  FOREIGN KEY ("transferId") REFERENCES "transfers" ("id") ON DELETE CASCADE,
  FOREIGN KEY ("variantId") REFERENCES "product_variants" ("id") ON DELETE RESTRICT
);
CREATE INDEX IF NOT EXISTS "transfer_lines_transferId_idx" ON "transfer_lines" ("transferId");

CREATE TABLE IF NOT EXISTS "inventories" (
  "id" VARCHAR(36) NOT NULL PRIMARY KEY,
  "storeId" VARCHAR(36) NOT NULL,
  "reference" VARCHAR(255) NOT NULL UNIQUE,
  "status" VARCHAR(16) NOT NULL DEFAULT 'DRAFT',
  "countedAt" TIMESTAMPTZ NOT NULL,
  "completedAt" TIMESTAMPTZ,
  "notes" TEXT,
  "createdAt" TIMESTAMPTZ NOT NULL,
  "updatedAt" TIMESTAMPTZ NOT NULL,
  CONSTRAINT "inventories_status_check" CHECK ("status" IN ('DRAFT', 'IN_PROGRESS', 'COMPLETED', 'CANCELLED')),
  FOREIGN KEY ("storeId") REFERENCES "stores" ("id") ON DELETE CASCADE
);
CREATE INDEX IF NOT EXISTS "inventories_storeId_idx" ON "inventories" ("storeId");

CREATE TABLE IF NOT EXISTS "inventory_lines" (
  "id" VARCHAR(36) NOT NULL PRIMARY KEY,
  "inventoryId" VARCHAR(36) NOT NULL,
  "variantId" VARCHAR(36) NOT NULL,
  "expectedQuantity" NUMERIC(14,3) NOT NULL,
  "countedQuantity" NUMERIC(14,3) NOT NULL,
  "varianceQuantity" NUMERIC(14,3) NOT NULL DEFAULT 0,
  "notes" TEXT,
  "createdAt" TIMESTAMPTZ NOT NULL,
  "updatedAt" TIMESTAMPTZ NOT NULL,
  CONSTRAINT "inventory_lines_quantities_check" CHECK ("expectedQuantity" >= 0 AND "countedQuantity" >= 0),
  FOREIGN KEY ("inventoryId") REFERENCES "inventories" ("id") ON DELETE CASCADE,
  FOREIGN KEY ("variantId") REFERENCES "product_variants" ("id") ON DELETE RESTRICT
);
CREATE INDEX IF NOT EXISTS "inventory_lines_inventoryId_idx" ON "inventory_lines" ("inventoryId");
