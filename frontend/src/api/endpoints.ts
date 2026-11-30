import { request, toQuery } from './client';
import type {
  Address,
  AddressInput,
  Author,
  BookDetail,
  BookPage,
  BookQuery,
  BookSummary,
  Cart,
  Category,
  CheckoutRequest,
  GiftPoints,
  HomeSections,
  LoginResponse,
  Member,
  Order,
  Payment,
  PaymentRequest,
  Review,
  ReviewInput,
} from './types';

const id = (value: number | string) => encodeURIComponent(String(value));

export const api = {
  // Auth
  login: (email: string, password: string) =>
    request<LoginResponse>('/auth/login', {
      method: 'POST',
      body: { email, password },
      auth: false,
      skipUnauthorizedHandler: true,
    }),
  startGuest: () =>
    request<LoginResponse>('/auth/guest', {
      method: 'POST',
      auth: false,
      skipUnauthorizedHandler: true,
    }),
  logout: () => request<void>('/auth/logout', { method: 'POST', skipUnauthorizedHandler: true }),

  // Member
  getMe: () => request<Member>('/members/me'),
  getGiftPoints: () => request<GiftPoints>('/members/me/gift-points'),
  listAddresses: () => request<Address[]>('/members/me/addresses'),
  listWishlist: () => request<BookSummary[]>('/members/me/wishlist'),
  addToWishlist: (bookId: number) =>
    request<void>(`/members/me/wishlist/${id(bookId)}`, { method: 'PUT' }),
  removeFromWishlist: (bookId: number) =>
    request<void>(`/members/me/wishlist/${id(bookId)}`, { method: 'DELETE' }),
  listWriters: () => request<Author[]>('/members/me/writers'),
  followWriter: (authorId: number) =>
    request<void>(`/members/me/writers/${id(authorId)}`, { method: 'PUT' }),
  unfollowWriter: (authorId: number) =>
    request<void>(`/members/me/writers/${id(authorId)}`, { method: 'DELETE' }),

  // Catalog
  listCategories: () => request<Category[]>('/categories'),
  getHome: () => request<HomeSections>('/books/home'),
  searchBooks: (query: BookQuery) =>
    request<BookPage>(
      `/books${toQuery({
        q: query.q,
        category: query.category,
        publisherId: query.publisherId,
        language: query.language,
        format: query.format,
        minPrice: query.minPrice,
        maxPrice: query.maxPrice,
        sort: query.sort,
        page: query.page,
        size: query.size,
      })}`,
    ),
  getBook: (bookId: number | string) => request<BookDetail>(`/books/${id(bookId)}`),
  getRelated: (bookId: number | string) => request<BookSummary[]>(`/books/${id(bookId)}/related`),
  listReviews: (bookId: number | string) => request<Review[]>(`/books/${id(bookId)}/reviews`),
  createReview: (bookId: number | string, input: ReviewInput) =>
    request<Review>(`/books/${id(bookId)}/reviews`, { method: 'POST', body: input }),
  getAuthor: (authorId: number | string) => request<Author>(`/authors/${id(authorId)}`),

  // Cart
  getCart: () => request<Cart>('/cart'),
  addCartItem: (bookId: number, quantity = 1) =>
    request<Cart>('/cart/items', { method: 'POST', body: { bookId, quantity } }),
  setCartQuantity: (bookId: number, quantity: number) =>
    request<Cart>(`/cart/items/${id(bookId)}`, { method: 'PUT', body: { quantity } }),
  removeCartItem: (bookId: number) =>
    request<Cart>(`/cart/items/${id(bookId)}`, { method: 'DELETE' }),
  applyCoupon: (code: string) => request<Cart>('/cart/coupon', { method: 'PUT', body: { code } }),
  removeCoupon: () => request<Cart>('/cart/coupon', { method: 'DELETE' }),
  redeemGiftPoints: (points: number) =>
    request<Cart>('/cart/gift-points', { method: 'PUT', body: { points } }),

  // Orders
  listOrders: () => request<Order[]>('/orders'),
  checkout: (input: CheckoutRequest) => request<Order>('/orders', { method: 'POST', body: input }),
  getOrder: (orderId: number | string) => request<Order>(`/orders/${id(orderId)}`),
  cancelOrder: (orderId: number) =>
    request<Order>(`/orders/${id(orderId)}/cancel`, { method: 'POST' }),
  returnOrder: (orderId: number, reason: string) =>
    request<Order>(`/orders/${id(orderId)}/return`, { method: 'POST', body: { reason } }),
  buyAgain: (orderId: number) =>
    request<Cart>(`/orders/${id(orderId)}/buy-again`, { method: 'POST' }),
  payOrder: (orderId: number | string, input: PaymentRequest) =>
    request<Payment>(`/orders/${id(orderId)}/payments`, { method: 'POST', body: input }),
};

export type { AddressInput };
