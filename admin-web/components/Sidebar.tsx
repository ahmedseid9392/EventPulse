"use client";

import React, { useEffect, useState } from "react";
import Link from "next/link";
import { usePathname, useRouter } from "next/navigation";
import { useAuth } from "@/context/AuthContext";
import { collection, onSnapshot, doc, deleteDoc, updateDoc } from "firebase/firestore";
import { db } from "@/lib/firebase";
import {
  LayoutDashboard,
  Users,
  Calendar,
  LogOut,
  UserCheck,
  Settings,
  Bell,
  Sun,
  Moon,
  Trash2,
  CheckCircle2,
  Info
} from "lucide-react";
import { Modal } from "@/components/ui/UIComponents";

interface WebNotification {
  id: string;
  title: string;
  message: string;
  type?: string;
  timestamp?: number;
  isRead?: boolean;
}

export default function Sidebar() {
  const pathname = usePathname();
  const router = useRouter();
  const { user, logout, isAdmin, isOrganizer } = useAuth();

  const [theme, setTheme] = useState<"dark" | "light">("dark");
  const [notifications, setNotifications] = useState<WebNotification[]>([]);
  const [showNotifModal, setShowNotifModal] = useState(false);

  useEffect(() => {
    const savedTheme = (localStorage.getItem("theme") as "dark" | "light") || "dark";
    setTheme(savedTheme);
    if (savedTheme === "light") {
      document.documentElement.classList.add("light");
    } else {
      document.documentElement.classList.remove("light");
    }
  }, []);

  const toggleTheme = () => {
    const nextTheme = theme === "dark" ? "light" : "dark";
    setTheme(nextTheme);
    localStorage.setItem("theme", nextTheme);
    if (nextTheme === "light") {
      document.documentElement.classList.add("light");
    } else {
      document.documentElement.classList.remove("light");
    }
  };

  // Listen to Firestore Notifications for logged in web user
  useEffect(() => {
    if (!user) return;

    const unsub = onSnapshot(collection(db, "users", user.uid, "notifications"), (snapshot) => {
      const list: WebNotification[] = [];
      snapshot.forEach((docSnap) => {
        list.push({ id: docSnap.id, ...docSnap.data() } as WebNotification);
      });
      list.sort((a, b) => (b.timestamp || 0) - (a.timestamp || 0));
      setNotifications(list);
    });

    return () => unsub();
  }, [user]);

  const hasUnread = notifications.some((n) => !n.isRead);

  const handleLogout = async () => {
    await logout();
    router.push("/login");
  };

  const handleDeleteNotif = async (notifId: string) => {
    if (!user) return;
    try {
      await deleteDoc(doc(db, "users", user.uid, "notifications", notifId));
    } catch (err) {
      console.error("Error deleting notification:", err);
    }
  };

  const handleMarkAllRead = async () => {
    if (!user) return;
    try {
      notifications.forEach(async (n) => {
        if (!n.isRead) {
          await updateDoc(doc(db, "users", user.uid, "notifications", n.id), { isRead: true });
        }
      });
    } catch (err) {
      console.error("Error updating notifications:", err);
    }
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
    <>
      <aside className="fixed inset-x-0 bottom-0 z-40 flex h-16 flex-row items-center justify-between border-t border-[#64748B]/20 bg-[#1E293B] p-2 text-[#F8FAFC] md:sticky md:top-0 md:h-dvh md:w-64 md:flex-col md:items-stretch md:border-r md:border-t-0 md:p-5 md:shrink-0">
        <div className="flex w-full items-center md:block">
          {/* Brand Header */}
          <div className="hidden items-center justify-between gap-2 px-1 md:mb-8 md:flex md:px-2">
            <div className="flex items-center gap-3">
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

            {/* Notification Bell Icon */}
            <button
              onClick={() => {
                setShowNotifModal(true);
                handleMarkAllRead();
              }}
              className="relative p-2 rounded-xl text-[#94A3B8] hover:text-white hover:bg-white/10 transition cursor-pointer"
              title="In-App Notifications"
            >
              <Bell className="w-5 h-5" />
              {hasUnread && (
                <span className="absolute top-1.5 right-1.5 w-2.5 h-2.5 bg-red-500 rounded-full animate-pulse" />
              )}
            </button>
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

        {/* Sidebar Footer: Theme Toggle & Logout */}
        <div className="flex flex-col gap-2 border-l border-[#64748B]/20 pl-1 md:border-l-0 md:border-t md:pl-0 md:pt-4">
          <button
            onClick={toggleTheme}
            className="flex items-center justify-center gap-3 rounded-xl px-3 py-2.5 text-sm font-medium text-[#94A3B8] hover:text-white transition-all cursor-pointer hover:bg-white/5 md:w-full md:justify-start md:px-4 md:py-2.5"
            title="Toggle Light / Dark Mode"
          >
            {theme === "dark" ? <Sun className="w-5 h-5 text-amber-400 shrink-0" /> : <Moon className="w-5 h-5 text-indigo-400 shrink-0" />}
            <span className="hidden md:inline">{theme === "dark" ? "Light Mode" : "Dark Mode"}</span>
          </button>

          <button
            onClick={handleLogout}
            className="flex items-center justify-center gap-3 rounded-xl px-3 py-2.5 text-sm font-medium text-red-400 transition-all cursor-pointer active:scale-[0.98] touch-manipulation select-none hover:bg-red-500/10 active:bg-red-500/20 md:w-full md:justify-start md:px-4 md:py-2.5"
            title="Logout"
          >
            <LogOut className="w-5 h-5 text-red-400 shrink-0" />
            <span className="hidden md:inline">Logout</span>
          </button>
        </div>
      </aside>

      {/* WEB NOTIFICATIONS MODAL */}
      <Modal
        isOpen={showNotifModal}
        onClose={() => setShowNotifModal(false)}
        title="Web In-App Notifications"
      >
        <div className="space-y-4 max-h-[420px] overflow-y-auto pr-1">
          {notifications.length === 0 ? (
            <div className="text-center py-8 text-[#94A3B8] text-sm">
              No notifications yet. You are all caught up!
            </div>
          ) : (
            notifications.map((n) => (
              <div
                key={n.id}
                className="p-4 bg-slate-900/60 border border-[#64748B]/20 rounded-xl flex items-start justify-between gap-3"
              >
                <div className="flex items-start gap-3">
                  <div className="p-2 bg-[#EA580C]/20 text-[#FB923C] rounded-lg shrink-0 mt-0.5">
                    {n.type === "APPROVAL" ? (
                      <CheckCircle2 className="w-4 h-4 text-emerald-400" />
                    ) : (
                      <Info className="w-4 h-4 text-[#FB923C]" />
                    )}
                  </div>
                  <div>
                    <h4 className="font-bold text-[#F8FAFC] text-sm">{n.title}</h4>
                    <p className="text-xs text-[#94A3B8] mt-0.5 leading-relaxed">{n.message}</p>
                    {n.timestamp && (
                      <span className="text-[10px] text-[#64748B] block mt-1">
                        {new Date(n.timestamp).toLocaleString()}
                      </span>
                    )}
                  </div>
                </div>

                <button
                  onClick={() => handleDeleteNotif(n.id)}
                  className="p-1.5 text-red-400 hover:bg-red-500/10 rounded-lg transition shrink-0"
                  title="Delete Notification"
                >
                  <Trash2 className="w-4 h-4" />
                </button>
              </div>
            ))
          )}
        </div>
      </Modal>
    </>
  );
}
