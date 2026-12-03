import { createContext, useCallback, useContext, useEffect, useMemo, useState } from "react";
import type { ReactNode } from "react";
import type { AuthUser, LoginResponse } from "../types";
import { userHasAnyRole } from "../utils/data";
import {
  api,
  clearTokens,
  getAccessToken,
  getStoredUser,
  isUnauthorized,
  parseUser,
  setStoredUser,
  setTokens
} from "../services/api";

interface AuthContextValue {
  user: AuthUser | null;
  loading: boolean;
  login: (email: string, password: string) => Promise<void>;
  logout: () => Promise<void>;
  refreshUser: () => Promise<void>;
  hasRole: (role: string) => boolean;
  hasAnyRole: (roles: string[]) => boolean;
}

const AuthContext = createContext<AuthContextValue | undefined>(undefined);

export function AuthProvider({ children }: { children: ReactNode }) {
  const [user, setUser] = useState<AuthUser | null>(() => getStoredUser());
  const [loading, setLoading] = useState(true);

  const applyUser = useCallback((nextUser: AuthUser) => {
    setUser(nextUser);
    setStoredUser(nextUser);
  }, []);

  useEffect(() => {
    let active = true;
    const token = getAccessToken();
    if (!token) {
      setLoading(false);
      return () => {
        active = false;
      };
    }
    api
      .get<unknown>("/auth/me")
      .then((payload) => {
        if (!active) {
          return;
        }
        const nextUser = parseUser(payload);
        if (nextUser) {
          applyUser(nextUser);
        } else {
          setUser(getStoredUser());
        }
      })
      .catch((error: unknown) => {
        if (!active) {
          return;
        }
        if (isUnauthorized(error)) {
          clearTokens();
          setUser(null);
        } else {
          setUser(getStoredUser());
        }
      })
      .finally(() => {
        if (active) {
          setLoading(false);
        }
      });
    return () => {
      active = false;
    };
  }, [applyUser]);

  const login = useCallback(
    async (email: string, password: string) => {
      const response = await api.post<LoginResponse>("/auth/login", { email, password });
      if (!response.accessToken) {
        throw new Error("The server did not return an access token.");
      }
      setTokens(response);
      const nextUser = parseUser(response.user);
      if (nextUser) {
        applyUser(nextUser);
      } else {
        const me = await api.get<unknown>("/auth/me");
        const loadedUser = parseUser(me);
        if (!loadedUser) {
          throw new Error("Unable to load the signed-in profile.");
        }
        applyUser(loadedUser);
      }
    },
    [applyUser]
  );

  const logout = useCallback(async () => {
    try {
      await api.post<void>("/auth/logout");
    } catch {
      return;
    } finally {
      clearTokens();
      setUser(null);
    }
  }, []);

  const refreshUser = useCallback(async () => {
    const payload = await api.get<unknown>("/auth/me");
    const nextUser = parseUser(payload);
    if (nextUser) {
      applyUser(nextUser);
    }
  }, [applyUser]);

  const value = useMemo<AuthContextValue>(
    () => ({
      user,
      loading,
      login,
      logout,
      refreshUser,
      hasRole: (role: string) => userHasAnyRole(user, [role]),
      hasAnyRole: (roles: string[]) => userHasAnyRole(user, roles)
    }),
    [user, loading, login, logout, refreshUser]
  );

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}

export function useAuth(): AuthContextValue {
  const context = useContext(AuthContext);
  if (!context) {
    throw new Error("useAuth must be used within an AuthProvider");
  }
  return context;
}
