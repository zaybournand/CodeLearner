"use client";
import Link from "next/link";
import { useAuth } from "@/app/Auth";
export function RequireAuth({ children, admin = false }: { children: React.ReactNode; admin?: boolean }) {
  const { user, loading, error } = useAuth();
  if (loading) return <p role="status" className="p-8">Checking your session…</p>;
  if (!user) return <div className="p-8">{error || "Log in to continue."} <Link href="/login" className="underline">Log in</Link></div>;
  if (admin && user.role !== "ADMIN") return <p role="alert" className="p-8">This page is available to administrators only.</p>;
  return <>{children}</>;
}
