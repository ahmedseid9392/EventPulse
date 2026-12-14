"use client";

import Link from "next/link";
import { usePathname, useRouter } from "next/navigation";
import { useAuth } from "@/context/AuthContext";
import {
  LayoutDashboard,
  CheckCircle,
  Users,
  Calendar,
  LogOut,
  Sparkles
} from "lucide-react";

export default function Sidebar() {
  const pathname = usePathname();
  const router = useRouter();
  const { logout } = useAuth();

  const handleLogout = async () => {
    await logout();
    router.push("/login");
  };

  const navItems = [
    { label: "Dashboard", href: "/", icon: LayoutDashboard },
    { label: "Event Requests", href: "/approvals", icon: CheckCircle },
    { label: "Manage Users", href: "/users", icon: Users },
    { label: "All Events", href: "/events", icon: Calendar },
  ];

  if (pathname === "/login") return null;

  return (
    <aside className="w-16 md:w-64 bg-[#1E2A44] border-r border-[#8B95AB]/20 flex flex-col justify-between h-screen sticky top-0 text-[#F2F0EB] p-3 md:p-5 transition-all shrink-0">
      <div>
        {/* Brand Header */}
        <div className="flex items-center gap-3 mb-8 px-1 md:px-2">
          <div className="p-2 bg-[#B84700] rounded-xl text-white shrink-0">
            <Sparkles className="w-5 h-5 md:w-6 md:h-6" />
          </div>
          <div className="hidden md:block">
            <h1 className="text-xl font-bold tracking-tight text-[#F2F0EB]">EventPulse</h1>
            <p className="text-xs text-[#FF9A52] font-semibold tracking-wider">ADMIN PORTAL</p>
          </div>
        </div>

        {/* Navigation Links */}
        <nav className="space-y-2">
          {navItems.map((item) => {
            const Icon = item.icon;
            const isActive = pathname === item.href;
            return (
              <Link
                key={item.href}
                href={item.href}
                className={`flex items-center gap-3 px-3 md:px-4 py-3 rounded-xl text-sm font-medium transition-all ${
                  isActive
                    ? "bg-[#B84700]/20 text-[#FF9A52] font-semibold border-l-4 border-[#B84700]"
                    : "text-[#A9B1C2] hover:text-white hover:bg-white/5"
                }`}
                title={item.label}
              >
                <Icon className={`w-5 h-5 shrink-0 ${isActive ? "text-[#FF9A52]" : "text-[#A9B1C2]"}`} />
                <span className="hidden md:inline">{item.label}</span>
              </Link>
            );
          })}
        </nav>
      </div>

      {/* Logout Action */}
      <div className="pt-4 border-t border-[#8B95AB]/20">
        <button
          onClick={handleLogout}
          className="flex items-center gap-3 w-full px-3 md:px-4 py-3 text-sm font-medium text-red-400 hover:bg-red-500/10 rounded-xl transition-all"
          title="Logout"
        >
          <LogOut className="w-5 h-5 text-red-400 shrink-0" />
          <span className="hidden md:inline">Logout</span>
        </button>
      </div>
    </aside>
  );
}
