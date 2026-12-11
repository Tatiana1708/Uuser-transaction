package com.example.transactions.service;

import com.example.transactions.dto.SummaryResponse;
import com.example.transactions.dto.TopClientDto;
import com.example.transactions.dto.TopClientsResponse;
import com.example.transactions.dto.WalletSummaryDto;
import com.example.transactions.model.Transaction;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeSet;

/**
 * Aggregates successful transactions by normalized client name for an
 * inclusive date range. The CSV is loaded once, so every call is a simple
 * in-memory scan.
 */
@Service
public class TopClientsService {

    private final TransactionCsvLoader loader;
    private final ClientNameNormalizer normalizer;
    private final Map<String, String> aliasIndex;

    public TopClientsService(TransactionCsvLoader loader, ClientNameNormalizer normalizer) {
        this.loader = loader;
        this.normalizer = normalizer;
        // Aliases are built from the whole dataset, not only the requested
        // period, so "316" can resolve to "316 - CLIENT NAME" even when the
        // prefixed row is outside the range.
        this.aliasIndex = normalizer.buildAliasIndex(
                loader.getTransactions().stream().map(Transaction::username).toList());
    }

    public TopClientsResponse topClients(LocalDate start, LocalDate end, int limit) {
        validatePeriod(start, end);
        if (limit < 1 || limit > 100) {
            throw new IllegalArgumentException("limit must be between 1 and 100");
        }

        Map<String, Aggregate> byClient = aggregate(start, end);

        List<TopClientDto> sorted = byClient.values().stream()
                .map(Aggregate::toDto)
                .sorted(Comparator.comparingLong(TopClientDto::totalAmount).reversed()
                        .thenComparing(TopClientDto::name))
                .limit(limit)
                .toList();

        long grandTotalAmount = byClient.values().stream().mapToLong(a -> a.totalAmount).sum();
        long grandTotalTransactions = byClient.values().stream().mapToLong(a -> a.count).sum();

        return new TopClientsResponse(
                start,
                end,
                limit,
                sorted,
                grandTotalAmount,
                grandTotalTransactions,
                byClient.size()
        );
    }

    public SummaryResponse summary(LocalDate start, LocalDate end) {
        Map<String, Aggregate> byClient = aggregate(start, end);

        Map<String, WalletAggregate> byWallet = new HashMap<>();
        for (Transaction transaction : loader.getTransactions()) {
            if (!inPeriod(transaction, start, end) || !transaction.isSuccess()) {
                continue;
            }
            String wallet = transaction.wallet() == null ? "" : transaction.wallet().trim();
            if (wallet.isEmpty()) {
                continue;
            }
            WalletAggregate aggregate = byWallet.computeIfAbsent(
                    wallet.toLowerCase(Locale.ROOT), ignored -> new WalletAggregate(wallet));
            aggregate.totalAmount += transaction.amount();
            aggregate.count++;
        }

        List<WalletSummaryDto> wallets = byWallet.values().stream()
                .map(w -> new WalletSummaryDto(w.label, w.totalAmount, w.count))
                .sorted(Comparator.comparingLong(WalletSummaryDto::totalAmount).reversed()
                        .thenComparing(WalletSummaryDto::wallet))
                .toList();

        return new SummaryResponse(
                start,
                end,
                byClient.values().stream().mapToLong(a -> a.count).sum(),
                byClient.values().stream().mapToLong(a -> a.totalAmount).sum(),
                byClient.size(),
                wallets
        );
    }

    public void validatePeriod(LocalDate start, LocalDate end) {
        if (start == null || end == null) {
            throw new IllegalArgumentException("start and end are required (YYYY-MM-DD)");
        }
        if (start.isAfter(end)) {
            throw new IllegalArgumentException("start must be before or equal to end");
        }
    }

    private Map<String, Aggregate> aggregate(LocalDate start, LocalDate end) {
        validatePeriod(start, end);

        Map<String, Aggregate> byClient = new HashMap<>();
        for (Transaction transaction : loader.getTransactions()) {
            if (!inPeriod(transaction, start, end) || !transaction.isSuccess()) {
                continue;
            }
            String username = transaction.username();
            if (username == null || username.isBlank()) {
                continue;
            }
            String key = normalizer.resolveKey(username, aliasIndex);
            if (key.isEmpty()) {
                continue;
            }

            Aggregate aggregate = byClient.computeIfAbsent(key, k -> new Aggregate(k));
            aggregate.totalAmount += transaction.amount();
            aggregate.count++;
            if (transaction.wallet() != null && !transaction.wallet().isBlank()) {
                aggregate.wallets.add(transaction.wallet().trim());
            }
        }
        return byClient;
    }

    private boolean inPeriod(Transaction transaction, LocalDate start, LocalDate end) {
        if (transaction.createdOn() == null) {
            return false;
        }
        LocalDate date = transaction.createdOn().toLocalDate();
        return !date.isBefore(start) && !date.isAfter(end);
    }

    private static final class Aggregate {
        private final String name;
        private long totalAmount;
        private long count;
        // CASE_INSENSITIVE_ORDER avoids "MTN-MOMO" and "mtn-momo" duplicates.
        private final TreeSet<String> wallets =
                new TreeSet<>(String.CASE_INSENSITIVE_ORDER);

        private Aggregate(String name) {
            this.name = name;
        }

        private TopClientDto toDto() {
            return new TopClientDto(name, totalAmount, count, new ArrayList<>(wallets));
        }
    }

    private static final class WalletAggregate {
        private final String label;
        private long totalAmount;
        private long count;

        private WalletAggregate(String label) {
            this.label = label;
        }
    }
}
