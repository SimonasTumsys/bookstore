package com.bookworm.member;

import com.bookworm.catalog.CatalogMapper;
import com.bookworm.domain.Address;
import com.bookworm.domain.Author;
import com.bookworm.domain.Book;
import com.bookworm.domain.Member;
import com.bookworm.dto.AddressDtos.AddressDto;
import com.bookworm.dto.AddressDtos.AddressInput;
import com.bookworm.dto.AuthDtos.GiftPointsDto;
import com.bookworm.dto.AuthDtos.MemberDto;
import com.bookworm.dto.CatalogDtos.AuthorDto;
import com.bookworm.dto.CatalogDtos.BookSummaryDto;
import com.bookworm.exception.ApiException;
import com.bookworm.repository.AddressRepository;
import com.bookworm.repository.AuthorRepository;
import com.bookworm.repository.BookRepository;
import com.bookworm.repository.MemberRepository;
import java.util.Comparator;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Profile, addresses, wishlist and followed writers. Everything is scoped to the signed-in member. */
@Service
@Transactional
public class MemberService {

    public static final int RUPEES_PER_POINT = 1;

    private final MemberRepository members;
    private final AddressRepository addresses;
    private final BookRepository books;
    private final AuthorRepository authors;
    private final MemberMapper mapper;
    private final CatalogMapper catalogMapper;

    public MemberService(MemberRepository members, AddressRepository addresses, BookRepository books,
            AuthorRepository authors, MemberMapper mapper, CatalogMapper catalogMapper) {
        this.members = members;
        this.addresses = addresses;
        this.books = books;
        this.authors = authors;
        this.mapper = mapper;
        this.catalogMapper = catalogMapper;
    }

    @Transactional(readOnly = true)
    public MemberDto profile(Member member) {
        return mapper.toDto(fresh(member));
    }

    @Transactional(readOnly = true)
    public GiftPointsDto giftPoints(Member member) {
        return new GiftPointsDto(fresh(member).getGiftPoints(), RUPEES_PER_POINT);
    }

    @Transactional(readOnly = true)
    public List<AddressDto> addresses(Member member) {
        return addresses.findByMemberIdOrderByIdAsc(member.getId()).stream().map(mapper::toDto).toList();
    }

    public AddressDto createAddress(Member member, AddressInput input) {
        Address a = new Address();
        a.setMember(fresh(member));
        apply(a, input);
        a.setDefaultAddress(addresses.findByMemberIdOrderByIdAsc(member.getId()).isEmpty());
        return mapper.toDto(addresses.save(a));
    }

    public AddressDto updateAddress(Member member, Long addressId, AddressInput input) {
        Address a = ownedAddress(member, addressId);
        apply(a, input);
        return mapper.toDto(a);
    }

    public void deleteAddress(Member member, Long addressId) {
        addresses.delete(ownedAddress(member, addressId));
    }

    @Transactional(readOnly = true)
    public List<BookSummaryDto> wishlist(Member member) {
        List<Book> list = fresh(member).getWishlist().stream().sorted(Comparator.comparing(Book::getId)).toList();
        return catalogMapper.summaries(list);
    }

    public void addToWishlist(Member member, Long bookId) {
        Book book = books.findById(bookId).orElseThrow(() -> ApiException.notFound("Book not found"));
        fresh(member).getWishlist().add(book);
    }

    public void removeFromWishlist(Member member, Long bookId) {
        Member m = fresh(member);
        if (!m.getWishlist().removeIf(b -> b.getId().equals(bookId))) {
            throw ApiException.notFound("Book is not on the wishlist");
        }
    }

    @Transactional(readOnly = true)
    public List<AuthorDto> followedWriters(Member member) {
        return fresh(member).getFollowedAuthors().stream().sorted(Comparator.comparing(Author::getId))
                .map(a -> new AuthorDto(a.getId(), a.getName(), a.getBio(), a.getPhotoUrl(), true,
                        catalogMapper.summaries(books.findByAuthorId(a.getId()))))
                .toList();
    }

    public void followWriter(Member member, Long authorId) {
        Author author = authors.findById(authorId).orElseThrow(() -> ApiException.notFound("Author not found"));
        fresh(member).getFollowedAuthors().add(author);
    }

    public void unfollowWriter(Member member, Long authorId) {
        Member m = fresh(member);
        if (!m.getFollowedAuthors().removeIf(a -> a.getId().equals(authorId))) {
            throw ApiException.notFound("Author is not followed");
        }
    }

    private Member fresh(Member member) {
        return members.findById(member.getId()).orElseThrow(() -> ApiException.unauthorized("Authentication required"));
    }

    private Address ownedAddress(Member member, Long addressId) {
        return addresses.findByIdAndMemberId(addressId, member.getId())
                .orElseThrow(() -> ApiException.notFound("Address not found"));
    }

    private static void apply(Address a, AddressInput in) {
        a.setFirstName(in.firstName().trim());
        a.setLastName(in.lastName().trim());
        a.setAddressLine1(in.addressLine1().trim());
        a.setAddressLine2(in.addressLine2() == null || in.addressLine2().isBlank() ? null : in.addressLine2().trim());
        a.setEmail(in.email().trim());
        a.setCity(in.city().trim());
        a.setPin(in.pin());
        a.setPhoneCountryCode(in.phoneCountryCode());
        a.setPhoneNumber(in.phoneNumber());
        a.setState(in.state().trim());
        a.setCountry(in.country().trim());
    }
}
