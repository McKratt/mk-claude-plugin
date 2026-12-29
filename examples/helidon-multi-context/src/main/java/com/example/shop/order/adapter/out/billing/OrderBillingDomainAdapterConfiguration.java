package com.example.shop.order.adapter.out.billing;

import com.example.shop.billing.application.port.in.InvoiceManagement;
import com.example.shop.order.application.port.out.InvoiceIssuer;

public final class OrderBillingDomainAdapterConfiguration {

    private OrderBillingDomainAdapterConfiguration() {
    }

    /** @param invoiceManagement billing's incoming port, created by billing's configuration */
    public static InvoiceIssuer invoiceIssuer(InvoiceManagement invoiceManagement) {
        return new BillingDomainAdapter(invoiceManagement);
    }
}
