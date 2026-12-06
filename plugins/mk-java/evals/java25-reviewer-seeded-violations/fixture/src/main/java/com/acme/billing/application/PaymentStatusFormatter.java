package com.acme.billing.application;

import com.acme.billing.domain.PaymentResult;

public final class PaymentStatusFormatter {

    public String format(PaymentResult result) {
        return switch (result) {
            case PaymentResult.Succeeded(var transactionId, var amount) ->
                    "Paid " + amount + " cents (" + transactionId + ")";
            case PaymentResult.Declined(var code, var message) -> "Declined " + code + ": " + message;
            default -> "Payment failed";
        };
    }
}
