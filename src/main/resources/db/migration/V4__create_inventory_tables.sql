ALTER TABLE "stores" ADD COLUMN IF NOT EXISTS "name" VARCHAR(255);

CREATE TABLE IF NOT EXISTS "categories" (
  "id" VARCHAR(36) NOT NULL PRIMARY KEY,
  "name" VARCHAR(255) NOT NULL UNIQUE,
  "createdAt" TIMESTAMPTZ NOT NULL,
  "updatedAt" TIMESTAMPTZ NOT NULL
);

CREATE TABLE IF NOT EXISTS "products" (
  "id" VARCHAR(36) NOT NULL PRIMARY KEY,
  "enterpriseId" VARCHAR(36) NOT NULL,
  "categoryId" VARCHAR(36) NOT NULL,
  "name" VARCHAR(255) NOT NULL,
  "createdAt" TIMESTAMPTZ NOT NULL,
  "updatedAt" TIMESTAMPTZ NOT NULL,
  CONSTRAINT "products_enterpriseId_name_key" UNIQUE ("enterpriseId", "name"),
  FOREIGN KEY ("enterpriseId") REFERENCES "enterprises" ("id") ON DELETE CASCADE,
  FOREIGN KEY ("categoryId") REFERENCES "categories" ("id") ON DELETE RESTRICT
);
CREATE INDEX IF NOT EXISTS "products_enterpriseId_idx" ON "products" ("enterpriseId");
CREATE INDEX IF NOT EXISTS "products_categoryId_idx" ON "products" ("categoryId");

CREATE TABLE IF NOT EXISTS "product_variants" (
  "id" VARCHAR(36) NOT NULL PRIMARY KEY,
  "productId" VARCHAR(36) NOT NULL,
  "name" VARCHAR(255) NOT NULL,
  "unit" VARCHAR(32) NOT NULL,
  "sku" VARCHAR(255) NOT NULL UNIQUE,
  "createdAt" TIMESTAMPTZ NOT NULL,
  "updatedAt" TIMESTAMPTZ NOT NULL,
  FOREIGN KEY ("productId") REFERENCES "products" ("id") ON DELETE CASCADE
);
CREATE INDEX IF NOT EXISTS "product_variants_productId_idx" ON "product_variants" ("productId");

CREATE TABLE IF NOT EXISTS "stocks" (
  "id" VARCHAR(36) NOT NULL PRIMARY KEY,
  "storeId" VARCHAR(36) NOT NULL,
  "variantId" VARCHAR(36) NOT NULL,
  "quantity" NUMERIC(14,3) NOT NULL DEFAULT 0,
  "createdAt" TIMESTAMPTZ NOT NULL,
  "updatedAt" TIMESTAMPTZ NOT NULL,
  CONSTRAINT "stocks_storeId_variantId_key" UNIQUE ("storeId", "variantId"),
  CONSTRAINT "stocks_quantity_check" CHECK ("quantity" >= 0),
  FOREIGN KEY ("storeId") REFERENCES "stores" ("id") ON DELETE CASCADE,
  FOREIGN KEY ("variantId") REFERENCES "product_variants" ("id") ON DELETE CASCADE
);
CREATE INDEX IF NOT EXISTS "stocks_storeId_idx" ON "stocks" ("storeId");
CREATE INDEX IF NOT EXISTS "stocks_variantId_idx" ON "stocks" ("variantId");

CREATE TABLE IF NOT EXISTS "stock_movements" (
  "id" VARCHAR(36) NOT NULL PRIMARY KEY,
  "stockId" VARCHAR(36) NOT NULL,
  "type" VARCHAR(16) NOT NULL,
  "quantity" NUMERIC(14,3) NOT NULL,
  "occurredAt" TIMESTAMPTZ NOT NULL,
  "createdAt" TIMESTAMPTZ NOT NULL,
  "updatedAt" TIMESTAMPTZ NOT NULL,
  CONSTRAINT "stock_movements_type_check" CHECK ("type" IN ('IN', 'OUT')),
  CONSTRAINT "stock_movements_quantity_check" CHECK ("quantity" > 0),
  FOREIGN KEY ("stockId") REFERENCES "stocks" ("id") ON DELETE CASCADE
);
CREATE INDEX IF NOT EXISTS "stock_movements_stockId_idx" ON "stock_movements" ("stockId");
CREATE INDEX IF NOT EXISTS "stock_movements_occurredAt_idx" ON "stock_movements" ("occurredAt");
