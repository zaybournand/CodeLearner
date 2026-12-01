import type { InputHTMLAttributes } from "react";
type InputProps = InputHTMLAttributes<HTMLInputElement> & { tone?: "light" | "dark" };
export function Input({ className = "", tone = "light", ...props }: InputProps) {
 return <input {...props} className={`w-full px-4 py-3 rounded-xl border focus:outline-none focus:ring-2 focus:ring-blue-500 ${tone === "dark" ? "bg-white/10 border-white/20 text-white placeholder:text-slate-400" : "bg-white border-slate-200 text-slate-900 placeholder:text-slate-500"} ${className}`} />;
}
