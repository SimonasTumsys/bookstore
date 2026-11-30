import { createContext, useContext } from 'react';
import type { Cart } from '../api/types';

export interface CartContextValue {
  /** Null for guests and while the first load is running. */
  cart: Cart | null;
  loading: boolean;
  error: string | null;
  /** Reloads the cart. Never rejects. */
  refresh: () => Promise<void>;
  addItem: (bookId: number, quantity?: number) => Promise<void>;
  setQuantity: (bookId: number, quantity: number) => Promise<void>;
  removeItem: (bookId: number) => Promise<void>;
  applyCoupon: (code: string) => Promise<void>;
  removeCoupon: () => Promise<void>;
  redeemPoints: (points: number) => Promise<void>;
  /** Replace the cart with a server response (for example after buy again). */
  replaceCart: (cart: Cart) => void;
}

export const CartContext = createContext<CartContextValue | null>(null);

export function useCart(): CartContextValue {
  const ctx = useContext(CartContext);
  if (!ctx) throw new Error('useCart must be used inside CartProvider');
  return ctx;
}
