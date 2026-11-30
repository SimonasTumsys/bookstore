package com.bookworm.cart;

import com.bookworm.domain.Member;
import com.bookworm.dto.CartDtos.CartDto;
import com.bookworm.dto.CartDtos.CartItemInput;
import com.bookworm.dto.CartDtos.CartQuantityInput;
import com.bookworm.dto.CartDtos.CouponInput;
import com.bookworm.dto.CartDtos.GiftPointsInput;
import com.bookworm.security.CurrentMember;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/cart")
@Tag(name = "Cart")
public class CartController {

    private final CartService cart;

    public CartController(CartService cart) {
        this.cart = cart;
    }

    @GetMapping
    public CartDto get(@CurrentMember Member member) {
        return cart.get(member);
    }

    @DeleteMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void clear(@CurrentMember Member member) {
        cart.clear(member);
    }

    @PostMapping("/items")
    public CartDto add(@CurrentMember Member member, @Valid @RequestBody CartItemInput input) {
        return cart.addItem(member, input.bookId(), input.quantity());
    }

    @PutMapping("/items/{bookId}")
    public CartDto setQuantity(@CurrentMember Member member, @PathVariable Long bookId,
            @Valid @RequestBody CartQuantityInput input) {
        return cart.setQuantity(member, bookId, input.quantity());
    }

    @DeleteMapping("/items/{bookId}")
    public CartDto remove(@CurrentMember Member member, @PathVariable Long bookId) {
        return cart.removeItem(member, bookId);
    }

    @PutMapping("/coupon")
    public CartDto applyCoupon(@CurrentMember Member member, @Valid @RequestBody CouponInput input) {
        return cart.applyCoupon(member, input.code());
    }

    @DeleteMapping("/coupon")
    public CartDto removeCoupon(@CurrentMember Member member) {
        return cart.removeCoupon(member);
    }

    @PutMapping("/gift-points")
    public CartDto redeemGiftPoints(@CurrentMember Member member, @Valid @RequestBody GiftPointsInput input) {
        return cart.redeemGiftPoints(member, input.points());
    }
}
