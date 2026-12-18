"use client";

import React, { useEffect, useState } from "react";
import { collection, query, where, onSnapshot } from "firebase/firestore";
import { db } from "@/lib/firebase";
import { useAuth } from "@/context/AuthContext";
import { useRouter } from "next/navigation";
import { Users, UserCheck, Ticket, CheckCircle2, Clock, XCircle } from "lucide-react";
import { PageHeader, Card, StatCard, Input, Select, Badge } from "@/components/ui/UIComponents";

interface BookingItem {
  bookingId: string;
  eventId?: string;
  eventTitle?: string;
  userId?: string;
  price?: string;
  status?: string;
  ticketNumber?: string;
  checkedIn?: boolean;
  checkedInAt?: number;
  bookingDate?: number;
}

interface UserMap {
  [uid: string]: {
    fullName?: string;
    email?: string;
    phone?: string;
  };
}

interface EventMap {
  [eventId: string]: string;
}

export default function AttendeeManagementPage() {
  const { user, isOrganizer, isAdmin, loading } = useAuth();
  const router = useRouter();

  const [bookings, setBookings] = useState<BookingItem[]>([]);
  const [usersMap, setUsersMap] = useState<UserMap>({});
  const [eventsMap, setEventsMap] = useState<EventMap>({});

  const [searchTerm, setSearchTerm] = useState("");
  const [selectedEventId, setSelectedEventId] = useState("ALL");
  const [statusFilter, setStatusFilter] = useState("ALL");

  useEffect(() => {
    if (!loading && (!user || (!isOrganizer && !isAdmin))) {
      router.push("/login");
    }
  }, [user, isOrganizer, isAdmin, loading, router]);

  // Fetch organizer's events mapping
  useEffect(() => {
    if (!user) return;

    const q = query(collection(db, "events"), where("organizerId", "==", user.uid));
    const unsubEvents = onSnapshot(q, (snapshot) => {
      const map: EventMap = {};
      snapshot.forEach((docSnap) => {
        map[docSnap.id] = docSnap.data().title || "Untitled Event";
      });
      setEventsMap(map);
    });

    return () => unsubEvents();
  }, [user]);

  // Fetch users mapping
  useEffect(() => {
    if (!user) return;

    const unsubUsers = onSnapshot(collection(db, "users"), (snapshot) => {
      const map: UserMap = {};
      snapshot.forEach((docSnap) => {
        map[docSnap.id] = docSnap.data() as UserMap[string];
      });
      setUsersMap(map);
    });

    return () => unsubUsers();
  }, [user]);

  // Fetch bookings for organizer's events
  useEffect(() => {
    if (!user) return;

    const unsubBookings = onSnapshot(collection(db, "bookings"), (snapshot) => {
      const list: BookingItem[] = [];
      snapshot.forEach((docSnap) => {
        const data = docSnap.data();
        if (data.organizerId === user.uid) {
          list.push({ bookingId: docSnap.id, ...data });
        }
      });
      setBookings(list);
    });

    return () => unsubBookings();
  }, [user]);

  const totalAttendees = bookings.filter((b) => b.status !== "cancelled").length;
  const totalCheckedIn = bookings.filter((b) => b.checkedIn && b.status !== "cancelled").length;
  const pendingCheckIn = totalAttendees - totalCheckedIn;

  const filteredBookings = bookings.filter((b) => {
    // Event filter
    if (selectedEventId !== "ALL" && b.eventId !== selectedEventId) return false;

    // Status filter
    if (statusFilter === "CHECKED_IN" && !b.checkedIn) return false;
    if (statusFilter === "PENDING" && (b.checkedIn || b.status === "cancelled")) return false;
    if (statusFilter === "CANCELLED" && b.status !== "cancelled") return false;

    // Search filter
    const term = searchTerm.toLowerCase();
    const attendeeUser = usersMap[b.userId || ""] || {};
    const name = (attendeeUser.fullName || "").toLowerCase();
    const email = (attendeeUser.email || "").toLowerCase();
    const ticketId = (b.bookingId || "").toLowerCase();
    const eventTitle = (b.eventTitle || eventsMap[b.eventId || ""] || "").toLowerCase();

    return name.includes(term) || email.includes(term) || ticketId.includes(term) || eventTitle.includes(term);
  });

  return (
    <div className="mx-auto max-w-7xl space-y-8">
      <PageHeader
        title="Attendee Management"
        subtitle="Track registered attendees, ticket validation status, and live check-in logs"
      />

      {/* Metrics Row */}
      <div className="grid grid-cols-1 sm:grid-cols-3 gap-5">
        <StatCard
          title="Total Registered Attendees"
          value={totalAttendees}
          subtitle="Across all your managed events"
          icon={Users}
          color="#3B82F6"
        />
        <StatCard
          title="Checked-In Attendees"
          value={totalCheckedIn}
          subtitle="Scanned & verified tickets"
          icon={UserCheck}
          color="#10B981"
        />
        <StatCard
          title="Pending Check-Ins"
          value={pendingCheckIn}
          subtitle="Tickets awaiting entry"
          icon={Clock}
          color="#F59E0B"
        />
      </div>

      {/* Attendees Table Card */}
      <Card className="space-y-5 p-4 sm:space-y-6 sm:p-6">
        <div className="flex flex-col md:flex-row md:items-center justify-between gap-4 border-b border-[#64748B]/20 pb-4">
          <div>
            <h2 className="text-xl font-bold text-[#F8FAFC]">Attendee Passes & Verification</h2>
            <p className="text-xs text-[#94A3B8] mt-0.5">Filter by event, status, or search attendee details</p>
          </div>

          <div className="flex flex-wrap items-center gap-3 w-full md:w-auto">
            {/* Event Selector */}
            <div className="w-full sm:w-48">
              <Select
                value={selectedEventId}
                onChange={(e) => setSelectedEventId(e.target.value)}
                options={[
                  { label: "All Events", value: "ALL" },
                  ...Object.entries(eventsMap).map(([id, title]) => ({
                    label: title,
                    value: id,
                  })),
                ]}
              />
            </div>

            {/* Status Filter */}
            <div className="w-full sm:w-40">
              <Select
                value={statusFilter}
                onChange={(e) => setStatusFilter(e.target.value)}
                options={[
                  { label: "All Statuses", value: "ALL" },
                  { label: "Checked In", value: "CHECKED_IN" },
                  { label: "Pending Entry", value: "PENDING" },
                  { label: "Cancelled", value: "CANCELLED" },
                ]}
              />
            </div>

            {/* Search Bar */}
            <div className="w-full sm:w-60">
              <Input
                placeholder="Search name, email, ticket ID..."
                value={searchTerm}
                onChange={(e) => setSearchTerm(e.target.value)}
              />
            </div>
          </div>
        </div>

        {/* Table */}
        <div className="overflow-x-auto">
          <table className="w-full text-left border-collapse min-w-[750px]">
            <thead>
              <tr className="border-b border-[#64748B]/20 text-[#94A3B8] text-xs uppercase tracking-wider">
                <th className="py-3 px-4">Attendee Info</th>
                <th className="py-3 px-4">Event</th>
                <th className="py-3 px-4">Ticket ID</th>
                <th className="py-3 px-4">Check-In Status</th>
                <th className="py-3 px-4 text-right">Check-In Time</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-[#64748B]/10 text-sm">
              {filteredBookings.length === 0 ? (
                <tr>
                  <td colSpan={5} className="text-center py-8 text-[#94A3B8]">
                    No attendee records found matching your filters.
                  </td>
                </tr>
              ) : (
                filteredBookings.map((booking) => {
                  const attendee = usersMap[booking.userId || ""] || {};
                  const eventTitle = booking.eventTitle || eventsMap[booking.eventId || ""] || "Unknown Event";

                  return (
                    <tr key={booking.bookingId} className="hover:bg-white/5 transition">
                      <td className="py-4 px-4">
                        <div className="flex items-center gap-3">
                          <div className="w-9 h-9 rounded-full bg-slate-700 flex items-center justify-center text-white font-bold text-xs uppercase">
                            {(attendee.fullName || "A").charAt(0)}
                          </div>
                          <div>
                            <p className="font-semibold text-[#F8FAFC]">{attendee.fullName || "Guest Attendee"}</p>
                            <p className="break-all text-xs text-[#94A3B8]">{attendee.email || "No email provided"}</p>
                          </div>
                        </div>
                      </td>

                      <td className="py-4 px-4 text-[#F8FAFC] font-medium max-w-[200px] truncate">
                        {eventTitle}
                      </td>

                      <td className="py-4 px-4 font-mono text-xs text-[#FB923C] font-semibold">
                        {booking.ticketNumber || booking.bookingId.substring(0, 8).toUpperCase()}
                      </td>

                      <td className="py-4 px-4">
                        {booking.status === "cancelled" ? (
                          <Badge variant="danger">Cancelled</Badge>
                        ) : booking.checkedIn ? (
                          <Badge variant="success">Checked In</Badge>
                        ) : (
                          <Badge variant="warning">Pending Entry</Badge>
                        )}
                      </td>

                      <td className="py-4 px-4 text-right text-[#94A3B8] text-xs">
                        {booking.checkedInAt ? (
                          new Date(booking.checkedInAt).toLocaleString()
                        ) : (
                          <span className="text-slate-500">—</span>
                        )}
                      </td>
                    </tr>
                  );
                })
              )}
            </tbody>
          </table>
        </div>
      </Card>
    </div>
  );
}
