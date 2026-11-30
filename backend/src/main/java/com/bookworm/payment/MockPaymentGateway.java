package com.bookworm.payment;

import com.bookworm.domain.PaymentMethod;
import java.math.BigDecimal;
import java.security.SecureRandom;
import java.util.HexFormat;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Stand-in for a real gateway. No money moves and nothing about the instrument is stored or logged.
 * Test rule: a card number ending in 0000 is declined, anything else is approved.
 */
@Component
public class MockPaymentGateway implements PaymentGateway {

    private static final Logger log = LoggerFactory.getLogger(MockPaymentGateway.class);
    private static final String DECLINED_SUFFIX = "0000";

    private final SecureRandom random = new SecureRandom();

    @Override
    public GatewayResult charge(PaymentMethod method, BigDecimal amount, String instrument) {
        boolean card = method == PaymentMethod.CREDIT_CARD || method == PaymentMethod.DEBIT_CARD;
        String digits = card ? instrument.replace("-", "") : instrument;
        boolean approved = !(card && digits.endsWith(DECLINED_SUFFIX));
        String masked = mask(method, digits);
        String reference = "MOCK-" + HexFormat.of().withUpperCase().formatHex(randomBytes());
        log.info("event=gateway_charge method={} approved={} reference={}", method, approved, reference);
        return new GatewayResult(approved, reference, masked);
    }

    @Override
    public void refund(String reference, BigDecimal amount) {
        log.info("event=gateway_refund reference={}", reference);
    }

    private byte[] randomBytes() {
        byte[] b = new byte[6];
        random.nextBytes(b);
        return b;
    }

    private static String mask(PaymentMethod method, String instrument) {
        return switch (method) {
            case CREDIT_CARD, DEBIT_CARD -> "XXXX-XXXX-XXXX-" + instrument.substring(instrument.length() - 4);
            case UPI -> "****" + instrument.substring(instrument.indexOf('@'));
            case WALLET -> "WALLET-****";
        };
    }
}
