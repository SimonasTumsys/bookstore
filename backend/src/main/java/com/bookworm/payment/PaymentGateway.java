package com.bookworm.payment;

import com.bookworm.domain.PaymentMethod;
import java.math.BigDecimal;

/** Boundary to the payment provider. The demo implementation is {@link MockPaymentGateway}. */
public interface PaymentGateway {

    /** Outcome of a charge. {@code maskedInstrument} is the only instrument detail that may be persisted. */
    record GatewayResult(boolean approved, String reference, String maskedInstrument) {
    }

    /**
     * @param instrument card digits, UPI id or wallet id. Held in memory for this call only.
     */
    GatewayResult charge(PaymentMethod method, BigDecimal amount, String instrument);

    void refund(String reference, BigDecimal amount);
}
