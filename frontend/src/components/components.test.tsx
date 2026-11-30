import { describe, expect, it, vi } from 'vitest';
import { render, screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { MemoryRouter } from 'react-router-dom';
import { BookCard } from './BookCard';
import { CartTotals } from './CartTotals';
import { PaymentForm } from './PaymentForm';
import { ReviewForm } from './ReviewForm';
import type { BookSummary, Totals } from '../api/types';

const book: BookSummary = {
  id: 7,
  title: 'Joy of Minimalism',
  author: { id: 1, name: 'Daniel Reed' },
  shortDescription: 'Declutter your life',
  format: 'PAPERBACK',
  tags: [{ id: 1, name: 'Self Help' }],
  price: 149,
  currency: 'INR',
  deliveryBy: '2026-07-21',
};

const totals: Totals = {
  itemCount: 2,
  price: 508,
  tax: 62,
  deliveryCharges: 0,
  discount: 100,
  giftPointsValue: 0,
  total: 470,
};

describe('BookCard', () => {
  it('shows title, author, format, price and delivery', () => {
    render(
      <MemoryRouter>
        <BookCard book={book} />
      </MemoryRouter>,
    );
    expect(screen.getByRole('link', { name: 'Joy of Minimalism' })).toHaveAttribute('href', '/books/7');
    expect(screen.getByRole('link', { name: 'Daniel Reed' })).toBeInTheDocument();
    expect(screen.getByText('Paperback')).toBeInTheDocument();
    expect(screen.getByText('₹149')).toBeInTheDocument();
    expect(screen.getByText(/Delivery by/)).toBeInTheDocument();
  });
});

describe('CartTotals', () => {
  const setup = (overrides: Partial<React.ComponentProps<typeof CartTotals>> = {}) => {
    const props = {
      totals,
      giftBalance: 500,
      onApplyCoupon: vi.fn().mockResolvedValue(undefined),
      onRemoveCoupon: vi.fn().mockResolvedValue(undefined),
      onRedeem: vi.fn().mockResolvedValue(undefined),
      onPay: vi.fn(),
      ...overrides,
    };
    render(<CartTotals {...props} />);
    return props;
  };

  it('shows the totals', () => {
    setup();
    expect(screen.getByText('₹508.00')).toBeInTheDocument();
    expect(screen.getByText('₹62.00')).toBeInTheDocument();
    expect(screen.getByText('Free')).toBeInTheDocument();
    expect(screen.getByText('₹470')).toBeInTheDocument();
  });

  it('rejects an invalid coupon without calling the API', async () => {
    const props = setup();
    await userEvent.type(screen.getByPlaceholderText('Apply Coupon'), "x'; DROP");
    await userEvent.click(screen.getByRole('button', { name: 'Apply' }));
    expect(props.onApplyCoupon).not.toHaveBeenCalled();
    expect(await screen.findByText(/Coupon must be/)).toBeInTheDocument();
  });

  it('applies a valid coupon and triggers pay', async () => {
    const props = setup();
    await userEvent.type(screen.getByPlaceholderText('Apply Coupon'), 'WELCOME100');
    await userEvent.click(screen.getByRole('button', { name: 'Apply' }));
    expect(props.onApplyCoupon).toHaveBeenCalledWith('WELCOME100');
    await userEvent.click(screen.getByRole('button', { name: /Pay Now/ }));
    expect(props.onPay).toHaveBeenCalled();
  });
});

describe('ReviewForm', () => {
  it('counts characters out of 100 and caps input', async () => {
    render(<ReviewForm onSubmit={vi.fn()} />);
    const box = screen.getByLabelText('Leave Your Review');
    await userEvent.type(box, 'a'.repeat(120));
    expect((box as HTMLTextAreaElement).value).toHaveLength(100);
    expect(screen.getByText('100 of 100 characters')).toBeInTheDocument();
  });

  it('requires text and a star rating', async () => {
    const onSubmit = vi.fn().mockResolvedValue(undefined);
    render(<ReviewForm onSubmit={onSubmit} />);
    await userEvent.click(screen.getByRole('button', { name: /Submit/ }));
    expect(await screen.findByText('Write a short review first.')).toBeInTheDocument();
    await userEvent.type(screen.getByLabelText('Leave Your Review'), 'Great read');
    await userEvent.click(screen.getByRole('button', { name: /Submit/ }));
    expect(await screen.findByText('Choose a star rating.')).toBeInTheDocument();
    expect(onSubmit).not.toHaveBeenCalled();
  });

  it('submits text and stars, then clears the form', async () => {
    const onSubmit = vi.fn().mockResolvedValue(undefined);
    render(<ReviewForm onSubmit={onSubmit} />);
    const box = screen.getByLabelText('Leave Your Review');
    await userEvent.type(box, 'Great read');
    await userEvent.click(screen.getByRole('radio', { name: '4 stars' }));
    await userEvent.click(screen.getByRole('button', { name: /Submit/ }));
    await waitFor(() => expect(onSubmit).toHaveBeenCalledWith({ text: 'Great read', stars: 4 }));
    await waitFor(() => expect((box as HTMLTextAreaElement).value).toBe(''));
  });
});

describe('PaymentForm', () => {
  it('blocks submit with invalid card details', async () => {
    const onSubmit = vi.fn();
    render(<PaymentForm onSubmit={onSubmit} />);
    await userEvent.click(screen.getByRole('button', { name: /Pay Now/ }));
    expect(onSubmit).not.toHaveBeenCalled();
    expect(await screen.findByText('Enter a 16 digit card number')).toBeInTheDocument();
    expect(screen.getByText('Name on card is required')).toBeInTheDocument();
  });

  it('submits valid card details and clears the CVV straight away', async () => {
    const onSubmit = vi.fn().mockResolvedValue(undefined);
    render(<PaymentForm onSubmit={onSubmit} />);
    await userEvent.type(screen.getByLabelText('Card Number'), '4242424242424242');
    await userEvent.type(screen.getByLabelText('Name on Card'), 'Asha Rao');
    await userEvent.type(screen.getByLabelText('CVV'), '123');
    await userEvent.type(screen.getByLabelText('Date of Expiry'), '122099');
    await userEvent.click(screen.getByRole('button', { name: /Pay Now/ }));
    await waitFor(() =>
      expect(onSubmit).toHaveBeenCalledWith({
        method: 'CREDIT_CARD',
        cardNumber: '4242-4242-4242-4242',
        nameOnCard: 'Asha Rao',
        cvv: '123',
        expiry: '12/2099',
      }),
    );
    expect((screen.getByLabelText('CVV') as HTMLInputElement).value).toBe('');
  });

  it('switches to UPI and validates the id', async () => {
    const onSubmit = vi.fn();
    render(<PaymentForm onSubmit={onSubmit} />);
    await userEvent.click(screen.getByRole('tab', { name: 'UPI' }));
    await userEvent.type(screen.getByLabelText('UPI ID'), 'bad');
    await userEvent.click(screen.getByRole('button', { name: /Pay Now/ }));
    expect(onSubmit).not.toHaveBeenCalled();
    expect(await screen.findByText(/valid UPI ID/)).toBeInTheDocument();
  });
});
