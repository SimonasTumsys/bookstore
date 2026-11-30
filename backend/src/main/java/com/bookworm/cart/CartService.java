package com.bookworm.cart;

import com.bookworm.cart.PricingService.Pricing;
import com.bookworm.catalog.CatalogMapper;
import com.bookworm.domain.Book;
import com.bookworm.domain.CartItem;
import com.bookworm.domain.Coupon;
import com.bookworm.domain.Member;
import com.bookworm.dto.CartDtos.CartDto;
import com.bookworm.dto.CartDtos.CartItemDto;
import com.bookworm.dto.CartDtos.TotalsDto;
import com.bookworm.exception.ApiException;
import com.bookworm.repository.BookRepository;
import com.bookworm.repository.CartItemRepository;
import com.bookworm.repository.CouponRepository;
import com.bookworm.repository.MemberRepository;
import java.math.BigDecimal;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** The cart is the set of cart_item rows plus the coupon and redeemed points stored on the member. */
@Service
@Transactional
public class CartService {

    static final int MAX_QUANTITY = 10;

    private final CartItemRepository cartItems;
    private final BookRepository books;
    private final MemberRepository members;
    private final CouponRepository coupons;
    private final PricingService pricing;
    private final CatalogMapper catalogMapper;

    public CartService(CartItemRepository cartItems, BookRepository books, MemberRepository members,
            CouponRepository coupons, PricingService pricing, CatalogMapper catalogMapper) {
        this.cartItems = cartItems;
        this.books = books;
        this.members = members;
        this.coupons = coupons;
        this.pricing = pricing;
        this.catalogMapper = catalogMapper;
    }

    @Transactional(readOnly = true)
    public CartDto get(Member member) {
        return toDto(fresh(member));
    }

    public CartDto addItem(Member member, Long bookId, Integer quantity) {
        Member m = fresh(member);
        Book book = books.findById(bookId).orElseThrow(() -> ApiException.notFound("Book not found"));
        int add = quantity == null ? 1 : quantity;
        CartItem item = cartItems.findByMemberIdAndBookId(m.getId(), bookId).orElseGet(() -> {
            CartItem created = new CartItem();
            created.setMember(m);
            created.setBook(book);
            return created;
        });
        item.setQuantity(Math.min(MAX_QUANTITY, item.getQuantity() + add));
        cartItems.save(item);
        return toDto(m);
    }

    public CartDto setQuantity(Member member, Long bookId, int quantity) {
        Member m = fresh(member);
        CartItem item = cartItems.findByMemberIdAndBookId(m.getId(), bookId)
                .orElseThrow(() -> ApiException.notFound("Item is not in the cart"));
        item.setQuantity(quantity);
        return toDto(m);
    }

    public CartDto removeItem(Member member, Long bookId) {
        Member m = fresh(member);
        CartItem item = cartItems.findByMemberIdAndBookId(m.getId(), bookId)
                .orElseThrow(() -> ApiException.notFound("Item is not in the cart"));
        cartItems.delete(item);
        cartItems.flush();
        return toDto(m);
    }

    public void clear(Member member) {
        Member m = fresh(member);
        reset(m);
    }

    /** Empties items, coupon and redeemed points. Used after a successful payment too. */
    public void reset(Member m) {
        cartItems.deleteByMemberId(m.getId());
        m.setCouponCode(null);
        m.setGiftPointsRedeemed(0);
    }

    public CartDto applyCoupon(Member member, String code) {
        Member m = fresh(member);
        Coupon coupon = coupons.findByCodeIgnoreCase(code)
                .orElseThrow(() -> ApiException.notFound("Coupon not found"));
        if (!pricing.isApplicable(coupon, subtotal(m))) {
            throw ApiException.badRequest("Coupon cannot be applied to this order");
        }
        m.setCouponCode(coupon.getCode());
        return toDto(m);
    }

    public CartDto removeCoupon(Member member) {
        Member m = fresh(member);
        m.setCouponCode(null);
        return toDto(m);
    }

    /** Stores the request; the effective points are capped by balance and payable amount when totals are computed. */
    public CartDto redeemGiftPoints(Member member, int points) {
        Member m = fresh(member);
        m.setGiftPointsRedeemed(points);
        CartDto cart = toDto(m);
        m.setGiftPointsRedeemed(cart.totals().giftPointsRedeemed());
        return cart;
    }

    /** Server-side pricing of the member's current cart. Never trusts client amounts. */
    @Transactional(readOnly = true)
    public Pricing currentPricing(Member member) {
        return priceFor(fresh(member));
    }

    @Transactional(readOnly = true)
    public List<CartItem> currentItems(Member member) {
        return cartItems.findByMemberIdOrderByIdAsc(member.getId());
    }

    private Pricing priceFor(Member m) {
        Coupon coupon = m.getCouponCode() == null ? null : coupons.findByCodeIgnoreCase(m.getCouponCode()).orElse(null);
        return pricing.price(subtotal(m), coupon, m.getGiftPointsRedeemed(), m.getGiftPoints());
    }

    private BigDecimal subtotal(Member m) {
        return cartItems.findByMemberIdOrderByIdAsc(m.getId()).stream()
                .map(i -> i.getBook().getPrice().multiply(BigDecimal.valueOf(i.getQuantity())))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private CartDto toDto(Member m) {
        List<CartItem> items = cartItems.findByMemberIdOrderByIdAsc(m.getId());
        var summaries = catalogMapper.summaries(items.stream().map(CartItem::getBook).toList());
        List<CartItemDto> dtos = new java.util.ArrayList<>();
        for (int i = 0; i < items.size(); i++) {
            CartItem item = items.get(i);
            dtos.add(new CartItemDto(summaries.get(i), item.getQuantity(),
                    item.getBook().getPrice().multiply(BigDecimal.valueOf(item.getQuantity()))
                            .setScale(2, java.math.RoundingMode.HALF_UP)));
        }
        Pricing p = priceFor(m);
        boolean couponApplied = p.discount().signum() > 0;
        int count = items.stream().mapToInt(CartItem::getQuantity).sum();
        TotalsDto totals = new TotalsDto(count, p.price(), p.tax(), p.deliveryCharges(), p.discount(),
                p.giftPointsRedeemed(), p.giftPointsValue(), p.total(), couponApplied ? m.getCouponCode() : null);
        return new CartDto(dtos, totals);
    }

    private Member fresh(Member member) {
        return members.findById(member.getId()).orElseThrow(() -> ApiException.unauthorized("Authentication required"));
    }
}
