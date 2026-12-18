"use client";

import React, { useEffect, useState } from "react";
import { collection, query, where, onSnapshot, doc, deleteDoc, addDoc, updateDoc } from "firebase/firestore";
import { db } from "@/lib/firebase";
import { useAuth } from "@/context/AuthContext";
import { useRouter } from "next/navigation";
import { Calendar, Users, Ticket, DollarSign, Eye, Trash2, AlertCircle, Plus, Star, Edit } from "lucide-react";
import { PageHeader, Card, StatCard, Button, Input, Select, Badge, Modal } from "@/components/ui/UIComponents";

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
  category?: string;
  capacity?: string;
}

interface BookingItem {
  bookingId?: string;
  eventId?: string;
  price?: string;
  status?: string;
}

export default function OrganizerDashboardPage() {
  const { user, isOrganizer, isAdmin, subscriptionPlan, remainingSubscriptionDays, loading } = useAuth();
  const router = useRouter();

  const [myEvents, setMyEvents] = useState<EventItem[]>([]);
  const [myBookings, setMyBookings] = useState<BookingItem[]>([]);
  const [searchTerm, setSearchTerm] = useState("");

  // Modals State
  const [showCreateModal, setShowCreateModal] = useState(false);
  const [selectedEventDetail, setSelectedEventDetail] = useState<EventItem | null>(null);
  const [deleteModalEvent, setDeleteModalEvent] = useState<EventItem | null>(null);
  const [deleteError, setDeleteError] = useState<string | null>(null);

  // New Event Form State
  const [newTitle, setNewTitle] = useState("");
  const [newDesc, setNewDesc] = useState("");
  const [newLocation, setNewLocation] = useState("");
  const [newDate, setNewDate] = useState("");
  const [newTime, setNewTime] = useState("");
  const [newCategory, setNewCategory] = useState("Concerts");
  const [newPrice, setNewPrice] = useState("0");
  const [newCapacity, setNewCapacity] = useState("100");
  const [newImageUrl, setNewImageUrl] = useState("");
  const [creating, setCreating] = useState(false);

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

  const isEventActive = (dateStr?: string) => {
    if (!dateStr) return true;
    const eventDate = new Date(dateStr);
    if (isNaN(eventDate.getTime())) return true;
    const today = new Date();
    today.setHours(0, 0, 0, 0);
    return eventDate >= today;
  };

  const filteredEvents = myEvents.filter((evt) => {
    const title = evt.title?.toLowerCase() || "";
    const location = evt.location?.toLowerCase() || "";
    const term = searchTerm.toLowerCase();
    return title.includes(term) || location.includes(term);
  });

  const handleCreateEvent = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!user) return;
    setCreating(true);

    try {
      await addDoc(collection(db, "events"), {
        title: newTitle,
        description: newDesc,
        location: newLocation,
        date: newDate,
        time: newTime,
        category: newCategory,
        price: newPrice,
        capacity: newCapacity,
        imageUrl: newImageUrl || "https://images.unsplash.com/photo-1501281668745-f7f57925c3b4",
        organizerId: user.uid,
        status: "published",
        createdAt: Date.now(),
        updatedAt: Date.now(),
      });

      setShowCreateModal(false);
      setNewTitle("");
      setNewDesc("");
      setNewLocation("");
      setNewDate("");
      setNewTime("");
      setNewPrice("0");
    } catch (err) {
      console.error("Error creating event:", err);
      alert("Failed to publish event.");
    } finally {
      setCreating(false);
    }
  };

  const handleToggleStatus = async (evt: EventItem) => {
    const nextStatus = evt.status === "published" || evt.status === "approved" ? "draft" : "published";
    try {
      await updateDoc(doc(db, "events", evt.id), {
        status: nextStatus,
        updatedAt: Date.now(),
      });
    } catch (err) {
      console.error("Error toggling event status:", err);
    }
  };

  const handleDeleteEvent = async () => {
    if (!deleteModalEvent) return;
    setDeleteError(null);

    const active = isEventActive(deleteModalEvent.date);
    const activeBookings = myBookings.filter(
      (b) => b.eventId === deleteModalEvent.id && b.status !== "cancelled"
    );

    // Safeguard: Block deletion ONLY IF upcoming/active AND has active bookings
    if (active && activeBookings.length > 0) {
      setDeleteError(
        `Cannot delete active event: There are ${activeBookings.length} active attendee ticket booking(s) for this upcoming event.`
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
    <div className="mx-auto max-w-7xl space-y-8">
      <div className="flex min-w-0 flex-col gap-4 sm:flex-row sm:items-start sm:justify-between lg:items-center">
        <PageHeader
          title="Organizer Dashboard"
          subtitle="Manage your events, track attendee ticket sales, and publish new event passes"
        />
        <Button onClick={() => setShowCreateModal(true)} className="w-full shrink-0 px-5 sm:w-auto">
          <Plus className="w-5 h-5 mr-1.5" /> Publish New Event
        </Button>
      </div>

      {/* Subscription Countdown Banner */}
      <div className="p-4 bg-gradient-to-r from-orange-500/10 via-amber-500/10 to-transparent border border-orange-500/30 rounded-2xl flex flex-col sm:flex-row sm:items-center justify-between gap-4">
        <div className="flex items-center gap-3">
          <div className="p-2.5 bg-[#EA580C]/20 rounded-xl text-[#FB923C] shrink-0">
            <Star className="w-6 h-6" />
          </div>
          <div>
            <h3 className="font-bold text-[#F8FAFC]">
              Current Plan: <span className="uppercase text-[#FB923C]">{subscriptionPlan || "Free Tier"}</span>
            </h3>
            <p className="text-xs text-[#94A3B8] mt-0.5">
              {remainingSubscriptionDays > 0
                ? `Active subscription: ${remainingSubscriptionDays} day(s) remaining for unlimited publishing.`
                : "Free plan active (Max 3 events). Upgrade to Unlimited Pro in the Android app."}
            </p>
          </div>
        </div>
      </div>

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
      <Card className="space-y-5 p-4 sm:space-y-6 sm:p-6">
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
                  const active = isEventActive(evt.date);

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
                        <p className="text-xs text-[#94A3B8]">
                          {evt.time} {!active && <span className="text-red-400">(Passed)</span>}
                        </p>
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
                            variant="secondary"
                            size="sm"
                            onClick={() => setSelectedEventDetail(evt)}
                            title="View Event Details"
                          >
                            <Eye className="w-4 h-4" />
                          </Button>
                          <Button
                            variant="secondary"
                            size="sm"
                            onClick={() => handleToggleStatus(evt)}
                            title="Toggle Publish / Draft"
                          >
                            <Edit className="w-4 h-4" />
                          </Button>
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

      {/* CREATE NEW EVENT MODAL */}
      <Modal
        isOpen={showCreateModal}
        onClose={() => setShowCreateModal(false)}
        title="Publish New Event Pass"
      >
        <form onSubmit={handleCreateEvent} className="space-y-4">
          <Input
            label="Event Title"
            required
            value={newTitle}
            onChange={(e) => setNewTitle(e.target.value)}
            placeholder="e.g. Debre Birhan Tech & Music Summit"
          />

          <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
            <Input
              label="Date"
              type="text"
              required
              value={newDate}
              onChange={(e) => setNewDate(e.target.value)}
              placeholder="MMM dd, yyyy (e.g. Dec 25, 2026)"
            />
            <Input
              label="Time"
              type="text"
              required
              value={newTime}
              onChange={(e) => setNewTime(e.target.value)}
              placeholder="e.g. 2:00 PM"
            />
          </div>

          <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
            <Input
              label="Location / Venue"
              required
              value={newLocation}
              onChange={(e) => setNewLocation(e.target.value)}
              placeholder="Debre Birhan University Hall"
            />
            <Select
              label="Category"
              value={newCategory}
              onChange={(e) => setNewCategory(e.target.value)}
              options={[
                { label: "Concerts", value: "Concerts" },
                { label: "Culture", value: "Culture" },
                { label: "Seminars", value: "Seminars" },
                { label: "Festivals", value: "Festivals" },
                { label: "Sports", value: "Sports" },
                { label: "Exhibitions", value: "Exhibitions" },
              ]}
            />
          </div>

          <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
            <Input
              label="Price (ETB, 0 for Free)"
              type="number"
              required
              value={newPrice}
              onChange={(e) => setNewPrice(e.target.value)}
              placeholder="250"
            />
            <Input
              label="Capacity / Seats"
              type="number"
              required
              value={newCapacity}
              onChange={(e) => setNewCapacity(e.target.value)}
              placeholder="100"
            />
          </div>

          <Input
            label="Banner Image URL (Optional)"
            type="url"
            value={newImageUrl}
            onChange={(e) => setNewImageUrl(e.target.value)}
            placeholder="https://images.unsplash.com/..."
          />

          <div className="space-y-1.5">
            <label className="block text-sm font-medium text-[#F8FAFC]">Description</label>
            <textarea
              required
              rows={3}
              value={newDesc}
              onChange={(e) => setNewDesc(e.target.value)}
              className="w-full px-4 py-2.5 bg-[#0F172A] border border-[#64748B]/40 rounded-xl text-[#F8FAFC] text-sm focus:outline-none focus:ring-2 focus:ring-[#FB923C]"
              placeholder="Describe event highlights, schedule, and attendee details..."
            />
          </div>

          <div className="flex justify-end gap-3 pt-2">
            <Button variant="ghost" onClick={() => setShowCreateModal(false)}>
              Cancel
            </Button>
            <Button type="submit" disabled={creating}>
              {creating ? "Publishing..." : "Publish Event"}
            </Button>
          </div>
        </form>
      </Modal>

      {/* VIEW EVENT DETAIL MODAL */}
      <Modal
        isOpen={selectedEventDetail !== null}
        onClose={() => setSelectedEventDetail(null)}
        title="Event Details"
      >
        {selectedEventDetail && (() => {
          const bookedCount = myBookings.filter(
            (b) => b.eventId === selectedEventDetail.id && b.status !== "cancelled"
          ).length;

          return (
            <div className="space-y-5">
              <div className="h-44 w-full rounded-xl overflow-hidden bg-slate-800 relative">
                <img
                  src={selectedEventDetail.imageUrl || "https://images.unsplash.com/photo-1501281668745-f7f57925c3b4"}
                  alt={selectedEventDetail.title}
                  className="w-full h-full object-cover"
                />
              </div>

              <div>
                <h3 className="text-lg font-bold text-[#F8FAFC]">{selectedEventDetail.title}</h3>
                <p className="text-xs text-[#FB923C] font-semibold mt-0.5">{selectedEventDetail.category || "General"}</p>
              </div>

              <div className="grid grid-cols-1 gap-3 rounded-xl border border-[#64748B]/20 bg-slate-900/60 p-3.5 text-xs sm:grid-cols-2">
                <div>
                  <span className="text-[#94A3B8]">Date & Time:</span>
                  <p className="text-[#F8FAFC] font-semibold">{selectedEventDetail.date} {selectedEventDetail.time}</p>
                </div>
                <div>
                  <span className="text-[#94A3B8]">Location:</span>
                  <p className="text-[#F8FAFC] font-semibold">{selectedEventDetail.location}</p>
                </div>
                <div>
                  <span className="text-[#94A3B8]">Ticket Price:</span>
                  <p className="text-[#F8FAFC] font-semibold">{selectedEventDetail.price || "0"} ETB</p>
                </div>
                <div>
                  <span className="text-[#94A3B8]">Booked Tickets:</span>
                  <p className="text-[#F8FAFC] font-semibold">{bookedCount} tickets</p>
                </div>
                <div>
                  <span className="text-[#94A3B8]">Status:</span>
                  <p className="text-[#F8FAFC] font-semibold uppercase">{selectedEventDetail.status || "pending"}</p>
                </div>
              </div>

              <p className="text-xs text-[#94A3B8] leading-relaxed">{selectedEventDetail.description}</p>

              <div className="flex flex-col-reverse justify-end gap-2 pt-2 sm:flex-row">
                <Button onClick={() => setSelectedEventDetail(null)} variant="secondary" size="sm">
                  Close
                </Button>
              </div>
            </div>
          );
        })()}
      </Modal>

      {/* Delete Safeguard Modal */}
      {deleteModalEvent && (
        <Modal
          isOpen={!!deleteModalEvent}
          onClose={() => setDeleteModalEvent(null)}
          title={
            deleteModalEvent && isEventActive(deleteModalEvent.date) && myBookings.filter((b) => b.eventId === deleteModalEvent.id && b.status !== "cancelled").length > 0
              ? "Cannot Delete Active Event"
              : "Delete Event Confirmation"
          }
        >
          {deleteModalEvent && (() => {
            const active = isEventActive(deleteModalEvent.date);
            const activeBookings = myBookings.filter((b) => b.eventId === deleteModalEvent.id && b.status !== "cancelled").length;
            const isBlocked = active && activeBookings > 0;

            return (
              <div className="space-y-4">
                {isBlocked ? (
                  <div className="p-4 bg-red-500/10 border border-red-500/30 rounded-xl text-red-300 text-sm">
                    <p className="font-bold text-red-400 mb-1">Active Upcoming Event Safeguard</p>
                    <p className="text-xs">
                      This event is active and has <strong className="text-white">{activeBookings} active attendee booking(s)</strong>.
                      Active upcoming events cannot be deleted until completed.
                    </p>
                  </div>
                ) : !active && activeBookings > 0 ? (
                  <div className="p-4 bg-amber-500/10 border border-amber-500/30 rounded-xl text-amber-300 text-sm space-y-1">
                    <p className="font-bold text-amber-400">Completed Event Deletion Confirmation</p>
                    <p className="text-xs">
                      This event date has passed. Are you sure you want to delete completed event record{" "}
                      <span className="text-[#F8FAFC] font-semibold">&quot;{deleteModalEvent.title}&quot;</span>?
                    </p>
                  </div>
                ) : (
                  <p className="text-sm text-[#94A3B8]">
                    Are you sure you want to delete event{" "}
                    <span className="text-[#F8FAFC] font-semibold">&quot;{deleteModalEvent.title}&quot;</span>?
                  </p>
                )}

                {deleteError && (
                  <div className="p-3 bg-red-500/10 border border-red-500/30 rounded-xl text-red-300 text-xs flex gap-2 items-start">
                    <AlertCircle className="w-4 h-4 text-red-400 shrink-0 mt-0.5" />
                    <span>{deleteError}</span>
                  </div>
                )}

                <div className="flex flex-col-reverse justify-end gap-3 pt-2 sm:flex-row">
                  <Button variant="ghost" onClick={() => setDeleteModalEvent(null)}>
                    {isBlocked ? "OK, Close" : "Cancel"}
                  </Button>
                  {!isBlocked && (
                    <Button variant="danger" onClick={handleDeleteEvent}>
                      Confirm Delete
                    </Button>
                  )}
                </div>
              </div>
            );
          })()}
        </Modal>
      )}
    </div>
  );
}
