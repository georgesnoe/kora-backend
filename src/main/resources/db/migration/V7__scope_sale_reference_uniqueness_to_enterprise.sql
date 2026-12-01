-- Sale numbering is scoped to an enterprise, so references may repeat across enterprises.
ALTER TABLE "sales" DROP CONSTRAINT IF EXISTS "sales_reference_key";
ALTER TABLE "sales"
  ADD CONSTRAINT "sales_enterpriseId_reference_key" UNIQUE ("enterpriseId", "reference");
