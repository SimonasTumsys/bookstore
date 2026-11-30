import { useCallback, useEffect, useMemo, useState, type ReactNode } from 'react';
import { api } from '../api/endpoints';
import { errorMessage } from '../api/client';
import type { Cart } from '../api/types';
import { useAuth } from './AuthContext';
import { CartContext, type CartContextValue } from './CartContext';

interface Loaded {
  key: string;
  cart?: Cart;
  error?: string;
}

export function CartProvider({ children }: { children: ReactNode }) {
  const { member, isGuest, setCartCount, requireLogin } = useAuth();
  const key = member ? `${member.id}:${member.type}` : 'none';
  const [state, setState] = useState<Loaded | null>(null);
  const [nonce, setNonce] = useState(0);

  useEffect(() => {
    if (isGuest) return;
    let cancelled = false;
    api.getCart().then(
      (cart) => {
        if (cancelled) return;
        setState({ key, cart });
        setCartCount(cart.totals.itemCount);
      },
      (error: unknown) => {
        if (!cancelled) setState({ key, error: errorMessage(error) });
      },
    );
    return () => {
      cancelled = true;
    };
  }, [key, isGuest, nonce, setCartCount]);

  const current = state !== null && state.key === key ? state : null;

  const apply = useCallback(
    (cart: Cart) => {
      setState({ key, cart });
      setCartCount(cart.totals.itemCount);
    },
    [key, setCartCount],
  );

  // Guests cannot change the cart: send them to the login page instead.
  const mutate = useCallback(
    async (call: () => Promise<Cart>) => {
      if (isGuest) {
        requireLogin();
        return;
      }
      apply(await call());
    },
    [isGuest, requireLogin, apply],
  );

  const value = useMemo<CartContextValue>(
    () => ({
      cart: current?.cart ?? null,
      loading: !isGuest && current === null,
      error: current?.error ?? null,
      refresh: async () => setNonce((n) => n + 1),
      addItem: (bookId, quantity = 1) => mutate(() => api.addCartItem(bookId, quantity)),
      setQuantity: (bookId, quantity) => mutate(() => api.setCartQuantity(bookId, quantity)),
      removeItem: (bookId) => mutate(() => api.removeCartItem(bookId)),
      applyCoupon: (code) => mutate(() => api.applyCoupon(code)),
      removeCoupon: () => mutate(() => api.removeCoupon()),
      redeemPoints: (points) => mutate(() => api.redeemGiftPoints(points)),
      replaceCart: apply,
    }),
    [current, isGuest, mutate, apply],
  );

  return <CartContext.Provider value={value}>{children}</CartContext.Provider>;
}
