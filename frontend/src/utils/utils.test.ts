import { describe, expect, it } from 'vitest';
import { formatBookFormat, formatDeliveryDate, formatMoney, formatMoney2, formatOrderStatus, formatTimeLeft } from './format';
import {
  formatCardNumber,
  formatExpiry,
  validateAddress,
  validateCoupon,
  validatePayment,
} from './validation';
import { EMPTY_ADDRESS } from './address';

describe('format', () => {
  it('formats rupees', () => {
    expect(formatMoney(399)).toBe('₹399');
    expect(formatMoney2(508)).toBe('₹508.00');
  });

  it('formats a date-only delivery date without shifting the day', () => {
    expect(formatDeliveryDate('2026-07-21')).toMatch(/21/);
    expect(formatDeliveryDate('not a date')).toBe('');
  });

  it('labels formats and statuses', () => {
    expect(formatBookFormat('EBOOK')).toBe('eBook');
    expect(formatOrderStatus('PENDING_PAYMENT')).toBe('Pending payment');
  });

  it('shows the time left until a deadline', () => {
    const now = new Date('2026-01-01T00:00:00Z');
    expect(formatTimeLeft('2026-01-02T04:00:00Z', now)).toBe('1d 4h left');
    expect(formatTimeLeft('2025-12-31T00:00:00Z', now)).toBe('');
  });
});

describe('card input helpers', () => {
  it('groups card digits and drops letters', () => {
    expect(formatCardNumber('4242 4242 abcd 4242 42429')).toBe('4242-4242-4242-4242');
  });

  it('inserts the expiry slash', () => {
    expect(formatExpiry('122030')).toBe('12/2030');
    expect(formatExpiry('1')).toBe('1');
  });
});

describe('validatePayment', () => {
  const goodCard = { cardNumber: '4242-4242-4242-4242', nameOnCard: 'Asha Rao', cvv: '123', expiry: '12/2099' };

  it('accepts a valid card', () => {
    expect(validatePayment('CREDIT_CARD', { method: 'CREDIT_CARD', ...goodCard })).toEqual({});
  });

  it('rejects bad card fields', () => {
    const errors = validatePayment('DEBIT_CARD', {
      method: 'DEBIT_CARD',
      cardNumber: '1234',
      nameOnCard: '',
      cvv: '1',
      expiry: '13/2030',
    });
    expect(Object.keys(errors).sort()).toEqual(['cardNumber', 'cvv', 'expiry', 'nameOnCard']);
  });

  it('rejects an expired card', () => {
    const errors = validatePayment('CREDIT_CARD', { method: 'CREDIT_CARD', ...goodCard, expiry: '01/2020' });
    expect(errors.expiry).toBe('Card has expired');
  });

  it('validates UPI and wallet ids', () => {
    expect(validatePayment('UPI', { method: 'UPI', upiId: 'asha@okbank' })).toEqual({});
    expect(validatePayment('UPI', { method: 'UPI', upiId: 'nope' }).upiId).toBeDefined();
    expect(validatePayment('WALLET', { method: 'WALLET', walletId: '' }).walletId).toBeDefined();
  });
});

describe('validateAddress', () => {
  const good = {
    ...EMPTY_ADDRESS,
    firstName: 'Asha',
    lastName: 'Rao',
    addressLine1: '12 MG Road',
    email: 'asha@example.com',
    city: 'Bengaluru',
    pin: '560001',
    phoneNumber: '9876543210',
    state: 'Karnataka',
  };

  it('accepts a complete address', () => {
    expect(validateAddress(good)).toEqual({});
  });

  it('flags empty and malformed fields', () => {
    const errors = validateAddress({ ...EMPTY_ADDRESS, email: 'bad', pin: '12' });
    expect(errors.firstName).toBeDefined();
    expect(errors.email).toBeDefined();
    expect(errors.pin).toBeDefined();
    expect(errors.phoneNumber).toBeDefined();
  });
});

describe('validateCoupon', () => {
  it('allows letters, digits, dash and underscore', () => {
    expect(validateCoupon('WELCOME100')).toBeNull();
    expect(validateCoupon("x'; DROP")).not.toBeNull();
    expect(validateCoupon('ab')).not.toBeNull();
  });
});
