"use client";

import React, { useEffect, useState } from "react";
import { collection, onSnapshot, doc, deleteDoc, getDocs, query, where } from "firebase/firestore";
import { db } from "@/lib/firebase";
import { useAuth } from "@/context/AuthContext";
import { useRouter } from "next/navigation";
import { Calendar, MapPin, Trash2, Tag, Search, Filter, Eye, Users, AlertCircle, X, Check, Clock, User } from "lucide-react";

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
  organizerName?: string;
  category?: string;
  capacity?: number;
  totalTickets?: number;
  bookedTickets?: number;
}

interface UserMap {
  [uid: string]: {
    fullName?: string;
    email?: string;
    orgName?: string;
  };
}

export default function AllEventsPage() {
  const { user, isAdmin, loading } = useAuth();
  const router = useRouter();

  const [events, setEvents] = useState<EventItem[]>([]);
  const [userMap, setUserMap] = useState<UserMap>({});
  const [bookingsCountMap, setBookingsCountMap] = useState<{ [eventId: string]: number }>({});

  // Filters State
  const [searchTerm, setSearchTerm] = useState("");
  const [statusFilter, setStatusFilter] = useState("ALL");
  const [activeFilter, setActiveFilter] = useState("ALL");
  const [organizerFilter, setOrganizerFilter] = useState("ALL");

  // Modals
  const [selectedEventDetail, setSelectedEventDetail] = useState<EventItem | null>(null);
  const [deleteModalEvent, setDeleteModalEvent] = useState<EventItem | null>(null);

  useEffect(() => {
    if (!loading && (!user || !isAdmin)) {
      router.push("/login");
    }
  }, [user, isAdmin, loading, router]);

  // Listen to Users (for Organizer Name lookup and Organizer Filter)
  useEffect(() => {
    if (!user || !isAdmin) return;

    const unsubUsers = onSnapshot(collection(db, "users"), (snapshot) => {
      const map: UserMap = {};
      snapshot.forEach((docSnap) => {
        map[docSnap.id] = docSnap.data() as any;
      });
      setUserMap(map);
    });

    return () => unsubUsers();
  }, [user, isAdmin]);

  // Listen to All Events
  useEffect(() => {
    if (!user || !isAdmin) return;

    const unsubEvents = onSnapshot(collection(db, "events"), (snapshot) => {
      const list: EventItem[] = [];
      snapshot.forEach((docSnap) => {
        list.push({ id: docSnap.id, ...docSnap.data() });
      });
      setEvents(list);
    });

    return () => unsubEvents();
  }, [user, isAdmin]);

  // Listen to Bookings to calculate ticket attendance per event
  useEffect(() => {
    if (!user || !isAdmin) return;

    const unsubBookings = onSnapshot(collection(db, "bookings"), (snapshot) => {
      const countMap: { [eventId: string]: number } = {};
      snapshot.forEach((docSnap) => {
        const data = docSnap.data();
        const eventId = data.eventId;
        if (eventId) {
          countMap[eventId] = (countMap[eventId] || 0) + 1;
        }
      });
      setBookingsCountMap(countMap);
    });

    return () => unsubBookings();
  }, [user, isAdmin]);

  const handleDeleteEvent = async () => {
    if (!deleteModalEvent) return;
    try {
      await deleteDoc(doc(db, "events", deleteModalEvent.id));
      if (selectedEventDetail?.id === deleteModalEvent.id) {
        setSelectedEventDetail(null);
      }
      setDeleteModalEvent(null);
    } catch (err) {
      console.error(err);
      alert("Failed to delete event.");
    }
  };

  // Helper to determine if an event date is active (upcoming) or past (deactive)
  const isEventActive = (dateStr?: string) => {
    if (!dateStr) return true;
    const eventDate = new Date(dateStr);
    if (isNaN(eventDate.getTime())) return true; // fallback if unparseable
    const today = new Date();
    today.setHours(0, 0, 0, 0);
    return eventDate >= today;
  };

  // Filtering Logic
  const filteredEvents = events.filter((evt) => {
    // 1. Search Filter
    const matchesSearch =
      (evt.title || "").toLowerCase().includes(searchTerm.toLowerCase()) ||
      (evt.location || "").toLowerCase().includes(searchTerm.toLowerCase());

    // 2. Status Filter
    const evtStatus = (evt.status || "approved").toLowerCase();
    const matchesStatus =
      statusFilter === "ALL" ||
      (statusFilter === "APPROVED" && (evtStatus === "approved" || evtStatus === "published")) ||
      (statusFilter === "PENDING" && evtStatus === "pending") ||
      (statusFilter === "DRAFT" && evtStatus === "draft") ||
      (statusFilter === "REJECTED" && evtStatus === "rejected");

    // 3. Active / Deactive Date Filter
    const activeState = isEventActive(evt.date);
    const matchesActive =
      activeFilter === "ALL" ||
      (activeFilter === "ACTIVE" && activeState) ||
      (activeFilter === "DEACTIVE" && !activeState);

    // 4. Organizer Filter
    const matchesOrganizer =
      organizerFilter === "ALL" || evt.organizerId === organizerFilter;

    return matchesSearch && matchesStatus && matchesActive && matchesOrganizer;
  });

  // Extract unique organizers for the dropdown
  const uniqueOrganizerIds = Array.from(new Set(events.map((e) => e.organizerId).filter(Boolean)));

  if (loading) return <div className="text-zinc-400">Loading events table...</div>;

  return (
    <div className="space-y-8">
      {/* Header */}
      <div>
        <h1 className="text-3xl font-bold text-white tracking-tight">Events Management</h1>
        <p className="text-zinc-400 mt-1">
          Comprehensive table of all platform events with real-time ticket attendance stats
        </p>
      </div>

      {/* Search and Filters Controls */}
      <div className="bg-[#1E1E1E] border border-zinc-800 rounded-2xl p-4 space-y-4">
        <div className="flex flex-col md:flex-row gap-4 justify-between items-center">
          {/* Search Input */}
          <div className="relative w-full md:w-96">
            <Search className="w-5 h-5 absolute left-3.5 top-1/2 -translate-y-1/2 text-zinc-400" />
            <input
              type="text"
              placeholder="Search by event title or location..."
              value={searchTerm}
              onChange={(e) => setSearchTerm(e.target.value)}
              className="w-full pl-10 pr-4 py-2.5 bg-[#161616] border border-zinc-800 rounded-xl text-white text-sm focus:outline-none focus:border-[#D35400] transition"
            />
          </div>

          {/* Filters */}
          <div className="flex flex-wrap items-center gap-3 w-full md:w-auto">
            {/* Status Filter */}
            <div className="flex items-center gap-2">
              <Filter className="w-4 h-4 text-zinc-400" />
              <span className="text-xs text-zinc-400 font-semibold uppercase">Status:</span>
              <select
                value={statusFilter}
                onChange={(e) => setStatusFilter(e.target.value)}
                className="bg-[#161616] border border-zinc-800 text-white text-sm rounded-xl px-3 py-2 focus:outline-none focus:border-[#D35400]"
              >
                <option value="ALL">All Statuses</option>
                <option value="APPROVED">Published / Approved</option>
                <option value="PENDING">Pending Review</option>
                <option value="DRAFT">Drafts</option>
                <option value="REJECTED">Rejected</option>
              </select>
            </div>

            {/* Active / Deactive Filter */}
            <div className="flex items-center gap-2">
              <span className="text-xs text-zinc-400 font-semibold uppercase">Schedule:</span>
              <select
                value={activeFilter}
                onChange={(e) => setActiveFilter(e.target.value)}
                className="bg-[#161616] border border-zinc-800 text-white text-sm rounded-xl px-3 py-2 focus:outline-none focus:border-[#D35400]"
              >
                <option value="ALL">All Events</option>
                <option value="ACTIVE">Active (Upcoming)</option>
                <option value="DEACTIVE">Deactive (Past)</option>
              </select>
            </div>

            {/* Organizer Filter */}
            <div className="flex items-center gap-2">
              <span className="text-xs text-zinc-400 font-semibold uppercase">Organizer:</span>
              <select
                value={organizerFilter}
                onChange={(e) => setOrganizerFilter(e.target.value)}
                className="bg-[#161616] border border-zinc-800 text-white text-sm rounded-xl px-3 py-2 focus:outline-none focus:border-[#D35400] max-w-[180px] truncate"
              >
                <option value="ALL">All Organizers</option>
                {uniqueOrganizerIds.map((orgId) => {
                  const orgUser = userMap[orgId as string];
                  const label = orgUser?.orgName || orgUser?.fullName || orgUser?.email || orgId;
                  return (
                    <option key={orgId} value={orgId}>
                      {label}
                    </option>
                  );
                })}
              </select>
            </div>
          </div>
        </div>
      </div>

      {/* Events Table */}
      <div className="bg-[#1E1E1E] border border-zinc-800 rounded-2xl overflow-hidden shadow-xl">
        <div className="overflow-x-auto">
          <table className="w-full text-left text-sm text-zinc-300">
            <thead className="bg-[#161616] text-xs uppercase font-semibold text-zinc-400 border-b border-zinc-800">
              <tr>
                <th className="px-6 py-4">Event</th>
                <th className="px-6 py-4">Organizer</th>
                <th className="px-6 py-4">Date & Status</th>
                <th className="px-6 py-4">State</th>
                <th className="px-6 py-4">Bookings / Capacity</th>
                <th className="px-6 py-4 text-right">Actions</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-zinc-800/60">
              {filteredEvents.length === 0 ? (
                <tr>
                  <td colSpan={6} className="px-6 py-12 text-center text-zinc-500">
                    No events match your criteria.
                  </td>
                </tr>
              ) : (
                filteredEvents.map((evt) => {
                  const orgUser = evt.organizerId ? userMap[evt.organizerId] : null;
                  const orgDisplayName = orgUser?.orgName || orgUser?.fullName || orgUser?.email || "Unknown Organizer";
                  const activeState = isEventActive(evt.date);
                  const bookedCount = bookingsCountMap[evt.id] || evt.bookedTickets || 0;
                  const capacity = evt.capacity || evt.totalTickets || 100;
                  const ticketsLeft = Math.max(0, capacity - bookedCount);

                  return (
                    <tr key={evt.id} className="hover:bg-zinc-800/40 transition">
                      {/* Event Cover & Title */}
                      <td className="px-6 py-4">
                        <div className="flex items-center gap-3">
                          {evt.imageUrl ? (
                            <img
                              src={evt.imageUrl}
                              alt={evt.title || "Event"}
                              className="w-12 h-12 object-cover rounded-xl border border-zinc-700 flex-shrink-0"
                            />
                          ) : (
                            <div className="w-12 h-12 bg-zinc-800 rounded-xl flex items-center justify-center text-xs text-zinc-500 flex-shrink-0">
                              No Pic
                            </div>
                          )}
                          <div>
                            <div className="font-bold text-white max-w-[200px] truncate">{evt.title || "Untitled"}</div>
                            <div className="text-xs text-zinc-400 max-w-[200px] truncate">📍 {evt.location || "N/A"}</div>
                          </div>
                        </div>
                      </td>

                      {/* Organizer Name */}
                      <td className="px-6 py-4 font-medium text-zinc-200">
                        {orgDisplayName}
                      </td>

                      {/* Date & Status */}
                      <td className="px-6 py-4">
                        <div className="text-xs text-zinc-200 font-semibold">{evt.date || "No date"}</div>
                        <span
                          className={`inline-block mt-1 px-2 py-0.5 rounded text-[10px] font-bold uppercase ${
                            evt.status === "approved" || evt.status === "published"
                              ? "bg-emerald-500/20 text-emerald-400 border border-emerald-500/30"
                              : evt.status === "pending"
                              ? "bg-amber-500/20 text-amber-400 border border-amber-500/30"
                              : "bg-zinc-700 text-zinc-400"
                          }`}
                        >
                          {evt.status || "Approved"}
                        </span>
                      </td>

                      {/* Active vs Past */}
                      <td className="px-6 py-4">
                        {activeState ? (
                          <span className="text-xs font-semibold text-emerald-400 bg-emerald-500/10 px-2.5 py-1 rounded-lg border border-emerald-500/20">
                            Active
                          </span>
                        ) : (
                          <span className="text-xs font-semibold text-zinc-500 bg-zinc-800 px-2.5 py-1 rounded-lg border border-zinc-700">
                            Deactive (Past)
                          </span>
                        )}
                      </td>

                      {/* Attendance Stats */}
                      <td className="px-6 py-4">
                        <div className="text-xs text-zinc-200 font-semibold">
                          Booked: <span className="text-emerald-400">{bookedCount}</span> / {capacity}
                        </div>
                        <div className="text-[11px] text-zinc-400 mt-0.5">
                          Left: <span className="text-amber-400">{ticketsLeft}</span> tickets
                        </div>
                      </td>

                      {/* Actions */}
                      <td className="px-6 py-4 text-right space-x-2">
                        <button
                          onClick={() => setSelectedEventDetail(evt)}
                          className="p-2 bg-zinc-800 hover:bg-zinc-700 text-zinc-200 rounded-lg transition inline-flex items-center gap-1 text-xs font-semibold"
                        >
                          <Eye className="w-4 h-4 text-[#D35400]" /> Details
                        </button>

                        <button
                          onClick={() => setDeleteModalEvent(evt)}
                          className="p-2 bg-red-500/10 hover:bg-red-500/20 text-red-400 rounded-lg transition inline-flex items-center"
                          title="Delete Event"
                        >
                          <Trash2 className="w-4 h-4" />
                        </button>
                      </td>
                    </tr>
                  );
                })
              )}
            </tbody>
          </table>
        </div>
      </div>

      {/* EVENT DETAIL MODAL */}
      {selectedEventDetail && (() => {
        const orgUser = selectedEventDetail.organizerId ? userMap[selectedEventDetail.organizerId] : null;
        const orgName = orgUser?.orgName || orgUser?.fullName || "Unknown Organizer";
        const orgEmail = orgUser?.email || "No email";
        const bookedCount = bookingsCountMap[selectedEventDetail.id] || selectedEventDetail.bookedTickets || 0;
        const capacity = selectedEventDetail.capacity || selectedEventDetail.totalTickets || 100;
        const ticketsLeft = Math.max(0, capacity - bookedCount);
        const activeState = isEventActive(selectedEventDetail.date);

        return (
          <div className="fixed inset-0 bg-black/80 flex items-center justify-center p-4 z-50">
            <div className="bg-[#1E1E1E] border border-zinc-800 rounded-2xl max-w-2xl w-full space-y-6 max-h-[90vh] overflow-y-auto shadow-2xl p-6">
              {/* Modal Header */}
              <div className="flex justify-between items-start border-b border-zinc-800 pb-4">
                <div>
                  <h3 className="text-2xl font-bold text-white">
                    {selectedEventDetail.title || "Event Details"}
                  </h3>
                  <p className="text-xs text-zinc-400 mt-1">Event ID: {selectedEventDetail.id}</p>
                </div>
                <button
                  onClick={() => setSelectedEventDetail(null)}
                  className="text-zinc-400 hover:text-white p-1"
                >
                  <X className="w-6 h-6" />
                </button>
              </div>

              {/* Cover Image */}
              {selectedEventDetail.imageUrl && (
                <div className="rounded-xl overflow-hidden border border-zinc-800 max-h-64">
                  <img
                    src={selectedEventDetail.imageUrl}
                    alt={selectedEventDetail.title}
                    className="w-full object-cover"
                  />
                </div>
              )}

              {/* Attendance Breakdown Metrics */}
              <div className="grid grid-cols-3 gap-4 bg-[#161616] p-4 rounded-xl text-center border border-zinc-800">
                <div className="p-2">
                  <span className="text-xs text-zinc-400 font-semibold uppercase block">Attendants Booked</span>
                  <span className="text-2xl font-extrabold text-emerald-400">{bookedCount}</span>
                </div>
                <div className="p-2 border-x border-zinc-800">
                  <span className="text-xs text-zinc-400 font-semibold uppercase block">Tickets Remaining</span>
                  <span className="text-2xl font-extrabold text-amber-400">{ticketsLeft}</span>
                </div>
                <div className="p-2">
                  <span className="text-xs text-zinc-400 font-semibold uppercase block">Total Capacity</span>
                  <span className="text-2xl font-extrabold text-white">{capacity}</span>
                </div>
              </div>

              {/* Event Content & Organizer Info */}
              <div className="space-y-4 text-sm">
                {/* Organizer Info Box */}
                <div className="bg-[#161616] p-4 rounded-xl space-y-2 border border-zinc-800">
                  <h4 className="text-xs font-semibold text-zinc-400 uppercase tracking-wider flex items-center gap-2">
                    <User className="w-4 h-4 text-[#D35400]" /> Organizer Information
                  </h4>
                  <div className="text-white font-bold text-base">{orgName}</div>
                  <div className="text-xs text-zinc-400">Email: {orgEmail}</div>
                  {selectedEventDetail.organizerId && (
                    <div className="text-[11px] text-zinc-500">ID: {selectedEventDetail.organizerId}</div>
                  )}
                </div>

                {/* Date, Location, Price */}
                <div className="grid grid-cols-2 md:grid-cols-3 gap-4 bg-[#161616] p-4 rounded-xl border border-zinc-800">
                  <div>
                    <span className="text-xs font-semibold text-zinc-500 uppercase block">Date & Time</span>
                    <span className="text-white font-medium">
                      {selectedEventDetail.date || "N/A"} {selectedEventDetail.time ? `• ${selectedEventDetail.time}` : ""}
                    </span>
                  </div>
                  <div>
                    <span className="text-xs font-semibold text-zinc-500 uppercase block">Location</span>
                    <span className="text-white font-medium">{selectedEventDetail.location || "N/A"}</span>
                  </div>
                  <div>
                    <span className="text-xs font-semibold text-zinc-500 uppercase block">Price</span>
                    <span className="text-white font-medium">
                      {selectedEventDetail.price ? `${selectedEventDetail.price} ETB` : "Free"}
                    </span>
                  </div>
                </div>

                {/* Description */}
                <div>
                  <span className="text-xs font-semibold text-zinc-400 uppercase block mb-1">Full Description</span>
                  <div className="bg-[#161616] p-4 rounded-xl text-zinc-300 text-xs leading-relaxed border border-zinc-800">
                    {selectedEventDetail.description || "No detailed description provided."}
                  </div>
                </div>
              </div>

              {/* Action Buttons */}
              <div className="pt-2 flex justify-between items-center border-t border-zinc-800">
                <button
                  onClick={() => {
                    setDeleteModalEvent(selectedEventDetail);
                  }}
                  className="px-4 py-2 bg-red-600/20 hover:bg-red-600/30 text-red-400 font-semibold border border-red-500/30 text-sm rounded-xl transition flex items-center gap-2"
                >
                  <Trash2 className="w-4 h-4" /> Delete Event
                </button>
                <button
                  onClick={() => setSelectedEventDetail(null)}
                  className="px-5 py-2 bg-zinc-800 hover:bg-zinc-700 text-zinc-300 font-semibold text-sm rounded-xl transition"
                >
                  Close
                </button>
              </div>
            </div>
          </div>
        );
      })()}

      {/* DELETE EVENT MODAL */}
      {deleteModalEvent && (
        <div className="fixed inset-0 bg-black/80 flex items-center justify-center p-4 z-50">
          <div className="bg-[#1E1E1E] border border-zinc-800 rounded-2xl p-6 max-w-sm w-full space-y-4">
            <h3 className="text-lg font-bold text-white">Delete Event</h3>
            <p className="text-sm text-zinc-400">
              Are you sure you want to permanently delete event{" "}
              <span className="text-white font-semibold">'{deleteModalEvent.title}'</span>?
            </p>
            <div className="flex gap-3 pt-2">
              <button
                onClick={handleDeleteEvent}
                className="flex-1 py-2.5 bg-red-600 hover:bg-red-700 text-white text-sm font-semibold rounded-xl transition"
              >
                Permanently Delete
              </button>
              <button
                onClick={() => setDeleteModalEvent(null)}
                className="flex-1 py-2.5 bg-zinc-800 hover:bg-zinc-700 text-zinc-300 text-sm font-semibold rounded-xl transition"
              >
                Cancel
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
