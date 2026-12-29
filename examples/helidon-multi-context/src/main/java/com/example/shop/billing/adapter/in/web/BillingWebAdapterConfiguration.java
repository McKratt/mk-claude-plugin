package com.example.shop.billing.adapter.in.web;

import com.example.shop.billing.application.port.in.InvoiceManagement;
import io.helidon.webserver.http.HttpRules;

public final class BillingWebAdapterConfiguration {

    private BillingWebAdapterConfiguration() {
    }

    /** Registers the web adapters of the billing context; they depend on incoming ports only. */
    public static void routing(HttpRules rules, InvoiceManagement invoiceManagement) {
        rules.register("/invoices", new InvoiceController(invoiceManagement));
    }
}
