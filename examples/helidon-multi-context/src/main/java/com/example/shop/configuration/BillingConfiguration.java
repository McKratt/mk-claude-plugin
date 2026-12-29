package com.example.shop.configuration;

import com.example.shop.billing.adapter.in.web.BillingWebAdapterConfiguration;
import com.example.shop.billing.adapter.out.persistence.BillingPersistenceAdapterConfiguration;
import com.example.shop.billing.application.service.InvoiceService;
import com.example.shop.billing.application.port.in.InvoiceManagement;
import com.example.shop.common.persistence.DbTransactions;
import io.helidon.webserver.http.HttpRules;
import java.time.Clock;

/** Wiring of the billing bounded context. Its incoming port InvoiceManagement is handed to the order context. */
public final class BillingConfiguration {

    private final InvoiceManagement invoiceManagement;

    public BillingConfiguration(DbTransactions dbTransactions, Clock clock) {
        var persistence = new BillingPersistenceAdapterConfiguration(dbTransactions);
        invoiceManagement = new InvoiceService(persistence.invoiceStore(), persistence.transactionRunner(), clock);
    }

    public InvoiceManagement invoiceManagement() {
        return invoiceManagement;
    }

    public void routing(HttpRules rules) {
        BillingWebAdapterConfiguration.routing(rules, invoiceManagement);
    }
}
