import { useCallback, useEffect, useMemo, useRef, useState, type ReactNode } from 'react';
import { useLocation, useNavigate } from 'react-router-dom';
import { api } from '../api/endpoints';
import { getToken, setToken, setUnauthorizedHandler } from '../api/client';
import type { LoginResponse, Member } from '../api/types';
import { AuthContext, type AuthContextValue } from './AuthContext';

export function AuthProvider({ children }: { children: ReactNode }) {
  const [member, setMember] = useState<Member | null>(null);
  const [ready, setReady] = useState(false);
  const location = useLocation();
  const navigate = useNavigate();

  const locationRef = useRef(location);
  const memberRef = useRef(member);
  useEffect(() => {
    locationRef.current = location;
    memberRef.current = member;
  });

  const applySession = useCallback((session: LoginResponse) => {
    setToken(session.token);
    setMember(session.member);
  }, []);

  // Establish a session on first load: reuse the stored token, otherwise start a guest session.
  useEffect(() => {
    let cancelled = false;
    (async () => {
      try {
        if (getToken()) {
          try {
            const me = await api.getMe();
            if (!cancelled) setMember(me);
            return;
          } catch {
            setToken(null);
          }
        }
        const guest = await api.startGuest();
        if (!cancelled) applySession(guest);
      } catch {
        // Backend unreachable: pages show their own error notifications.
      } finally {
        if (!cancelled) setReady(true);
      }
    })();
    return () => {
      cancelled = true;
    };
  }, [applySession]);

  const goToLogin = useCallback(() => {
    const from = locationRef.current;
    navigate('/login', { state: { from: `${from.pathname}${from.search}` } });
  }, [navigate]);

  // A 401 on a protected endpoint sends guests (or expired sessions) to the login page.
  useEffect(() => {
    setUnauthorizedHandler(() => {
      if (memberRef.current?.type === 'REGISTERED') {
        // Token expired: fall back to a fresh guest session.
        setToken(null);
        api
          .startGuest()
          .then(applySession)
          .catch(() => setMember(null));
      }
      goToLogin();
    });
    return () => setUnauthorizedHandler(null);
  }, [applySession, goToLogin]);

  const login = useCallback(
    async (email: string, password: string) => {
      applySession(await api.login(email, password));
    },
    [applySession],
  );

  const continueAsGuest = useCallback(async () => {
    applySession(await api.startGuest());
  }, [applySession]);

  const logout = useCallback(async () => {
    try {
      await api.logout();
    } catch {
      // Even if the server rejects the token we still drop it locally.
    }
    setToken(null);
    applySession(await api.startGuest());
  }, [applySession]);

  const setCartCount = useCallback((count: number) => {
    setMember((m) => (m ? { ...m, cartItemCount: count } : m));
  }, []);

  const refreshMember = useCallback(async () => {
    setMember(await api.getMe());
  }, []);

  const value = useMemo<AuthContextValue>(() => {
    const name = [member?.firstName, member?.lastName].filter(Boolean).join(' ');
    return {
      member,
      ready,
      isGuest: member === null || member.type === 'GUEST',
      displayName: name || 'Guest',
      login,
      continueAsGuest,
      logout,
      setCartCount,
      refreshMember,
      requireLogin: goToLogin,
    };
  }, [member, ready, login, continueAsGuest, logout, setCartCount, refreshMember, goToLogin]);

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}
