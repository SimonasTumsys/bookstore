import type { AddressInput, PaymentMethod, PaymentRequest } from '../api/types';

export type FieldErrors = Record<string, string>;

// Patterns mirror api/openapi.yaml. The server validates again.
const EMAIL = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;
const PIN = /^[0-9]{6}$/;
const COUNTRY_CODE = /^\+[0-9]{1,3}$/;
const PHONE = /^[0-9]{6,14}$/;
const CARD = /^[0-9]{4}-?[0-9]{4}-?[0-9]{4}-?[0-9]{4}$/;
const CVV = /^[0-9]{3,4}$/;
const EXPIRY = /^(0[1-9]|1[0-2])\/[0-9]{4}$/;
const UPI = /^[A-Za-z0-9._-]{2,50}@[A-Za-z0-9]{2,30}$/;
const COUPON = /^[A-Za-z0-9_-]{3,30}$/;

export function validateAddress(a: AddressInput): FieldErrors {
  const errors: FieldErrors = {};
  const required = (key: keyof AddressInput, label: string, max: number) => {
    const value = (a[key] ?? '').trim();
    if (!value) errors[key] = `${label} is required`;
    else if (value.length > max) errors[key] = `${label} must be at most ${max} characters`;
  };
  required('firstName', 'First name', 60);
  required('lastName', 'Last name', 60);
  required('addressLine1', 'Address', 200);
  required('city', 'City', 80);
  required('state', 'State', 80);
  required('country', 'Country', 60);
  if ((a.addressLine2 ?? '').length > 200) errors.addressLine2 = 'Address line 2 must be at most 200 characters';
  if (!a.email.trim()) errors.email = 'E-mail is required';
  else if (!EMAIL.test(a.email.trim()) || a.email.length > 120) errors.email = 'Enter a valid e-mail';
  if (!PIN.test(a.pin)) errors.pin = 'Pin must be 6 digits';
  if (!COUNTRY_CODE.test(a.phoneCountryCode)) errors.phoneCountryCode = 'Invalid country code';
  if (!PHONE.test(a.phoneNumber)) errors.phoneNumber = 'Phone number must be 6 to 14 digits';
  return errors;
}

export function validatePayment(method: PaymentMethod, v: PaymentRequest): FieldErrors {
  const errors: FieldErrors = {};
  if (method === 'CREDIT_CARD' || method === 'DEBIT_CARD') {
    if (!CARD.test(v.cardNumber ?? '')) errors.cardNumber = 'Enter a 16 digit card number';
    const name = (v.nameOnCard ?? '').trim();
    if (!name) errors.nameOnCard = 'Name on card is required';
    else if (name.length > 80) errors.nameOnCard = 'Name must be at most 80 characters';
    if (!CVV.test(v.cvv ?? '')) errors.cvv = 'CVV must be 3 or 4 digits';
    if (!EXPIRY.test(v.expiry ?? '')) errors.expiry = 'Use MM/YYYY';
    else if (isExpired(v.expiry ?? '')) errors.expiry = 'Card has expired';
  } else if (method === 'UPI') {
    if (!UPI.test(v.upiId ?? '')) errors.upiId = 'Enter a valid UPI ID, for example name@bank';
  } else {
    const wallet = (v.walletId ?? '').trim();
    if (!wallet) errors.walletId = 'Wallet ID is required';
    else if (wallet.length > 50) errors.walletId = 'Wallet ID must be at most 50 characters';
  }
  return errors;
}

function isExpired(expiry: string, now: Date = new Date()): boolean {
  const [mm, yyyy] = expiry.split('/').map(Number);
  // Valid through the last day of the expiry month.
  return new Date(yyyy, mm, 1).getTime() <= now.getTime();
}

export function validateCoupon(code: string): string | null {
  return COUPON.test(code) ? null : 'Coupon must be 3 to 30 letters, digits, _ or -';
}

/** Insert dashes: 4242424242424242 -> 4242-4242-4242-4242. Digits only, max 16. */
export function formatCardNumber(raw: string): string {
  const digits = raw.replace(/\D/g, '').slice(0, 16);
  return digits.replace(/(.{4})(?=.)/g, '$1-');
}

/** Insert the slash: 122030 -> 12/2030. Digits only, max 6. */
export function formatExpiry(raw: string): string {
  const digits = raw.replace(/\D/g, '').slice(0, 6);
  return digits.length > 2 ? `${digits.slice(0, 2)}/${digits.slice(2)}` : digits;
}
