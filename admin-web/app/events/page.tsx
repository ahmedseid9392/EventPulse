"use client";

import React, { useEffect, useState } from "react";
import { collection, onSnapshot, doc, deleteDoc } from "firebase/firestore";
import { db } from "@/lib/firebase";
import { useAuth } from "@/context/AuthContext";
import { useRouter } from "next/navigation";
import { Trash2, Eye, User } from "lucide-react";
import { PageHeader, Card, Button, Input, Select, Badge, Modal } from "@/components/ui/UIComponents";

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

  useEffect(() => {
    if (!user || !isAdmin) return;

    const unsubUsers = onSnapshot(collection(db, "users"), (snapshot) => {
      const map: UserMap = {};
      snapshot.forEach((docSnap) => {
        map[docSnap.id] = docSnap.data() as UserMap[string];
      });
      setUserMap(map);
    });

    return () => unsubUsers();
  }, [user, isAdmin]);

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

  const isEventActive = (dateStr?: string) => {
    if (!dateStr) return true;
    const eventDate = new Date(dateStr);
    if (isNaN(eventDate.getTime())) return true;
    const today = new Date();
    today.setHours(0, 0, 0, 0);
    return eventDate >= today;
  };

  const filteredEvents = events.filter((evt) => {
    const matchesSearch =
      (evt.title || "").toLowerCase().includes(searchTerm.toLowerCase()) ||
      (evt.location || "").toLowerCase().includes(searchTerm.toLowerCase());

    const evtStatus = (evt.status || "approved").toLowerCase();
    const matchesStatus =
      statusFilter === "ALL" ||
      (statusFilter === "APPROVED" && (evtStatus === "approved" || evtStatus === "published")) ||
      (statusFilter === "PENDING" && evtStatus === "pending") ||
      (statusFilter === "DRAFT" && evtStatus === "draft") ||
      (statusFilter === "REJECTED" && evtStatus === "rejected");

    const activeState = isEventActive(evt.date);
    const matchesActive =
      activeFilter === "ALL" ||
      (activeFilter === "ACTIVE" && activeState) ||
      (activeFilter === "DEACTIVE" && !activeState);

    const matchesOrganizer =
      organizerFilter === "ALL" || evt.organizerId === organizerFilter;

    return matchesSearch && matchesStatus && matchesActive && matchesOrganizer;
  });

  const uniqueOrganizerIds = Array.from(new Set(events.map((e) => e.organizerId).filter((id): id is string => Boolean(id))));

  if (loading) return <div className="text-[#94A3B8]">Loading events table...</div>;

  return (
    <div className="space-y-8">
      <PageHeader
        title="Events Management"
        subtitle="Comprehensive table of all platform events with real-time ticket attendance stats"
      />

      {/* Search and Filters Controls */}
      <Card className="p-4 space-y-4">
        <div className="flex flex-col md:flex-row gap-4 justify-between items-center">
          <div className="relative w-full md:w-96">
            <Input
              placeholder="Search by event title or location..."
              value={searchTerm}
              onChange={(e) => setSearchTerm(e.target.value)}
            />
          </div>

          <div className="flex flex-wrap items-center gap-3 w-full md:w-auto">
            <Select
              label="Status"
              value={statusFilter}
              onChange={(e) => setStatusFilter(e.target.value)}
              options={[
                { label: "All Statuses", value: "ALL" },
                { label: "Published / Approved", value: "APPROVED" },
                { label: "Pending Review", value: "PENDING" },
                { label: "Drafts", value: "DRAFT" },
                { label: "Rejected", value: "REJECTED" }
              ]}
            />

            <Select
              label="Schedule"
              value={activeFilter}
              onChange={(e) => setActiveFilter(e.target.value)}
              options={[
                { label: "All Events", value: "ALL" },
                { label: "Active (Upcoming)", value: "ACTIVE" },
                { label: "Deactive (Past)", value: "DEACTIVE" }
              ]}
            />

            <Select
              label="Organizer"
              value={organizerFilter}
              onChange={(e) => setOrganizerFilter(e.target.value)}
              options={[
                { label: "All Organizers", value: "ALL" },
                ...uniqueOrganizerIds.map((orgId) => {
                  const orgUser = userMap[orgId];
                  const label = orgUser?.orgName || orgUser?.fullName || orgUser?.email || orgId;
                  return { label, value: orgId };
                })
              ]}
            />
          </div>
        </div>
      </Card>

      {/* Events Table with Horizontal Scroll */}
      <Card className="p-0 overflow-hidden">
        <div className="overflow-x-auto w-full">
          <table className="w-full text-left text-sm text-[#F8FAFC]">
            <thead className="bg-[#0F172A] text-xs uppercase font-semibold text-[#94A3B8] border-b border-[#64748B]/20">
              <tr>
                <th className="px-6 py-4">Event</th>
                <th className="px-6 py-4">Organizer</th>
                <th className="px-6 py-4">Date & Status</th>
                <th className="px-6 py-4">State</th>
                <th className="px-6 py-4">Bookings / Capacity</th>
                <th className="px-6 py-4 text-right">Actions</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-[#64748B]/15">
              {filteredEvents.length === 0 ? (
                <tr>
                  <td colSpan={6} className="px-6 py-12 text-center text-[#94A3B8]">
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
                    <tr key={evt.id} className="hover:bg-white/5 transition">
                      <td className="px-6 py-4">
                        <div className="flex items-center gap-3">
                          {evt.imageUrl ? (
                            <img
                              src={evt.imageUrl}
                              alt={evt.title || "Event"}
                              className="w-12 h-12 object-cover rounded-xl border border-[#64748B]/20 shrink-0"
                            />
                          ) : (
                            <div className="w-12 h-12 bg-[#0F172A] rounded-xl flex items-center justify-center text-xs text-[#94A3B8] shrink-0">
                              No Pic
                            </div>
                          )}
                          <div>
                            <div className="font-bold text-[#F8FAFC] max-w-[200px] truncate">{evt.title || "Untitled"}</div>
                            <div className="text-xs text-[#94A3B8] max-w-[200px] truncate">📍 {evt.location || "N/A"}</div>
                          </div>
                        </div>
                      </td>

                      <td className="px-6 py-4 font-medium text-[#F8FAFC]">
                        {orgDisplayName}
                      </td>

                      <td className="px-6 py-4">
                        <div className="text-xs text-[#F8FAFC] font-semibold">{evt.date || "No date"}</div>
                        <div className="mt-1"><Badge status={evt.status || "approved"} /></div>
                      </td>

                      <td className="px-6 py-4">
                        {activeState ? (
                          <span className="text-xs font-semibold text-emerald-400 bg-emerald-500/10 px-2.5 py-1 rounded-lg border border-emerald-500/20">
                            Active
                          </span>
                        ) : (
                          <span className="text-xs font-semibold text-[#94A3B8] bg-[#0F172A] px-2.5 py-1 rounded-lg border border-[#64748B]/20">
                            Deactive (Past)
                          </span>
                        )}
                      </td>

                      <td className="px-6 py-4">
                        <div className="text-xs text-[#F8FAFC] font-semibold">
                          Booked: <span className="text-emerald-400">{bookedCount}</span> / {capacity}
                        </div>
                        <div className="text-[11px] text-[#94A3B8] mt-0.5">
                          Left: <span className="text-[#FB923C]">{ticketsLeft}</span> tickets
                        </div>
                      </td>

                      <td className="px-6 py-4 text-right">
                        <div className="flex items-center justify-end gap-2 flex-wrap">
                          <Button
                            onClick={() => setSelectedEventDetail(evt)}
                            variant="secondary"
                            className="py-1.5 px-3 text-xs min-h-[36px]"
                          >
                            <Eye className="w-3.5 h-3.5 text-[#FF9A52]" /> Details
                          </Button>

                          <Button
                            onClick={() => setDeleteModalEvent(evt)}
                            variant="danger"
                            className="py-1.5 px-2.5 text-xs min-h-[36px]"
                          >
                            <Trash2 className="w-3.5 h-3.5" />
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

      {/* EVENT DETAIL MODAL */}
      <Modal
        isOpen={selectedEventDetail !== null}
        onClose={() => setSelectedEventDetail(null)}
        title={selectedEventDetail?.title || "Event Details"}
      >
        {selectedEventDetail && (() => {
          const orgUser = selectedEventDetail.organizerId ? userMap[selectedEventDetail.organizerId] : null;
          const orgName = orgUser?.orgName || orgUser?.fullName || "Unknown Organizer";
          const orgEmail = orgUser?.email || "No email";
          const bookedCount = bookingsCountMap[selectedEventDetail.id] || selectedEventDetail.bookedTickets || 0;
          const capacity = selectedEventDetail.capacity || selectedEventDetail.totalTickets || 100;
          const ticketsLeft = Math.max(0, capacity - bookedCount);

          return (
            <div className="space-y-4 text-sm">
              {selectedEventDetail.imageUrl && (
                <div className="rounded-xl overflow-hidden border border-[#8B95AB]/20 max-h-56">
                  <img
                    src={selectedEventDetail.imageUrl}
                    alt={selectedEventDetail.title}
                    className="w-full object-cover"
                  />
                </div>
              )}

              <div className="grid grid-cols-3 gap-3 bg-[#121826] p-4 rounded-xl text-center border border-[#8B95AB]/20">
                <div>
                  <span className="text-xs text-[#A9B1C2] font-semibold uppercase block">Booked</span>
                  <span className="text-xl font-extrabold text-emerald-400">{bookedCount}</span>
                </div>
                <div className="border-x border-[#64748B]/20">
                  <span className="text-xs text-[#94A3B8] font-semibold uppercase block">Tickets Left</span>
                  <span className="text-xl font-extrabold text-[#FB923C]">{ticketsLeft}</span>
                </div>
                <div>
                  <span className="text-xs text-[#94A3B8] font-semibold uppercase block">Capacity</span>
                  <span className="text-xl font-extrabold text-[#F8FAFC]">{capacity}</span>
                </div>
              </div>

              <div className="bg-[#0F172A] p-4 rounded-xl space-y-1 border border-[#64748B]/20">
                <h4 className="text-xs font-semibold text-[#94A3B8] uppercase flex items-center gap-2">
                  <User className="w-4 h-4 text-[#FB923C]" /> Organizer Info
                </h4>
                <div className="text-[#F8FAFC] font-bold">{orgName}</div>
                <div className="text-xs text-[#94A3B8]">Email: {orgEmail}</div>
              </div>

              <div className="grid grid-cols-2 md:grid-cols-3 gap-3 bg-[#0F172A] p-4 rounded-xl border border-[#64748B]/20">
                <div>
                  <span className="text-xs font-semibold text-[#94A3B8] uppercase block">Date & Time</span>
                  <span className="text-[#F8FAFC] font-medium">
                    {selectedEventDetail.date || "N/A"} {selectedEventDetail.time ? `• ${selectedEventDetail.time}` : ""}
                  </span>
                </div>
                <div>
                  <span className="text-xs font-semibold text-[#94A3B8] uppercase block">Location</span>
                  <span className="text-[#F8FAFC] font-medium">{selectedEventDetail.location || "N/A"}</span>
                </div>
                <div>
                  <span className="text-xs font-semibold text-[#94A3B8] uppercase block">Price</span>
                  <span className="text-[#F8FAFC] font-medium">
                    {selectedEventDetail.price ? `${selectedEventDetail.price} ETB` : "Free"}
                  </span>
                </div>
              </div>

              <div>
                <span className="text-xs font-semibold text-[#94A3B8] uppercase block mb-1">Full Description</span>
                <div className="bg-[#0F172A] p-4 rounded-xl text-[#F8FAFC] text-xs leading-relaxed border border-[#64748B]/20 overflow-y-auto max-h-40 custom-scrollbar">
                  {selectedEventDetail.description || "No detailed description provided."}
                </div>
              </div>

              <div className="pt-2 flex flex-col-reverse sm:flex-row justify-between items-stretch sm:items-center gap-3 border-t border-[#64748B]/20">
                <Button
                  onClick={() => setDeleteModalEvent(selectedEventDetail)}
                  variant="danger"
                  className="w-full sm:w-auto"
                >
                  <Trash2 className="w-4 h-4" /> Delete Event
                </Button>
                <Button
                  onClick={() => setSelectedEventDetail(null)}
                  variant="secondary"
                  className="w-full sm:w-auto"
                >
                  Close
                </Button>
              </div>
            </div>
          );
        })()}
      </Modal>

      {/* DELETE EVENT MODAL */}
      <Modal
        isOpen={deleteModalEvent !== null}
        onClose={() => setDeleteModalEvent(null)}
        title="Delete Event"
      >
        {deleteModalEvent && (
          <div className="space-y-4">
            <p className="text-sm text-[#94A3B8]">
              Are you sure you want to permanently delete event{" "}
              <span className="text-[#F8FAFC] font-semibold">&quot;{deleteModalEvent.title}&quot;</span>?
            </p>
            <div className="flex flex-col-reverse sm:flex-row gap-3 pt-2">
              <Button
                onClick={() => setDeleteModalEvent(null)}
                variant="secondary"
                className="w-full sm:flex-1"
              >
                Cancel
              </Button>
              <Button
                onClick={handleDeleteEvent}
                variant="danger"
                className="w-full sm:flex-1 bg-red-600 hover:bg-red-700 text-white"
              >
                Permanently Delete
              </Button>
            </div>
          </div>
        )}
      </Modal>
    </div>
  );
}
