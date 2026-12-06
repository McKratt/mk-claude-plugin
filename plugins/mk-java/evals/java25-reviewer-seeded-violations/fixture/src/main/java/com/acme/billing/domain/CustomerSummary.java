package com.acme.billing.domain;

/** What the invoice screens show about a customer. */
public class CustomerSummary {

    private String id;
    private String name;
    private int openInvoices;

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public int getOpenInvoices() {
        return openInvoices;
    }

    public void setOpenInvoices(int openInvoices) {
        this.openInvoices = openInvoices;
    }
}
