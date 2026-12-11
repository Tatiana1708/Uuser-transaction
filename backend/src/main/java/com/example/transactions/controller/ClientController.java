package com.example.transactions.controller;

import com.example.transactions.dto.HealthResponse;
import com.example.transactions.dto.SummaryResponse;
import com.example.transactions.dto.TopClientsResponse;
import com.example.transactions.service.TopClientsService;
import com.example.transactions.service.TransactionCsvLoader;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

@RestController
@RequestMapping("/api")
public class ClientController {

    private final TopClientsService topClientsService;
    private final TransactionCsvLoader loader;

    public ClientController(TopClientsService topClientsService, TransactionCsvLoader loader) {
        this.topClientsService = topClientsService;
        this.loader = loader;
    }

    @GetMapping("/health")
    public HealthResponse health() {
        return new HealthResponse(
                "UP",
                loader.getTransactions().size(),
                loader.getSkippedRows(),
                loader.getSource(),
                loader.getLoadedAt()
        );
    }

    /**
     * GET /api/clients/top?start=YYYY-MM-DD&end=YYYY-MM-DD&limit=10
     * Dates are inclusive. Only status=Success is counted.
     */
    @GetMapping("/clients/top")
    public TopClientsResponse top(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate start,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate end,
            @RequestParam(defaultValue = "10") int limit) {
        return topClientsService.topClients(start, end, limit);
    }

    @GetMapping("/clients/summary")
    public SummaryResponse summary(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate start,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate end) {
        topClientsService.validatePeriod(start, end);
        return topClientsService.summary(start, end);
    }
}
