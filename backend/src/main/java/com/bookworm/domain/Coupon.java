package com.bookworm.domain;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import java.math.BigDecimal;
import java.time.LocalDate;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Getter
@Setter
@NoArgsConstructor
public class Coupon {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String code;

    @Enumerated(EnumType.STRING)
    private CouponType type;

    private BigDecimal discountValue;
    private BigDecimal minOrder;
    private boolean active = true;
    private LocalDate expiresOn;

    public Coupon(String code, CouponType type, BigDecimal discountValue, BigDecimal minOrder) {
        this.code = code;
        this.type = type;
        this.discountValue = discountValue;
        this.minOrder = minOrder;
    }
}
