package com.example.transactions.dto;

public record WalletSummaryDto(
        String wallet,
        long totalAmount,
        long transactionCount
) {
}
