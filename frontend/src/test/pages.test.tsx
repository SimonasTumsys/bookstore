import { describe, expect, it, vi, beforeEach } from 'vitest';
import { render, screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { MemoryRouter, Route, Routes, useLocation } from 'react-router-dom';
import { AuthProvider } from '../context/AuthProvider';
import { CartProvider } from '../context/CartProvider';
import { App } from '../App';
import type { Cart, LoginResponse } from '../api/types';

const guestSession: LoginResponse = {
  token: 'guest-token',
  expiresAt: '2099-01-01T00:00:00Z',
  member: { id: 1, type: 'GUEST', role: 'GUEST', entitlements: [] },
};

const memberSession: LoginResponse = {
  token: 'member-token',
  expiresAt: '2099-01-01T00:00:00Z',
  member: {
    id: 2,
    type: 'REGISTERED',
    role: 'CUSTOMER',
    entitlements: [],
    firstName: 'Asha',
    lastName: 'Rao',
    cartItemCount: 0,
  },
};

const emptyCart: Cart = {
  items: [],
  totals: { itemCount: 0, price: 0, tax: 0, deliveryCharges: 0, discount: 0, giftPointsValue: 0, total: 0 },
};

function json(body: unknown, status = 200) {
  return Promise.resolve(new Response(JSON.stringify(body), { status, headers: { 'Content-Type': 'application/json' } }));
}

function stubApi(routes: Record<string, (init?: RequestInit) => Promise<Response>>) {
  const fetchMock = vi.fn((url: string, init?: RequestInit) => {
    const path = String(url).replace('/api/v1', '').split('?')[0];
    const handler = routes[`${init?.method ?? 'GET'} ${path}`];
    return handler ? handler(init) : json({ code: 'NOT_FOUND', message: 'Not found' }, 404);
  });
  vi.stubGlobal('fetch', fetchMock);
  return fetchMock;
}

function LocationProbe() {
  const location = useLocation();
  return <output data-testid="location">{location.pathname}</output>;
}

function renderApp(path: string) {
  return render(
    <MemoryRouter initialEntries={[path]}>
      <AuthProvider>
        <CartProvider>
          <App />
          <Routes>
            <Route path="*" element={<LocationProbe />} />
          </Routes>
        </CartProvider>
      </AuthProvider>
    </MemoryRouter>,
  );
}

describe('guest restrictions', () => {
  beforeEach(() => sessionStorage.clear());

  it('asks a guest to log in instead of showing the cart', async () => {
    stubApi({ 'POST /auth/guest': () => json(guestSession) });
    renderApp('/cart');
    expect(await screen.findByText('Log in to add books to your cart and check out.')).toBeInTheDocument();
    await userEvent.click(screen.getByRole('button', { name: 'Log in' }));
    await waitFor(() => expect(screen.getByTestId('location')).toHaveTextContent('/login'));
  });

  it('sends a guest to login when they try to add to the cart from a book page', async () => {
    stubApi({
      'POST /auth/guest': () => json(guestSession),
      'GET /books/7': () =>
        json({
          id: 7,
          title: 'Joy of Minimalism',
          author: { id: 1, name: 'Daniel Reed' },
          format: 'PAPERBACK',
          price: 149,
          currency: 'INR',
          deliveryBy: '2026-07-21',
        }),
      'GET /books/7/related': () => json([]),
      'GET /books/7/reviews': () => json([]),
    });
    renderApp('/books/7');
    await userEvent.click(await screen.findByRole('button', { name: /Add to Cart/ }));
    await waitFor(() => expect(screen.getByTestId('location')).toHaveTextContent('/login'));
  });
});

describe('login', () => {
  beforeEach(() => sessionStorage.clear());

  it('shows the generic API error and keeps the user on the page', async () => {
    stubApi({
      'POST /auth/guest': () => json(guestSession),
      'POST /auth/login': () => json({ code: 'UNAUTHORIZED', message: 'Invalid e-mail or password' }, 401),
    });
    renderApp('/login');
    await userEvent.type(await screen.findByLabelText('e-mail'), 'asha@example.com');
    await userEvent.type(screen.getByLabelText('Password'), 'wrong-password');
    await userEvent.click(screen.getByRole('button', { name: 'Log in' }));
    expect(await screen.findByText('Invalid e-mail or password')).toBeInTheDocument();
    expect(screen.getByTestId('location')).toHaveTextContent('/login');
  });

  it('logs in and returns to the home page', async () => {
    stubApi({
      'POST /auth/guest': () => json(guestSession),
      'POST /auth/login': () => json(memberSession),
      'GET /cart': () => json(emptyCart),
      'GET /categories': () => json([]),
      'GET /books/home': () => json({ recommendedForYou: [], bestsellersThisMonth: [], newLaunches: [] }),
      'GET /orders': () => json([]),
      'GET /books': () => json({ content: [], page: 0, size: 20, totalElements: 0, totalPages: 0 }),
    });
    renderApp('/login');
    await userEvent.type(await screen.findByLabelText('e-mail'), 'asha@example.com');
    await userEvent.type(screen.getByLabelText('Password'), 'a-valid-password');
    await userEvent.click(screen.getByRole('button', { name: 'Log in' }));
    await waitFor(() => expect(screen.getByTestId('location')).toHaveTextContent('/'));
    expect(screen.getByTestId('location').textContent).toBe('/');
  });
});

describe('payment', () => {
  beforeEach(() => sessionStorage.clear());

  const pendingOrder = {
    id: 5,
    status: 'PENDING_PAYMENT',
    items: [],
    totals: { itemCount: 1, price: 149, tax: 18, deliveryCharges: 40, discount: 0, giftPointsValue: 0, total: 207 },
    createdAt: '2026-01-01T00:00:00Z',
  };

  async function fillCard(cardNumber: string) {
    await userEvent.type(await screen.findByLabelText('Card Number'), cardNumber);
    await userEvent.type(screen.getByLabelText('Name on Card'), 'Asha Rao');
    await userEvent.type(screen.getByLabelText('CVV'), '123');
    await userEvent.type(screen.getByLabelText('Date of Expiry'), '122099');
    await userEvent.click(screen.getByRole('button', { name: /Pay Now/ }));
  }

  it('stays on the payment page when the payment is declined', async () => {
    stubApi({
      'POST /auth/guest': () => json(memberSession),
      'GET /cart': () => json(emptyCart),
      'GET /orders/5': () => json(pendingOrder),
      'POST /orders/5/payments': () =>
        json({ id: 1, orderId: 5, method: 'CREDIT_CARD', amount: 207, status: 'FAILED' }, 201),
    });
    renderApp('/orders/5/payment');
    await fillCard('4242424242420000');
    expect(await screen.findByText(/payment was declined/)).toBeInTheDocument();
    expect(screen.getByTestId('location')).toHaveTextContent('/orders/5/payment');
  });

  it('goes to the confirmation page when the payment succeeds', async () => {
    let paid = false;
    stubApi({
      'POST /auth/guest': () => json(memberSession),
      'GET /cart': () => json(emptyCart),
      'GET /orders/5': () => json({ ...pendingOrder, status: paid ? 'CONFIRMED' : 'PENDING_PAYMENT' }),
      'POST /orders/5/payments': () => {
        paid = true;
        return json({ id: 1, orderId: 5, method: 'CREDIT_CARD', amount: 207, status: 'SUCCESS' }, 201);
      },
    });
    renderApp('/orders/5/payment');
    await fillCard('4242424242424242');
    expect(await screen.findByText(/purchase of the following reads is successful/)).toBeInTheDocument();
    expect(screen.getByTestId('location')).toHaveTextContent('/orders/5/confirmation');
  });

  it('never shows the success message for an unpaid order', async () => {
    stubApi({
      'POST /auth/guest': () => json(memberSession),
      'GET /cart': () => json(emptyCart),
      'GET /orders/5': () => json(pendingOrder),
    });
    renderApp('/orders/5/confirmation');
    await waitFor(() => expect(screen.getByTestId('location')).toHaveTextContent('/orders/5/payment'));
    expect(screen.queryByText(/is successful/)).not.toBeInTheDocument();
  });
});
