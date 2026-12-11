package com.example.transactions;

import com.example.transactions.dto.SummaryResponse;
import com.example.transactions.dto.TopClientsResponse;
import com.example.transactions.model.Transaction;
import com.example.transactions.service.ClientNameNormalizer;
import com.example.transactions.service.TopClientsService;
import com.example.transactions.service.TransactionCsvLoader;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class TopClientsServiceTest {

    private static final LocalDate DAY = LocalDate.of(2026, 1, 1);

    private TransactionCsvLoader loader;
    private TopClientsService service;

    @BeforeEach
    void setUp() {
        loader = mock(TransactionCsvLoader.class);
        List<Transaction> rows = List.of(
                transaction("311", 1000, "mtn-momo", "Success", DAY),
                transaction("311 - PAPI CABLE", 2000, "orange-money", "Success", DAY),
                transaction("PAPI CABLE", 500, "mtn-momo", "Success", DAY),
                transaction("450 - MBAPPE CABLE", 4000, "orange-money", "Success", DAY),
                transaction("MBAPPE CABLE", 1000, "orange-money", "Success", DAY),
                transaction("FAILED CLIENT", 9999, "mtn-momo", "Failed", DAY),
                transaction("OLD CLIENT", 7777, "mtn-momo", "Success", DAY.minusDays(10))
        );
        when(loader.getTransactions()).thenReturn(rows);
        service = new TopClientsService(loader, new ClientNameNormalizer());
    }

    @Test
    void mergesBareIdPlainNameAndPrefixedName() {
        TopClientsResponse response = service.topClients(DAY, DAY, 10);

        assertThat(response.clients()).hasSize(2);
        var papi = response.clients().stream()
                .filter(c -> c.name().equals("PAPI CABLE")).findFirst().orElseThrow();
        assertThat(papi.totalAmount()).isEqualTo(3500);
        assertThat(papi.transactionCount()).isEqualTo(3);
        assertThat(papi.wallets()).containsExactly("mtn-momo", "orange-money");
    }

    @Test
    void sortsByAmountDescendingAndAppliesLimit() {
        TopClientsResponse response = service.topClients(DAY, DAY, 1);

        assertThat(response.clients()).hasSize(1);
        assertThat(response.clients().get(0).name()).isEqualTo("MBAPPE CABLE");
        assertThat(response.clients().get(0).totalAmount()).isEqualTo(5000);
    }

    @Test
    void onlyCountsSuccessInsideInclusivePeriod() {
        TopClientsResponse response = service.topClients(DAY, DAY, 10);

        assertThat(response.totalAmount()).isEqualTo(8500);
        assertThat(response.totalTransactions()).isEqualTo(5);
        assertThat(response.uniqueClients()).isEqualTo(2);
        assertThat(response.clients()).extracting("name")
                .doesNotContain("FAILED CLIENT", "OLD CLIENT");
    }

    @Test
    void summaryReturnsGlobalStatsAndWalletBreakdown() {
        SummaryResponse summary = service.summary(DAY, DAY);

        assertThat(summary.totalTransactions()).isEqualTo(5);
        assertThat(summary.totalAmount()).isEqualTo(8500);
        assertThat(summary.uniqueClients()).isEqualTo(2);
        assertThat(summary.wallets()).extracting("wallet")
                .containsExactly("orange-money", "mtn-momo");
        assertThat(summary.wallets().get(0).totalAmount()).isEqualTo(7000);
    }

    @Test
    void rejectsInvalidRangeAndLimit() {
        assertThatThrownBy(() -> service.topClients(DAY, DAY.minusDays(1), 10))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("start");
        assertThatThrownBy(() -> service.topClients(DAY, DAY, 0))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("limit");
        assertThatThrownBy(() -> service.topClients(DAY, DAY, 101))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void emptyPeriodReturnsEmptyResult() {
        TopClientsResponse response = service.topClients(
                LocalDate.of(2020, 1, 1), LocalDate.of(2020, 1, 2), 10);

        assertThat(response.clients()).isEmpty();
        assertThat(response.totalAmount()).isZero();
        assertThat(response.uniqueClients()).isZero();
    }

    private Transaction transaction(String username, long amount, String wallet,
                                    String status, LocalDate date) {
        LocalDateTime timestamp = date.atTime(12, 0);
        return new Transaction(
                "1", "svc", "CashOut", wallet, username, "600000000", amount,
                0, 0, "", "", "", "proc", "task", "", "", false,
                status, timestamp, timestamp, timestamp, ""
        );
    }
}
