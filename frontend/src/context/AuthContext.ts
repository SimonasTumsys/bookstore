import { createContext, useContext } from 'react';
import type { Member } from '../api/types';

export interface AuthContextValue {
  member: Member | null;
  /** True once the initial session (stored token or guest) has been established. */
  ready: boolean;
  isGuest: boolean;
  displayName: string;
  login: (email: string, password: string) => Promise<void>;
  continueAsGuest: () => Promise<void>;
  logout: () => Promise<void>;
  setCartCount: (count: number) => void;
  refreshMember: () => Promise<void>;
  /** Redirect to /login, remembering the current location as the return path. */
  requireLogin: () => void;
}

export const AuthContext = createContext<AuthContextValue | null>(null);

export function useAuth(): AuthContextValue {
  const ctx = useContext(AuthContext);
  if (!ctx) throw new Error('useAuth must be used inside AuthProvider');
  return ctx;
}
