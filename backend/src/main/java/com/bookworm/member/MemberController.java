package com.bookworm.member;

import com.bookworm.domain.Member;
import com.bookworm.dto.AddressDtos.AddressDto;
import com.bookworm.dto.AddressDtos.AddressInput;
import com.bookworm.dto.AuthDtos.GiftPointsDto;
import com.bookworm.dto.AuthDtos.MemberDto;
import com.bookworm.dto.CatalogDtos.AuthorDto;
import com.bookworm.dto.CatalogDtos.BookSummaryDto;
import com.bookworm.security.CurrentMember;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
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
@RequestMapping("/members/me")
@Tag(name = "Member")
public class MemberController {

    private final MemberService service;

    public MemberController(MemberService service) {
        this.service = service;
    }

    /** Guests may read their own profile (the UI uses it for the cart badge); everything else is registered only. */
    @GetMapping
    public MemberDto me(@CurrentMember(allowGuest = true) Member member) {
        return service.profile(member);
    }

    @GetMapping("/gift-points")
    public GiftPointsDto giftPoints(@CurrentMember Member member) {
        return service.giftPoints(member);
    }

    @GetMapping("/addresses")
    public List<AddressDto> addresses(@CurrentMember Member member) {
        return service.addresses(member);
    }

    @PostMapping("/addresses")
    @ResponseStatus(HttpStatus.CREATED)
    public AddressDto createAddress(@CurrentMember Member member, @Valid @RequestBody AddressInput input) {
        return service.createAddress(member, input);
    }

    @PutMapping("/addresses/{addressId}")
    public AddressDto updateAddress(@CurrentMember Member member, @PathVariable Long addressId,
            @Valid @RequestBody AddressInput input) {
        return service.updateAddress(member, addressId, input);
    }

    @DeleteMapping("/addresses/{addressId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteAddress(@CurrentMember Member member, @PathVariable Long addressId) {
        service.deleteAddress(member, addressId);
    }

    @GetMapping("/wishlist")
    public List<BookSummaryDto> wishlist(@CurrentMember Member member) {
        return service.wishlist(member);
    }

    @PutMapping("/wishlist/{bookId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void addToWishlist(@CurrentMember Member member, @PathVariable Long bookId) {
        service.addToWishlist(member, bookId);
    }

    @DeleteMapping("/wishlist/{bookId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void removeFromWishlist(@CurrentMember Member member, @PathVariable Long bookId) {
        service.removeFromWishlist(member, bookId);
    }

    @GetMapping("/writers")
    public List<AuthorDto> writers(@CurrentMember Member member) {
        return service.followedWriters(member);
    }

    @PutMapping("/writers/{authorId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void follow(@CurrentMember Member member, @PathVariable Long authorId) {
        service.followWriter(member, authorId);
    }

    @DeleteMapping("/writers/{authorId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void unfollow(@CurrentMember Member member, @PathVariable Long authorId) {
        service.unfollowWriter(member, authorId);
    }
}
