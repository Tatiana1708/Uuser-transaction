package com.example.transactions.dto;

import java.time.Instant;

public record HealthResponse(
        String status,
        int transactionCount,
        int skippedRows,
        String source,
        Instant loadedAt
) {
}
