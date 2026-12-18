"use client";

import React, { useEffect, useState } from "react";
import { collection, onSnapshot } from "firebase/firestore";
import { db } from "@/lib/firebase";
import { useAuth } from "@/context/AuthContext";
import { useRouter } from "next/navigation";
import Link from "next/link";
import { Calendar, Users, ArrowRight, ShieldCheck, UserCheck, TrendingUp, PieChart as PieIcon, Ticket } from "lucide-react";
import { PageHeader, Card } from "@/components/ui/UIComponents";
import {
  BarChart,
  Bar,
  XAxis,
  YAxis,
  Tooltip,
  ResponsiveContainer,
  PieChart,
  Pie,
  Cell,
  Legend,
} from "recharts";

export default function DashboardPage() {
  const { user, isAdmin, loading } = useAuth();
  const router = useRouter();

  const [totalApprovedEvents, setTotalApprovedEvents] = useState(0);
  const [totalUsers, setTotalUsers] = useState(0);
  const [totalBookings, setTotalBookings] = useState(0);
  const [pendingOrganizersCount, setPendingOrganizersCount] = useState(0);

  // Breakdown Data for Charts
  const [roleBreakdown, setRoleBreakdown] = useState<{ name: string; value: number }[]>([]);
  const [eventStatusBreakdown, setEventStatusBreakdown] = useState<{ name: string; count: number }[]>([]);

  useEffect(() => {
    if (!loading && (!user || !isAdmin)) {
      router.push("/login");
    }
  }, [user, isAdmin, loading, router]);

  useEffect(() => {
    if (!user || !isAdmin) return;

    const unsubEvents = onSnapshot(collection(db, "events"), (snapshot) => {
      let approved = 0;
      let other = 0;

      snapshot.forEach((docSnap) => {
        const data = docSnap.data();
        const status = (data.status || "approved").toLowerCase();
        if (status === "approved" || status === "published") approved++;
        else other++;
      });

      setTotalApprovedEvents(approved);
      setEventStatusBreakdown([
        { name: "Live Approved", count: approved },
        { name: "Other / Draft", count: other },
      ]);
    });

    const unsubBookings = onSnapshot(collection(db, "bookings"), (snapshot) => {
      let count = 0;
      snapshot.forEach((docSnap) => {
        const data = docSnap.data();
        if (data.status !== "cancelled") count++;
      });
      setTotalBookings(count);
    });

    const unsubUsers = onSnapshot(collection(db, "users"), (snapshot) => {
      setTotalUsers(snapshot.size);
      let attendees = 0;
      let organizers = 0;
      let admins = 0;
      let pendingOrgs = 0;

      snapshot.forEach((docSnap) => {
        const data = docSnap.data();
        const role = data.role || "Attendee";
        if (role === "admin") admins++;
        else if (role === "Organizer") {
          organizers++;
          if (data.isApproved !== true) pendingOrgs++;
        } else {
          attendees++;
        }
      });

      setPendingOrganizersCount(pendingOrgs);
      setRoleBreakdown([
        { name: "Attendees", value: attendees },
        { name: "Organizers", value: organizers },
        { name: "Admins", value: admins },
      ]);
    });

    return () => {
      unsubEvents();
      unsubBookings();
      unsubUsers();
    };
  }, [user, isAdmin]);

  if (loading) {
    return (
      <div className="min-h-screen flex items-center justify-center text-[#94A3B8]">
        Loading Admin Dashboard...
      </div>
    );
  }

  // Shades of core colors
  const PIE_COLORS = ["#FB923C", "#EA580C", "#1E293B"];

  return (
    <div className="space-y-8 max-w-7xl mx-auto">
      <PageHeader
        title="System Overview"
        subtitle="Real-time statistics, analytics charts, and operational metrics"
      />

      {/* Metrics Grid */}
      <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-4 gap-6">
        {/* Approved Events */}
        <Card className="flex flex-col justify-between p-6">
          <div className="flex items-center justify-between">
            <span className="text-xs font-semibold uppercase tracking-wider text-[#94A3B8]">
              Live Approved Events
            </span>
            <div className="p-2.5 bg-[#EA580C]/15 text-[#FB923C] rounded-xl">
              <Calendar className="w-5 h-5" />
            </div>
          </div>
          <div className="mt-4">
            <h2 className="text-3xl font-extrabold text-[#F8FAFC]">{totalApprovedEvents}</h2>
            <p className="text-xs text-emerald-400 font-medium mt-1">Active on Mobile App</p>
          </div>
        </Card>

        {/* Total Registered Users */}
        <Card className="flex flex-col justify-between p-6">
          <div className="flex items-center justify-between">
            <span className="text-xs font-semibold uppercase tracking-wider text-[#94A3B8]">
              Registered Users
            </span>
            <div className="p-2.5 bg-[#FB923C]/15 text-[#FB923C] rounded-xl">
              <Users className="w-5 h-5" />
            </div>
          </div>
          <div className="mt-4">
            <h2 className="text-3xl font-extrabold text-[#F8FAFC]">{totalUsers}</h2>
            <p className="text-xs text-[#FB923C] font-medium mt-1">Platform Accounts</p>
          </div>
        </Card>

        {/* Total Tickets Booked */}
        <Card className="flex flex-col justify-between p-6">
          <div className="flex items-center justify-between">
            <span className="text-xs font-semibold uppercase tracking-wider text-[#94A3B8]">
              Total Tickets Booked
            </span>
            <div className="p-2.5 bg-emerald-500/15 text-emerald-400 rounded-xl">
              <Ticket className="w-5 h-5" />
            </div>
          </div>
          <div className="mt-4">
            <h2 className="text-3xl font-extrabold text-[#F8FAFC]">{totalBookings}</h2>
            <p className="text-xs text-emerald-400 font-medium mt-1">Confirmed Passes</p>
          </div>
        </Card>

        {/* Pending Organizers */}
        <Card className="flex flex-col justify-between p-6">
          <div className="flex items-center justify-between">
            <span className="text-xs font-semibold uppercase tracking-wider text-[#94A3B8]">
              Pending Organizers
            </span>
            <div className="p-2.5 bg-[#EA580C]/15 text-[#FB923C] rounded-xl">
              <UserCheck className="w-5 h-5" />
            </div>
          </div>
          <div className="mt-4">
            <h2 className="text-3xl font-extrabold text-[#F8FAFC]">{pendingOrganizersCount}</h2>
            <p className="text-xs text-[#FB923C] font-medium mt-1">Verification Needed</p>
          </div>
        </Card>
      </div>

      {/* ANALYTICS CHARTS SECTION */}
      <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
        {/* Event Distribution Bar Chart */}
        <Card className="space-y-4 p-6">
          <div className="flex items-center justify-between border-b border-[#64748B]/20 pb-4">
            <div className="flex items-center gap-2">
              <TrendingUp className="w-5 h-5 text-[#FB923C]" />
              <h3 className="font-bold text-[#F8FAFC] text-lg">Event Status Distribution</h3>
            </div>
            <span className="text-xs text-[#94A3B8]">Database Counts</span>
          </div>
          <div className="h-64 w-full pt-2">
            <ResponsiveContainer width="100%" height="100%">
              <BarChart data={eventStatusBreakdown}>
                <XAxis dataKey="name" stroke="#64748B" fontSize={12} />
                <YAxis stroke="#64748B" fontSize={12} allowDecimals={false} />
                <Tooltip
                  contentStyle={{ backgroundColor: "#0F172A", borderColor: "#64748B", borderRadius: "12px", color: "#F8FAFC" }}
                />
                <Bar dataKey="count" fill="#EA580C" radius={[8, 8, 0, 0]} barSize={45} />
              </BarChart>
            </ResponsiveContainer>
          </div>
        </Card>

        {/* User Roles Pie Chart */}
        <Card className="space-y-4 p-6">
          <div className="flex items-center justify-between border-b border-[#64748B]/20 pb-4">
            <div className="flex items-center gap-2">
              <PieIcon className="w-5 h-5 text-[#FB923C]" />
              <h3 className="font-bold text-[#F8FAFC] text-lg">User Role Distribution</h3>
            </div>
            <span className="text-xs text-[#94A3B8]">Total: {totalUsers}</span>
          </div>
          <div className="h-64 w-full flex items-center justify-center">
            <ResponsiveContainer width="100%" height="100%">
              <PieChart>
                <Pie
                  data={roleBreakdown}
                  cx="50%"
                  cy="50%"
                  innerRadius={55}
                  outerRadius={80}
                  paddingAngle={5}
                  dataKey="value"
                >
                  {roleBreakdown.map((entry, index) => (
                    <Cell key={`cell-${index}`} fill={PIE_COLORS[index % PIE_COLORS.length]} />
                  ))}
                </Pie>
                <Tooltip
                  contentStyle={{ backgroundColor: "#0F172A", borderColor: "#64748B", borderRadius: "12px", color: "#F8FAFC" }}
                />
                <Legend formatter={(value) => <span className="text-xs text-[#94A3B8] font-medium">{value}</span>} />
              </PieChart>
            </ResponsiveContainer>
          </div>
        </Card>
      </div>

      {/* Quick Access Action Banners */}
      <div className="grid grid-cols-1 gap-6">
        <Link
          href="/users"
          className="bg-[#1E293B] hover:bg-[#1E293B]/80 active:bg-[#1E293B]/90 border border-[#64748B]/20 rounded-2xl p-6 transition group flex items-center justify-between cursor-pointer active:scale-[0.99] touch-manipulation select-none"
        >
          <div>
            <h3 className="text-lg font-bold text-[#F8FAFC] group-hover:text-[#FB923C] transition">
              Manage Users & Verification ({pendingOrganizersCount} Pending)
            </h3>
            <p className="text-sm text-[#94A3B8] mt-1">
              Verify organizer credentials or activate/deactivate user accounts
            </p>
          </div>
          <ArrowRight className="w-6 h-6 text-[#94A3B8] group-hover:text-[#FB923C] group-hover:translate-x-1 transition" />
        </Link>
      </div>

      {/* System Status Indicator */}
      <Card className="flex items-center gap-4 p-6">
        <div className="p-3 bg-emerald-500/15 text-emerald-400 rounded-xl">
          <ShieldCheck className="w-6 h-6" />
        </div>
        <div>
          <h4 className="font-semibold text-[#F8FAFC]">System Status Operational</h4>
          <p className="text-sm text-[#94A3B8]">
            Connected to Firestore backend database. All security rules active.
          </p>
        </div>
      </Card>
    </div>
  );
}
