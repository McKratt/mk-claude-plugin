package com.acme.billing.application;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

/** Fetches the invoices of many customers from the remote billing system, one HTTP call each. */
public final class InvoiceBatchRunner {

    private final ExecutorService pool = Executors.newFixedThreadPool(8);

    public List<String> fetchAll(List<String> customerIds) throws InterruptedException, ExecutionException {
        var futures = new ArrayList<Future<String>>();
        for (var id : customerIds) {
            futures.add(pool.submit(() -> fetchRemoteInvoices(id)));
        }
        var invoices = new ArrayList<String>();
        for (var future : futures) {
            invoices.add(future.get());
        }
        return List.copyOf(invoices);
    }

    private String fetchRemoteInvoices(String customerId) {
        return "invoices of " + customerId;
    }
}
