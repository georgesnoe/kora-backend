package com.kora.backend.service;

import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/** Generates unique, sequential references within an enterprise and UTC day. */
@Service
@RequiredArgsConstructor
public class DocumentReferenceService {

    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.BASIC_ISO_DATE;
    private final JdbcTemplate jdbcTemplate;

    public String nextSaleReference(String enterpriseId, Instant createdAt) {
        LocalDate date = createdAt.atZone(ZoneOffset.UTC).toLocalDate();
        Long sequence = jdbcTemplate.queryForObject("""
                INSERT INTO "document_counters"
                    ("enterpriseId", "documentType", "counterDate", "lastValue")
                VALUES (?, 'SALE', ?, 1)
                ON CONFLICT ("enterpriseId", "documentType", "counterDate")
                DO UPDATE SET "lastValue" = "document_counters"."lastValue" + 1
                RETURNING "lastValue"
                """, Long.class, enterpriseId, date);

        return "VTE-" + DATE_FORMAT.format(date) + "-"
                + String.format(Locale.ROOT, "%06d", sequence);
    }
}
