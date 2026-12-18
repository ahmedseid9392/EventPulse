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
  const { user, isAdmin, isOrganizer, loading } = useAuth();
  const router = useRouter();

  const [events, setEvents] = useState<EventItem[]>([]);
  const [userMap, setUserMap] = useState<UserMap>({});
  const [bookingsCountMap, setBookingsCountMap] = useState<{ [eventId: string]: number }>({});

  // Filters State
  const [searchTerm, setSearchTerm] = useState("");
  const [statusFilter, setStatusFilter] = useState("ALL");
  const [activeFilter, setActiveFilter] = useState("ALL");

  // Modals
  const [selectedEventDetail, setSelectedEventDetail] = useState<EventItem | null>(null);
  const [deleteModalEvent, setDeleteModalEvent] = useState<EventItem | null>(null);

  useEffect(() => {
    if (!loading && (!user || (!isAdmin && !isOrganizer))) {
      router.push("/login");
    }
  }, [user, isAdmin, isOrganizer, loading, router]);

  useEffect(() => {
    if (!user) return;

    const unsubUsers = onSnapshot(collection(db, "users"), (snapshot) => {
      const map: UserMap = {};
      snapshot.forEach((docSnap) => {
        map[docSnap.id] = docSnap.data() as UserMap[string];
      });
      setUserMap(map);
    });

    return () => unsubUsers();
  }, [user]);

  useEffect(() => {
    if (!user) return;

    const unsubEvents = onSnapshot(collection(db, "events"), (snapshot) => {
      const list: EventItem[] = [];
      snapshot.forEach((docSnap) => {
        list.push({ id: docSnap.id, ...docSnap.data() });
      });
      setEvents(list);
    });

    return () => unsubEvents();
  }, [user]);

  useEffect(() => {
    if (!user) return;

    const unsubBookings = onSnapshot(collection(db, "bookings"), (snapshot) => {
      const countMap: { [eventId: string]: number } = {};
      snapshot.forEach((docSnap) => {
        const data = docSnap.data();
        const eventId = data.eventId;
        const status = data.status || "";
        if (eventId && status !== "cancelled") {
          countMap[eventId] = (countMap[eventId] || 0) + 1;
        }
      });
      setBookingsCountMap(countMap);
    });

    return () => unsubBookings();
  }, [user]);

  const isEventActive = (dateStr?: string) => {
    if (!dateStr) return true;
    const eventDate = new Date(dateStr);
    if (isNaN(eventDate.getTime())) return true;
    const today = new Date();
    today.setHours(0, 0, 0, 0);
    return eventDate >= today;
  };

  const handleDeleteEvent = async () => {
    if (!deleteModalEvent) return;

    const bookedCount = bookingsCountMap[deleteModalEvent.id] || 0;
    const active = isEventActive(deleteModalEvent.date);

    // Block deletion ONLY IF upcoming/active AND has active bookings
    if (active && bookedCount > 0) {
      alert(`Cannot delete active event: There are ${bookedCount} active attendee booking(s) for this upcoming event.`);
      return;
    }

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

    const active = isEventActive(evt.date);
    const matchesActive =
      activeFilter === "ALL" ||
      (activeFilter === "ACTIVE" && active) ||
      (activeFilter === "PASSED" && !active);

    return matchesSearch && matchesStatus && matchesActive;
  });

  return (
    <div className="p-6 md:p-8 space-y-8 max-w-7xl mx-auto">
      <PageHeader
        title="All Events Directory"
        subtitle="Review and browse events published across the platform"
      />

      <Card className="p-6 space-y-6">
        {/* Filters */}
        <div className="flex flex-col md:flex-row gap-4 justify-between items-center">
          <div className="w-full md:w-80">
            <Input
              placeholder="Search by title or location..."
              value={searchTerm}
              onChange={(e) => setSearchTerm(e.target.value)}
            />
          </div>

          <div className="flex flex-wrap gap-3 w-full md:w-auto">
            <div className="w-full sm:w-44">
              <Select
                value={statusFilter}
                onChange={(e) => setStatusFilter(e.target.value)}
                options={[
                  { label: "All Statuses", value: "ALL" },
                  { label: "Approved / Published", value: "APPROVED" },
                  { label: "Pending", value: "PENDING" },
                  { label: "Draft", value: "DRAFT" },
                  { label: "Rejected", value: "REJECTED" },
                ]}
              />
            </div>

            <div className="w-full sm:w-44">
              <Select
                value={activeFilter}
                onChange={(e) => setActiveFilter(e.target.value)}
                options={[
                  { label: "All Dates", value: "ALL" },
                  { label: "Active Events", value: "ACTIVE" },
                  { label: "Passed Events", value: "PASSED" },
                ]}
              />
            </div>
          </div>
        </div>

        {/* Table */}
        <div className="overflow-x-auto">
          <table className="w-full text-left border-collapse min-w-[700px]">
            <thead>
              <tr className="border-b border-[#64748B]/20 text-[#94A3B8] text-xs uppercase tracking-wider">
                <th className="py-3 px-4">Event Details</th>
                <th className="py-3 px-4">Organizer</th>
                <th className="py-3 px-4">Date & Time</th>
                <th className="py-3 px-4">Bookings</th>
                <th className="py-3 px-4">Status</th>
                <th className="py-3 px-4 text-right">Actions</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-[#64748B]/10 text-sm">
              {filteredEvents.length === 0 ? (
                <tr>
                  <td colSpan={6} className="text-center py-8 text-[#94A3B8]">
                    No events found matching your criteria.
                  </td>
                </tr>
              ) : (
                filteredEvents.map((evt) => {
                  const orgInfo = userMap[evt.organizerId || ""] || {};
                  const orgDisplayName = orgInfo.orgName || orgInfo.fullName || "Unknown Organizer";
                  const bookedCount = bookingsCountMap[evt.id] || 0;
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
                            <p className="text-xs text-[#94A3B8]">{evt.location || "No location"}</p>
                          </div>
                        </div>
                      </td>

                      <td className="py-4 px-4">
                        <div className="flex items-center gap-1.5 text-[#F8FAFC]">
                          <User className="w-3.5 h-3.5 text-[#FB923C]" />
                          <span className="text-xs font-medium">{orgDisplayName}</span>
                        </div>
                      </td>

                      <td className="py-4 px-4 text-[#F8FAFC]">
                        <p>{evt.date || "TBD"}</p>
                        <p className="text-xs text-[#94A3B8]">
                          {evt.time} {!active && <span className="text-red-400">(Passed)</span>}
                        </p>
                      </td>

                      <td className="py-4 px-4 text-[#F8FAFC] font-semibold">{bookedCount} booked</td>

                      <td className="py-4 px-4">
                        <Badge
                          variant={
                            evt.status === "approved" || evt.status === "published"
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
                          {(isAdmin || evt.organizerId === user?.uid) && (
                            <Button
                              variant="danger"
                              size="sm"
                              onClick={() => setDeleteModalEvent(evt)}
                              title="Delete Event"
                            >
                              <Trash2 className="w-4 h-4" />
                            </Button>
                          )}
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
        title="Event Details"
      >
        {selectedEventDetail && (() => {
          const org = userMap[selectedEventDetail.organizerId || ""] || {};
          const bookedCount = bookingsCountMap[selectedEventDetail.id] || 0;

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

              <div className="grid grid-cols-2 gap-3 text-xs bg-slate-900/60 p-3.5 rounded-xl border border-[#64748B]/20">
                <div>
                  <span className="text-[#94A3B8]">Organizer:</span>
                  <p className="text-[#F8FAFC] font-semibold">{org.orgName || org.fullName || "Unknown"}</p>
                </div>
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

              <div className="flex justify-end gap-2 pt-2">
                {(isAdmin || selectedEventDetail.organizerId === user?.uid) && (
                  <Button
                    onClick={() => {
                      setDeleteModalEvent(selectedEventDetail);
                    }}
                    variant="danger"
                    size="sm"
                  >
                    <Trash2 className="w-4 h-4" /> Delete Event
                  </Button>
                )}
                <Button
                  onClick={() => setSelectedEventDetail(null)}
                  variant="secondary"
                  size="sm"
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
        title={
          deleteModalEvent && isEventActive(deleteModalEvent.date) && (bookingsCountMap[deleteModalEvent.id] || 0) > 0
            ? "Cannot Delete Active Event"
            : "Delete Event Confirmation"
        }
      >
        {deleteModalEvent && (() => {
          const bookedCount = bookingsCountMap[deleteModalEvent.id] || 0;
          const active = isEventActive(deleteModalEvent.date);
          const isBlocked = active && bookedCount > 0;

          return (
            <div className="space-y-4">
              {isBlocked ? (
                <div className="p-4 bg-red-500/10 border border-red-500/30 rounded-xl text-red-300 text-sm">
                  <p className="font-bold text-red-400 mb-1">Active Upcoming Event Safeguard</p>
                  <p className="text-xs">
                    This event is active and has <strong className="text-white">{bookedCount} active attendee booking(s)</strong>.
                    Active upcoming events cannot be deleted until completed.
                  </p>
                </div>
              ) : !active && bookedCount > 0 ? (
                <div className="p-4 bg-amber-500/10 border border-amber-500/30 rounded-xl text-amber-300 text-sm space-y-1">
                  <p className="font-bold text-amber-400">Completed Event Deletion Confirmation</p>
                  <p className="text-xs">
                    This event date has passed. Are you sure you want to permanently delete completed event record{" "}
                    <span className="text-[#F8FAFC] font-semibold">&quot;{deleteModalEvent.title}&quot;</span>?
                  </p>
                </div>
              ) : (
                <p className="text-sm text-[#94A3B8]">
                  Are you sure you want to permanently delete event{" "}
                  <span className="text-[#F8FAFC] font-semibold">&quot;{deleteModalEvent.title}&quot;</span>?
                </p>
              )}

              <div className="flex flex-col-reverse sm:flex-row gap-3 pt-2">
                <Button
                  onClick={() => setDeleteModalEvent(null)}
                  variant="secondary"
                  className="w-full sm:flex-1"
                >
                  {isBlocked ? "OK, Close" : "Cancel"}
                </Button>
                {!isBlocked && (
                  <Button
                    onClick={handleDeleteEvent}
                    variant="danger"
                    className="w-full sm:flex-1 bg-red-600 hover:bg-red-700 text-white"
                  >
                    Permanently Delete
                  </Button>
                )}
              </div>
            </div>
          );
        })()}
      </Modal>
    </div>
  );
}
