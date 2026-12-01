-- Atomic per-enterprise, per-day document numbering.
CREATE TABLE "document_counters" (
  "enterpriseId" VARCHAR(36) NOT NULL,
  "documentType" VARCHAR(32) NOT NULL,
  "counterDate" DATE NOT NULL,
  "lastValue" BIGINT NOT NULL,
  CONSTRAINT "document_counters_pk" PRIMARY KEY ("enterpriseId", "documentType", "counterDate"),
  CONSTRAINT "document_counters_enterprise_fk"
    FOREIGN KEY ("enterpriseId") REFERENCES "enterprises" ("id") ON DELETE CASCADE,
  CONSTRAINT "document_counters_lastValue_check" CHECK ("lastValue" > 0)
);
