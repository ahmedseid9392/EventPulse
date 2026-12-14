"use client";

import React, { useEffect, useState } from "react";
import { collection, onSnapshot } from "firebase/firestore";
import { db } from "@/lib/firebase";
import { useAuth } from "@/context/AuthContext";
import { useRouter } from "next/navigation";
import Link from "next/link";
import { Calendar, Users, Clock, ArrowRight, ShieldCheck, UserCheck, TrendingUp, PieChart as PieIcon } from "lucide-react";
import { PageHeader, Card, Badge } from "@/components/ui/UIComponents";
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
  const [pendingEventsCount, setPendingEventsCount] = useState(0);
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
      let pending = 0;
      let other = 0;

      snapshot.forEach((docSnap) => {
        const data = docSnap.data();
        const status = (data.status || "approved").toLowerCase();
        if (status === "approved" || status === "published") approved++;
        else if (status === "pending") pending++;
        else other++;
      });

      setTotalApprovedEvents(approved);
      setPendingEventsCount(pending);
      setEventStatusBreakdown([
        { name: "Live Approved", count: approved },
        { name: "Pending Review", count: pending },
        { name: "Other / Draft", count: other },
      ]);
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
      unsubUsers();
    };
  }, [user, isAdmin]);

  if (loading) {
    return (
      <div className="min-h-screen flex items-center justify-center text-[#A9B1C2]">
        Loading Admin Dashboard...
      </div>
    );
  }

  // Shades of our 3 core colors
  const PIE_COLORS = ["#FF9A52", "#B84700", "#1E2A44"];

  return (
    <div className="space-y-8">
      <PageHeader
        title="System Overview"
        subtitle="Real-time statistics, analytics charts, and operational metrics"
      />

      {/* Metrics Grid */}
      <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-4 gap-6">
        {/* Approved Events */}
        <Card className="flex flex-col justify-between">
          <div className="flex items-center justify-between">
            <span className="text-xs font-semibold uppercase tracking-wider text-[#A9B1C2]">
              Live Approved Events
            </span>
            <div className="p-2.5 bg-[#B84700]/15 text-[#FF9A52] rounded-xl">
              <Calendar className="w-5 h-5" />
            </div>
          </div>
          <div className="mt-4">
            <h2 className="text-3xl font-extrabold text-[#F2F0EB]">{totalApprovedEvents}</h2>
            <p className="text-xs text-emerald-400 font-medium mt-1">Active on Mobile App</p>
          </div>
        </Card>

        {/* Total Registered Users */}
        <Card className="flex flex-col justify-between">
          <div className="flex items-center justify-between">
            <span className="text-xs font-semibold uppercase tracking-wider text-[#A9B1C2]">
              Registered Users
            </span>
            <div className="p-2.5 bg-[#FF9A52]/15 text-[#FF9A52] rounded-xl">
              <Users className="w-5 h-5" />
            </div>
          </div>
          <div className="mt-4">
            <h2 className="text-3xl font-extrabold text-[#F2F0EB]">{totalUsers}</h2>
            <p className="text-xs text-[#FF9A52] font-medium mt-1">Platform Accounts</p>
          </div>
        </Card>

        {/* Pending Event Approvals */}
        <Card className="flex flex-col justify-between">
          <div className="flex items-center justify-between">
            <span className="text-xs font-semibold uppercase tracking-wider text-[#A9B1C2]">
              Pending Event Requests
            </span>
            <div className="p-2.5 bg-amber-500/15 text-amber-400 rounded-xl">
              <Clock className="w-5 h-5" />
            </div>
          </div>
          <div className="mt-4">
            <h2 className="text-3xl font-extrabold text-[#F2F0EB]">{pendingEventsCount}</h2>
            <p className="text-xs text-amber-400 font-medium mt-1">Review Needed</p>
          </div>
        </Card>

        {/* Pending Organizers */}
        <Card className="flex flex-col justify-between">
          <div className="flex items-center justify-between">
            <span className="text-xs font-semibold uppercase tracking-wider text-[#A9B1C2]">
              Pending Organizers
            </span>
            <div className="p-2.5 bg-[#B84700]/15 text-[#FF9A52] rounded-xl">
              <UserCheck className="w-5 h-5" />
            </div>
          </div>
          <div className="mt-4">
            <h2 className="text-3xl font-extrabold text-[#F2F0EB]">{pendingOrganizersCount}</h2>
            <p className="text-xs text-[#FF9A52] font-medium mt-1">Verification Needed</p>
          </div>
        </Card>
      </div>

      {/* ANALYTICS CHARTS SECTION */}
      <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
        {/* Event Distribution Bar Chart */}
        <Card className="space-y-4">
          <div className="flex items-center justify-between border-b border-[#8B95AB]/20 pb-4">
            <div className="flex items-center gap-2">
              <TrendingUp className="w-5 h-5 text-[#FF9A52]" />
              <h3 className="font-bold text-[#F2F0EB] text-lg">Event Status Distribution</h3>
            </div>
            <span className="text-xs text-[#A9B1C2]">Database Counts</span>
          </div>
          <div className="h-64 w-full pt-2">
            <ResponsiveContainer width="100%" height="100%">
              <BarChart data={eventStatusBreakdown}>
                <XAxis dataKey="name" stroke="#8B95AB" fontSize={12} />
                <YAxis stroke="#8B95AB" fontSize={12} allowDecimals={false} />
                <Tooltip
                  contentStyle={{ backgroundColor: "#121826", borderColor: "#8B95AB", borderRadius: "12px", color: "#F2F0EB" }}
                />
                <Bar dataKey="count" fill="#B84700" radius={[8, 8, 0, 0]} barSize={45} />
              </BarChart>
            </ResponsiveContainer>
          </div>
        </Card>

        {/* User Roles Pie Chart */}
        <Card className="space-y-4">
          <div className="flex items-center justify-between border-b border-[#8B95AB]/20 pb-4">
            <div className="flex items-center gap-2">
              <PieIcon className="w-5 h-5 text-[#FF9A52]" />
              <h3 className="font-bold text-[#F2F0EB] text-lg">User Role Distribution</h3>
            </div>
            <span className="text-xs text-[#A9B1C2]">Total: {totalUsers}</span>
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
                  contentStyle={{ backgroundColor: "#121826", borderColor: "#8B95AB", borderRadius: "12px", color: "#F2F0EB" }}
                />
                <Legend formatter={(value) => <span className="text-xs text-[#A9B1C2] font-medium">{value}</span>} />
              </PieChart>
            </ResponsiveContainer>
          </div>
        </Card>
      </div>

      {/* Quick Access Action Banners */}
      <div className="grid grid-cols-1 md:grid-cols-2 gap-6">
        <Link
          href="/approvals"
          className="bg-[#1E2A44] hover:bg-[#1E2A44]/80 border border-[#8B95AB]/20 rounded-2xl p-6 transition group flex items-center justify-between"
        >
          <div>
            <h3 className="text-lg font-bold text-[#F2F0EB] group-hover:text-[#FF9A52] transition">
              Review Event Requests ({pendingEventsCount})
            </h3>
            <p className="text-sm text-[#A9B1C2] mt-1">
              Approve or reject event submissions from organizers
            </p>
          </div>
          <ArrowRight className="w-6 h-6 text-[#A9B1C2] group-hover:text-[#FF9A52] group-hover:translate-x-1 transition" />
        </Link>

        <Link
          href="/users"
          className="bg-[#1E2A44] hover:bg-[#1E2A44]/80 border border-[#8B95AB]/20 rounded-2xl p-6 transition group flex items-center justify-between"
        >
          <div>
            <h3 className="text-lg font-bold text-[#F2F0EB] group-hover:text-[#FF9A52] transition">
              Manage Users & Verification ({pendingOrganizersCount} Pending)
            </h3>
            <p className="text-sm text-[#A9B1C2] mt-1">
              Verify organizer credentials or manage user accounts
            </p>
          </div>
          <ArrowRight className="w-6 h-6 text-[#A9B1C2] group-hover:text-[#FF9A52] group-hover:translate-x-1 transition" />
        </Link>
      </div>

      {/* System Status Indicator */}
      <Card className="flex items-center gap-4">
        <div className="p-3 bg-emerald-500/15 text-emerald-400 rounded-xl">
          <ShieldCheck className="w-6 h-6" />
        </div>
        <div>
          <h4 className="font-semibold text-[#F2F0EB]">System Status Operational</h4>
          <p className="text-sm text-[#A9B1C2]">
            Connected to Firestore backend database. All security rules active.
          </p>
        </div>
      </Card>
    </div>
  );
}
