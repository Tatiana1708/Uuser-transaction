package com.example.transactions.model;

import java.time.LocalDateTime;

/**
 * One row of transactions.csv. Unknown or empty optional columns are kept as
 * null/empty values so a slightly different export does not break the import.
 */
public record Transaction(
        String id,
        String serviceId,
        String type,
        String wallet,
        String username,
        String phone,
        long amount,
        long fees,
        long daraFees,
        String daraId,
        String model,
        String objectId,
        String processorTxId,
        String taskId,
        String callback,
        String message,
        boolean running,
        String status,
        LocalDateTime createdOn,
        LocalDateTime updatedOn,
        LocalDateTime processedOn,
        String data
) {
    public boolean isSuccess() {
        return "Success".equalsIgnoreCase(status);
    }
}
