package com.example.transactions.dto;

import java.time.LocalDate;
import java.util.List;

/**
 * @param clients        the limited, sorted top list
 * @param totalAmount    global amount for the period (all clients, not only the top N)
 * @param totalTransactions global number of successful transactions in the period
 * @param uniqueClients  global number of distinct normalized clients in the period
 */
public record TopClientsResponse(
        LocalDate start,
        LocalDate end,
        int limit,
        List<TopClientDto> clients,
        long totalAmount,
        long totalTransactions,
        int uniqueClients
) {
}
