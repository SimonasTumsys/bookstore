package com.bookworm.shipping;

import com.bookworm.dto.OrderDtos.ShippingEstimateDto;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.PositiveOrZero;
import java.math.BigDecimal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Validated
@Tag(name = "Shipping")
public class ShippingController {

    private final ShippingService shipping;

    public ShippingController(ShippingService shipping) {
        this.shipping = shipping;
    }

    @GetMapping("/shipping/estimate")
    public ShippingEstimateDto estimate(
            @RequestParam @NotNull @Pattern(regexp = "^[0-9]{6}$") String pin,
            @RequestParam @NotNull @PositiveOrZero BigDecimal subtotal) {
        return shipping.estimate(subtotal);
    }
}
