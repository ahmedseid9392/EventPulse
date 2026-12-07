"use client";

import React, { useEffect, useState } from "react";
import { collection, query, where, onSnapshot, doc, updateDoc, deleteDoc } from "firebase/firestore";
import { db } from "@/lib/firebase";
import { useAuth } from "@/context/AuthContext";
import { useRouter } from "next/navigation";
import { Check, X, Calendar, MapPin, Tag, AlertCircle } from "lucide-react";

interface EventItem {
  id: string;
  title?: string;
  description?: string;
  location?: string;
  date?: string;
  imageUrl?: string;
  price?: string;
  organizerId?: string;
  status?: string;
}

export default function ApprovalsPage() {
  const { user, isAdmin, loading } = useAuth();
  const router = useRouter();
  const [pendingEvents, setPendingEvents] = useState<EventItem[]>([]);
  const [actionLoading, setActionLoading] = useState<string | null>(null);

  useEffect(() => {
    if (!loading && (!user || !isAdmin)) {
      router.push("/login");
    }
  }, [user, isAdmin, loading, router]);

  useEffect(() => {
    if (!user || !isAdmin) return;

    const q = query(collection(db, "events"), where("status", "==", "pending"));
    const unsub = onSnapshot(q, (snapshot) => {
      const eventsList: EventItem[] = [];
      snapshot.forEach((docSnap) => {
        eventsList.push({ id: docSnap.id, ...docSnap.data() });
      });
      setPendingEvents(eventsList);
    });

    return () => unsub();
  }, [user, isAdmin]);

  const handleApprove = async (eventId: string) => {
    setActionLoading(eventId);
    try {
      await updateDoc(doc(db, "events", eventId), {
        status: "approved",
      });
    } catch (err) {
      console.error("Error approving event:", err);
      alert("Failed to approve event.");
    } finally {
      setActionLoading(null);
    }
  };

  const handleReject = async (eventId: string) => {
    setActionLoading(eventId);
    try {
      await updateDoc(doc(db, "events", eventId), {
        status: "rejected",
      });
    } catch (err) {
      console.error("Error rejecting event:", err);
      alert("Failed to reject event.");
    } finally {
      setActionLoading(null);
    }
  };

  if (loading) return <div className="text-zinc-400">Loading requests...</div>;

  return (
    <div className="space-y-8">
      <div>
        <h1 className="text-3xl font-bold text-white tracking-tight">Event Approvals</h1>
        <p className="text-zinc-400 mt-1">Review pending event submissions from organizers</p>
      </div>

      {pendingEvents.length === 0 ? (
        <div className="bg-[#1E1E1E] border border-zinc-800 rounded-2xl p-12 text-center">
          <AlertCircle className="w-12 h-12 text-zinc-500 mx-auto mb-4" />
          <h3 className="text-lg font-bold text-white">No Pending Event Requests</h3>
          <p className="text-sm text-zinc-400 mt-1">All event submissions have been reviewed.</p>
        </div>
      ) : (
        <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-6">
          {pendingEvents.map((event) => (
            <div
              key={event.id}
              className="bg-[#1E1E1E] border border-zinc-800 rounded-2xl overflow-hidden flex flex-col justify-between"
            >
              <div>
                {/* Event Image */}
                {event.imageUrl ? (
                  <img
                    src={event.imageUrl}
                    alt={event.title || "Event Image"}
                    className="w-full h-48 object-cover"
                  />
                ) : (
                  <div className="w-full h-48 bg-zinc-800 flex items-center justify-center text-zinc-500 text-sm">
                    No Image Provided
                  </div>
                )}

                <div className="p-6 space-y-4">
                  <h2 className="text-xl font-bold text-white line-clamp-1">
                    {event.title || "Untitled Event"}
                  </h2>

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

                  {event.description && (
                    <p className="text-xs text-zinc-400 line-clamp-3 bg-[#161616] p-3 rounded-xl">
                      {event.description}
                    </p>
                  )}
                </div>
              </div>

              {/* Action Buttons */}
              <div className="p-6 pt-0 grid grid-cols-2 gap-3">
                <button
                  onClick={() => handleApprove(event.id)}
                  disabled={actionLoading === event.id}
                  className="flex items-center justify-center gap-2 py-2.5 bg-emerald-600 hover:bg-emerald-700 text-white font-semibold rounded-xl text-sm transition disabled:opacity-50"
                >
                  <Check className="w-4 h-4" />
                  Approve
                </button>
                <button
                  onClick={() => handleReject(event.id)}
                  disabled={actionLoading === event.id}
                  className="flex items-center justify-center gap-2 py-2.5 bg-red-600/20 hover:bg-red-600/30 text-red-400 font-semibold border border-red-500/30 rounded-xl text-sm transition disabled:opacity-50"
                >
                  <X className="w-4 h-4" />
                  Reject
                </button>
              </div>
            </div>
          ))}
        </div>
      )}
    </div>
  );
}
