"use client";

import Link from "next/link";
import { usePathname, useRouter } from "next/navigation";
import { useAuth } from "@/context/AuthContext";
import {
  LayoutDashboard,
  Users,
  Calendar,
  LogOut,
  UserCheck,
  Settings
} from "lucide-react";

export default function Sidebar() {
  const pathname = usePathname();
  const router = useRouter();
  const { logout, isAdmin, isOrganizer } = useAuth();

  const handleLogout = async () => {
    await logout();
    router.push("/login");
  };

  const adminNavItems = [
    { label: "Dashboard", href: "/", icon: LayoutDashboard },
    { label: "Manage Users", href: "/users", icon: Users },
    { label: "All Events", href: "/events", icon: Calendar },
    { label: "Settings", href: "/settings", icon: Settings },
  ];

  const organizerNavItems = [
    { label: "My Dashboard", href: "/organizer/dashboard", icon: LayoutDashboard },
    { label: "Attendee Management", href: "/organizer/attendees", icon: UserCheck },
    { label: "All Events", href: "/events", icon: Calendar },
  ];

  const navItems = isOrganizer && !isAdmin ? organizerNavItems : adminNavItems;

  if (pathname === "/login") return null;

  return (
    <aside className="w-16 md:w-64 bg-[#1E293B] border-r border-[#64748B]/20 flex flex-col justify-between h-screen sticky top-0 text-[#F8FAFC] p-3 md:p-5 transition-all shrink-0">
      <div>
        {/* Brand Header */}
        <div className="flex items-center gap-3 mb-8 px-1 md:px-2">
          <div className="p-1.5 bg-white rounded-xl text-white shrink-0 shadow-sm">
            <img src="/logo.png" alt="HahuEvents Logo" className="w-7 h-7 md:w-8 md:h-8 rounded-lg object-contain" />
          </div>
          <div className="hidden md:block">
            <h1 className="text-xl font-bold tracking-tight text-[#F8FAFC]">HahuEvents</h1>
            <p className="text-xs text-[#FB923C] font-semibold tracking-wider">
              {isOrganizer && !isAdmin ? "ORGANIZER PORTAL" : "ADMIN PORTAL"}
            </p>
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
                className={`flex items-center gap-3 px-3 md:px-4 py-3 rounded-xl text-sm font-medium transition-all cursor-pointer active:scale-[0.98] touch-manipulation select-none ${
                  isActive
                    ? "bg-[#EA580C]/20 text-[#FB923C] font-semibold border-l-4 border-[#EA580C]"
                    : "text-[#94A3B8] hover:text-white hover:bg-white/5"
                }`}
                title={item.label}
              >
                <Icon className={`w-5 h-5 shrink-0 ${isActive ? "text-[#FB923C]" : "text-[#94A3B8]"}`} />
                <span className="hidden md:inline">{item.label}</span>
              </Link>
            );
          })}
        </nav>
      </div>

      {/* Logout Action */}
      <div className="pt-4 border-t border-[#64748B]/20">
        <button
          onClick={handleLogout}
          className="flex items-center gap-3 w-full px-3 md:px-4 py-3 text-sm font-medium text-red-400 hover:bg-red-500/10 active:bg-red-500/20 rounded-xl transition-all cursor-pointer active:scale-[0.98] touch-manipulation select-none"
          title="Logout"
        >
          <LogOut className="w-5 h-5 text-red-400 shrink-0" />
          <span className="hidden md:inline">Logout</span>
        </button>
      </div>
    </aside>
  );
}
