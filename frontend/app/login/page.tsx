"use client";
import React, { useState } from "react";
import { api, errorMessage } from "@/lib/api";
import { useAuth } from "@/app/Auth";

import { Input } from "@/components/Input";
import { Button } from "@/components/Button";

export default function SignIn() {
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [loading, setLoading] = useState(false);
  const [feedback, setFeedback] = useState({ message: "", type: "" });

  const { login } = useAuth();

  const handleLogin = async (e: React.FormEvent) => {
    e.preventDefault();
    setFeedback({ message: "", type: "" });
    setLoading(true);

    try {
      await api.post(
        `/api/v1/auth/login`,
        { email, password },
        { withCredentials: true }
      );

      await login();

      setFeedback({ message: "Success! Redirecting...", type: "success" });

      setTimeout(() => {
          window.location.href = "/";
      }, 500);

    } catch (err: unknown) {
      setFeedback({ message: errorMessage(err, "Unable to sign in. Please check your details and try again."), type: "error" });
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="min-h-screen flex items-center justify-center bg-slate-950 px-4 font-sans">
      <div className="max-w-md w-full space-y-8 bg-slate-900/50 p-8 rounded-[2.5rem] border border-white/10 backdrop-blur-xl shadow-2xl">
        <div className="text-center">
          <h3 className="text-3xl font-extrabold text-white tracking-tight">Welcome Back</h3>
          <p className="mt-2 text-slate-400 text-sm">Log into Code Learner</p>
        </div>

        <form onSubmit={handleLogin} className="mt-8 space-y-4">
          <Input
            tone="dark"
            type="email"
            placeholder="Email Address"
            value={email}
            onChange={(e) => setEmail(e.target.value)}
            required
          />
          <Input
            tone="dark"
            type="password"
            placeholder="Password"
            value={password}
            onChange={(e) => setPassword(e.target.value)}
            required
          />

          <Button type="submit" disabled={loading}>
            {loading ? "Signing In..." : "Sign In"}
          </Button>

          {feedback.message && (
            <div className={`mt-4 text-center text-sm p-4 rounded-xl border animate-in fade-in zoom-in duration-300 ${
                feedback.type === 'error'
                    ? 'bg-red-500/10 text-red-200 border-red-500/50'
                    : 'bg-green-500/10 text-green-200 border-green-500/50'
            }`}>
                {feedback.message}
            </div>
          )}
        </form>

        <p className="text-center text-slate-400 text-sm">
          Don’t have an account?{" "}
          <a href="/signup" className="text-blue-400 hover:text-blue-300 font-bold underline underline-offset-4 transition-colors">
            Sign Up
          </a>
        </p>
      </div>
    </div>
  );
}
