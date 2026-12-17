import React from "react";
import { CheckCircle, AlertCircle, Clock, X } from "lucide-react";

export function Card({ children, className = "" }: { children: React.ReactNode; className?: string }) {
  return (
    <div className={`bg-[#1E293B] border border-[#64748B]/20 rounded-2xl shadow-xl ${className}`}>
      {children}
    </div>
  );
}

export function PageHeader({ title, subtitle }: { title: String; subtitle?: string }) {
  return (
    <div className="mb-8">
      <h1 className="text-2xl md:text-3xl font-bold tracking-tight text-[#F8FAFC]">{title}</h1>
      {subtitle && <p className="text-sm text-[#94A3B8] mt-1">{subtitle}</p>}
    </div>
  );
}

export function StatCard({
  title,
  value,
  subtitle,
  icon: Icon,
  color = "#FB923C",
}: {
  title: string;
  value: string | number;
  subtitle?: string;
  icon: React.ElementType;
  color?: string;
}) {
  return (
    <Card className="p-5 md:p-6 transition-all hover:border-[#FB923C]/40">
      <div className="flex items-center justify-between gap-4">
        <div>
          <p className="text-xs font-medium text-[#94A3B8] uppercase tracking-wider">{title}</p>
          <p className="text-2xl md:text-3xl font-bold text-[#F8FAFC] mt-1">{value}</p>
          {subtitle && <p className="text-xs text-[#94A3B8] mt-1.5">{subtitle}</p>}
        </div>
        <div
          className="p-3.5 rounded-2xl shrink-0"
          style={{ backgroundColor: `${color}15`, color: color }}
        >
          <Icon className="w-6 h-6 md:w-7 md:h-7" />
        </div>
      </div>
    </Card>
  );
}

export function Button({
  children,
  variant = "primary",
  size = "md",
  className = "",
  ...props
}: React.ButtonHTMLAttributes<HTMLButtonElement> & {
  variant?: "primary" | "secondary" | "danger" | "ghost";
  size?: "sm" | "md" | "lg";
}) {
  const base =
    "inline-flex items-center justify-center font-medium rounded-xl transition-all cursor-pointer disabled:opacity-50 disabled:cursor-not-allowed active:scale-[0.98] touch-manipulation select-none";

  const variants = {
    primary: "bg-[#EA580C] hover:bg-[#D97706] text-white shadow-lg shadow-[#EA580C]/20",
    secondary: "bg-[#0F172A] hover:bg-[#1E293B] text-[#F8FAFC] border border-[#64748B]/30",
    danger: "bg-red-600 hover:bg-red-700 text-white shadow-lg shadow-red-600/20",
    ghost: "bg-transparent hover:bg-white/5 text-[#94A3B8] hover:text-white",
  };

  const sizes = {
    sm: "px-3 py-1.5 text-xs",
    md: "px-4 py-2.5 text-sm",
    lg: "px-6 py-3.5 text-base",
  };

  return (
    <button className={`${base} ${variants[variant]} ${sizes[size]} ${className}`} {...props}>
      {children}
    </button>
  );
}

export function Input({
  label,
  error,
  className = "",
  ...props
}: React.InputHTMLAttributes<HTMLInputElement> & {
  label?: string;
  error?: string;
}) {
  return (
    <div className="space-y-1.5 w-full">
      {label && <label className="block text-sm font-medium text-[#F8FAFC]">{label}</label>}
      <input
        {...props}
        className={`w-full px-4 py-2.5 bg-[#0F172A] border rounded-xl text-[#F8FAFC] text-sm focus:outline-none focus:ring-2 focus:ring-[#FB923C] transition-all ${
          error ? "border-red-500" : "border-[#64748B]/40"
        } ${className}`}
      />
      {error && <p className="text-xs text-red-400 mt-1">{error}</p>}
    </div>
  );
}

export function Select({
  label,
  options,
  error,
  ...props
}: React.SelectHTMLAttributes<HTMLSelectElement> & {
  label?: string;
  options: { label: string; value: string }[];
  error?: string;
}) {
  return (
    <div className="space-y-1.5 w-full">
      {label && <label className="block text-sm font-medium text-[#F8FAFC]">{label}</label>}
      <select
        {...props}
        className={`w-full px-4 py-2.5 bg-[#0F172A] border rounded-xl text-[#F8FAFC] text-sm focus:outline-none focus:ring-2 focus:ring-[#FB923C] transition-all cursor-pointer touch-manipulation ${
          error ? "border-red-500" : "border-[#64748B]/40"
        } ${props.className || ""}`}
      >
        {options.map((opt) => (
          <option key={opt.value} value={opt.value} className="bg-[#0F172A] text-[#F8FAFC]">
            {opt.label}
          </option>
        ))}
      </select>
      {error && <p className="text-xs text-red-400 mt-1">{error}</p>}
    </div>
  );
}

interface BadgeProps {
  status?: string;
  variant?: "success" | "danger" | "warning" | "info" | string;
  children?: React.ReactNode;
}

export function Badge({ status, variant, children }: BadgeProps) {
  const safeStatus = (status || variant || (typeof children === "string" ? children : "pending")).toString();
  const normalized = safeStatus.toLowerCase();

  let bg = "bg-amber-500/10 text-amber-400 border-amber-500/20";
  let Icon = Clock;
  const label = children || (safeStatus.charAt(0).toUpperCase() + safeStatus.slice(1));

  if (["published", "approved", "active", "confirmed", "success"].includes(normalized)) {
    bg = "bg-emerald-500/10 text-emerald-400 border-emerald-500/20";
    Icon = CheckCircle;
  } else if (["rejected", "cancelled", "deleted", "danger"].includes(normalized)) {
    bg = "bg-red-500/10 text-red-400 border-red-500/20";
    Icon = AlertCircle;
  }

  return (
    <span className={`inline-flex items-center gap-1.5 px-3 py-1 rounded-lg text-xs font-semibold border ${bg}`}>
      <Icon className="w-3.5 h-3.5" />
      {label}
    </span>
  );
}

export function Modal({
  isOpen,
  onClose,
  title,
  children
}: {
  isOpen: boolean;
  onClose: () => void;
  title: string;
  children: React.ReactNode;
}) {
  if (!isOpen) return null;

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center overflow-y-auto p-3 sm:p-4 bg-black/70 backdrop-blur-sm animate-in fade-in duration-200">
      <div className="relative my-auto max-h-[calc(100dvh-1.5rem)] w-full max-w-lg overflow-y-auto rounded-2xl border border-[#64748B]/30 bg-[#1E293B] p-4 text-[#F8FAFC] shadow-2xl space-y-4 sm:max-h-[calc(100dvh-2rem)] sm:p-6">
        <div className="flex items-center justify-between border-b border-[#64748B]/20 pb-3">
          <h3 className="text-lg font-bold text-[#F8FAFC]">{title}</h3>
          <button
            onClick={onClose}
            className="p-1 rounded-lg hover:bg-white/10 text-[#94A3B8] hover:text-white transition-all cursor-pointer"
          >
            <X className="w-5 h-5" />
          </button>
        </div>
        <div>{children}</div>
      </div>
    </div>
  );
}
