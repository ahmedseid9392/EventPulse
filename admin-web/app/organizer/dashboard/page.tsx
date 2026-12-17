"use client";

import React, { useEffect, useState } from "react";
import { collection, query, where, onSnapshot, doc, deleteDoc } from "firebase/firestore";
import { db } from "@/lib/firebase";
import { useAuth } from "@/context/AuthContext";
import { useRouter } from "next/navigation";
import { Calendar, Users, Ticket, DollarSign, Eye, Trash2, AlertCircle } from "lucide-react";
import { PageHeader, Card, StatCard, Button, Input, Badge, Modal } from "@/components/ui/UIComponents";

interface EventItem {
  id: string;
  title?: string;
  description?: string;
  location?: string;
  date?: string;
  time?: string;
  imageUrl?: string;
  price?: string;
  status?: string;
  organizerId?: string;
  capacity?: string;
}

interface BookingItem {
  bookingId?: string;
  eventId?: string;
  price?: string;
  status?: string;
}

export default function OrganizerDashboardPage() {
  const { user, isOrganizer, isAdmin, loading } = useAuth();
  const router = useRouter();

  const [myEvents, setMyEvents] = useState<EventItem[]>([]);
  const [myBookings, setMyBookings] = useState<BookingItem[]>([]);
  const [searchTerm, setSearchTerm] = useState("");
  const [deleteModalEvent, setDeleteModalEvent] = useState<EventItem | null>(null);
  const [deleteError, setDeleteError] = useState<string | null>(null);

  useEffect(() => {
    if (!loading && (!user || (!isOrganizer && !isAdmin))) {
      router.push("/login");
    }
  }, [user, isOrganizer, isAdmin, loading, router]);

  // Fetch organizer's events
  useEffect(() => {
    if (!user) return;

    const q = query(collection(db, "events"), where("organizerId", "==", user.uid));
    const unsubscribe = onSnapshot(q, (snapshot) => {
      const list: EventItem[] = [];
      snapshot.forEach((docSnap) => {
        list.push({ id: docSnap.id, ...docSnap.data() });
      });
      setMyEvents(list);
    });

    return () => unsubscribe();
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
      setMyBookings(list);
    });

    return () => unsubBookings();
  }, [user]);

  const totalEvents = myEvents.length;
  const activeEvents = myEvents.filter((e) => e.status === "published" || e.status === "approved").length;
  const totalAttendees = myBookings.filter((b) => b.status !== "cancelled").length;
  const totalRevenue = myBookings
    .filter((b) => b.status !== "cancelled")
    .reduce((sum, b) => sum + (parseFloat(b.price || "0") || 0), 0);

  const filteredEvents = myEvents.filter((evt) => {
    const title = evt.title?.toLowerCase() || "";
    const location = evt.location?.toLowerCase() || "";
    const term = searchTerm.toLowerCase();
    return title.includes(term) || location.includes(term);
  });

  const handleDeleteEvent = async () => {
    if (!deleteModalEvent) return;
    setDeleteError(null);

    // Safeguard: Check if event has active bookings
    const activeBookings = myBookings.filter(
      (b) => b.eventId === deleteModalEvent.id && b.status !== "cancelled"
    );

    if (activeBookings.length > 0) {
      setDeleteError(
        `Cannot delete event: There are ${activeBookings.length} active attendee ticket booking(s) for this event.`
      );
      return;
    }

    try {
      await deleteDoc(doc(db, "events", deleteModalEvent.id));
      setDeleteModalEvent(null);
    } catch (err: unknown) {
      console.error(err);
      setDeleteError("Failed to delete event document from database.");
    }
  };

  return (
    <div className="p-6 md:p-8 space-y-8 max-w-7xl mx-auto">
      <PageHeader
        title="Organizer Dashboard"
        subtitle="Manage your events, track attendee ticket sales, and monitor revenue metrics"
      />

      {/* Metrics Row */}
      <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-5">
        <StatCard
          title="Total Events"
          value={totalEvents}
          subtitle="Events created by you"
          icon={Calendar}
          color="#3B82F6"
        />
        <StatCard
          title="Active Events"
          value={activeEvents}
          subtitle="Currently published events"
          icon={Ticket}
          color="#10B981"
        />
        <StatCard
          title="Total Attendees"
          value={totalAttendees}
          subtitle="Tickets booked across events"
          icon={Users}
          color="#8B5CF6"
        />
        <StatCard
          title="Total Revenue"
          value={`${totalRevenue.toLocaleString()} ETB`}
          subtitle="Cumulative ticket sales"
          icon={DollarSign}
          color="#EA580C"
        />
      </div>

      {/* My Events Section */}
      <Card className="p-6 space-y-6">
        <div className="flex flex-col md:flex-row md:items-center justify-between gap-4 border-b border-[#64748B]/20 pb-4">
          <div>
            <h2 className="text-xl font-bold text-[#F8FAFC]">My Managed Events</h2>
            <p className="text-xs text-[#94A3B8] mt-0.5">Filter and review your published and pending event passes</p>
          </div>
          <div className="w-full md:w-72">
            <Input
              placeholder="Search your events..."
              value={searchTerm}
              onChange={(e) => setSearchTerm(e.target.value)}
            />
          </div>
        </div>

        {/* Table */}
        <div className="overflow-x-auto">
          <table className="w-full text-left border-collapse min-w-[700px]">
            <thead>
              <tr className="border-b border-[#64748B]/20 text-[#94A3B8] text-xs uppercase tracking-wider">
                <th className="py-3 px-4">Event Details</th>
                <th className="py-3 px-4">Date & Time</th>
                <th className="py-3 px-4">Price (ETB)</th>
                <th className="py-3 px-4">Attendees</th>
                <th className="py-3 px-4">Status</th>
                <th className="py-3 px-4 text-right">Actions</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-[#64748B]/10 text-sm">
              {filteredEvents.length === 0 ? (
                <tr>
                  <td colSpan={6} className="text-center py-8 text-[#94A3B8]">
                    No events found.
                  </td>
                </tr>
              ) : (
                filteredEvents.map((evt) => {
                  const eventAttendees = myBookings.filter(
                    (b) => b.eventId === evt.id && b.status !== "cancelled"
                  ).length;

                  return (
                    <tr key={evt.id} className="hover:bg-white/5 transition">
                      <td className="py-4 px-4">
                        <div className="flex items-center gap-3">
                          <img
                            src={evt.imageUrl || "https://images.unsplash.com/photo-1501281668745-f7f57925c3b4"}
                            alt={evt.title}
                            className="w-10 h-10 rounded-lg object-cover bg-slate-800"
                          />
                          <div>
                            <p className="font-semibold text-[#F8FAFC]">{evt.title || "Untitled Event"}</p>
                            <p className="text-xs text-[#94A3B8]">{evt.location || "Location not set"}</p>
                          </div>
                        </div>
                      </td>
                      <td className="py-4 px-4 text-[#F8FAFC]">
                        <p>{evt.date || "TBD"}</p>
                        <p className="text-xs text-[#94A3B8]">{evt.time || ""}</p>
                      </td>
                      <td className="py-4 px-4 font-medium text-[#F8FAFC]">{evt.price || "0"} ETB</td>
                      <td className="py-4 px-4 text-[#F8FAFC] font-semibold">{eventAttendees} booked</td>
                      <td className="py-4 px-4">
                        <Badge
                          variant={
                            evt.status === "published" || evt.status === "approved"
                              ? "success"
                              : evt.status === "rejected"
                              ? "danger"
                              : "warning"
                          }
                        >
                          {evt.status || "pending"}
                        </Badge>
                      </td>
                      <td className="py-4 px-4 text-right">
                        <div className="flex items-center justify-end gap-2">
                          <Button
                            variant="danger"
                            size="sm"
                            onClick={() => {
                              setDeleteError(null);
                              setDeleteModalEvent(evt);
                            }}
                            title="Delete Event"
                          >
                            <Trash2 className="w-4 h-4" />
                          </Button>
                        </div>
                      </td>
                    </tr>
                  );
                })
              )}
            </tbody>
          </table>
        </div>
      </Card>

      {/* Delete Safeguard Modal */}
      {deleteModalEvent && (
        <Modal
          isOpen={!!deleteModalEvent}
          onClose={() => setDeleteModalEvent(null)}
          title="Delete Event Safeguard"
        >
          <div className="space-y-4">
            <p className="text-sm text-[#94A3B8]">
              Are you sure you want to delete <strong className="text-white">{deleteModalEvent.title}</strong>?
            </p>

            {deleteError && (
              <div className="p-3 bg-red-500/10 border border-red-500/30 rounded-xl text-red-300 text-xs flex gap-2 items-start">
                <AlertCircle className="w-4 h-4 text-red-400 shrink-0 mt-0.5" />
                <span>{deleteError}</span>
              </div>
            )}

            <div className="flex justify-end gap-3 pt-2">
              <Button variant="ghost" onClick={() => setDeleteModalEvent(null)}>
                Cancel
              </Button>
              <Button variant="danger" onClick={handleDeleteEvent}>
                Confirm Delete
              </Button>
            </div>
          </div>
        </Modal>
      )}
    </div>
  );
}
