"use client";
import React, { useState } from "react";
import { api, errorMessage } from "@/lib/api";
import { useAuth } from "@/app/Auth";

import { Input } from "@/components/Input";
import { Button } from "@/components/Button";

export default function SignUp() {
  const [username, setUsername] = useState("");
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [confirm, setConfirm] = useState("");
  const [feedback, setFeedback] = useState({ message: "", type: "" });
  const [loading, setLoading] = useState(false);

  const { login } = useAuth();

  const handleSignup = async (e: React.FormEvent) => {
    e.preventDefault();
    setFeedback({ message: "", type: "" });
    setLoading(true);
    if (email.split("@")[0].length < 3) {
      setFeedback({ message: "The email prefix before the @ must be at least 3 characters long.", type: "error" });
      setLoading(false);
      return;
    }
    if (password.length < 5) {
      setFeedback({ message: "The password must be at least 5 characters long.", type: "error" });
      setLoading(false);
      return;
    }
    if (password !== confirm) {
      setFeedback({ message: "Passwords do not match.", type: "error" });
      setLoading(false);
      return;
    }

    try {
      await api.post(
        `/api/v1/auth/register`,
        { username, email, password },
        { withCredentials: true }
      );
      await api.post(
        `/api/v1/auth/login`,
        { email, password },
        { withCredentials: true }
      );
      await login();

      setFeedback({ message: "Account created! Logging you in...", type: "success" });

      setTimeout(() => {
          window.location.href = "/";
      }, 1000);

    } catch (err: unknown) {
      setFeedback({ message: errorMessage(err, "Unable to create your account. Please check your details and try again."), type: "error" });
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="min-h-screen flex items-center justify-center bg-slate-950 px-4 font-sans">
      <div className="max-w-md w-full space-y-8 bg-slate-900/50 p-8 rounded-[2.5rem] border border-white/10 backdrop-blur-xl shadow-2xl">
        <div className="text-center">
          <h3 className="text-3xl font-extrabold text-white tracking-tight">
            Join Code Learner
          </h3>
          <p className="mt-2 text-slate-400">
            Create your account to start mastering tech
          </p>
        </div>

        <form onSubmit={handleSignup} className="mt-8 space-y-4">
          <div className="flex flex-col gap-4">
              <Input
            tone="dark"
                type="text"
                placeholder="Username"
                value={username}
                onChange={(e) => setUsername(e.target.value)}
                required
              />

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
                placeholder="Create Password"
                value={password}
                onChange={(e) => setPassword(e.target.value)}
                required
              />
              <Input
            tone="dark"
                type="password"
                placeholder="Confirm Password"
                value={confirm}
                onChange={(e) => setConfirm(e.target.value)}
                required
              />

              <Button disabled={loading} className="mt-2">
                {loading ? "Creating Account..." : "Create Account"}
              </Button>

              {feedback.message && (
                <div className={`mt-2 text-center text-sm p-4 rounded-xl border duration-300 ${
                    feedback.type === 'error'
                        ? 'bg-red-500/10 text-red-200 border-red-500/50'
                        : 'bg-green-500/10 text-green-200 border-green-500/50'
                }`}>
                    {feedback.message}
                </div>
              )}
          </div>
        </form>

        <p className="text-center text-slate-400 text-sm">
          Already have an account?{" "}
          <a href="/login" className="text-blue-400 hover:text-blue-300 font-bold underline underline-offset-4 transition-colors">
            Log in
          </a>
        </p>
      </div>
    </div>
  );
}
