import React, { createContext, useCallback, useContext, useEffect, useMemo, useState } from 'react';
import { ApiError, authApi, setApiToken, setUnauthorizedHandler } from '../services/api';
import { clearStoredToken, getStoredToken, storeToken } from '../services/authStorage';
import type { User } from '../types';

interface AuthContextValue {
  user: User | null;
  token: string | null;
  isLoading: boolean;
  isAuthenticated: boolean;
  signIn: (token: string) => Promise<void>;
  signOut: () => Promise<void>;
}

const AuthContext = createContext<AuthContextValue | undefined>(undefined);

async function fetchUser(token: string): Promise<User | null> {
  const response = await authApi.checkInfo(token);
  if (!response.success || !response.data) return null;
  return {
    userId: '',
    phoneNumber: '',
    fullName: response.data.fullName,
    role: response.data.role,
    nurseType: response.data.nurseType ?? undefined,
  };
}

export function AuthProvider({ children }: { children: React.ReactNode }) {
  const [user, setUser] = useState<User | null>(null);
  const [token, setToken] = useState<string | null>(null);
  const [isLoading, setIsLoading] = useState(true);

  useEffect(() => {
    let cancelled = false;
    (async () => {
      try {
        const stored = await getStoredToken();
        if (!stored) return;
        setApiToken(stored);
        try {
          const found = await fetchUser(stored);
          if (cancelled) return;
          if (found) {
            setUser(found);
            setToken(stored);
          } else {
            setApiToken(null);
            await clearStoredToken();
          }
        } catch (e) {
          if (e instanceof ApiError) {
            // server unreachable: keep the token on disk for the next run
            setApiToken(null);
          } else {
            throw e;
          }
        }
      } catch {
        setApiToken(null);
      } finally {
        if (!cancelled) setIsLoading(false);
      }
    })();
    return () => {
      cancelled = true;
    };
  }, []);

  useEffect(() => {
    setUnauthorizedHandler(() => {
      setApiToken(null);
      setUser(null);
      setToken(null);
      clearStoredToken().catch(() => {});
    });
    return () => setUnauthorizedHandler(null);
  }, []);

  const signIn = useCallback(async (newToken: string) => {
    try {
      await storeToken(newToken);
      setApiToken(newToken);
      const found = await fetchUser(newToken);
      if (!found) throw new Error('Không thể lấy thông tin tài khoản.');
      setUser(found);
      setToken(newToken);
    } catch (e) {
      setApiToken(null);
      setUser(null);
      setToken(null);
      await clearStoredToken().catch(() => {});
      throw e instanceof Error ? e : new Error('Đăng nhập thất bại.');
    }
  }, []);

  const signOut = useCallback(async () => {
    if (token) {
      try {
        await authApi.logout(token);
      } catch {
        // local sign out proceeds regardless
      }
    }
    await clearStoredToken().catch(() => {});
    setApiToken(null);
    setUser(null);
    setToken(null);
  }, [token]);

  const value = useMemo<AuthContextValue>(
    () => ({ user, token, isLoading, isAuthenticated: !!token && !!user, signIn, signOut }),
    [user, token, isLoading, signIn, signOut]
  );

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}

export function useAuth(): AuthContextValue {
  const ctx = useContext(AuthContext);
  if (!ctx) throw new Error('useAuth must be used within an AuthProvider');
  return ctx;
}
