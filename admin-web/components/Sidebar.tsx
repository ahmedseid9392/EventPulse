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
    { label: "Dashboard", shortLabel: "Home", href: "/", icon: LayoutDashboard },
    { label: "Manage Users", shortLabel: "Users", href: "/users", icon: Users },
    { label: "All Events", shortLabel: "Events", href: "/events", icon: Calendar },
    { label: "Settings", shortLabel: "Settings", href: "/settings", icon: Settings },
  ];

  const organizerNavItems = [
    { label: "My Dashboard", shortLabel: "Home", href: "/organizer/dashboard", icon: LayoutDashboard },
    { label: "Attendee Management", shortLabel: "Attendees", href: "/organizer/attendees", icon: UserCheck },
    { label: "All Events", shortLabel: "Events", href: "/events", icon: Calendar },
  ];

  const navItems = isOrganizer && !isAdmin ? organizerNavItems : adminNavItems;

  if (pathname === "/login") return null;

  return (
    <aside className="fixed inset-x-0 bottom-0 z-40 flex h-16 flex-row items-center justify-between border-t border-[#64748B]/20 bg-[#1E293B] p-2 text-[#F8FAFC] md:sticky md:top-0 md:h-dvh md:w-64 md:flex-col md:items-stretch md:border-r md:border-t-0 md:p-5 md:shrink-0">
      <div className="flex w-full items-center md:block">
        {/* Brand Header */}
        <div className="hidden items-center gap-3 px-1 md:mb-8 md:flex md:px-2">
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
        <nav className="flex w-full flex-row justify-around gap-1 md:flex-col md:space-y-2">
          {navItems.map((item) => {
            const Icon = item.icon;
            const isActive = pathname === item.href;
            return (
              <Link
                key={item.href}
                href={item.href}
                className={`flex min-w-0 flex-1 flex-col items-center justify-center gap-1 rounded-xl border-b-2 px-1 py-2 text-[10px] font-medium leading-none transition-all cursor-pointer active:scale-[0.98] touch-manipulation select-none sm:text-xs md:flex-none md:flex-row md:justify-start md:gap-3 md:border-b-0 md:border-l-4 md:px-4 md:py-3 md:text-sm md:leading-normal ${
                  isActive
                    ? "border-[#EA580C] bg-[#EA580C]/20 font-semibold text-[#FB923C]"
                    : "border-transparent text-[#94A3B8] hover:bg-white/5 hover:text-white"
                }`}
                title={item.label}
              >
                <Icon className={`h-5 w-5 shrink-0 ${isActive ? "text-[#FB923C]" : "text-[#94A3B8]"}`} />
                <span className="md:hidden">{item.shortLabel}</span>
                <span className="hidden md:inline">{item.label}</span>
              </Link>
            );
          })}
        </nav>
      </div>

      {/* Logout Action */}
      <div className="border-l border-[#64748B]/20 pl-1 md:border-l-0 md:border-t md:pl-0 md:pt-4">
        <button
          onClick={handleLogout}
          className="flex items-center justify-center gap-3 rounded-xl px-3 py-2.5 text-sm font-medium text-red-400 transition-all cursor-pointer active:scale-[0.98] touch-manipulation select-none hover:bg-red-500/10 active:bg-red-500/20 md:w-full md:justify-start md:px-4 md:py-3"
          title="Logout"
        >
          <LogOut className="w-5 h-5 text-red-400 shrink-0" />
          <span className="hidden md:inline">Logout</span>
        </button>
      </div>
    </aside>
  );
}
