import { createContext, useCallback, useContext, useEffect, useMemo, useState } from 'react';
import type { ReactNode } from 'react';
import { fetchCurrentUserApi, loginApi } from '@/api/auth';
import type { CurrentUser, LoginPayload } from '@/api/auth';
import {
  getStoredToken,
  registerUnauthorizedHandler,
  setStoredToken,
} from '@/api/httpClient';

interface AuthContextValue {
  token: string | null;
  user: CurrentUser | null;
  initializing: boolean;
  login: (payload: LoginPayload) => Promise<CurrentUser>;
  logout: () => void;
  refreshMe: () => Promise<void>;
}

const AuthContext = createContext<AuthContextValue | null>(null);

export function AuthProvider({ children }: { children: ReactNode }) {
  const [token, setToken] = useState<string | null>(() => getStoredToken());
  const [user, setUser] = useState<CurrentUser | null>(null);
  const [initializing, setInitializing] = useState<boolean>(() => Boolean(getStoredToken()));

  const logout = useCallback(() => {
    setStoredToken(null);
    setToken(null);
    setUser(null);
  }, []);

  useEffect(() => {
    registerUnauthorizedHandler(logout);
  }, [logout]);

  const refreshMe = useCallback(async () => {
    const activeToken = getStoredToken();
    if (!activeToken) {
      setUser(null);
      setInitializing(false);
      return;
    }
    const controller = new AbortController();
    try {
      const res = await fetchCurrentUserApi(controller.signal);
      setUser(res.data);
    } catch {
      logout();
    } finally {
      setInitializing(false);
    }
  }, [logout]);

  useEffect(() => {
    if (!token) {
      setInitializing(false);
      return;
    }
    const controller = new AbortController();
    fetchCurrentUserApi(controller.signal)
      .then((res) => setUser(res.data))
      .catch(() => {
        if (!controller.signal.aborted) {
          logout();
        }
      })
      .finally(() => {
        if (!controller.signal.aborted) {
          setInitializing(false);
        }
      });
    return () => controller.abort();
  }, [token, logout]);

  const login = useCallback(async (payload: LoginPayload) => {
    const res = await loginApi(payload);
    setStoredToken(res.data.token);
    setToken(res.data.token);
    setUser(res.data.user);
    return res.data.user;
  }, []);

  const value = useMemo<AuthContextValue>(
    () => ({ token, user, initializing, login, logout, refreshMe }),
    [token, user, initializing, login, logout, refreshMe],
  );

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}

export function useAuth(): AuthContextValue {
  const ctx = useContext(AuthContext);
  if (!ctx) {
    throw new Error('useAuth must be used within AuthProvider');
  }
  return ctx;
}
