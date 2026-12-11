package com.example.transactions.dto;

import java.util.List;

public record TopClientDto(
        String name,
        long totalAmount,
        long transactionCount,
        List<String> wallets
) {
}
