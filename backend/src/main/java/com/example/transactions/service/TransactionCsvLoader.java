package com.example.transactions.service;

import com.example.transactions.model.Transaction;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;
import org.apache.commons.io.input.BOMInputStream;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeFormatterBuilder;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoField;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Loads transactions.csv once at startup and keeps the rows in memory.
 * The file is small (~500 rows), so an in-memory cache is enough.
 */
@Service
public class TransactionCsvLoader {

    private static final Logger log = LoggerFactory.getLogger(TransactionCsvLoader.class);

    /** Accepts "2026-01-01 00:47:06" and optional fractional seconds. */
    private static final DateTimeFormatter DATE_TIME = new DateTimeFormatterBuilder()
            .appendPattern("yyyy-MM-dd HH:mm:ss")
            .optionalStart()
            .appendFraction(ChronoField.NANO_OF_SECOND, 0, 9, true)
            .optionalEnd()
            .toFormatter();

    private final List<Transaction> transactions;
    private final Instant loadedAt = Instant.now();
    private final String source;
    private final int skippedRows;

    public TransactionCsvLoader(
            @Value("${app.csv.path:classpath:data/transactions.csv}") Resource csvResource) {
        this.source = csvResource.getDescription();

        if (!csvResource.exists()) {
            log.warn("CSV not found at {}. The API will return empty results.", source);
            this.transactions = List.of();
            this.skippedRows = 0;
            return;
        }

        List<Transaction> parsed = new ArrayList<>();
        int skipped = 0;

        try (InputStream raw = csvResource.getInputStream();
             // CRITICAL: remove the UTF-8 BOM. Without this, the first header
             // is "\uFEFFid" and record.get("id") throws.
             BOMInputStream bom = BOMInputStream.builder().setInputStream(raw).get();
             Reader buffered = new BufferedReader(new InputStreamReader(bom, StandardCharsets.UTF_8));
             CSVParser parser = CSVFormat.DEFAULT.builder()
                     .setDelimiter(';')
                     .setHeader()
                     .setSkipHeaderRecord(true)
                     .setIgnoreEmptyLines(true)
                     .setIgnoreSurroundingSpaces(true)
                     .setTrim(true)
                     .build()
                     .parse(buffered)) {

            List<String> headers = parser.getHeaderNames();
            if (headers.stream().noneMatch("id"::equals)) {
                throw new IllegalStateException(
                        "Invalid CSV header at " + source + ": " + headers
                                + " (expected a first column named 'id', check the BOM and delimiter)");
            }

            for (CSVRecord record : parser) {
                try {
                    Transaction transaction = mapRecord(record);
                    if (transaction.createdOn() == null) {
                        skipped++;
                        log.warn("Skipping CSV row {}: invalid created_on", record.getRecordNumber());
                        continue;
                    }
                    parsed.add(transaction);
                } catch (RuntimeException ex) {
                    skipped++;
                    log.warn("Skipping CSV row {}: {}", record.getRecordNumber(), ex.getMessage());
                }
            }
        } catch (IOException ex) {
            throw new IllegalStateException("Cannot read CSV " + source, ex);
        }

        this.transactions = Collections.unmodifiableList(parsed);
        this.skippedRows = skipped;
        log.info("Loaded {} transactions from {} ({} rows skipped)", transactions.size(), source, skipped);
    }

    private Transaction mapRecord(CSVRecord record) {
        return new Transaction(
                value(record, "id"),
                value(record, "service_id"),
                value(record, "type"),
                value(record, "wallet"),
                value(record, "username"),
                value(record, "phone"),
                parseLong(value(record, "amount")),
                parseLong(value(record, "fees")),
                parseLong(value(record, "dara_fees")),
                value(record, "dara_id"),
                value(record, "model"),
                value(record, "object_id"),
                value(record, "processor_tx_id"),
                value(record, "task_id"),
                value(record, "callback"),
                value(record, "message"),
                parseBoolean(value(record, "is_running")),
                value(record, "status"),
                parseDate(value(record, "created_on")),
                parseDate(value(record, "updated_on")),
                parseDate(value(record, "processed_on")),
                value(record, "data")
        );
    }

    private String value(CSVRecord record, String column) {
        if (!record.isMapped(column) || !record.isSet(column)) {
            return "";
        }
        String value = record.get(column);
        return value == null ? "" : value.trim();
    }

    private long parseLong(String value) {
        if (value == null || value.isBlank()) {
            return 0L;
        }
        try {
            // Tolerate exports that use spaces or a comma as a thousands separator.
            return Long.parseLong(value.replace(" ", "").replace(",", ""));
        } catch (NumberFormatException ex) {
            return 0L;
        }
    }

    private boolean parseBoolean(String value) {
        return "true".equalsIgnoreCase(value) || "1".equals(value);
    }

    private LocalDateTime parseDate(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return LocalDateTime.parse(value, DATE_TIME);
        } catch (DateTimeParseException ex) {
            return null;
        }
    }

    public List<Transaction> getTransactions() {
        return transactions;
    }

    public String getSource() {
        return source;
    }

    public Instant getLoadedAt() {
        return loadedAt;
    }

    public int getSkippedRows() {
        return skippedRows;
    }
}
