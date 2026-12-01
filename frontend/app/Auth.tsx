"use client";
import { createContext, useCallback, useContext, useEffect, useState } from "react";
import { api, errorMessage } from "@/lib/api";
import type { User } from "@/lib/types";
interface AuthContextType {
  user: User | null;
  loading: boolean;
  error: string;
  refresh: () => Promise<void>;
  login: () => Promise<void>;
  logout: () => Promise<void>;
}
const AuthContext = createContext<AuthContextType | undefined>(undefined);
export function AuthProvider({ children }: { children: React.ReactNode }) {
  const [user, setUser] = useState<User | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const refresh = useCallback(async () => {
    try { const { data } = await api.get<User>("/api/v1/auth/me"); setUser(data); setError(""); }
    catch (error: unknown) {
      setUser(null);
      const status = (error as { response?: { status?: number } }).response?.status;
      setError(status === 401 ? "" : "Unable to verify your session. Please try again.");
    } finally { setLoading(false); }
  }, []);
  useEffect(() => {
    // Discard legacy browser-stored identities; the server owns authentication.
    localStorage.removeItem("user");
    void refresh();
    const expired = api.interceptors.response.use(response => response, error => {
      if (error.response?.status === 401) setUser(null);
      return Promise.reject(error);
    });
    return () => api.interceptors.response.eject(expired);
  }, [refresh]);
  const login = async () => {
    const { data } = await api.get<User>("/api/v1/auth/me");
    setUser(data); setError("");
  };
  const logout = async () => {
    try { await api.post("/api/v1/auth/logout"); setUser(null); window.location.href = "/login"; }
    catch (error) { setError(errorMessage(error, "Could not sign out. Please try again.")); }
  };
  return <AuthContext.Provider value={{ user, loading, error, refresh, login, logout }}>{children}{error && <div role="alert" className="fixed bottom-4 left-4 right-4 z-50 rounded-lg bg-red-50 p-4 text-red-800">{error} <button onClick={() => void refresh()} className="underline">Retry</button></div>}</AuthContext.Provider>;
}
export function useAuth() {
  const context = useContext(AuthContext);
  if (!context) throw new Error("useAuth must be used inside AuthProvider");
  return context;
}
