"use client";

import React, { useEffect, useState } from "react";
import { collection, query, where, onSnapshot, doc, deleteDoc } from "firebase/firestore";
import { db } from "@/lib/firebase";
import { useAuth } from "@/context/AuthContext";
import { useRouter } from "next/navigation";
import { Calendar, MapPin, Trash2, Tag, AlertCircle } from "lucide-react";

interface EventItem {
  id: string;
  title?: string;
  description?: string;
  location?: string;
  date?: string;
  imageUrl?: string;
  price?: string;
  status?: string;
}

export default function AllEventsPage() {
  const { user, isAdmin, loading } = useAuth();
  const router = useRouter();
  const [events, setEvents] = useState<EventItem[]>([]);
  const [deleteModalEvent, setDeleteModalEvent] = useState<EventItem | null>(null);

  useEffect(() => {
    if (!loading && (!user || !isAdmin)) {
      router.push("/login");
    }
  }, [user, isAdmin, loading, router]);

  useEffect(() => {
    if (!user || !isAdmin) return;

    const q = query(collection(db, "events"), where("status", "==", "approved"));
    const unsub = onSnapshot(q, (snapshot) => {
      const list: EventItem[] = [];
      snapshot.forEach((docSnap) => {
        list.push({ id: docSnap.id, ...docSnap.data() });
      });
      setEvents(list);
    });

    return () => unsub();
  }, [user, isAdmin]);

  const handleDeleteEvent = async () => {
    if (!deleteModalEvent) return;
    try {
      await deleteDoc(doc(db, "events", deleteModalEvent.id));
      setDeleteModalEvent(null);
    } catch (err) {
      console.error(err);
      alert("Failed to delete event.");
    }
  };

  if (loading) return <div className="text-zinc-400">Loading live events...</div>;

  return (
    <div className="space-y-8">
      <div>
        <h1 className="text-3xl font-bold text-white tracking-tight">Manage All Events</h1>
        <p className="text-zinc-400 mt-1">View and manage live approved events on the platform ({events.length})</p>
      </div>

      {events.length === 0 ? (
        <div className="bg-[#1E1E1E] border border-zinc-800 rounded-2xl p-12 text-center">
          <AlertCircle className="w-12 h-12 text-zinc-500 mx-auto mb-4" />
          <h3 className="text-lg font-bold text-white">No Approved Events Found</h3>
          <p className="text-sm text-zinc-400 mt-1">There are currently no live approved events.</p>
        </div>
      ) : (
        <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-6">
          {events.map((event) => (
            <div
              key={event.id}
              className="bg-[#1E1E1E] border border-zinc-800 rounded-2xl overflow-hidden flex flex-col justify-between"
            >
              <div>
                {event.imageUrl ? (
                  <img
                    src={event.imageUrl}
                    alt={event.title || "Event Image"}
                    className="w-full h-48 object-cover"
                  />
                ) : (
                  <div className="w-full h-48 bg-zinc-800 flex items-center justify-center text-zinc-500 text-sm">
                    No Cover Image
                  </div>
                )}

                <div className="p-6 space-y-4">
                  <div className="flex items-center justify-between gap-2">
                    <h2 className="text-lg font-bold text-white line-clamp-1">
                      {event.title || "Untitled Event"}
                    </h2>
                    <span className="text-xs px-2.5 py-1 bg-emerald-500/20 text-emerald-400 border border-emerald-500/30 font-semibold rounded-lg">
                      Approved
                    </span>
                  </div>

                  <div className="space-y-2 text-sm text-zinc-400">
                    <div className="flex items-center gap-2">
                      <Calendar className="w-4 h-4 text-[#D35400]" />
                      <span>{event.date || "No date set"}</span>
                    </div>
                    <div className="flex items-center gap-2">
                      <MapPin className="w-4 h-4 text-[#D35400]" />
                      <span className="line-clamp-1">{event.location || "No location set"}</span>
                    </div>
                    <div className="flex items-center gap-2">
                      <Tag className="w-4 h-4 text-[#D35400]" />
                      <span>Price: {event.price ? `${event.price} ETB` : "Free"}</span>
                    </div>
                  </div>
                </div>
              </div>

              {/* Delete Action */}
              <div className="p-6 pt-0">
                <button
                  onClick={() => setDeleteModalEvent(event)}
                  className="w-full flex items-center justify-center gap-2 py-2.5 bg-red-600/20 hover:bg-red-600/30 text-red-400 font-semibold border border-red-500/30 rounded-xl text-sm transition"
                >
                  <Trash2 className="w-4 h-4" />
                  Delete Event
                </button>
              </div>
            </div>
          ))}
        </div>
      )}

      {/* Delete Event Modal */}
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
