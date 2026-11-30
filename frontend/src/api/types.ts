// Hand-written mirror of the OpenAPI schemas in api/openapi.yaml.

export interface ApiFieldError {
  field: string;
  message: string;
}

export interface ApiErrorBody {
  code: string;
  message: string;
  fieldErrors?: ApiFieldError[];
}

export interface LoginRequest {
  email: string;
  password: string;
}

export interface Member {
  id: number;
  type: 'GUEST' | 'REGISTERED';
  role: 'GUEST' | 'CUSTOMER' | 'STORE_ADMIN';
  entitlements: string[];
  firstName?: string;
  lastName?: string;
  email?: string;
  cartItemCount?: number;
  giftPoints?: number;
}

export interface LoginResponse {
  token: string;
  expiresAt: string;
  member: Member;
}

export interface GiftPoints {
  balance: number;
  rupeesPerPoint?: number;
}

export interface Category {
  id: number;
  name: string;
  slug: string;
}

export interface Publisher {
  id: number;
  name: string;
}

export type BookFormat = 'PAPERBACK' | 'HARDCOVER' | 'EBOOK';

export interface Tag {
  id: number;
  name: string;
}

export interface AuthorSummary {
  id: number;
  name: string;
}

export interface Author {
  id: number;
  name: string;
  bio?: string;
  photoUrl?: string;
  following?: boolean;
  books?: BookSummary[];
}

export interface BookSummary {
  id: number;
  title: string;
  author: AuthorSummary;
  shortDescription?: string;
  format: BookFormat;
  tags?: Tag[];
  price: number;
  currency: string;
  deliveryBy: string;
  coverUrl?: string;
  rating?: number;
}

export interface BookDetail extends Omit<BookSummary, 'author'> {
  backCoverUrl?: string;
  description?: string;
  publisher?: Publisher;
  language?: string;
  copiesSold?: number;
  reviewCount?: number;
  categories?: Category[];
  author: Author;
  inWishlist?: boolean;
}

export interface BookPage {
  content: BookSummary[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
}

export interface HomeSections {
  recommendedForYou: BookSummary[];
  bestsellersThisMonth: BookSummary[];
  newLaunches: BookSummary[];
}

export interface Review {
  id: number;
  reviewerName: string;
  text: string;
  stars: number;
  createdAt?: string;
}

export interface ReviewInput {
  text: string;
  stars: number;
}

export interface AddressInput {
  firstName: string;
  lastName: string;
  addressLine1: string;
  addressLine2?: string;
  email: string;
  city: string;
  pin: string;
  phoneCountryCode: string;
  phoneNumber: string;
  state: string;
  country: string;
}

export interface Address extends AddressInput {
  id: number;
  isDefault?: boolean;
}

export interface CartItem {
  book: BookSummary;
  quantity: number;
  lineTotal: number;
}

export interface Totals {
  itemCount: number;
  price: number;
  tax: number;
  deliveryCharges: number;
  discount: number;
  giftPointsRedeemed?: number;
  giftPointsValue: number;
  total: number;
  couponCode?: string;
}

export interface Cart {
  items: CartItem[];
  totals: Totals;
}

export interface CheckoutRequest {
  savedAddressId?: number;
  address?: AddressInput;
  saveAddress?: boolean;
}

export type OrderStatus =
  | 'PENDING_PAYMENT'
  | 'CONFIRMED'
  | 'SHIPPED'
  | 'DELIVERED'
  | 'CANCELLED'
  | 'RETURN_REQUESTED'
  | 'RETURNED';

export interface OrderItem {
  book: BookSummary;
  quantity: number;
  unitPrice: number;
}

export interface Order {
  id: number;
  status: OrderStatus;
  items: OrderItem[];
  totals: Totals;
  deliveryAddress?: AddressInput;
  createdAt: string;
  cancelDeadline?: string;
  cancellable?: boolean;
  deliveryBy?: string;
}

export type PaymentMethod = 'CREDIT_CARD' | 'DEBIT_CARD' | 'UPI' | 'WALLET';

export interface PaymentRequest {
  method: PaymentMethod;
  cardNumber?: string;
  nameOnCard?: string;
  cvv?: string;
  expiry?: string;
  upiId?: string;
  walletId?: string;
}

export interface Payment {
  id: number;
  orderId: number;
  method: PaymentMethod;
  amount: number;
  status: 'SUCCESS' | 'FAILED' | 'REFUNDED';
  gatewayReference?: string;
  maskedInstrument?: string;
  createdAt?: string;
}

export type SortOption = 'relevance' | 'price_asc' | 'price_desc' | 'newest' | 'rating';

export interface BookQuery {
  q?: string;
  category?: string;
  publisherId?: number;
  language?: string;
  format?: BookFormat;
  minPrice?: number;
  maxPrice?: number;
  sort?: SortOption;
  page?: number;
  size?: number;
}
