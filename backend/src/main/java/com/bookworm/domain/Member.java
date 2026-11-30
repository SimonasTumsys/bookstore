package com.bookworm.domain;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import java.util.LinkedHashSet;
import java.util.Set;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Guest or registered member. Cart state (coupon, redeemed gift points) lives on the member. */
@Entity
@Getter
@Setter
@NoArgsConstructor
public class Member {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String email;
    private String passwordHash;
    private String firstName;
    private String lastName;

    @Enumerated(EnumType.STRING)
    private MemberType type;

    @Enumerated(EnumType.STRING)
    private Role role;

    /** Comma separated catalog entitlements, for example PUBLIC. */
    private String entitlements;

    private int giftPoints;
    private String couponCode;
    private int giftPointsRedeemed;

    @ManyToMany
    @JoinTable(name = "wishlist_item",
            joinColumns = @JoinColumn(name = "member_id"),
            inverseJoinColumns = @JoinColumn(name = "book_id"))
    private Set<Book> wishlist = new LinkedHashSet<>();

    @ManyToMany
    @JoinTable(name = "author_follow",
            joinColumns = @JoinColumn(name = "member_id"),
            inverseJoinColumns = @JoinColumn(name = "author_id"))
    private Set<Author> followedAuthors = new LinkedHashSet<>();

    public boolean isRegistered() {
        return type == MemberType.REGISTERED;
    }
}
