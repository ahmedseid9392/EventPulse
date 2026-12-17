import React from "react";
import { CheckCircle, AlertCircle, Clock } from "lucide-react";

export function PageHeader({ title, subtitle, action }: { title: string; subtitle?: string; action?: React.ReactNode }) {
  return (
    <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4 mb-8">
      <div>
        <h1 className="text-2xl sm:text-3xl font-bold tracking-tight text-[#F8FAFC]">{title}</h1>
        {subtitle && <p className="text-sm text-[#94A3B8] mt-1">{subtitle}</p>}
      </div>
      {action && <div className="w-full sm:w-auto flex flex-wrap items-center gap-3">{action}</div>}
    </div>
  );
}

export function Card({ children, className = "" }: { children: React.ReactNode; className?: string }) {
  return (
    <div className={`bg-[#1E293B] border border-[#64748B]/20 rounded-2xl p-6 ${className}`}>
      {children}
    </div>
  );
}

export function Button({
  children,
  onClick,
  variant = "primary",
  disabled = false,
  type = "button",
  className = ""
}: {
  children: React.ReactNode;
  onClick?: (e: React.MouseEvent<HTMLButtonElement>) => void;
  variant?: "primary" | "secondary" | "danger";
  disabled?: boolean;
  type?: "button" | "submit" | "reset";
  className?: string;
}) {
  const baseStyle =
    "px-5 py-2.5 rounded-xl text-sm font-semibold transition-all duration-150 focus:outline-none focus:ring-2 focus:ring-[#FB923C] disabled:opacity-50 disabled:cursor-not-allowed disabled:pointer-events-none min-h-[44px] flex items-center justify-center gap-2 cursor-pointer select-none active:scale-[0.98] touch-manipulation";

  const variants = {
    primary: "bg-[#EA580C] hover:bg-[#EA580C]/90 text-white shadow-sm active:bg-[#EA580C]/80",
    secondary: "border border-[#64748B] text-[#F8FAFC] hover:bg-white/10 active:bg-white/15",
    danger: "border border-red-500/50 text-red-400 hover:bg-red-500/15 active:bg-red-500/25"
  };

  return (
    <button
      type={type}
      onClick={onClick}
      disabled={disabled}
      className={`${baseStyle} ${variants[variant]} ${className}`}
    >
      {children}
    </button>
  );
}

export function Input({
  label,
  error,
  ...props
}: React.InputHTMLAttributes<HTMLInputElement> & { label?: string; error?: string }) {
  return (
    <div className="space-y-1.5 w-full">
      {label && <label className="block text-sm font-medium text-[#F8FAFC]">{label}</label>}
      <input
        {...props}
        className={`w-full px-4 py-2.5 bg-[#0F172A] border rounded-xl text-[#F8FAFC] placeholder-[#94A3B8] text-sm focus:outline-none focus:ring-2 focus:ring-[#FB923C] transition-all touch-manipulation ${
          error ? "border-red-500 focus:ring-red-500" : "border-[#64748B]/40 focus:border-[#FB923C]"
        } ${props.className || ""}`}
      />
      {error && <p className="text-xs text-red-400 mt-1 flex items-center gap-1"><AlertCircle className="w-3.5 h-3.5" />{error}</p>}
    </div>
  );
}

export function Select({
  label,
  options,
  error,
  ...props
}: React.SelectHTMLAttributes<HTMLSelectElement> & { label?: string; options: { label: string; value: string }[]; error?: string }) {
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

export function Badge({ status }: { status: string }) {
  const normalized = status.toLowerCase();
  let bg = "bg-amber-500/10 text-amber-400 border-amber-500/20";
  let Icon = Clock;
  const label = status.charAt(0).toUpperCase() + status.slice(1);

  if (["published", "approved", "active", "confirmed"].includes(normalized)) {
    bg = "bg-emerald-500/10 text-emerald-400 border-emerald-500/20";
    Icon = CheckCircle;
  } else if (["rejected", "cancelled", "deleted"].includes(normalized)) {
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
    <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/60 backdrop-blur-sm p-4 my-auto">
      <div className="bg-[#1E293B] border border-[#64748B]/30 rounded-2xl w-full max-w-lg overflow-hidden shadow-2xl flex flex-col max-h-[90vh]">
        <div className="px-6 py-4 border-b border-[#64748B]/20 flex items-center justify-between shrink-0">
          <h3 className="text-lg font-bold text-[#F8FAFC]">{title}</h3>
          <button
            onClick={onClose}
            className="p-1 rounded-xl text-[#94A3B8] hover:text-white hover:bg-white/10 active:scale-95 transition cursor-pointer touch-manipulation flex items-center justify-center w-8 h-8 text-xl font-bold leading-none"
            aria-label="Close modal"
          >
            &times;
          </button>
        </div>
        <div className="p-6 overflow-y-auto flex-1 custom-scrollbar">{children}</div>
      </div>
    </div>
  );
}
