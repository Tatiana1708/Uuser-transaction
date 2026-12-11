package com.example.transactions.dto;

import java.time.LocalDate;
import java.util.List;

public record SummaryResponse(
        LocalDate start,
        LocalDate end,
        long totalTransactions,
        long totalAmount,
        int uniqueClients,
        List<WalletSummaryDto> wallets
) {
}
