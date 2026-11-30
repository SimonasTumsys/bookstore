package com.bookworm.member;

import com.bookworm.domain.Address;
import com.bookworm.domain.CartItem;
import com.bookworm.domain.Member;
import com.bookworm.dto.AddressDtos.AddressDto;
import com.bookworm.dto.AuthDtos.MemberDto;
import com.bookworm.repository.CartItemRepository;
import java.util.Arrays;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class MemberMapper {

    private final CartItemRepository cartItems;

    public MemberMapper(CartItemRepository cartItems) {
        this.cartItems = cartItems;
    }

    public MemberDto toDto(Member m) {
        int count = cartItems.findByMemberIdOrderByIdAsc(m.getId()).stream().mapToInt(CartItem::getQuantity).sum();
        List<String> entitlements = Arrays.stream(m.getEntitlements().split(",")).map(String::trim).toList();
        boolean registered = m.isRegistered();
        return new MemberDto(m.getId(), m.getType().name(), m.getRole().name(), entitlements,
                m.getFirstName(), m.getLastName(), registered ? m.getEmail() : null, count, m.getGiftPoints());
    }

    public AddressDto toDto(Address a) {
        return new AddressDto(a.getId(), a.getFirstName(), a.getLastName(), a.getAddressLine1(), a.getAddressLine2(),
                a.getEmail(), a.getCity(), a.getPin(), a.getPhoneCountryCode(), a.getPhoneNumber(), a.getState(),
                a.getCountry(), a.isDefaultAddress());
    }
}
