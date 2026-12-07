"use client";

import React, { useEffect, useState } from "react";
import { collection, query, where, onSnapshot } from "firebase/firestore";
import { db } from "@/lib/firebase";
import { useAuth } from "@/context/AuthContext";
import { useRouter } from "next/navigation";
import Link from "next/link";
import { Calendar, Users, Clock, ArrowRight, ShieldCheck, UserCheck } from "lucide-react";

export default function DashboardPage() {
  const { user, isAdmin, loading } = useAuth();
  const router = useRouter();

  const [totalApprovedEvents, setTotalApprovedEvents] = useState(0);
  const [totalUsers, setTotalUsers] = useState(0);
  const [pendingEventsCount, setPendingEventsCount] = useState(0);
  const [pendingOrganizersCount, setPendingOrganizersCount] = useState(0);

  useEffect(() => {
    if (!loading && (!user || !isAdmin)) {
      router.push("/login");
    }
  }, [user, isAdmin, loading, router]);

  useEffect(() => {
    if (!user || !isAdmin) return;

    // Listen to Approved Events Count
    const approvedQ = query(collection(db, "events"), where("status", "==", "approved"));
    const unsubApproved = onSnapshot(approvedQ, (snapshot) => {
      setTotalApprovedEvents(snapshot.size);
    });

    // Listen to Pending Events Count
    const pendingQ = query(collection(db, "events"), where("status", "==", "pending"));
    const unsubPending = onSnapshot(pendingQ, (snapshot) => {
      setPendingEventsCount(snapshot.size);
    });

    // Listen to Total Users & Pending Organizers
    const usersQ = collection(db, "users");
    const unsubUsers = onSnapshot(usersQ, (snapshot) => {
      setTotalUsers(snapshot.size);
      let pendingOrgs = 0;
      snapshot.forEach((doc) => {
        const data = doc.data();
        if (data.role === "Organizer" && data.isApproved !== true) {
          pendingOrgs++;
        }
      });
      setPendingOrganizersCount(pendingOrgs);
    });

    return () => {
      unsubApproved();
      unsubPending();
      unsubUsers();
    };
  }, [user, isAdmin]);

  if (loading) {
    return (
      <div className="min-h-screen flex items-center justify-center text-zinc-400">
        Loading Admin Dashboard...
      </div>
    );
  }

  return (
    <div className="space-y-8">
      {/* Header */}
      <div>
        <h1 className="text-3xl font-bold text-white tracking-tight">System Overview</h1>
        <p className="text-zinc-400 mt-1">Real-time statistics and administrative status</p>
      </div>

      {/* Metrics Grid */}
      <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-4 gap-6">
        {/* Approved Events */}
        <div className="bg-[#1E1E1E] border border-zinc-800 rounded-2xl p-6 flex flex-col justify-between">
          <div className="flex items-center justify-between">
            <span className="text-xs font-semibold uppercase tracking-wider text-zinc-400">
              Live Approved Events
            </span>
            <div className="p-2.5 bg-[#D35400]/10 text-[#D35400] rounded-xl">
              <Calendar className="w-5 h-5" />
            </div>
          </div>
          <div className="mt-4">
            <h2 className="text-3xl font-extrabold text-white">{totalApprovedEvents}</h2>
            <p className="text-xs text-emerald-400 font-medium mt-1">Active on Mobile App</p>
          </div>
        </div>

        {/* Total Registered Users */}
        <div className="bg-[#1E1E1E] border border-zinc-800 rounded-2xl p-6 flex flex-col justify-between">
          <div className="flex items-center justify-between">
            <span className="text-xs font-semibold uppercase tracking-wider text-zinc-400">
              Registered Users
            </span>
            <div className="p-2.5 bg-blue-500/10 text-blue-400 rounded-xl">
              <Users className="w-5 h-5" />
            </div>
          </div>
          <div className="mt-4">
            <h2 className="text-3xl font-extrabold text-white">{totalUsers}</h2>
            <p className="text-xs text-blue-400 font-medium mt-1">Platform Accounts</p>
          </div>
        </div>

        {/* Pending Event Approvals */}
        <div className="bg-[#1E1E1E] border border-zinc-800 rounded-2xl p-6 flex flex-col justify-between">
          <div className="flex items-center justify-between">
            <span className="text-xs font-semibold uppercase tracking-wider text-zinc-400">
              Pending Event Requests
            </span>
            <div className="p-2.5 bg-amber-500/10 text-amber-400 rounded-xl">
              <Clock className="w-5 h-5" />
            </div>
          </div>
          <div className="mt-4">
            <h2 className="text-3xl font-extrabold text-white">{pendingEventsCount}</h2>
            <p className="text-xs text-amber-400 font-medium mt-1">Review Needed</p>
          </div>
        </div>

        {/* Pending Organizers */}
        <div className="bg-[#1E1E1E] border border-zinc-800 rounded-2xl p-6 flex flex-col justify-between">
          <div className="flex items-center justify-between">
            <span className="text-xs font-semibold uppercase tracking-wider text-zinc-400">
              Pending Organizers
            </span>
            <div className="p-2.5 bg-purple-500/10 text-purple-400 rounded-xl">
              <UserCheck className="w-5 h-5" />
            </div>
          </div>
          <div className="mt-4">
            <h2 className="text-3xl font-extrabold text-white">{pendingOrganizersCount}</h2>
            <p className="text-xs text-purple-400 font-medium mt-1">Verification Needed</p>
          </div>
        </div>
      </div>

      {/* Quick Access Action Banners */}
      <div className="grid grid-cols-1 md:grid-cols-2 gap-6">
        <Link
          href="/approvals"
          className="bg-[#1E1E1E] hover:bg-zinc-800/80 border border-zinc-800 rounded-2xl p-6 transition group flex items-center justify-between"
        >
          <div>
            <h3 className="text-lg font-bold text-white group-hover:text-[#D35400] transition">
              Review Event Requests ({pendingEventsCount})
            </h3>
            <p className="text-sm text-zinc-400 mt-1">
              Approve or reject event submissions from organizers
            </p>
          </div>
          <ArrowRight className="w-6 h-6 text-zinc-400 group-hover:text-[#D35400] group-hover:translate-x-1 transition" />
        </Link>

        <Link
          href="/users"
          className="bg-[#1E1E1E] hover:bg-zinc-800/80 border border-zinc-800 rounded-2xl p-6 transition group flex items-center justify-between"
        >
          <div>
            <h3 className="text-lg font-bold text-white group-hover:text-purple-400 transition">
              Manage Users & Verification ({pendingOrganizersCount} Pending)
            </h3>
            <p className="text-sm text-zinc-400 mt-1">
              Verify organizer credentials or manage user accounts
            </p>
          </div>
          <ArrowRight className="w-6 h-6 text-zinc-400 group-hover:text-purple-400 group-hover:translate-x-1 transition" />
        </Link>
      </div>

      {/* System Status Indicator */}
      <div className="bg-[#1E1E1E] border border-zinc-800 rounded-2xl p-6 flex items-center gap-4">
        <div className="p-3 bg-emerald-500/10 text-emerald-400 rounded-xl">
          <ShieldCheck className="w-6 h-6" />
        </div>
        <div>
          <h4 className="font-semibold text-white">System Status Operational</h4>
          <p className="text-sm text-zinc-400">
            Connected to Firestore backend database. All security rules active.
          </p>
        </div>
      </div>
    </div>
  );
}
