package com.acme.billing.application;

import com.acme.billing.domain.CustomerSummary;

public final class InvoiceExporter {

    public String exportLine(Object item) {
        if (item instanceof CustomerSummary) {
            CustomerSummary customer = (CustomerSummary) item;
            return customer.getId() + ";" + customer.getName() + ";" + customer.getOpenInvoices();
        }
        return item.toString();
    }
}
