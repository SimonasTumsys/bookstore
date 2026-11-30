package com.bookworm.shipping;

import com.bookworm.domain.BookFormat;
import java.time.Clock;
import java.time.LocalDate;
import org.springframework.stereotype.Service;

/** Approximate delivery time. Always relative to today, so "Delivery by" dates stay in the future. */
@Service
public class DeliveryService {

    static final int PHYSICAL_DAYS = 5;
    static final int EBOOK_DAYS = 1;

    private final Clock clock;

    public DeliveryService(Clock clock) {
        this.clock = clock;
    }

    public LocalDate deliveryDate(BookFormat format) {
        return LocalDate.now(clock).plusDays(format == BookFormat.EBOOK ? EBOOK_DAYS : PHYSICAL_DAYS);
    }
}
